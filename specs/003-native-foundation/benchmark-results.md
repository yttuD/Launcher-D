# L03-A — Physical Moto G20 Benchmark Results (`specs/003-native-foundation/benchmark-results.md`)

- **App Under Test:** Real Launcher-D Android app (`dev.launcherd.experimental`, R8 minified `1.46 MiB` APK, SHA-256 `73E62FD1...`, non-production debug-key signed).
- **Device:** Physical **Moto G20** (`moto g(20)`, Android 11 / API 30, `arm64-v8a`, 60 Hz active / 90 Hz supported unaltered). Moto G35 untouched.

| Metric | L03-A Gate | Observed (`dev.launcherd.experimental` R8) | Status |
|---|---|---|---|
| **First-Install Cold Launch (Run #0)** | Reported separately | `3472 ms` | Reported |
| **5x Process-Cold Launches** | Median `<= 800 ms` | `477, 376, 405, 425, 403` -> **Median `405 ms`** | **`PASS`** |
| **Idle TOTAL PSS @ 30 s** | `<= 150 MiB` (alert `120 MiB`) | **`52.74 MiB`** (`54,006 KiB`) | **`PASS`** |
| **Idle TOTAL PSS @ 120 s** | `<= 150 MiB` (alert `120 MiB`) | **`55.24 MiB`** (`56,566 KiB`) | **`PASS`** |
| **Post-Nav TOTAL PSS** | Bounded | **`60.54 MiB`** (`61,994 KiB`) | **`PASS`** |
| **Frame Timing (`gfxinfo`, 60 Hz = `16.67 ms`)** | `>= 100` frames, `>= 95%` | **`435` frames, `96.32%` non-janky (`3.68%` jank), `p90=8 ms`, `p95=15 ms`** | **`PASS`** (`gfxinfo` proxy; no stock superiority claimed) |
| **Stock HOME Intact** | Preserved | `com.motorola.launcher3` intact | **`PASS`** |

- **Limitations & Pending:** Single-run 30 s / 120 s reading on the new app (5-sample repeated PSS was previously captured on `l01-compose-shell` in L02); stock PSS unavailable without privileges; extended battery deferred to L07.
- **Raw Evidence:** [evidence/a07-moto-g20-real-app.txt](evidence/a07-moto-g20-real-app.txt).
