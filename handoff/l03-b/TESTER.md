# Handoff — TESTER (L03-B-R3)

- **Lote:** `L03-B-R3`
- **L03-B-R3 Evidence SHA:** `e129385352a3e58174a025ccb7f4c8813792231d`

## Resultados reales ejecutados
- **Regresión R8 FRESCA en Moto G20 físico sobre APK R3 (`4d8f7eded8461bd3322c3c99bfd85ff93f03154e07ed770bc593fec05bba3057`):**
  - `INSTALL=Performing Streamed Install Success`
  - Cold start: 1.º `1680 ms` (separado), mediana 5x **`427 ms`** (`1680, 430, 427, 409, 419 ms`) — PASS (`<= 800 ms`)
  - 30s PSS: **`45.62 MiB`** (`46,717 KB`); post-5 ciclos swipe + 15s reposo: **`53.35 MiB`** (`54,627 KB`) — PASS (`<= 150 MiB`, bajo aviso `120 MiB`)
  - `gfxinfo`: `315` frames, `17` janky (**`94.60%` non-jank**, `p95 = 17 ms`, proxy `NEAR_GATE`)
  - Stock Motorola HOME intacto (`android/com.android.internal.app.ResolverActivity`)
- **JVM Unit (`experimentalDebug` + `stableDebug`, sin `--write-locks`):** `29/29` PASS por variante (`58` ejecuciones, `0` fallos).
- **Android Instrumented (`launcher_d_api35`, API 35):** `4/4` PASS (`launchesHomeNavigatesPagesOpensDrawerAndBackReturnsHome`, `startupReconciliationLeavesZeroLeakedWidgetIdsAndStoreReady`, `editModeSaveEmptyDockAndAddPageSurviveActivityRecreation`, `editModeCancelPreservesPreviousSavedState`).
- **Lint estricto (`experimentalDebug` + `stableRelease`) + Release R8 + Stable unsigned (`55ee2fff...`):** PASS.
- **Limitación honesta (`BLOCKED / NOT_RUN`):** Diálogos interactivos OS de rol HOME y bind/config de widget en emulador API 35 (viewport compacto 320x640 headless) no completados por UIAutomator; flujos físicos equivalentes en Moto G20 ya aceptados en L03-A-R2.
