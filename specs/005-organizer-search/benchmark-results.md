# Benchmark Results — Launcher-D L04 -> L04-R1 (Moto G20 físico, R8)

| Iteración | APK `experimentalRelease` SHA-256 | Cold Start (1.º / Mediana 5x) | 30s PSS | Post-ciclos + 15s reposo PSS | Swipe `gfxinfo` | Stock HOME |
| --- | --- | --- | --- | --- | --- | --- |
| **L04 (histórico)** | `45ecb458...` | `2856 ms` / `465 ms` | `44.02 MiB` | `51.69 MiB` | `94.62%` (`p95 = 16 ms`) | `com.motorola.launcher3` |
| **L04-R1 (FRESCO)** | `39091e560c98ac84de3fdbbd6746e68020b36e1d13f855197f923dc1068b8f0c` | `1168 ms` / **`772 ms`** (`1168, 902, 620, 772, 501`) | **`79.55 MiB`** (`81,456 KB`) | **`45.38 MiB`** (`46,464 KB`) | `310` frames, `23` janky (`92.58%`, `p95 = 20 ms`, proxy) | `com.motorola.launcher3` intacto |

- **APK `stableRelease` unsigned SHA-256 (L04-R1):** `2829e61d1edf76b63fc02cdd548e0821210c39675a6d6b849e8704092612cc29`
- **Moto G35 5G:** No tocado. **Coste:** `$0`.
