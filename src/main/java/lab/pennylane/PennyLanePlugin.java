package lab.pennylane;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.*;
import java.util.*;
import java.util.stream.Stream;
import org.sonar.api.Plugin;
import org.sonar.api.batch.fs.InputFile;
import org.sonar.api.batch.sensor.*;
import org.sonar.api.measures.*;
import org.sonar.api.rule.RuleKey;
import org.sonar.api.server.rule.RulesDefinition;

public final class PennyLanePlugin implements Plugin {
    public void define(Context context) { context.addExtensions(Counts.class,SensorImpl.class,Rules.class); }
    static final Map<String,Metric<Integer>> KEYS=new LinkedHashMap<>();
    static final RuleKey DEPRECATED=RuleKey.of("pennylanesubset","QCR08");
    static final RuleKey DUP=RuleKey.of("pennylanesubset","QCR09");
    static {
        Stream.of(Subset.KEYS,Trace.EXTRA).flatMap(List::stream).forEach(name->
            KEYS.put(name,new Metric.Builder("spl_"+name.toLowerCase(Locale.ROOT),"PennyLane "+name,
                Metric.ValueType.INT).setDomain("PennyLane QNode subset").setQualitative(false).create()));
    }
    public static final class Rules implements RulesDefinition {
        public void define(Context context) {
            var repo=context.createRepository("pennylanesubset","py").setName("PennyLane subset");
            repo.createRule("QCR09").setName("Repeated unitary window")
                .setHtmlDescription("<p>Three operations have a disjoint normalized witness.</p>");
            repo.createRule("QCR08").setName("Deprecated device shots")
                .setHtmlDescription("<p>Use qml.set_shots on the QNode.</p>");
            repo.done();
        }
    }
    public static final class Counts implements Metrics {
        public List<Metric> getMetrics() { return new ArrayList<Metric>(KEYS.values()); }
    }
    static String id(String source) {
        try {
            byte[] hash=MessageDigest.getInstance("SHA-256").digest(source.getBytes(StandardCharsets.UTF_8));
            return String.format("%064x",new java.math.BigInteger(1,hash));
        } catch(NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }
    public static final class SensorImpl implements Sensor {
        public void describe(SensorDescriptor descriptor) {
            descriptor.name("PennyLane unitary subset").onlyOnLanguage("py");
        }
        public void execute(SensorContext context) {
            var fs=context.fileSystem();
            var p=fs.predicates();
            StringBuilder rows=new StringBuilder("fileSha256\tsourceSha256\tkey\tstate\tvalueOrLine\twitness\n");
            String sdk=context.config().get("sonar.pennylane.sdk").orElse("0.43.1");
            if (!Subset.SDK.contains(sdk)) throw new IllegalArgumentException("Unsupported sonar.pennylane.sdk");
            for (InputFile file:fs.inputFiles(p.and(p.hasLanguage("py"),p.hasType(InputFile.Type.MAIN)))) {
                try {
                    String source=file.contents();
                    if (!Technology.accepts(source, "pennylane")) continue;
                    var r=Subset.analyze(source,sdk);
                    String prefix=id(file.relativePath())+"\t"+id(source)+"\t";
                    rows.append(prefix+"analysis\t"+r.state+"\t\t\n");
                    rows.append(prefix+"profile\tOBSERVED\t1\t"+sdk+"\n");
                    for (String key:KEYS.keySet()) {
                        Integer v=r.metrics.get(key);
                        if (v==null) {
                            rows.append(prefix+key+"\tINDETERMINATE\t\t\n");
                            continue;
                        }
                        rows.append(prefix+key+"\tRESOLVED\t"+v+"\t\n");
                        context.<Integer>newMeasure().forMetric(KEYS.get(key)).on(file).withValue(v).save();
                    }
                    for (String item:r.observations) {
                        rows.append(prefix+item+"\n");
                        var rule=item.startsWith("QCR08")?DEPRECATED:DUP;
                        if (item.startsWith(rule.rule()+"\tVIOLATION") && context.activeRules().find(rule)!=null) {
                            int line=Integer.parseInt(item.split("\t")[2]);
                            var issue=context.newIssue().forRule(rule);
                            issue.at(issue.newLocation().on(file).at(file.selectLine(line))
                                .message(rule==DEPRECATED?"Deprecated device shots":"Repeated disjoint three-operation window")).save();
                        }
                    }
                } catch (IOException e) { throw new IllegalStateException("Cannot read Python source",e); }
            }
            try {
                Files.writeString(fs.workDir().toPath().resolve("pennylane-subset.tsv"),rows,StandardOpenOption.CREATE_NEW);
            } catch(IOException e) { throw new IllegalStateException("Cannot publish PennyLane evidence",e); }
        }
    }
}
