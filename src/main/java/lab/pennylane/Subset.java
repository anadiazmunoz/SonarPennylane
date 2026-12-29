package lab.pennylane;

import java.util.*;
import lab.pennylane.internal.parsing.*;
import lab.pennylane.internal.parsing.ParseResult.Node;
import static lab.pennylane.internal.parsing.ParseResult.Kind.*;
import lab.pennylane.internal.quality.*;

/** One closed, explicitly bound QNode. No execution, device expansion or implicit rewrites. */
public final class Subset {
    static final List<String> KEYS=List.of("CD","parallel_layers","NPUE","NP_CP1","NP_CP2","NP_CP3",
        "NQ_MFIN","NMI","NODM","IRQ_ANALIZ_NAPP","IRQ_ANALIZ_NIRQ");
    static final Set<String> SDK=Set.of("0.43.1","0.45.1");
    static final Map<String,String> GATES=Map.ofEntries(
        Map.entry("Hadamard","h"),Map.entry("PauliX","x"),Map.entry("PauliY","y"),Map.entry("PauliZ","z"),
        Map.entry("RY","ry"),Map.entry("RZ","rz"),Map.entry("RX","rx"),Map.entry("U3","u3"),
        Map.entry("PhaseShift","phaseshift"),Map.entry("CNOT","cnot"),Map.entry("Toffoli","ccnot"),
        Map.entry("SWAP","swap"));
    static final class Result {
        final String state;
        final Map<String,Integer> metrics=new LinkedHashMap<>();
        final List<String> observations=new ArrayList<>();
        Result(String state){this.state=state;}
    }
    record Scope(String unit,int id,String parent) {}
    record Gate(String name,List<String> wires,List<String> params,Node site,Scope scope,int controls) {}
    private static class Unknown extends RuntimeException {}
    private static void need(boolean b){if(!b)throw new Unknown();}
    private final Map<String,Node> helpers=new HashMap<>();
    private final Set<String> active=new HashSet<>(),called=new HashSet<>();
    private final List<Gate> gates=new ArrayList<>();
    private final List<String> facts=new ArrayList<>();
    private final List<Observability.Step> observed=new ArrayList<>();
    private final Set<Integer> sites=new HashSet<>();
    private int width,shots,calls,visits;
    private final Map<String,String> measurements=new LinkedHashMap<>();
    private final Set<String> measuredWires=new HashSet<>();
    private final AnalysabilityRules.Trace history=new AnalysabilityRules.Trace();
    private int violations;
    private boolean returned,math,qml,defined;
    private Map<String,Node> args=Map.of();
    private Scope scope=new Scope("circuit",0,"");

    private static boolean name(Node n,String v){return n.kind==NAME && v.equals(n.value);}
    private static boolean attr(Node n,String v){
        return n.kind==ATTRIBUTE && n.value.equals(v) && name(n.child(0),"qml");
    }
    private static boolean call(Node n,String v){return n.kind==CALL && attr(n.child(0),v);}
    private static Node pos(Node n){need(n.kind==ARGUMENT && n.children.size()==1);return n.child(0);}
    private static Node kw(Node n,String v){need(n.kind==KEYWORD_ARGUMENT && n.value.equals(v));return n.last();}
    private static int integer(Node n){
        need(n.kind==LITERAL && n.value.matches("0|[1-9][0-9]{0,5}"));
        return Integer.parseInt(n.value);
    }
    private Node value(Node n){return n.kind==NAME?args.getOrDefault(n.value,n):n;}
    private String wire(Node n){
        int w=integer(value(n)); need(w<width); return Integer.toString(w);
    }
    private String angle(Node raw){
        Node n=value(raw);
        String sign="";
        if(n.kind==EXPRESSION && n.value.equals("-") && n.children.size()==1){sign="-"; n=n.child(0);}
        if(n.kind==LITERAL && n.value.matches("(0|[1-9][0-9]{0,5})([.][0-9]{1,18})?"))
            return PatternNormalizer.canonical("num:"+sign+n.value);
        int d=1;
        if(n.kind==EXPRESSION && n.value.equals("/") && n.children.size()==2){
            d=integer(n.last()); need(d>0); n=n.child(0);
            if(n.kind==EXPRESSION && n.value.equals("-") && n.children.size()==1 && sign.isEmpty()){
                sign="-";n=n.child(0);
            }
        }
        need(math && n.kind==ATTRIBUTE && n.value.equals("pi") && name(n.child(0),"math"));
        return "pi:"+sign+"1/"+d;
    }
    private static boolean available(String id){
        return !Set.of("qml","math","device","circuit").contains(id);
    }
    private void module(Node n){
        need(!defined);
        switch(n.kind){
            case MODULE, BLOCK, STATEMENT -> {for(Node c:n.children)module(c);}
            case IMPORT -> {
                need(n.children.size()==1);
                Node b=n.child(0);
                if(n.value.equals("importmath") && !math){math=true;return;}
                need(!qml && n.value.equals("importpennylaneasqml") && b.value.equals("qml")
                    && b.child(0).value.equals("pennylane"));
                qml=true;
                facts.add("QCR06\tCOMPLIANT\t"+n.span.line+"\tpennylane");
            }
            case ASSIGN -> {
                need(qml && width==0 && n.value.equals("=") && n.children.size()==2 && name(n.child(0),"device"));
                Node d=n.last();
                need(call(d,"device") && (d.children.size()==3 || d.children.size()==4));
                Node backend=pos(d.child(1));
                need(backend.kind==LITERAL && Set.of("'default.qubit'","\"default.qubit\"").contains(backend.value));
                width=integer(kw(d.child(2),"wires")); need(width>0);
                if(d.children.size()==4){
                    Node sample=kw(d.last(),"shots");
                    if(!(sample.kind==LITERAL && sample.value.equals("None"))){ shots=integer(sample); need(shots>0); }
                }
                if(shots>0) facts.add("QCR08\tVIOLATION\t"+d.span.line+"\tdevice.shots->set_shots");
                facts.add("device_wires\tOBSERVED\t"+width+"\tcapacity-only");
            }
            case FUNCTION -> {
                need(available(n.value) && n.children.size()==3 && helpers.put(n.value,n)==null);
            }
            case UNSUPPORTED -> {
                need(width>0 && n.value.equals("decorated") && n.children.size()==2);
                Node ds=n.child(0),f=n.last();
                need(ds.value.equals("decorators") && ds.children.size()>=1 && ds.children.size()<=2);
                if(ds.children.size()==2){
                    Node set=ds.child(0);
                    need(shots==0 && set.children.size()==2 && set.child(0).children.size()==2
                        && name(set.child(0).child(0),"qml") && name(set.child(0).last(),"set_shots")
                        && set.last().children.size()==1);
                    shots=integer(pos(set.last().child(0))); need(shots>0);
                    facts.add("QCR08\tCOMPLIANT\t"+set.span.line+"\tset_shots");
                }
                Node d=ds.last();
                need(d.value.equals("decorator") && d.children.size()==2);
                Node path=d.child(0);
                need(path.value.equals("dotted_name") && path.children.size()==2 && name(path.child(0),"qml")
                    && name(path.last(),"qnode") && d.last().children.size()==1 && name(pos(d.last().child(0)),"device"));
                need(f.kind==FUNCTION && f.value.equals("circuit") && f.children.size()==3 && f.child(1).children.isEmpty());
                defined=true; body(f.last());
            }
            default -> throw new Unknown();
        }
    }
    private void invoke(Node n){
        String id=n.child(0).value;
        Node fn=helpers.get(id);
        need(fn!=null && !args.containsKey(id) && active.size()<16 && active.add(id) && ++calls<=512);
        var params=fn.child(1).children;
        need(params.size()+1==n.children.size());
        Map<String,Node> bound=new HashMap<>();
        for(int i=0;i<params.size();i++){
            Node p=params.get(i),v=value(pos(n.child(i+1)));
            need(p.kind==PARAMETER && p.children.isEmpty() && available(p.value) && v.kind==LITERAL
                && bound.put(p.value,v)==null);
        }
        var outer=args; var parent=scope;
        scope=new Scope(id,calls,parent.unit());
        facts.add("call\tOBSERVED\t"+n.span.line+"\t"+parent.id()+"->"+calls+":"+id);
        args=bound; called.add(id); body(fn.last()); args=outer; scope=parent; active.remove(id);
    }
    private void body(Node n){
        need(!returned && ++visits<=30000);
        switch(n.kind){
            case BLOCK,STATEMENT -> {for(Node c:n.children)body(c);}
            case CALL -> {
                if(n.child(0).kind==NAME) invoke(n);
                else gate(n);
            }
            case ASSIGN -> {
                need(scope.id()==0 && n.value.equals("=") && n.children.size()==2
                    && n.child(0).kind==NAME && available(n.child(0).value) && !helpers.containsKey(n.child(0).value));
                Node m=n.last(); need(call(m,"measure") && m.children.size()==2 && shots>0);
                String readWire=wire(kw(m.last(),"wires")), measurement=n.child(0).value;
                need(!measurements.containsKey(measurement) && measuredWires.add(readWire));
                String id="m"+measurements.size();
                measurements.put(measurement,readWire);
                observed.add(new Observability.Op(id,Observability.Kind.MEASURE,Set.of(readWire),Set.of(),Set.of(measurement),true));
                var rule=history.measure(id,"circuit",readWire,readWire);
                need(rule.state==RuleEngine.State.COMPLIANT || rule.state==RuleEngine.State.VIOLATION);
                if(rule.state==RuleEngine.State.VIOLATION) violations++;
                facts.add("readEvent\tOBSERVED\t"+n.span.line+"\t"+id+":"+measurement);
                facts.add("QCR01\t"+rule.state+
                    "\t"+n.span.line+"\t"+readWire);
                facts.add("measurement\tOBSERVED\t"+n.span.line+"\t"+readWire+"->"+measurement);
            }
            case RETURN -> {
                need(scope.id()==0 && n.children.size()==1);
                Node r=n.child(0);
                if(measurements.isEmpty()) need(shots==0 && call(r,"state") && r.children.size()==1);
                else {
                    List<Node> samples=r.kind==TUPLE?r.children:List.of(r);
                    need(samples.size()==measurements.size());
                    Set<String> seen=new HashSet<>();
                    for(Node sample:samples){
                        need(call(sample,"sample") && sample.children.size()==2);
                        Node v=pos(sample.last());
                        need(v.kind==NAME && measurements.containsKey(v.value) && seen.add(v.value));
                        facts.add("sample\tOBSERVED\t"+sample.span.line+"\t"+(seen.size()-1)+":"+v.value+"->"+measurements.get(v.value));
                    }
                }
                returned=true;
            }
            default -> throw new Unknown();
        }
    }
    private void gate(Node n){
        need(gates.size()<4096 && n.children.size()>=2);
        Node op=n.child(0),targets=kw(n.last(),"wires");
        List<String> wires=new ArrayList<>(),params=new ArrayList<>();
        String kind;
        if(call(op,"ctrl")){
            need(op.children.size()==3 && attr(pos(op.child(1)),"PauliX"));
            Node group=kw(op.last(),"control");
            need(group.kind==LIST && group.children.size()>=1 && group.children.size()<=2 && targets.kind!=LIST);
            for(Node c:group.children)wires.add(wire(c));
            kind=wires.size()==1?"cnot":"ccnot";
        }else{
            need(op.kind==ATTRIBUTE && name(op.child(0),"qml") && GATES.containsKey(op.value));
            kind=GATES.get(op.value);
        }
        int count=kind.equals("u3")?3:Set.of("rx","ry","rz","phaseshift").contains(kind)?1:0;
        need(n.children.size()==count+2);
        for(int i=1;i<=count;i++)params.add(angle(pos(n.child(i))));
        if(targets.kind==LIST)for(Node t:targets.children)wires.add(wire(t));
        else wires.add(wire(targets));
        int controls=kind.equals("ccnot")?2:kind.equals("cnot")?1:0;
        need(wires.size()==(kind.equals("swap")?2:controls+1) && new HashSet<>(wires).size()==wires.size());
        gates.add(new Gate(kind,List.copyOf(wires),params,n,scope,controls));
        sites.add(n.span.start);
        observed.add(new Observability.Op("g"+gates.size(),Observability.Kind.OPERATION,Set.copyOf(wires),Set.of(),Set.of(),true));
        facts.add("event\tOBSERVED\t"+n.span.line+"\t"+gates.size()+"@"+n.span.start+"#"+scope.id()+" "+kind+wires+params);
    }
    private Result finish(){
        need(defined && returned && called.equals(helpers.keySet()));
        boolean read=!measurements.isEmpty();
        Result r=new Result(read?"PARTIAL":gates.isEmpty()?"EMPTY_POPULATION":"RESOLVED");
        r.observations.addAll(facts);
        for(String k:List.of("CW","NAnc","N_Anc_named","N_Anc_typed"))
            r.observations.add(k+"\tNOT_APPLICABLE\t\tdevice-is-not-declaration");
        for(String k:List.of("QCR02","QCR03","QCR04","QCR05","QCR07","QCR13"))
            r.observations.add(k+"\tNOT_APPLICABLE\t1\tclosed-qnode");
        for(String k:List.of("QCR11","QCR12"))
            r.observations.add(k+"\tUNRESOLVED\t1\treview-required");
        if(read){
            var o=Observability.measure(observed);
            r.metrics.put("NREC",o.used.size());r.metrics.put("NMI",o.intermediate.size());
            r.metrics.put("NODM",o.postMeasurement.size());r.metrics.put("NQ_MFIN",o.retained.size());
            r.metrics.put("IRQ_ANALIZ_NAPP",measurements.size());
            r.metrics.put("IRQ_ANALIZ_NIRQ",violations);
            for(String q:new TreeSet<>(o.used)) r.observations.add("used\tOBSERVED\t\t"+q);
            for(String q:new TreeSet<>(o.retained)) r.observations.add("retained\tOBSERVED\t\t"+q);
            for(String id:new TreeSet<>(o.intermediate)) r.observations.add("intermediate\tOBSERVED\t\t"+id);
            for(String id:new TreeSet<>(o.postMeasurement)) r.observations.add("postMeasurement\tOBSERVED\t\t"+id);
            return r;
        }
        r.observations.add("IRQ_ANALIZ\tEMPTY_POPULATION\t\tselection");
        if(gates.isEmpty())return r;
        Trace trace=new Trace();
        List<FlowMetrics.Step> steps=new ArrayList<>();
        List<StructuralMetrics.Operation> ops=new ArrayList<>();
        int singles=0,pairs=0;
        for(Gate g:gates){
            var w=g.wires();
            trace.record(g.name(),w,g.params(),g.site().span.start,g.site().span.line,g.scope());
            ops.add(new StructuralMetrics.Operation(StructuralMetrics.Kind.UNITARY,w));
            steps.add(new FlowMetrics.Instruction(new DependencyMetrics.Op(DependencyMetrics.Kind.GATE,
                Set.copyOf(w),Set.of(),Set.of(),Set.copyOf(w.subList(0,g.controls())))));
            if(w.size()==1)singles++;
            if(w.size()==2)pairs++;
        }
        var graph=FlowMetrics.measure(steps);
        var counts=StructuralMetrics.measure(new StructuralMetrics.Circuit(Set.of(),Set.of(),ops,false,false,true));
        r.metrics.put("CD",graph.metrics.depth); r.metrics.put("parallel_layers",Math.toIntExact(graph.parallelLayers));
        r.metrics.put("NPUE",Math.toIntExact(counts.gates)); r.metrics.put("NP_CP1",Math.toIntExact(counts.complexGates));
        r.metrics.put("NP_CP2",pairs);r.metrics.put("NP_CP3",singles);
        r.metrics.put("quantum_source_statements",sites.size());
        r.metrics.putAll(trace.summarize(graph.metrics,steps,true));
        r.observations.addAll(trace.observations);
        return r;
    }
    static Result analyze(String source,String sdk){
        if(!SDK.contains(sdk))throw new IllegalArgumentException("Unverified SDK");
        var parsed=new PythonParser().parse(new SourceDocument("input.py",source));
        if(parsed.root.isEmpty())return new Result(parsed.diagnostics.get(0).problem.name());
        try {var m=new Subset(); m.module(parsed.root.get()); return m.finish();}
        catch(Unknown e){return new Result("UNRESOLVED");}
    }
}
