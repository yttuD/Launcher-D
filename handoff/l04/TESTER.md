# Handoff — TESTER (L04-R1)

- **Lote:** `L04-R1` | **L04-R1 Evidence SHA:** `56f1426a49f49f3d458effd878535ebc40b452f8`

## Resultados reales ejecutados
- **JVM Unit (`experimentalDebug` + `stableDebug`, sin `--write-locks`):** `33/33` PASS por variante (`66` ejecuciones, `0` fallos). Incluye `r1aExplicitlyEmptyCategoriesReservedIdsAndTinyCalculatorFormat` y benchmark 50 consultas p95 `< 100 ms` sobre 222 apps sintéticas.
- **Android Instrumented (`launcher_d_api35`, API 35):** `4/4` PASS (`0` fallos, `0` omitidos).
- **Lint estricto (`experimentalDebug` + `stableRelease`) + Release R8 + Stable unsigned (`2829e61d...`):** PASS.
- **Moto G20 físico — Regresión R8 FRESCA sobre APK L04-R1 (`39091e560c98ac84de3fdbbd6746e68020b36e1d13f855197f923dc1068b8f0c`):**
  - `INSTALL=Performing Streamed Install Success`
  - Cold start: 1.º `1168 ms`, mediana 5x **`772 ms`** (`1168, 902, 620, 772, 501 ms`) — PASS (`<= 800 ms`)
  - 30s PSS: **`79.55 MiB`** (`81,456 KB`); post-5 ciclos swipe + 15s reposo: **`45.38 MiB`** (`46,464 KB`) — PASS (`<= 150 MiB`, bajo aviso `120 MiB`)
  - `gfxinfo`: `310` frames, `23` janky (`92.58%`, `p95 = 20 ms`, proxy)
  - Stock Motorola HOME verificado intacto (`com.motorola.launcher3/com.android.launcher3.CustomizationPanelLauncher`)
- **Capturas nativas reales (API 35):** `api35-l04-organizer.png`, `api35-l04-search.png`, `api35-l04-r1-control-gestures.png`.
