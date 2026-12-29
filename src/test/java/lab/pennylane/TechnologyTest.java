package lab.pennylane;

import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;

class TechnologyTest {
    @Test void routeByImports() {
        String sdk = "pennylane";
        String code = "import " + sdk + " as quantum\n";
        assertTrue(Technology.accepts(code, sdk));
        assertTrue(Technology.accepts("from " + sdk + ".circuits import Circuit\n", sdk));
        assertFalse(Technology.accepts("# " + sdk + "\ns = '" + sdk + "'\n", sdk));
        assertFalse(Technology.accepts("import " + sdk + "_utils\n", sdk));
        assertFalse(Technology.accepts(code + "from qiskit import QuantumCircuit\n", sdk));
        assertFalse(Technology.accepts(code + "import braket, pennylane\n", sdk));
        assertFalse(Technology.accepts(code + "from qiskit import *\n", sdk));
    }
}
