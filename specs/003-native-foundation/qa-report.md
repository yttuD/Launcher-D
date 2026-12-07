# L03-A-R2 — Native QA Report (`specs/003-native-foundation/qa-report.md`)

| Subtest | Device / Mode | Status | Evidence |
|---|---|---|---|
| R01: `AtomicStateStore` (`Files.move` atomic replace, future-schema guard in primary & backup, app-scoped serial `mutateAsync`) | Local JVM (Unit) | `PASS` (5/5) | `AtomicStateStoreTest.kt` |
| R02: `WidgetReconciler` (rotation vs death, owned-only reconciliation, strict `EXTRA_APPWIDGET_ID`/provider/phase validation) | Local JVM (Unit) | `PASS` (4/4) | `WidgetReconciliationTest.kt` |
| R04: Official Gradle 8.11.1 wrapper (`2db75c40...`), restored `app/gradle.lockfile`, strict lint (`abortOnError=true`, `checkReleaseBuilds=true`), `Stable` unsigned APK (`1,573,008 bytes`, zero synthetic fixture) | Local Build | `PASS` | `app/gradle.lockfile`, `app/build.gradle.kts` |
| R03: AndroidX UIAutomator Instrumentation (`LauncherFoundationInstrumentedTest`) | **Android 15 Emulator (API 35)** (Automated) | `PASS` (1/1) | `evidence/r1-api35-instrumentation.txt` |
| R03: AndroidX UIAutomator Instrumentation (`LauncherFoundationInstrumentedTest`) | **Physical Moto G20 (API 30)** (Automated) | `PASS` (1/1) | `evidence/r1-g20-instrumentation.txt` |
| R03: Physical HOME role deny/cancel -> grant -> Home return -> restore Motorola stock | **Physical Moto G20 (API 30)** (Owner-assisted + ADB verified) | `PASS` | `evidence/r2-g20-interactive-home-widget.txt` |
| R03: Physical Widget bind deny/allow -> config cancel/confirm -> resize -> process death (`PID 4259 -> 11091`) & recovery (zero orphans) | **Physical Moto G20 (API 30)** (Owner-assisted + ADB `dumpsys appwidget`) | `PASS` | `evidence/r2-g20-interactive-home-widget.txt` |
| Performance baseline (Moto G20 R8: 5x cold `348 ms`, 5x 30s PSS `37.53 MiB`, 5x 120s PSS `40.54 MiB`, `433` frames `94.69%` non-jank accepted as provisional proxy) | **Physical Moto G20 (API 30)** | `PASS` (provisional baseline per `JUDGE_L03_A_R1`) | `evidence/r1-moto-g20-benchmark.txt` |
| Stock full comparison / sustained CPU / true FrameTimeline deadline / long battery | Deferred to L07 | `DEFERRED_L07` | Per `JUDGE_L03_A_R1_20261206.md` |
