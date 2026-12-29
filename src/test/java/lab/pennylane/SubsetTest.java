package lab.pennylane;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;
import org.junit.jupiter.api.Test;

class SubsetTest {
    String start="import math\nimport pennylane as qml\ndevice=qml.device('default.qubit',wires=3,shots=None)\n";
    String node="@qml.qnode(device)\ndef circuit():\n";
    String h="    qml.Hadamard(wires=0)\n";
    String cx="    qml.ctrl(qml.PauliX,control=[0])(wires=1)\n";
    String end="    return qml.state()\n";
    Subset.Result get(String code){return Subset.analyze(code,"0.43.1");}
    @Test void bell(){
        var r=get(start+node+h+cx+end);
        assertEquals("RESOLVED",r.state);
        for(String k:List.of("NREC","CD","NPUE","IGDQ")) assertEquals(2,r.metrics.get(k),k);
        assertFalse(r.metrics.containsKey("CW"));
        assertFalse(r.metrics.containsKey("NQ_MFIN"));
    }
    @Test void empty(){assertEquals("EMPTY_POPULATION",get(start+node+end).state);}
    @Test void helper(){
        var r=get(start+"def turn(q,t):\n    qml.RY(t,wires=q)\n"+node+h+"    turn(0,0.25)\n    turn(0,0.5)\n"+end);
        assertEquals("RESOLVED",r.state);
        for(String k:List.of("NCPA","NCPR","NCPD"))assertEquals(1,r.metrics.get(k));
        assertTrue(r.observations.contains("NPE\tSCOPED\t2\tturn"));
        assertFalse(r.observations.stream().anyMatch(x->x.contains("VIOLATION")));
    }
    @Test void duplication(){
        var r=get(start+node+(h+cx+h).repeat(2)+end);
        assertEquals(2,r.metrics.get("NPD_Q"));
        assertEquals(6,r.metrics.get("OPD_Q"));
    }
    @Test void read(){
        String body=node+h+"    m=qml.measure(wires=0)\n    return (qml.sample(m),)\n";
        for(String header:List.of(start.replace("None","1000"),start+"@qml.set_shots(1000)\n")){
            var r=get(header+body);
            assertEquals("PARTIAL",r.state);
            assertEquals(1,r.metrics.get("NQ_MFIN"));
            assertEquals(0,r.metrics.get("IRQ_ANALIZ_NIRQ"));
            assertEquals(header.contains("shots=1000"),r.observations.stream().anyMatch(x->x.startsWith("QCR08\tVIOLATION")));
            assertFalse(r.metrics.containsKey("CD"));
        }
    }
    @Test void reject(){
        for(String bad:List.of("qml.Hadamard(wires=3)","qml.RY(t,wires=0)","qml.CNOT(wires=[0,0])",
          "qml.cond(c,qml.PauliX)(wires=1)","qml.foo(wires=0)","if x: qml.Hadamard(wires=0)"))
            assertTrue(get(start+node+h+"    "+bad+"\n"+end).metrics.isEmpty(),bad);
        assertTrue(get(start+node.replace("qnode","other")+h+end).metrics.isEmpty());
        assertTrue(get(start.replace("pennylane","other")+node+h+end).metrics.isEmpty());
        assertThrows(IllegalArgumentException.class,()->Subset.analyze(start,"latest"));
    }
}
