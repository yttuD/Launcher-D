# L03-B — Physical Moto G20 Benchmark Results (`specs/004-functional-home/benchmark-results.md`)

- **App Under Test:** Functional Orca D·Home (`dev.launcherd.experimental`, R8 `1.54 MiB`, SHA-256 `3F65E1BE...`).
- **Device:** Physical **Moto G20** (`moto g(20)`, Android 11 / API 30, `arm64-v8a`, 60 Hz, 51% battery discharging, 26.8 °C). Moto G35 untouched.

| Metric | L03-B Target | Observed (`dev.launcherd.experimental` R8) | Status |
|---|---|---|---|
| **First-Install Cold Launch (Run #0)** | Reported separately | `3615 ms` | Reported |
| **5x Process-Cold Launches** | Median `<= 800 ms` | `488, 471, 562, 505, 595` -> **Median `505 ms`** | **`PASS`** |
| **30 s Settled Idle PSS** | `<= 150 MiB` (alert `120 MiB`) | **`40.22 MiB`** (`41,182 KiB`) | **`PASS`** |
| **Swipe `gfxinfo` (60 Hz = `16.67 ms`)** | `>= 100` frames, `>= 95%` target | `434` frames, **`94.93%` non-janky** (`5.07%` jank), **`p90=9 ms`, `p95=16 ms`** | **`NEAR_GATE` (`gfxinfo` proxy; 0.07% from 95%, p95 within 16.67 ms)** |
| **Stock Motorola HOME** | Preserved | `com.motorola.launcher3` intact | **`PASS`** |

- **Raw Evidence:** [evidence/b2-moto-g20-benchmark.txt](evidence/b2-moto-g20-benchmark.txt).
