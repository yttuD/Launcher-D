# Handoff — TESTER (L03-B Functional Orca D·Home)

- **Lot:** L03-B — Functional Orca D·Home
- **B0 Checkpoint SHA:** `d9fdc15b325cc200c6834805f697a1e9d088f93f`
- **Evidence Commit SHA Tested:** `bf76a2c858df37bb06f02e3987ffd873a4c5778b`
- **Execution Mode:** Same-agent separated Tester stage (distinct from independent ChatGPT Judge review)
- **Date:** 2026-12-07

## B0 / B1 / B2 Matrix

| Case | Device / Mode | Status | Evidence |
|---|---|---|---|
| B0: `AtomicStateStore` `IoFailure` fail-closed + strict invariants + 13/13 JUnit + strict lint | Local JVM / Build | **`PASS`** | Checkpoint `d9fdc15b...`, `b0-checkpoint.md` |
| B1: `FavoritesAndLayoutTest` (v1->v2 migration, max-8/duplicates/0..3 pages) + full 15/15 JUnit | Local JVM | **`PASS` (15/15)** | `gradlew testExperimentalDebugUnitTest` |
| B2: Strict lint (`abortOnError=true`, `checkReleaseBuilds=true`) + `EXP_R8` (`1.54 MiB`) + `STABLE_UNSIGNED` (`1.53 MiB`) | Local Build | **`PASS`** | `B2_BUILD_EXIT=0` |
| B2: Physical Moto G20 R8 (`505 ms` median cold, `40.22 MiB` 30s PSS, `434` frames `94.93%` non-janky `p95=16 ms`, stock intact) | **Moto G20 API 30** | **`PASS` / `NEAR_GATE` proxy** | `evidence/b2-moto-g20-benchmark.txt` |
| B2: Fresh API 35 Emulator UIAutomator & native screenshots | **API 35 Emulator** | **`NOT_RUN`** | Honestly reported (not inflated) |
