# Install SonarPennyLane 1.0.0-rc3

## Requirements

Use a staging instance of SonarQube Server with the Python analyzer and permission to install plugins. The [compatibility table](README.md#tested-configuration) identifies the tested versions. Keep a backup of the current extensions and quality profile. You only need the plugin JAR at runtime. No companion plugin, Python SDK or evaluator is required.

## Obtain and verify

Download `sonar-pennylane-1.0.0-rc3.jar` and `sonar-pennylane-1.0.0-rc3.jar.sha256` into an empty directory. On Linux run `sha256sum -c sonar-pennylane-1.0.0-rc3.jar.sha256`. On macOS use `shasum -a 256 -c sonar-pennylane-1.0.0-rc3.jar.sha256`. Stop if verification fails. For source builds, use the repository at tag `v1.0.0-rc3`.

To build from source, enter the extracted project root with JDK 17 and Maven installed. Use `mvn clean verify` followed by `bash verify-jar.sh`. The output is `target/sonar-pennylane-1.0.0-rc3.jar`. Maven writes timestamps into the package, so use the published checksum for the supplied binary only.

## Server setup

1. Stop the server. Keep one version of `sonar-pennylane-1.0.0-rc3.jar` in `$SONARQUBE_HOME/extensions/plugins/`. When using Docker persist the directory and preserve other installed analyzers. Restart the server.
2. Check that the installed plugin inventory lists `pennylanesubset` version `1.0.0-rc3`. Review the server log for API compatibility errors before scanning.
3. Create or copy a writable Python quality profile. Activate `pennylanesubset:QCR08` and `pennylanesubset:QCR09`. Assign the profile to the target project.
4. Create project `example-pennylane` or change the key in the supplied example properties. Use a project-scoped analysis token. Configure SONAR_HOST_URL and SONAR_TOKEN through your environment or secret manager. Keep them out of source control and shell history.

## First scan

Run the following from the extracted source tree with the scanner CLI on PATH.

```sh
cd examples
sonar-scanner
```

Check the background task and open the file component for bell.py. Expect two logical layers and two unitary operations. If the UI omits custom measures, query the server endpoint `api/measures/component` with the actual file component key and metricKeys=`spl_cd,spl_npue`. Inspect the file-level evidence in `.scannerwork/pennylane-subset.tsv` before another scan. Never publish raw evidence from private projects.

A missing file can indicate a language or import selection issue. A missing metric can indicate incomplete evidence. No reported issue can also mean that a rule is inactive. Check the SDK profile, file selection, activated rules and background task before interpreting results.

## Reversal

Stop the server, remove just this JAR and restore the previous version and Python profile if applicable. Restart the server and verify its plugin inventory. Keep project history and previously saved evidence.
