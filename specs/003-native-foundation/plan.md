# L03-A — Execution Plan (`specs/003-native-foundation/plan.md`)

1. **A00:** Merge approved PR #3 into `main` and create `feature/l03-a-native-foundation`.
2. **A01–A04:** Build real Android app at repo root (`app/`, `gradle/libs.versions.toml`, verified official Gradle `8.11.1` wrapper):
   - Modular packages: `core/theme`, `core/persistence` (`AtomicStateStore` with SHA-256 + `fsync` + atomic rename + `last_known_good` rollback + v0->v1 migration), `core/apps` (`AppIndexRepository` off-UI-thread + coalesced `LauncherApps.Callback` + profile-aware `stableKey` + stale-app handling), `core/widgets` (`WidgetReconciler` + `AppWidgetHost` durable pending ID + non-destructive replacement + measured `dp` options), `ui/LauncherRoot`.
   - Experimental-only synthetic test widget (`app/src/experimental/`).
3. **A05:** Generate `app/gradle.lockfile`, resolved dependency inventory, run JUnit unit tests, Android Lint, `experimentalDebug` and `experimentalRelease` (R8) builds.
4. **A06–A07:** Execute physical **Moto G20 (API 30, 60 Hz)** matched R8 experimental performance benchmark (cold launch, settled 30s/120s PSS, swipe `gfxinfo`, stock HOME intact) and document interactive dialog subtests honestly (`PASS`/`NOT_RUN`). Moto G35 untouched.
5. **A08:** Author `specs/003-native-foundation/*`, separate Worker/Tester/Verifier handoffs under `handoff/l03-a/`, push `feature/l03-a-native-foundation`, and open PR #4 without merging.
