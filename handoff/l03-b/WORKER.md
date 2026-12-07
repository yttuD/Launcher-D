# Handoff — WORKER (L03-B-R2)

- **Lote:** `L03-B-R2` (PR #5, rama `feature/l03-b-functional-home`)
- **B0 Checkpoint SHA:** `2398f28282592b48bf297571601d9ae6a56a2eac`
- **L03-B-R2 Evidence SHA:** `5f1c1acaea51b7960379893b4ac4eaf99f0281c4`
- **Coste:** `$0`

## Cambios G1 y G2 implementados
- **G1 (`WidgetTransactionCoordinator.kt`, `MainActivity.kt`, `AtomicStateStore.kt`):**
  - Todas las mutaciones de layout (`saveLayoutSync`) ahora pasan por la misma cola serial y el mismo `WidgetTransactionCoordinator` con `revision` monotónica y `isSaving`.
  - Identidad de listener (`attach`/`detach(listenerId)`), acuse de comandos (`ackCommand`) en estado `STARTED`, manejo de fallo de launch (`onLaunchFailedSync`), tokens separados para bind y config (`KEY_BIND_TX_TOKEN` / `KEY_CONFIG_TX_TOKEN`), y `editModeState` guardado en `onSaveInstanceState`.
  - Validación canónica de claves `serial:paquete/clase` (rechazo de delimitadores `, ; ~ | =`, controles y serial negativo) y campo `dockConfigured` en esquema v3.
- **G2 (`LauncherRoot.kt`):**
  - Eliminado `apps.take(12)` en selectores de Dock y páginas extra (reemplazado por `LazyColumn` con todas las apps seleccionables).
  - Diferenciación explícita entre `"Sugerencias iniciales"` (`!dockConfigured && favorites.isEmpty()`) y `"Dock vacío"` (`dockConfigured && favorites.isEmpty()`).
  - `FlowRow` adaptativo en barra superior y barra inferior: cero truncamiento de `Guardar`, `Editar` y `Control` a 100% y 200%.
  - Eliminados contadores diagnósticos e IDs internos de la UI ordinaria de D·Home; `reduceMotion` aplicado en navegación; umbral vertical acumulado en `48.dp`; invalidación de iconos compuestos por `appsVersion` con descarte de callbacks obsoletos.
