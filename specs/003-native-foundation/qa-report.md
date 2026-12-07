# L03-A-R3 — Native QA Report (`specs/003-native-foundation/qa-report.md`)

| Subtest | Device / Mode | Status | Evidence |
|---|---|---|---|
| C1: `AtomicStateStore` (`Files.move` `ATOMIC_MOVE`, future-schema guard in primary & backup, bounded read before alloc, serial app-scoped `LauncherApp`) | Local JVM (Unit) | **`PASS` (7/7)** | `AtomicStateStoreTest.kt` |
| C1: `WidgetReconciler` (rotation vs death, owned-only, init gate `storeReadyState`, non-overlapping ops) | Local JVM (Unit) | **`PASS` (4/4)** | `WidgetReconciliationTest.kt` |
| C3: Official Gradle 8.11.1 wrapper (`2db75c40...`), `gradle/verification-metadata.xml`, `app/gradle.lockfile`, `c3-sbom.json`, strict lint (`abortOnError=true`, `checkReleaseBuilds=true`), `Stable` unsigned APK (`8EC2122E...`, zero synthetic fixture) | Local Build | **`PASS`** | `gradle/verification-metadata.xml`, `app/gradle.lockfile`, `evidence/c3-sbom.json` |
| C2: Moto G20 Physical R8 Regression (5x cold median `414 ms`, 30s PSS `40.02 MiB`, `436` frames **`95.41%` non-janky**, `p90=9 ms`, `p95=16 ms`, stock HOME intact) | **Physical Moto G20 (API 30)** | **`PASS`** | `evidence/r3-g20-regression.txt` |
| C2: Owner-assisted Physical HOME + Widget + Process Death (`4259->11091`) + Stock Restore | **Physical Moto G20 (API 30)** (Accepted in R2) | **`PASS` (R2 Retained)** | `evidence/r2-g20-interactive-home-widget.txt` |
| C2: API 35 Emulator UIAutomator smoke (`LauncherFoundationInstrumentedTest`) | **API 35 Emulator** (R1 Historical) | **`PASS` (R1 Historical)** | `evidence/r1-api35-instrumentation.txt` |
| C2: API 35 Emulator interactive system dialogs (HOME grant/deny, Widget bind/config/death via UIAutomator) | **API 35 Emulator** | **`NOT_RUN`** | Honestly not automated in this micro-pass; physical Moto G20 path accepted in R2 |
