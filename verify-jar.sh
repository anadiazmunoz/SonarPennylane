#!/usr/bin/env bash
set -euo pipefail
cd "$(dirname "$0")"
shopt -s nullglob
files=(target/sonar-pennylane-*.jar)
[[ ${#files[@]} == 1 ]] || { echo "Run mvn clean verify first" >&2; exit 1; }
entries=$(jar tf "${files[0]}")
if grep -q '/Python3ParserBase[.]class$' <<< "$entries"; then
    echo "Unexpected external parser base" >&2
    exit 1
fi
for entry in lab/pennylane/PennyLanePlugin.class lab/pennylane/internal/parser/antlr/Python3Parser.class lab/pennylane/internal/parser/antlr/Python3Lexer.class lab/pennylane/internal/quality/DependencyMetrics.class META-INF/NOTICE META-INF/LICENSE; do
    grep -Fxq "$entry" <<< "$entries"
done
test "$(grep -E '[.]jar$' <<< "$entries")" = META-INF/lib/antlr4-runtime-4.13.2.jar
awk '/[.]class$/ && !/^lab\/pennylane\// { print "Unexpected class", $0; exit 1 }' <<< "$entries"
jdeps --multi-release 17 -verbose:class -filter:none "${files[0]}" |
    awk '$1 ~ /^lab[.]/ && $2 == "->" {
        count++
        if ($3 !~ /^(java|lab[.]pennylane|org[.]sonar[.]api|org[.]antlr[.]v4[.]runtime)[.]/) {
            print "Unexpected reference", $3
            bad=1
        }
    } END { exit (count == 0 || bad) }'
echo "Standalone JAR checks passed"
