# L03-A-R1 — Native QA Report (`specs/003-native-foundation/qa-report.md`)

| Subtest | Device / Scope | Status | Evidence |
|---|---|---|---|
| Official Gradle 8.11.1 Wrapper SHA-256 (`2db75c40...`) + pinned `distributionSha256Sum` | Supply chain | `PASS` | `gradle/wrapper/gradle-wrapper.properties` |
| JUnit Unit Tests (`AtomicStateStoreTest` 4/4 + `WidgetReconciliationTest` 4/4) | N01/N02 crash/rollback/future-schema/ownership | `PASS` (8/8) | `gradlew testExperimentalDebugUnitTest` (`EXIT=0`) |
| Strict Android Lint (`abortOnError = true`) & Stable `signingConfig = null` | N05 build/security | `PASS` | `gradlew lintExperimentalDebug` (`EXIT=0`) |
| AndroidX UIAutomator Instrumentation (`LauncherFoundationInstrumentedTest`) | **Android 15 Emulator (API 35)** | `PASS` (1/1) | `evidence/r1-api35-instrumentation.txt` (`EXIT=0`) |
| AndroidX UIAutomator Instrumentation (`LauncherFoundationInstrumentedTest`) | **Physical Moto G20 (Android 11 / API 30)** | `PASS` (1/1) | `evidence/r1-g20-instrumentation.txt` (`EXIT=0`) |
| Physical Moto G20 R8 Benchmark (5x cold `348 ms`, 5x 30s PSS `37.53 MiB`, 5x 120s PSS `40.54 MiB`, 0% idle CPU, 433 frames `94.69%` non-jank) | **Physical Moto G20 (API 30)** | `PASS` (memory/launch) / `NEAR_GATE` (jank proxy `94.69%`) | `evidence/r1-moto-g20-benchmark.txt` |
| Manual System Dialogs (HOME grant/deny/revoke, Widget bind/config system prompts) | Physical G20 / API 35 | `NOT_RUN` | Honestly not tapped manually in this pass; requires owner touch or Judge disposition |
