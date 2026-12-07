# Handoff — TESTER (L04)

- **Lote:** `L04` | **L04 Evidence SHA:** `2fb7a319c387c4304cbb90d76b0a45a09eb9b157`

## Resultados reales ejecutados
- **JVM Unit (`experimentalDebug` + `stableDebug`, sin `--write-locks`):** `32/32` PASS por variante (`64` ejecuciones, `0` fallos). Incluye `L04OrganizerSearchGesturesTest` (esquema v4, override manual/borrado de categoría, `SafeCalculator` precedencia/límites/inyección, `SearchEngine` NFKD/fuzzy/latencia sobre 222 apps sintéticas `< 10 ms`).
- **Android Instrumented (`launcher_d_api35`, API 35):** `4/4` PASS (`0` fallos, `0` omitidos), incluyendo navegación real a `D·Organizer` y `D·Search`.
- **Lint estricto (`experimentalDebug` + `stableRelease`) + Release R8 + Stable unsigned (`c7baf9a4...`):** PASS.
- **Moto G20 físico — Regresión R8 FRESCA sobre APK L04 (`45ecb458193141ee79c3670bc7d474bd4975f0568bb8e987f53aa30cb2905b6d`):**
  - `INSTALL=Performing Streamed Install Success`
  - Cold start: 1.º `2856 ms`, mediana 5x **`465 ms`** (`2856, 467, 386, 402, 465 ms`) — PASS (`<= 800 ms`)
  - 30s PSS: **`44.02 MiB`** (`45,072 KB`); post-5 ciclos swipe + 15s reposo: **`51.69 MiB`** (`52,931 KB`) — PASS (`<= 150 MiB`)
  - `gfxinfo`: `316` frames, `17` janky (**`94.62%` non-jank**, `p95 = 16 ms`)
  - Stock Motorola HOME verificado intacto (`com.motorola.launcher3/com.android.launcher3.CustomizationPanelLauncher`)
- **Capturas nativas reales L04 (API 35):** `specs/005-organizer-search/evidence/screenshots/api35-l04-organizer.png`, `api35-l04-search.png`.
