# Handoff — TESTER (L03-B-R1)

- **Lote:** `L03-B-R1`
- **B0 Checkpoint SHA:** `2398f28282592b48bf297571601d9ae6a56a2eac`
- **Evidence SHA:** `47fb08efa3b39b470addd29603a2cc14662f7517`

## Matriz de pruebas ejecutadas

| Tipo / Dispositivo | Comando | Resultado | Detalle |
| --- | --- | --- | --- |
| JVM Unit (`experimentalDebug` + `stableDebug`) | `.\gradlew.bat testExperimentalDebugUnitTest testStableDebugUnitTest` (sin `--write-locks`) | **PASS** | `AtomicStateStoreTest` (14), `WidgetTransactionCoordinatorTest` (4), `FavoritesAndLayoutTest` (3), `WidgetReconciliationTest` (5) — 26/26 por variante (52 ejecuciones, 0 fallos) |
| Android Instrumented (`launcher_d_api35`, API 35) | `$env:ANDROID_SERIAL="emulator-5554"; .\gradlew.bat connectedExperimentalDebugAndroidTest` | **PASS** | `2/2 PASSED (0 skipped, 0 failed)` — Home/Control/Drawer/Back/`recreate()`, `storeReady=true`, `appWidgetIds.size=0`, fling horizontal real |
| Lint estricto (`experimentalDebug` + `stableRelease`) | `.\gradlew.bat lintExperimentalDebug lintStableRelease` | **PASS** | `abortOnError=true`, `checkReleaseBuilds=true`, 0 errores |
| Release R8 (`experimentalRelease` + `stableRelease`) | `.\gradlew.bat assembleExperimentalRelease assembleStableRelease` | **PASS** | R8 + shrinkResources OK; `stableRelease` sin firmar (`signingConfig = null`) y sin Lab |
| Regresión R8 Moto G20 (físico, Android 11) | 5x cold start + 30s PSS + swipe `gfxinfo` | **PASS** | Cold median `443 ms` (`900, 449, 396, 443, 406 ms`), 30s PSS `72,848 KB` (`71.14 MiB`), `gfxinfo`: `251` frames, `14` janky (`5.58%`, **94.42% non-jank**), `p95 = 17 ms` |
| Supply Chain / OSV.dev ($0) | `https://api.osv.dev/v1/querybatch` sobre 82 deps de `app/gradle.lockfile` | **PASS** | `QUERIED_OK`, `0` hallazgos |

## Capturas nativas reales (API 35, sanitizadas)
- `specs/004-functional-home/evidence/screenshots/api35-01-home-normal.png`
- `specs/004-functional-home/evidence/screenshots/api35-02-edit-mode.png`
- `specs/004-functional-home/evidence/screenshots/api35-03-drawer.png`
- `specs/004-functional-home/evidence/screenshots/api35-04-font-200.png`

## Límites honestos (`NOT_RUN` / sin inflar)
- Diálogos del sistema operativo de concesión de rol HOME y bind/config de widgets en emulador API 35 no automatizados por UIAutomator; las pruebas manuales equivalentes en Moto G20 físico fueron aceptadas en L03-A-R2.
- Moto G35 5G: **no tocado** (reservado para RC final).
