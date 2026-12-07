# L03-B — QA Report (`specs/004-functional-home/qa-report.md`)

| Stage / Case | Device / Mode | Status | Evidence |
|---|---|---|---|
| B00: PR #4 exact head verified (`9087ae67...`), merged to `main` (`cbde429a`), branched `feature/l03-b-functional-home` | Git | **`PASS`** | `main` @ `cbde429a` |
| B0 Checkpoint: `AtomicStateStore` `IoFailure` fail-closed + strict invariants + 13/13 JUnit + strict lint | Local JVM / Build | **`PASS`** | Checkpoint SHA `d9fdc15b...`, `b0-checkpoint.md` |
| B1 Unit Tests: `AtomicStateStoreTest` (9/9) + `WidgetReconciliationTest` (4/4) + `FavoritesAndLayoutTest` (2/2: v1->v2 migration, bounds, duplicates) | Local JVM | **`PASS` (15/15)** | `gradlew testExperimentalDebugUnitTest` |
| B2 Strict Lint (`abortOnError=true`, `checkReleaseBuilds=true`) & `Stable` unsigned APK (`5DBA0AC1...`, zero Lab/synthetic fixture) | Local Build | **`PASS`** | `B2_BUILD_EXIT=0` |
| B2 Physical Moto G20 R8 Benchmark (`505 ms` median cold, `40.22 MiB` PSS, `434` frames `94.93%` non-janky `p95=16 ms`, stock intact) | **Moto G20 API 30** | **`PASS` / `NEAR_GATE` proxy** | `evidence/b2-moto-g20-benchmark.txt` |
| B2 Fresh API 35 Emulator UIAutomator & native screenshots | **API 35 Emulator** | **`NOT_RUN`** | Honestly reported (not inflated); prior R1 API 35 & R2 G20 manual evidence preserved in `specs/003-native-foundation/` |
