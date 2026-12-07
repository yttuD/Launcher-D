# Handoff — WORKER (L03-A-R1 Corrective Rework)

- **Lot:** L03-A-R1 — Corrective Rework (Addressing N01–N06 from `JUDGE_L03_A_20261206.md`)
- **Branch:** `feature/l03-a-native-foundation`
- **Evidence Commit SHA (mechanically verified):** `f935925223cc7d2c83f8e4984a900e7e4670cbe1`
- **Model Used:** Gemini 4 Neon (Low)
- **Date:** 2026-12-06

## Fixes Implemented (N01–N06)
- **N01 (`PASS`):** `AtomicStateStore` now stages + `fsync`s temp file, snapshots valid primary to `last_known_good`, replaces without deleting primary first, serializes writes off the UI thread (`saveAsync`), fails closed on unsupported newer schema versions without overwriting, and `MainActivity.persistAndPublish` never publishes state or deletes old widget IDs if persistence fails.
- **N02 (`PASS`):** `WidgetReconciler` tracks explicit `PendingWidgetPhase` transactions, preserves in-flight `pendingWidgetId` across activity rotation (`KEY_ACTIVE_WIDGET_TX`), reconciles ONLY host-owned IDs (`hostAllocatedIds`), never deletes unowned IDs, validates `getAppWidgetInfo(id) != null`, measures actual container width via `onSizeChanged`, and gates synthetic widget controls strictly behind `BuildConfig.IS_EXPERIMENTAL`.
- **N03 (`PASS`):** `LauncherRoot` adds vertical swipe-up Home -> Drawer, Back from lateral pages (`Feed`/`Control`) -> Home, reactive `ACTION_TIME_TICK`/`TIME_CHANGED`/`TIMEZONE_CHANGED` BroadcastReceiver in `onStart`/`onStop` (zero polling), `FlowRow` + `verticalScroll` for 200% font scale, and `AppIndexRepository.launch` fails closed on unavailable profile serials.
- **N04 (`PASS` automated / `NOT_RUN` manual system dialogs):** Added real AndroidX UIAutomator instrumentation test (`LauncherFoundationInstrumentedTest.kt`) and executed it live on **both Android 15 Emulator (API 35)** (`EXIT=0`) and **Physical Moto G20 (Android 11 / API 30)** (`EXIT=0`).
- **N05 (`PASS`):** Enabled `lint { abortOnError = true }` (`EXIT=0`), isolated debug signing strictly to `experimental` (`stable` `signingConfig = null`), expanded JUnit suite to **8/8 `PASS`**, built `1.51 MiB` R8 experimental APK (`F26422AE...`).
- **N06 (`PASS` launch/memory, `NEAR_GATE` jank proxy `94.69%`):** Physical Moto G20 R8 benchmark on corrected app: 5x cold median **`348 ms`**, 5x 30 s PSS median **`37.53 MiB`**, 5x 120 s PSS median **`40.54 MiB`**, `0%` idle CPU, `433` frames `94.69%` non-janky (`p90=9 ms, p95=17 ms`), stock Motorola launcher intact.
