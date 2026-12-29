# SonarPennyLane

<img width="2172" height="724" alt="sonarPennyLane logo with sonar waves" src="https://github.com/user-attachments/assets/bd22fc63-478e-4de7-aa4a-d5c68f5b9566" />

A SonarQube Server plugin for static analysis of Python circuits written with PennyLane. It reports file-level counts, structural indices and selected rule violations. The plugin never executes Python code or contacts a quantum backend.

**Release candidate 1.0.0-rc3** · [Measurement and rule reference](CATALOG.md) · [Release notes](CHANGELOG.md) · [Contributing](CONTRIBUTING.md)

[Install the plugin](INSTALL.md) · [Review the release](RELEASE.md) · [Try the two examples](examples)

## What the sensor reports

**31 registered metrics · two activatable rules · one standalone JAR**

| Analysis | Measurements available when the trace supports them |
| --- | --- |
| Circuit structure | Logical depth, parallel layers, unitary operations and arity groups |
| Dependencies | Nodes, edges, connected components, control wires and the IGDQ index |
| Readout | Active wires, retained final measurements, intermediate measurements and subsequent operations |
| Organization | Construction sites, local operations and depth, functional units, interactions and operations using shared resources |
| Duplication and reuse | Three-operation windows, covered operations and configurable pattern candidates |
| Rule counts | Applicable opportunities and violations for analyzability |

QCR08 flags a deprecated device-level shots configuration. QCR09 flags a repeated three-operation window with a disjoint witness. The [catalog](CATALOG.md) lists every registered key, its scope and the distinction between issues and evidence-only observations.

## Quick example

```python
import pennylane as qml

device = qml.device("default.qubit", wires=2, shots=None)


@qml.qnode(device)
def circuit():
    qml.Hadamard(wires=0)
    qml.ctrl(qml.PauliX, control=[0])(wires=1)
    return qml.state()
```

For this circuit, look for `spl_npue` = 2 unitary operations and `spl_cd` = 2 logical layers. A missing measurement must remain missing. The external evaluator is responsible for property scores, ordinal levels and comparisons. None are computed by this plugin.

The [readout example](examples/reads.py) adds two retained results. Under the default profile, expect a partial analysis with `spl_nq_mfin` = 2. A partial result can contain reliable measurements. See the [state reference](CATALOG.md#reading-evidence) before comparing files.

## Tested configuration

| Component | Configuration |
| --- | --- |
| Server | SonarQube Community Build 26.11.0.134175 with the Python analyzer (language py) |
| Scanner | SonarScanner CLI 8.4.0.16527 with Java 21 |
| Build | JDK 17, Maven 3.9.16, Java release 17 |
| Compile-time plugin API | 8.9.0.43852 provided by the server |
| Python analysis setting | 3.11 |
| SDK selector | sonar.pennylane.sdk, default 0.43.1, alternative 0.45.1 |

The scanner defaults to 0.43.1. The 0.45.1 profile is also recognized. Profile recognition alone does not establish runtime compatibility for every operation. One profile applies to the whole analysis. An unsupported selector fails the sensor. No SDK installation is required to scan source. The API dependency version does not certify older servers. No SonarQube Cloud support is claimed.

## Build from a clean checkout

Use a JDK and Maven on PATH. The first build needs access to Maven Central or a mirror containing its public artifacts.

```sh
mvn clean verify
```

The result is `target/sonar-pennylane-1.0.0-rc3.jar`. The grammar, parser and local measurement algorithms are included as source. Check the relocated snapshot with `shasum -a 256 -c UPSTREAM.sha256`. See [NOTICE](NOTICE) for attribution. Maven generates the parser and bundles the ANTLR runtime. No relative checkout, SDK, database, evaluator or local settings file is required.

## Install and scan

1. Verify the JAR checksum against the release inventory. Back up your server configuration. With the server stopped, place exactly one version of the JAR in the server extensions/plugins directory. For containers, persist that directory. Restart and confirm the installed plugin key `pennylanesubset`. SonarBraket and SonarPennyLane can coexist.
2. In a writable Python quality profile activate `pennylanesubset:QCR08` and `pennylanesubset:QCR09`. Assign the profile to the project. File measurements are independent of rule activation.
3. Create a project matching the key in [examples](examples/sonar-project.properties) or edit that key. Set SONAR_HOST_URL and supply SONAR_TOKEN through a secure environment or a secret store. Keep credentials out of source, properties and logs.
4. From the repository root, run the following commands with the CLI installed.

```sh
cd examples
sonar-scanner
```

Wait for the background task to succeed. Inspect file measures and issues on the server. Archive `.scannerwork/pennylane-subset.tsv` immediately after the scan if you need diagnostics. The next scan can replace the workspace. Use distinct working directories for concurrent scans. The TSV includes hashed relative path, source digest, key, state, value or line, and witness. Witnesses may contain source identifiers. Treat this file as sensitive. The server may omit custom measures from some views. Inspect the file component with the server measures API when needed.

To roll back, stop the server, remove this JAR and restore the previous plugin version and profile configuration before restarting. Preserve project history and previously exported evidence.

## Scope and troubleshooting

Use `import pennylane as qml`, a literal default.qubit device bound to device, numeric wires and one closed QNode named `circuit`. The analyzer recognizes selected helper calls, constant angles, explicit operations and bounded readout patterns. Distinct qml.measure assignments and tuple returns of qml.sample can produce partial evidence. In this path the unitary graph is not projected. Device capacity does not identify declared qubits. QNode decorators and operation rewrites are not expanded into an executed tape.

Only main Python files with explicit, unambiguous SDK imports are selected. Files mixing recognized Qiskit, Braket and PennyLane imports are skipped. Separate files in the same project can use different SDKs. Dynamic imports, star imports, unsupported syntax, unresolvable aliases and arbitrary Python control flow are outside the guarantee. The parser limits include 524,288 Java characters, 50,000 tokens and depth 256. A file may be skipped before evidence is produced. Check Python language detection, imports, profile choice and task logs before interpreting absent values.

## Standalone operation and coexistence

All plugin classes, including the generated grammar and measurement code, are packaged under `lab.pennylane`. The bundled ANTLR runtime is loaded from the plugin JAR. The server supplies the plugin API and Python language support. No other quantum plugin, companion library, evaluator, SDK installation or research checkout is needed. The standalone build is tested with a fresh Maven repository.

Automatic SDK selection was tested with both standalone plugins and a separate import-aware Qiskit sensor. Other sensors can apply different selection rules. For example, a generic match on `.measure(` can include files from unrelated SDKs in a project-wide report. Inspect the selected sources for each sensor. Use separate analysis scopes and distinct project keys for single-technology reports. Avoid interpreting a mixed project-wide report as a single-technology result. The SDK selector configures only this plugin.

Run `bash verify-jar.sh` after the build to check packaging boundaries and runtime dependencies. ORIGINAL.sha256 records the upstream hashes before relocation and grammar adaptation. Those paths are never used to build or run the plugin.

## Attribution

[Ana Díaz-Muñoz](https://orcid.org/0000-0001-6515-8835) is the author of the original project contributions and the maintainer. The primary license for these contributions is EUPL-1.2. Imported components retain their own notices. See [LICENSE](LICENSE), [NOTICE](NOTICE) and [CITATION.cff](CITATION.cff). Third-party notices are retained under src/main/resources/META-INF.
