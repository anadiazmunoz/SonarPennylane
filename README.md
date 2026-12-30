# SonarPennyLane

<img width="2172" height="724" alt="sonarPennyLane logo with sonar waves" src="https://github.com/user-attachments/assets/bd22fc63-478e-4de7-aa4a-d5c68f5b9566" />

## Overview

**SonarPennyLane 1.0.0** is a standalone SonarQube Server plugin for static analysis of Python programs written with PennyLane. It measures source code and detects maintainability issues without running circuits or contacting a quantum backend.

## Main Features

- Per-file measurements, source locations for selected violations and a scanner-side evidence file. The SDK profile applies to the whole analysis.
- Automatic selection by explicit SDK imports. Keep different SDKs in separate files.
- A single JAR with its own parser and measurement algorithms. No SDK installation, other quantum plugin or evaluation service is required.

## Quantum Software Maintainability

Circuit structure, resource use and readout evidence help identify where a program may be difficult to understand or change. Repeated operations can indicate duplication. A parameter variation alone does not establish reusable code.

The plugin produces measurements and rule evidence. An external evaluator calculates property scores, subcharacteristic scores, overall levels and comparison decisions. Missing measurements must remain missing.

## Metrics and Quality Rules

**31 registered file metrics · 2 registered rules** · [Full catalog](CATALOG.md)

| Analysis |Measurements available when the trace supports them |
| --- | --- |
| Circuit structure | Logical depth, parallel layers, unitary operations and arity groups |
| Dependencies | Nodes, edges, connected components, control wires and the IGDQ index |
| Readout | Active wires, retained final measurements, intermediate measurements and subsequent operations |
| Organization | Construction sites, local operations and depth, functional units, interactions and operations using shared resources |
| Duplication and reuse | Three-operation windows, covered operations and configurable pattern candidates |
| Rule counts | Applicable opportunities and violations for analyzability |

QCR08 flags a deprecated device-level shots configuration. QCR09 flags a repeated three-operation window with a disjoint witness. The [catalog](CATALOG.md) lists every registered key, its scope and the distinction between issues and evidence-only observations.

## Installation

Download the JAR and checksum from [version 1.0.0](https://github.com/anadiazmunoz/SonarPennylane/releases/tag/v1.0.0) or build with JDK 17 and Maven 3.9 using `mvn clean verify`. The output is `target/sonar-pennylane-1.0.0.jar`. Follow the [installation and rollback guide](INSTALL.md) to verify the binary, install it in the server extensions directory and activate rules in a Python quality profile.

The first stable release retains the existing plugin key, SDK defaults, rule IDs and measurement semantics. Replace the previous JAR before restarting the server.

## Quick Start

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

To scan the supplied examples, configure the project and environment as described in [Installation](INSTALL.md). From the repository root run

```sh
cd examples
sonar-scanner
```

## Supported Versions and Compatibility

| Component | Configuration |
| --- | --- |
| Server | SonarQube Community Build 26.11.0.134175 with the Python analyzer (language py) |
| Scanner | SonarScanner CLI 8.4.0.16527 with Java 21 |
| Build | JDK 17, Maven 3.9.16, Java release 17 |
| Compile-time plugin API | 8.9.0.43852 provided by the server |
| Python analysis setting | 3.11 |
| SDK selector | sonar.pennylane.sdk, default 0.43.1, alternative 0.45.1 |

The scanner defaults to 0.43.1. The 0.45.1 profile is also recognized. Profile recognition alone does not establish runtime compatibility for every operation. One profile applies to the whole analysis. An unsupported selector fails the sensor. No SDK installation is required to scan source. The API dependency version does not certify older servers. No SonarQube Cloud support is claimed.

Use `import pennylane as qml`, a literal default.qubit device bound to device, numeric wires and one closed QNode named `circuit`. The analyzer recognizes selected helper calls, constant angles, explicit operations and bounded readout patterns. Distinct qml.measure assignments and tuple returns of qml.sample can produce partial evidence. In this path the unitary graph is not projected. Device capacity does not identify declared qubits. QNode decorators and operation rewrites are not expanded into an executed tape.

Only main Python files with explicit, unambiguous SDK imports are selected. Files mixing recognized Qiskit, Braket and PennyLane imports are skipped. Separate files in the same project can use different SDKs. Dynamic imports, star imports, unsupported syntax, unresolvable aliases and arbitrary Python control flow are outside the guarantee. The parser limits include 524,288 Java characters, 50,000 tokens and depth 256. A file may be skipped before evidence is produced. Check Python language detection, imports, profile choice and task logs before interpreting absent values.

SonarQiskit 2.0.0, SonarBraket 1.0.0 and SonarPennyLane 1.0.0 can coexist. Use automatic detection and separate source files. Mixed SDK imports in a single file are outside the supported scope. Protect scanner evidence because it can contain source identifiers.

## Documentation

[Installation](INSTALL.md) · [Metrics and rules](CATALOG.md) · [Release notes](RELEASE.md) · [Changelog](CHANGELOG.md) · [Contributing](CONTRIBUTING.md)

## Related Research

These publications provide research context for static measurement.

- [Towards a set of metrics for hybrid (quantum/classical) systems maintainability](https://doi.org/10.3897/jucs.99348) · Journal of Universal Computer Science

## Citation

Use [CITATION.cff](CITATION.cff) for this software release. Include the version and selected SDK profile when reporting results.

Díaz-Muñoz, A. SonarPennyLane (version 1.0.0) [Software]. [GitHub](https://github.com/anadiazmunoz/SonarPennylane/releases/tag/v1.0.0).

## Author and Maintainer

[Ana Díaz-Muñoz](https://orcid.org/0000-0001-6515-8835) is the author of the original project contributions and the maintainer.

## License

[EUPL-1.2](LICENSE). See [attribution and third-party notices](NOTICE) for inherited components.
