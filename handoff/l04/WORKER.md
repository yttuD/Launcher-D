# Handoff — WORKER (L04-R2)

- **Lote:** `L04-R2` (PR #6 abierto, rama `feature/l04-organizer-search`)
- **PR #5 Merge SHA (base):** `b4ef0b12e28e8afcfa2c01aaec68c85fd14bebbf`
- **L04-R2 Evidence SHA:** `6ec5192e323b5b8e22800e29b51d5df850c6448f`
- **Coste:** `$0` | **Moto G35:** No tocado

## Cambios implementados (R2-A..C)
- **R2-A (`AppIndexRepository.kt`):** Clave de trabajo por generación (`"$capturedGen:$cacheKey"`) + `synchronized(inFlightLock)` atómico para alta/coalescencia/finalización/rechazo/shutdown (ningún resultado viejo puede completar una generación nueva ni dejar callbacks colgados).
- **R2-B (`LauncherRoot.kt`):** Punto de color real (`parseColorHex`) + glifo visual (`categoryGlyph`) junto al nombre de categoría (no `iconKey` crudo); edición/renombre completo de categoría existente (`Ren.` -> editar nombre/color/icono -> `Guardar`).
- **R2-C (`SearchEngine.kt`, `LauncherRoot.kt`):** Preindexación NFKD/tokens/compact fuera del hilo principal (`Dispatchers.Default`) y búsqueda cancelable latest-query-wins; arbitraje real de gestos horizontales/verticales en `D·Home` (`customHorizontalOnHome` desactiva `HorizontalPager` en Home cuando hay gesto horizontal personalizado y aplica `swipeLeftHome`/`swipeRightHome` con umbral `48.dp` y `NONE` real).
