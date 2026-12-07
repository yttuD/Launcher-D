# QA Report — Launcher-D (L03-B-R3)

- **Rama:** `feature/l03-b-functional-home` (PR #5 abierto, sin merge, sin L04)
- **Coste:** `$0` | **Moto G35:** No tocado

## Matriz de verificación L03-B-R3 (V1–V3)

| Caso | Dispositivo / Entorno | Estado | Evidencia |
| --- | --- | --- | --- |
| V1: Regresión R8 fresca sobre APK R3 (`4d8f7ede...`) | Moto G20 físico (Android 11) | **PASS (FRESCO)** | `INSTALL=Success`; Cold 1.º `1680 ms`, mediana **`427 ms`**; 30s PSS **`45.62 MiB`**; post-ciclos/reposo **`53.35 MiB`**; `gfxinfo` **`94.60%` non-jank** (`p95 = 17 ms`); stock HOME intacto |
| V2: Guard de fase bind->config (callback bind duplicado no cancela config) + `iconGeneration` | JVM Unit (`experimentalDebug` + `stableDebug`, sin `--write-locks`) | **PASS (FRESCO)** | `29/29` por variante (`58` ejecuciones, `0` fallos) |
| V2: UI nativa API 35 (Home/Control/Drawer/Back/`recreate()`, `storeReady`, `appWidgetIds.size=0`, Editar->Guardar dock vacío->`recreate()`, Editar->Cancelar preserva estado) | Emulador `launcher_d_api35` (API 35) | **PASS (FRESCO)** | `4/4` PASS en ejecución `connectedExperimentalDebugAndroidTest` |
| V1: Diálogos interactivos OS (rol HOME y bind/config widget) en emulador API 35 | Emulador `launcher_d_api35` (320x640) | **BLOCKED / NOT_RUN** | `syntheticWidgetBindConfigResizeAndRemoveTracksRealAppWidgetIds` falló buscando botón de Lab fuera del viewport compacto 320x640; pruebas manuales físicas en Moto G20 ya aceptadas en L03-A-R2 |
| V3: Lint estricto + R8 + `stableRelease` sin firmar y sin Lab | Gradle (`lintExperimentalDebug`, `lintStableRelease`, `assembleStableRelease`) | **PASS (FRESCO)** | `0` errores; `stableRelease` unsigned (`55ee2fff...`) |
| V3: Supply Chain / OSV.dev ($0) | `specs/004-functional-home/evidence/b0-sbom.json` | **PASS (HISTÓRICO R1)** | 82 dependencias runtime/test bloqueadas en `app/gradle.lockfile`, OSV `QUERIED_OK` (`0` hallazgos) |

## Capturas nativas reales (API 35, sanitizadas)
- `specs/004-functional-home/evidence/screenshots/api35-01-home-normal.png` (R2 aceptada)
- `specs/004-functional-home/evidence/screenshots/api35-02-edit-mode.png` (R2 aceptada — `Cancelar`/`Guardar` sin truncar)
- `specs/004-functional-home/evidence/screenshots/api35-03-drawer.png` (Histórica R1)
- `specs/004-functional-home/evidence/screenshots/api35-04-font-200.png` (R2 aceptada — `Editar`/`Control` sin truncar a 200%)
