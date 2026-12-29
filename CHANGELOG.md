# Release notes

## 1.0.0-rc3 · private review

The parser uses ANTLR directly, with constant guards for the same pattern syntax as rc2. The former external parser base is excluded. Source notices distinguish original project contributions, inherited measurement code and third-party components. Metric and rule identifiers are unchanged.

## 1.0.0-rc2 · unreleased

The parser and measurement packages are now private to this plugin under lab.pennylane.internal. No other quantum plugin is required. Unused ANTLR visitor generation is disabled.

First standalone candidate for SonarPennyLane. Includes per-file integer measures, scoped TSV evidence and two opt-in Python rules. Bundles the pinned parser and analysis sources. Filters SDK imports before measurement. Rejects unknown SDK profiles.

The scanner defaults to 0.43.1. The 0.45.1 profile is also recognized. Profile recognition alone does not establish runtime compatibility for every operation.

The sensor uses the existing scientific identifiers and algorithms. Review the [catalog](CATALOG.md) before interpreting missing values. The supported subset excludes mixed-SDK files and arbitrary dynamic programs. Validate on a staging server before upgrading. No migration of external evaluation reports is included.
