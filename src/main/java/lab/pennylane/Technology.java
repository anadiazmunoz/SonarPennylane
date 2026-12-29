package lab.pennylane;

import java.util.HashSet;
import java.util.Set;
import lab.pennylane.internal.parsing.*;

/** Only classify explicit absolute imports. Never execute project code. */
final class Technology {
    private static final Set<String> ROOTS = Set.of("qiskit", "braket", "pennylane");

    static boolean accepts(String source, String target) {
        if (!source.contains(target)) return false;
        var result = new PythonParser().parse(new SourceDocument("input.py", source));
        if (result.root.isEmpty()) return false;
        var roots = new HashSet<String>();
        collect(result.root.get(), roots);
        return roots.equals(Set.of(target));
    }

    private static void collect(ParseResult.Node node, Set<String> roots) {
        if (node.kind == ParseResult.Kind.UNSUPPORTED && node.value.equals("import")) {
            roots.add("ambiguous");
        }
        if (node.kind == ParseResult.Kind.BIND_IMPORT) {
            var name = node.last().value.split("[.]", 2)[0];
            if (ROOTS.contains(name)) roots.add(name);
        }
        for (var child : node.children) collect(child, roots);
    }
}
