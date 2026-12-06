# L02 — Pre-L03 Technical Addendum (`specs/002-design/technical-addendum.md`)

- **Authority:** `coordination/JUDGE_L01_20261206.md` & `coordination/L02_DESIGN_TASKS.md` (B06)
- **Date:** 2026-12-06

## 1. Moto G20 5-Sample Repeated PSS (30 s & 120 s) & Idle CPU (`PASS`)
- **30 s Idle PSS (5 runs):** `171.07 MiB` (Run #1 first-install ART warmup), `45.84`, `46.19`, `45.26`, `44.04 MiB` -> **Median `45.84 MiB`** (`<= 150 MiB` gate **`PASS`**).
- **120 s Settled Idle PSS (5 samples):** `50.11`, `50.05`, `49.85`, `49.85`, `49.85 MiB` -> **Median `49.85 MiB`**, Max `50.11 MiB` (`<= 150 MiB` gate **`PASS`**, zero upward drift).
- **Idle CPU:** `0%` active CPU in settled foreground idle.
- **Raw Evidence:** [evidence/b06-moto-g20-5x-pss.txt](evidence/b06-moto-g20-5x-pss.txt).
- **Explicit Limits:** No stock superiority claimed; `gfxinfo` non-jank (`97.72%` in L01) is distinguished from individual FrameTimeline deadlines; Moto G20 hardware supports `720×1600 @ 90.0 Hz` (`modeId=1`) and `60.0 Hz` (`modeId=2`, active `baseModeId=2` — not altered without owner authorization); extended battery deferred to L07.
- **Full Resolved Transitive Dependency Graph (D07):** Generated via `.\gradlew.bat :app:dependencies --configuration releaseRuntimeClasspath --no-daemon` (`425` lines) -> [evidence/d07-resolved-dependencies.txt](evidence/d07-resolved-dependencies.txt).

## 2. Completed NFR-05 & NFR-06 Traceability (Missing in L01 A03)
- **NFR-05 (UX & Accessibility):** Mapped to `design/launcher-d/tokens/tokens.json`, `specs/002-design/accessibility.md` (WCAG AAA Orca contrast, 48dp touch targets, Spanish-first labels, reduced motion), and `visual-qa.md`.
- **NFR-06 (Compatibility):** Mapped to `minSdk = 29`, `compileSdk = 35`, `targetSdk = 35`, verified on Moto G20 (Android 11 / API 30, `arm64-v8a`) and API 35 x86_64 Emulator; Moto G35 5G deferred to L09.

## 3. Architectural Corrections (ADR-0002 & ADR-0003)
- **Room + DataStore Crash-Safe Protocol (ADR-0002 Correction):** Room transactions cannot atomically span DataStore. L03+ will use a **durable import journal (`import_journal.json` with SHA-256 + state `PENDING -> ROOM_COMMITTED -> DATASTORE_COMMITTED -> DONE`)** plus `last_known_good.json` snapshot. On startup, any incomplete journal replays idempotently or rolls back cleanly.
- **AppWidgetHost Ownership & Orphan Reconciliation (ADR-0003 Correction):** Persist `pendingWidgetId` in durable storage (not only `savedInstanceState`), never delete the previous widget before replacement succeeds, measure actual container `dp` width/height for `updateAppWidgetOptions`, and run startup reconciliation against `appWidgetHost.appWidgetIds` to delete any orphaned IDs not present in Room.

## 4. Dependency & SBOM Inventory (L01 Compose Baseline)
| Dependency | Version | License | Cost |
|---|---|---|---|
| Gradle Wrapper | `8.11.1` (official JAR `2db75c40...`, `bin.zip` `f397b287...`) | Apache-2.0 | `$0` |
| Android Gradle Plugin | `8.7.3` | Apache-2.0 | `$0` |
| Kotlin / Compose Compiler | `2.0.21` | Apache-2.0 | `$0` |
| `androidx.compose:compose-bom` | `2024.12.01` (`ui`, `foundation`) | Apache-2.0 | `$0` |
| `androidx.core:core-ktx` | `1.15.0` | Apache-2.0 | `$0` |
| `androidx.activity:activity-compose` | `1.9.3` | Apache-2.0 | `$0` |

## 5. Honest `NOT_RUN` Subtests (Deferred to L03 Instrumented UI Tests)
- Interactive UI-driven `RoleManager.ROLE_HOME` grant/deny dialog, interactive `ACTION_APPWIDGET_BIND` allow/deny + `ConfigureActivity` cancel/confirm + process-death kill/rebind flows on API 30 & API 35 remain **`NOT_RUN`** (not inflated to `PASS`); scheduled as automated AndroidX UI/instrumented tests in L03.
