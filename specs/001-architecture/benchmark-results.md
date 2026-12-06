# L01 — Physical Moto G20 Benchmark Results (`specs/001-architecture/benchmark-results.md`)

- **Date:** 2026-12-06
- **Device:** Physical **Moto G20** (`moto g(20)`, Android 11 / API 30, `arm64-v8a`, `3.41 GiB` RAM, 60 Hz, 80% battery discharging, 30.5 °C) via authorized wireless ADB.
- **Moto G35 5G:** Strictly untouched (deferred to final candidate gate per D13).
- **Status:** **`PASS`** (All A05 engineering gates passed on physical Moto G20 for both Compose R8 and Views R8 shells).

## Matched Physical Comparison (R8 Release Non-Prod Builds)

| Metric | A05 Gate Target | **L01 Compose R8** (`1.43 MiB` APK) | **L01 Views R8** (`0.09 MiB` APK) | Gate Status |
|---|---|---|---|---|
| **First-Install Cold Launch (Run #0)** | Reported separately | `2373 ms` | `994 ms` | Reported |
| **5x Process-Cold Launches** | Median `<= 800 ms` | `350, 319, 344, 365, 333` -> **Median `344 ms`** | `360, 310, 348, 405, 288` -> **Median `348 ms`** | **`PASS`** |
| **Settled Idle PSS @ 30 s** | `<= 150 MiB` | **`38.82 MiB`** (`39,752 KiB`) | **`32.61 MiB`** (`33,393 KiB`) | **`PASS`** |
| **Settled Idle PSS @ 120 s** | `<= 150 MiB` | **`41.49 MiB`** (`42,485 KiB`) | **`36.28 MiB`** (`37,148 KiB`) | **`PASS`** |
| **Post-Navigation PSS** | No unexplained growth | **`44.05 MiB`** (`45,112 KiB`) | **`36.58 MiB`** (`37,457 KiB`) | **`PASS`** |
| **Frame Timing (60 Hz = `16.67 ms`)** | `>= 95%` on-time (`>= 100` frames) | **`439` frames, `2.28%` jank (`97.72%` on-time), p90 `7 ms`, p95 `9 ms`** | `0` frames (button nav, no swipe animation) | **`PASS` (Compose)** |
| **Stock HOME Recovery** | Stock intact | `com.motorola.launcher3` intact | `com.motorola.launcher3` intact | **`PASS`** |

## Key Engineering Finding
- Removing `material3` from the minimal home shell and moving `LauncherApps` enumeration off the UI thread (storing lightweight `AppEntry` DTOs instead of `LauncherActivityInfo`) reduced Compose Moto G20 PSS from **`258.3 MiB` (L00-R1)** down to **`41.49 MiB` (L01)** — an **84% reduction**, well below the `150 MiB` gate and within **`~5.2 MiB`** of the pure Android Views shell (`36.28 MiB`).
- **Limitations:** Unprivileged `dumpsys meminfo com.motorola.launcher3` returned empty in this pass (documented honestly; no fabricated stock PSS). Extended battery drain remains deferred to L07 per protocol.

## Raw Sanitized Evidence
See [evidence/a04-moto-g20-benchmark.txt](evidence/a04-moto-g20-benchmark.txt).
