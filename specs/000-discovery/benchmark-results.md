# T04 — Moto G20 Physical Baseline & Candidate Benchmark Results (L00-R1)

- **Date:** 2026-12-06
- **Device Tested (Lab):** Physical **Moto G20** (`moto g(20)`, Android 11 / API 30, `arm64-v8a`, `3,570,364 kB` RAM, 60 Hz display, 81% battery discharging, 31.1 °C) via owner-authorized wireless ADB (IP/port/serial redacted).
- **Device Deferred:** Moto G35 5G (strictly untouched; reserved for final release-candidate gate per D13).
- **Stock HOME Recovery:** `com.motorola.launcher3/com.android.launcher3.CustomizationPanelLauncher` verified intact before and after all tests.
- **Status:** `PASS` (5-run cold/warm launch & memory PSS captured; sustained scroll/battery deferred per protocol)

## Measured Results (5 Runs, Raw Samples & Median)

| Build | Variant | Raw Launch Times (ms) | Median (ms) | Memory TOTAL PSS | `gfxinfo` Caveat | Uninstall & Recovery |
|---|---|---|---|---|---|---|
| **Motorola Stock** (`com.motorola.launcher3`) | System | `645` (HOT), `0, 0, 0, 0` (foreground) | `645` (HOT) | N/A (not captured in same pass) | 19 frames, p90 `650 ms` | Intact (`PASS`) |
| **Compose Spike** (`dev.launcherd.spike.l00r1`) | Release R8 (Non-Prod) | `5731` (warmup), `678`, `671`, `755`, `717` | **`717 ms`** (COLD) | **`264,480 KB`** (~258.3 MB) | 3 frames (launch only; scroll not benchmarked) | Clean uninstall (`PASS`) |
| **Olauncher** (`app.olauncher.debug`) | Debug | `3218`, `1238`, `7816`, `1169`, `1212` | **`1238 ms`** (COLD) | **`78,739 KB`** (~76.9 MB) | 1 frame (launch only) | Clean uninstall (`PASS`) |

## Key Findings & Limitations
1. **API 30 Compatibility Confirmed:** Moto G20 runs Android 11 (API 30, `arm64-v8a`), confirming `minSdk = 29` is valid for the physical lab device.
2. **Cold Launch vs. Memory Trade-off:** The R8-minified Compose spike achieved a **717 ms median cold launch** (faster than Olauncher debug's 1238 ms), but showed **`264.5 MB` TOTAL PSS** vs. Olauncher's `78.7 MB` PSS on API 30. Memory footprint of Compose/Skia on 3.4 GB RAM hardware must be actively profiled and bounded in L01/L07.
3. **Limitations:** Battery drain was **not** measured (short runs are non-conclusive per `benchmark-protocol.md` -> `NOT_RUN`). Sustained 60 Hz / 90 Hz / 120 Hz scroll jank requires Macrobenchmark/Perfetto in L03–L07.

## Draft L01 Numeric Acceptance Thresholds (Proposed for Judge Approval)
- **Moto G20 Cold Launch (R8 minified):** Median `<= 800 ms` (after first-run warmup).
- **Moto G20 Idle Home Memory (TOTAL PSS):** Target `<= 150 MB` (requires optimizing Compose memory footprint below the 258 MB spike reading).
- **Moto G35 5G (Final Gate):** To be set after matched stock G35 baseline (120 Hz budget `8.33 ms`).

## Raw Sanitized Evidence
See [evidence/t04-moto-g20-benchmark.txt](../../evidence/t04-moto-g20-benchmark.txt).
