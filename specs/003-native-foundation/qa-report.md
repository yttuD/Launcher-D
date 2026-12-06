# L03-A — Native QA Report (`specs/003-native-foundation/qa-report.md`)

| Subtest | Scope | Status | Evidence |
|---|---|---|---|
| Official Gradle 8.11.1 Wrapper SHA-256 (`2db75c40...`) + pinned `distributionSha256Sum` | Supply chain | `PASS` | `gradle/wrapper/gradle-wrapper.properties` |
| Gradle Lockfile (`app/gradle.lockfile`) + Resolved Graph | Supply chain | `PASS` | `app/gradle.lockfile`, `evidence/a05-resolved-deps.txt` |
| JUnit Unit Tests (`AtomicStateStoreTest` 3/3 + `WidgetReconciliationTest` 3/3) | Persistence rollback/migration + widget reconciliation | `PASS` (6/6) | `gradlew testExperimentalDebugUnitTest` (`EXIT=0`) |
| Android Lint (`lintExperimentalDebug`) | Static analysis | `PASS` | `gradlew lintExperimentalDebug` (`EXIT=0`) |
| R8 Experimental Release Build (`1.46 MiB`) & Debug Build (`16.92 MiB`) | Buildability | `PASS` | `73E62FD1...` / `2419E8CC...` |
| Moto G20 Physical R8 Launch (5x cold median `405 ms`), PSS (`52.74`/`55.24 MiB`), Swipes (`435` frames, `p95=15 ms`), Stock HOME Intact | Physical G20 API 30 | `PASS` | `evidence/a07-moto-g20-real-app.txt` |
| Interactive System Dialogs (HOME grant/deny/revoke, Widget bind allow/deny, Config confirm/cancel, Process death UI) on API 30 & API 35 | Interactive Instrumentation | `NOT_RUN` | Honestly not executed via UIAutomator/manual taps in this pass; requires Judge decision or L03-A-R1 instrumentation |
