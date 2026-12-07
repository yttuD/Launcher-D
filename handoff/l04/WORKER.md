# Handoff — WORKER (L04-R1)

- **Lote:** `L04-R1` (PR #6 abierto, rama `feature/l04-organizer-search`)
- **PR #5 Merge SHA (base):** `b4ef0b12e28e8afcfa2c01aaec68c85fd14bebbf`
- **L04-R1 Evidence SHA:** `56f1426a49f49f3d458effd878535ebc40b452f8`
- **Coste:** `$0` | **Moto G35:** No tocado

## Cambios implementados (R1-A..D)
- **R1-A (`AppIndexRepository.kt`, `AtomicStateStore.kt`, `WidgetTransactionCoordinator.kt`):**
  - Coalescencia multi-consumidor (`inFlightCallbacks`) + `RejectedExecutionHandler` con limpieza garantizada al descartar/rechazar/parar (sin claves atascadas).
  - Validación de tamaño real del envelope (`<= 64 KiB`) antes de escribir `primary` y `backup`.
  - `categoriesInitialized` para diferenciar lista explícitamente vacía de defaults no inicializados; rechazo de IDs reservados (`all`, `uncategorized`).
  - Mutaciones semánticas en la cola serial única (`assignAppCategorySync`, `updateGestureSync`, `saveOrganizerSync`).
- **R1-B (`LauncherRoot.kt`, `AppOrganizerEngine.kt`):**
  - Editor nativo de categorías (crear con nombre/color/icono, reordenar `↑`, eliminar con confirmación si no vacía, restablecer defaults explícito).
  - Selector explícito de destino al mover app (`Automático`, `Sin clasificar`, o categoría específica — sin ciclo ciego).
- **R1-C (`SafeCalculator.kt`, `SearchEngine.kt`, `LauncherRoot.kt`):**
  - Formato significativo para resultados no-cero pequeños (`≈ 1.000e-05`), normalización compacta (`miapp` -> `Mi App`), acciones de ajustes del sistema allowlist (`Wi-Fi`, `Pantalla`), cierre limpio de overlays en transiciones.
- **R1-D (`LauncherRoot.kt`):**
  - Configuración individual de los 3 gestos en `D·Control` (Arriba, Derecha, Izquierda) + `Restablecer`; `pointerInput(editMode, isSaving, gestures)` keyed en `gestures` para actualización inmediata sin reiniciar Activity y disparo único por gesto.
