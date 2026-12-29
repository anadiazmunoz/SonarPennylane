package lab.pennylane;

import java.util.*;
import lab.pennylane.internal.quality.*;
import lab.pennylane.internal.quality.DuplicationMetrics.Op;

final class Trace {
    final List<Op> events=new ArrayList<>();
    final Map<String,Integer> lines=new LinkedHashMap<>();
    final Set<String> used=new HashSet<>();
    final List<String> observations=new ArrayList<>();

    static final List<String> EXTRA=List.of("N","E","P","C","IGDQ","NREC",
        "quantum_source_statements","NPC_Q","NPD_Q","OPD_Q","OPT_Q","NCPA","NCPR","NCPD","O","D","NUFQ","NPI","NPE","NOPSLOCAL");

    final List<Subset.Scope> scopes=new ArrayList<>();
    void record(String name,List<String> wires,List<String> params,int offset,int line,Subset.Scope scope) {
        scopes.add(scope);
        String id="e"+events.size();
        String type=Map.of("cnot","cx","ccnot","ccx","phaseshift","p").getOrDefault(name,name);
        events.add(new Op(id,Integer.toString(offset),type,"",wires,List.of(),params,true));
        used.addAll(wires);
        lines.put(id,line);
    }

    Map<String,Integer> summarize(DependencyMetrics.Result g,List<FlowMetrics.Step> steps,boolean local) {
        Map<String,Integer> m=new LinkedHashMap<>();
        m.put("N",g.nodes);
        m.put("E",g.edges);
        m.put("P",g.components);
        m.put("C",g.controls);
        m.put("IGDQ",Math.toIntExact(g.index));
        m.put("NREC",used.size());
        if(!local) return m;
        var segments=new ArrayList<List<Op>>();
        for(int i=0;i<events.size();i++) {
            if(i==0 || !scopes.get(i).equals(scopes.get(i-1))) segments.add(new ArrayList<>());
            segments.get(segments.size()-1).add(events.get(i));
        }
        WindowEvidence windows=new WindowEvidence(segments);
        var qd=windows.counts;
        if (qd.complete) {
            m.put("NPC_Q",Math.toIntExact(qd.windows));
            m.put("NPD_Q",Math.toIntExact(qd.duplicated));
            m.put("OPD_Q",Math.toIntExact(qd.covered));
            m.put("OPT_Q",Math.toIntExact(qd.operations));
            windows.matches.forEach((ops,duplicate)->{
                String id=ops.get(0).id;
                observations.add("QCR09\t"+(duplicate?"VIOLATION":"COMPLIANT")+"\t"+
                    lines.get(id)+"\t"+id+":"+windows.partner.getOrDefault(id,"-"));
            });
        }
        var rp=MaximalPatternDetector.detect(segments,true);
        if (rp.complete) {
            m.put("NCPA",rp.candidates.size());
            int reusable=0;
            for(var candidate:rp.candidates) {
                Map<List<String>,Set<List<Object>>> configurations=new HashMap<>();
                var intervals=new ArrayList<String>();
                for(var o:candidate.occurrences) {
                    var slice=segments.get(o.segment).subList(o.start,o.end);
                    var sites=slice.stream().map(op->op.site).toList();
                    configurations.computeIfAbsent(sites,k->new HashSet<>()).add(o.exact);
                    intervals.add(o.segment+":"+o.start+":"+o.end);
                }
                int best=configurations.values().stream().mapToInt(Set::size).max().orElseThrow();
                if(best>1) reusable++;
                var first=candidate.occurrences.get(0);
                String id=segments.get(first.segment).get(first.start).id;
                observations.add("QCR10\tOBSERVED\t"+lines.get(id)+"\t"+String.join(",",intervals)+" max="+best);
            }
            m.put("NCPR",reusable);
            m.put("NCPD",reusable);
        }
        modularity(m,steps);
        return m;
    }

    private void scoped(Map<String,Integer> m,String key,int value,String id,boolean single) {
        observations.add(key+"\tSCOPED\t"+value+"\t"+id);
        if(single) m.put(key,value);
    }

    private void modularity(Map<String,Integer> m,List<FlowMetrics.Step> steps) {
        Map<Subset.Scope,List<FlowMetrics.Step>> instances=new LinkedHashMap<>();
        Map<String,Set<String>> users=new TreeMap<>(),neighbors=new TreeMap<>();
        Map<String,Integer> totals=new TreeMap<>(),external=new TreeMap<>();
        for(int i=0;i<events.size();i++) {
            var scope=scopes.get(i);
            instances.computeIfAbsent(scope,k->new ArrayList<>()).add(steps.get(i));
            neighbors.computeIfAbsent(scope.unit(),k->new TreeSet<>());
            totals.merge(scope.unit(),1,Integer::sum);
            for(String q:events.get(i).q) users.computeIfAbsent(q,k->new TreeSet<>()).add(scope.unit());
        }
        if(users.values().stream().mapToLong(u->(long)u.size()*u.size()).sum()>500000) return;
        users.forEach((q,group)->{
            for(String u:group) neighbors.get(u).addAll(group);
            observations.add("resource\tOBSERVED\t"+q+"\t"+String.join(",",group));
        });
        for(int i=0;i<events.size();i++)
            if(events.get(i).q.stream().anyMatch(q->users.get(q).size()>1))
                external.merge(scopes.get(i).unit(),1,Integer::sum);
        instances.forEach((scope,local)->{
            String id=scope.unit()+"#"+scope.id();
            scoped(m,"O",local.size(),id,instances.size()==1);
            scoped(m,"D",FlowMetrics.measure(local).metrics.depth,id,instances.size()==1);
            if(neighbors.containsKey(scope.parent())) {
                neighbors.get(scope.parent()).add(scope.unit());
                neighbors.get(scope.unit()).add(scope.parent());
            }
        });
        neighbors.forEach((u,adj)->{
            adj.remove(u);
            boolean single=neighbors.size()==1;
            scoped(m,"NUFQ",neighbors.size(),u,single);
            scoped(m,"NPI",adj.size(),u,single);
            scoped(m,"NPE",external.getOrDefault(u,0),u,single);
            scoped(m,"NOPSLOCAL",totals.get(u),u,single);
        });
    }
}
