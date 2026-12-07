# QA Report — Launcher-D (L03-B-R2)

- **Rama:** `feature/l03-b-functional-home` (PR #5 abierto, sin merge, sin L04)
- **Coste:** `$0`

## Matriz de verificación L03-B-R2 (G1–G3)

| Caso | Dispositivo / Entorno | Estado | Evidencia |
| --- | --- | --- | --- |
| G1: Fuente única de estado (`saveLayoutSync` -> `recreate` -> widget bind) | JVM Unit (`WidgetTransactionCoordinatorTest`) + API 35 (`LauncherFoundationInstrumentedTest`) | **PASS** | `28/28` JVM unit por variante (56 total); `3/3` API 35 PASS incluyendo `editModeSaveEmptyDockAndAddPageSurviveActivityRecreation` |
| G1: Claves canónicas (`serial:pkg/cls`) y rechazo de delimitadores `, ; ~ |` | JVM Unit (`AtomicStateStoreTest`) | **PASS** | `invalidFavoriteKeyFormatRejected` + `explicitlyEmptyDockRoundTripsWithoutAutoRefill` |
| G2: Selectores sin límite `apps.take(12)`, dock vacío explícito vs sugerencias | Código (`LauncherRoot.kt`) + API 35 UI test | **PASS** | `LazyColumn` sin recorte; `Dock vacío` preservado tras guardar y `recreate()` |
| G2: Accesibilidad 100% y 200% (cero truncamiento de `Guardar`, `Editar`, `Control`) | API 35 capturas nativas reales | **PASS** | Verificado visualmente en `api35-02-edit-mode.png` y `api35-04-font-200.png` |
| G3: Lint estricto + `stableRelease` sin firmar y sin Lab | Gradle (`lintExperimentalDebug`, `lintStableRelease`, `assembleStableRelease`) | **PASS** | `abortOnError=true`, `checkReleaseBuilds=true`, APK Stable unsigned (`ff335790...`) |
| G3: Diálogos del sistema HOME/Widget en emulador API 35 | Emulador API 35 | **NOT_RUN** | Diálogos OS interactivos no automatizados por UIAutomator; flujos manuales equivalentes en Moto G20 físico aceptados en L03-A-R2 |
| G3: Regresión R8 Moto G20 | Moto G20 físico | **PASS (R1) / NOT_RUN (R2)** | R1 verificado (`443 ms` median, `71.14 MiB` PSS, `94.42%` non-jank); G20 desconectado por mDNS al cierre de R2 |

## Capturas nativas reales (API 35, sanitizadas)
- `specs/004-functional-home/evidence/screenshots/api35-01-home-normal.png`
- `specs/004-functional-home/evidence/screenshots/api35-02-edit-mode.png`
- `specs/004-functional-home/evidence/screenshots/api35-03-drawer.png`
- `specs/004-functional-home/evidence/screenshots/api35-04-font-200.png`
