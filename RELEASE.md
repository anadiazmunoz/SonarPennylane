# SonarPennyLane 1.0.0-rc3

**Release candidate** for static analysis of PennyLane Python source in SonarQube Server.

- Registers 31 file measurements. QCR08 flags a deprecated device-level shots configuration. QCR09 reports disjoint duplicate windows.
- Provides scope and diagnostic evidence in a TSV sidecar, including partial results.
- Includes its own grammar, parser and measurement algorithms under `lab.pennylane`. No other quantum plugin is required.
- Selects files by explicit imports and skips recognized mixed-SDK files.
- Defaults to SDK 0.43.1. Use `sonar.pennylane.sdk=0.45.1` for the alternative profile.

See [installation and rollback](INSTALL.md), [tested versions and limitations](README.md#tested-configuration), [catalog](CATALOG.md) and [attribution](NOTICE). A registered metric can be absent on a particular file. This release reports measurements only. Scoring and cross-technology comparisons require separate evidence and evaluation.

Attached assets: `sonar-pennylane-1.0.0-rc3.jar` and `sonar-pennylane-1.0.0-rc3.jar.sha256`. The corresponding source is available at tag `v1.0.0-rc3`.
