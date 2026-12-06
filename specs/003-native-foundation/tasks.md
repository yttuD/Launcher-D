# L03-A — Task Register (`specs/003-native-foundation/tasks.md`)

| ID | Task | Deliverable | Status |
|---|---|---|---|
| A00 | Merge PR #3, branch `feature/l03-a-native-foundation` | `main` @ `e4df230` | `PASS` |
| A01 | Root Android project, official wrapper, Orca adaptive icon, flavors | `app/`, `gradle/libs.versions.toml`, `ic_launcher*.xml` | `PASS` |
| A02 | 3-page pager (Feed↔Home↔Control), Drawer, `AppIndexRepository` | `LauncherRoot.kt`, `AppIndexRepository.kt` | `PASS` |
| A03 | `AppWidgetHost` + `WidgetReconciler` + experimental synthetic provider | `WidgetReconciler.kt`, `MainActivity.kt`, `app/src/experimental/` | `PASS` |
| A04 | `AtomicStateStore` (SHA-256, `fsync`, rollback, v0->v1 migration) + unit tests | `AtomicStateStore.kt`, `AtomicStateStoreTest.kt`, `WidgetReconciliationTest.kt` | `PASS` (6/6 JUnit) |
| A05 | Lockfiles (`app/gradle.lockfile`), resolved graph, unit tests, lint, R8 builds | `app/gradle.lockfile`, `evidence/a05-resolved-deps.txt` | `PASS` |
| A06 | Native gates (unit/lint/G20 runtime `PASS`; interactive system dialogs `NOT_RUN`) | `qa-report.md` | `PARTIAL` (`NOT_RUN` subtests explicit) |
| A07 | Physical Moto G20 R8 experimental performance benchmark | `benchmark-results.md`, `evidence/a07-moto-g20-real-app.txt` | `PASS` |
| A08 | Separate Worker/Tester/Verifier handoffs + PR #4 against `main` | `handoff/l03-a/*`, PR #4 | `PASS` |
