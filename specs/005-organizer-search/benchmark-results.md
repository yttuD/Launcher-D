# Benchmark Results — Launcher-D L04 (Moto G20 físico, R8)

- **APK `experimentalRelease` SHA-256:** `45ecb458193141ee79c3670bc7d474bd4975f0568bb8e987f53aa30cb2905b6d`
- **APK `stableRelease` unsigned SHA-256:** `c7baf9a48dbf9f01e0531295421dcec3f621dba1d239bfb4d237d04903f201d0`
- **Instalación en Moto G20:** `Performing Streamed Install Success`

| Métrica | Resultado FRESCO L04 (Moto G20 R8) | Umbral / Objetivo | Estado |
| --- | --- | --- | --- |
| Cold Start (1.º separado / Mediana 5x) | `2856 ms` 1.º / **`465 ms` mediana** (`2856, 467, 386, 402, 465`) | `<= 800 ms` | **PASS** |
| 30s PSS | **`44.02 MiB`** (`45,072 KB`) | `<= 150 MiB` (aviso `120 MiB`) | **PASS** |
| Post-5 ciclos swipe + 15s reposo PSS | **`51.69 MiB`** (`52,931 KB`) | Sin crecimiento descontrolado | **PASS** |
| Swipe `gfxinfo` proxy | `316` frames, `17` janky (**`94.62%` non-jank**, **`p95 = 16 ms`**) | `>= 95%` proxy (L07 deadline real) | **NEAR_GATE** |
| Búsqueda local warm (>= 222 apps sintéticas, JVM) | `< 10 ms` promedio | `<= 100 ms` p95 | **PASS** |
| Stock Motorola HOME | `com.motorola.launcher3/com.android.launcher3.CustomizationPanelLauncher` | Intacto | **PASS** |
