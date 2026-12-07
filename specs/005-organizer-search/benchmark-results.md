# Benchmark Results — Launcher-D L04 -> L04-R1 -> L04-R2 (Moto G20 físico, R8)

| Iteración | APK `experimentalRelease` SHA-256 | 1.º Arranque | 5 Arranques Process-Cold Posteriores (Mediana) | 30s PSS | Post-ciclos + 15s reposo PSS | Swipe `gfxinfo` | Stock HOME |
| --- | --- | --- | --- | --- | --- | --- | --- |
| **L04 (histórico)** | `45ecb458...` | `2856 ms` | `465 ms` mediana (`467, 386, 402, 465`) | `44.02 MiB` | `51.69 MiB` | `94.62%` (`p95 = 16 ms`) | `com.motorola.launcher3` |
| **L04-R1 (histórico)** | `39091e56...` | `1168 ms` | `696 ms` (`902, 620, 772, 501`) / `772 ms` incl. 1.º | `79.55 MiB` | `45.38 MiB` | `92.58%` (`p95 = 20 ms`) | `com.motorola.launcher3` |
| **L04-R2 (FRESCO)** | `19ec49948a28a455f2955e988ec5949c155afd4e9a36de321bb4328a0a7a1778` | `2833 ms` | **`417 ms` mediana** (`879, 417, 417, 479, 409`) | **`54.75 MiB`** (`56,061 KB`) | **`64.42 MiB`** (`65,965 KB`) | `310` frames, `20` janky (`93.55%`, `p95 = 19 ms`, proxy) | `com.motorola.launcher3` intacto |

- **APK `stableRelease` unsigned SHA-256 (L04-R2):** `f6600c17523e1e8a053bf8bdd0b069cef27b1a43e66113b4eed849e3845f090f`
- **Moto G35 5G:** No tocado. **Coste:** `$0`.
