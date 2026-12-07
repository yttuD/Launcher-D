# Spec — L04: D·Organizer, D·Search y Gestos Configurables

- **Base PR #5 Merge SHA:** `b4ef0b12e28e8afcfa2c01aaec68c85fd14bebbf`
- **Rama:** `feature/l04-organizer-search`
- **Identidad:** Orca (D16) | **Coste:** `$0` permanente | **Moto G35:** No tocado

## Alcance implementado (L04-A..E)
1. **L04-A (Índice y estado v4):**
   - `AppIndexRepository`: ejecutor acotado (`ArrayBlockingQueue(32)`, `DiscardOldestPolicy`), coalescencia por `inFlightIconKeys`, invalidación atómica por `iconGeneration`, caché `LruCache <= 8 MiB`.
   - `AtomicStateStore` (esquema v4): `AppCategory`, `appCategoryOverrides`, `GestureConfig`, migración explícita v0/v1/v2/v3 -> v4, validación estricta en lectura/escritura dentro de `64 KiB`, `fsync + ATOMIC_MOVE`.
   - `WidgetTransactionCoordinator`: cola serial única para layout, organizador (`saveOrganizerSync`), gestos (`saveGesturesSync`) y widgets.
2. **L04-B (D·Organizer):**
   - `AppOrganizerEngine`: vista `Todas`, `Sin clasificar` siempre visible, categorías deterministas por `ApplicationInfo.category` (Trabajo, Social, Media, Juegos, Utilidades).
   - Las elecciones manuales (`appCategoryOverrides`) siempre ganan sobre reglas automáticas y sobreviven actualización/reinstalación. Eliminar categoría mueve entradas a `Sin clasificar` (nunca desinstala).
3. **L04-C (D·Search + SafeCalculator):**
   - `SearchEngine`: normalización NFKD sin diacríticos (`Locale.ROOT`), ranking determinista (exacto > prefijo > token > substring > fuzzy acotado), búsqueda en apps, categorías y acciones locales.
   - `SafeCalculator`: parser descendente recursivo propio sin `eval`/JS/reflexión (`+ - * / ( )`, unarios, decimales, `length <= 64`, `depth <= 8`, `ops <= 32`, `|v| <= 1e9`, rechaza `/0`, `1 2` e inyecciones).
   - Acción explícita `"Buscar en Google"` (intent `ACTION_VIEW` URI-encoded solo tras toque; cero tráfico al teclear). `D·Assist` marcado explícitamente pendiente L06.
4. **L04-D (Gestos configurables):**
   - Configuración individual en `D·Control` (`Cajón`, `Buscar`, `Desactivar`), persistida en esquema v4 y aplicada al gesto vertical de `D·Home` con umbral acumulado `48.dp` y respeto a `reduceMotion`.
5. **Pendientes diferidos explícitamente (no marcados PASS):**
   - Gate L05 (widgets): diálogos OS interactivos HOME/widget en emulador API 35, claim/ack completo y picker real.
   - Gate L06: D·Assist / handoff oficial.
   - Gate L07: D·Motion avanzado y medición de deadline/energía real.
