package lab.pennylane;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class ReadoutTest {
    String start=new SubsetTest().start.replace("None","1000")+new SubsetTest().node;
    String a="    a=qml.measure(wires=0)\n", b="    b=qml.measure(wires=1)\n";
    String end="    return (qml.sample(b),qml.sample(a))\n";
    Subset.Result get(String body){return Subset.analyze(start+body,"0.43.1");}
    @Test void permutation(){
        for(String version:Subset.SDK){
            var r=Subset.analyze(start+a+b+end,version);
            assertEquals("PARTIAL",r.state);
            assertEquals(Map.of("NREC",2,"NMI",0,"NODM",0,"NQ_MFIN",2,
                "IRQ_ANALIZ_NAPP",2,"IRQ_ANALIZ_NIRQ",0),r.metrics);
            assertTrue(r.observations.stream().anyMatch(x->x.startsWith("sample\t")&&x.endsWith("0:b->1")),r.observations.toString());
            assertEquals(2,r.observations.stream().filter(x->x.startsWith("QCR01\tCOMPLIANT")).count());
        }
    }
    @Test void samplingDoesNotRestoreTerminality(){
        for(int wire:List.of(0,2)){
            var r=get(a+"    qml.PauliX(wires="+wire+")\n"+b+end);
            assertEquals(1,r.metrics.get("NODM"));
            assertEquals(wire==0?1:0,r.metrics.get("NMI"));
            assertEquals(wire==0?1:2,r.metrics.get("NQ_MFIN"));
        }
    }
    @Test void failClosed(){
        for(String body:List.of(a+a+end,a+b.replace("1","0")+end,a+b+end.replace("(b)","(a)"),
            a+b+end.replace("(b)","(c)"),a+b+end.replace("qml.sample(b),",""),
            a+b.replace("1","3")+end,a+b.replace("1","i")+end,a+b.replace("1","1,reset=True")+end,
            a+"    if a: qml.PauliX(wires=1)\n"+b+end,a+b+"    return qml.state()\n"))
            assertTrue(get(body).metrics.isEmpty(),body);
        for(String shots:List.of("None","0","-1"))
            assertTrue(Subset.analyze(start.replace("1000",shots)+a+b+end,"0.43.1").metrics.isEmpty());
    }
}
