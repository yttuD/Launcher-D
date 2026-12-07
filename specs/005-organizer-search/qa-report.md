# QA Report — Launcher-D L04-R1

- **PR:** `#6` (abierto, sin merge, sin L05) | **Rama:** `feature/l04-organizer-search` | **Coste:** `$0` | **Moto G35:** No tocado

| Etapa / Caso | Dispositivo / Entorno | Estado | Detalle |
| --- | --- | --- | --- |
| R1-A: Coalescencia multi-consumidor de iconos + limpieza en rechazo/descarte, validación `<= 64 KiB` antes de escribir, `categoriesInitialized`, IDs reservados (`all`/`uncategorized`), mutaciones semánticas | JVM Unit (`experimentalDebug` + `stableDebug`, sin `--write-locks`) | **PASS** | `33/33` por variante (`66` ejecuciones, `0` fallos) |
| R1-B: Editor real de categorías (crear con color/icono, reordenar, borrar con confirmación, restablecer defaults) + selector explícito de destino (`Automático`, `Sin clasificar`, categoría) | JVM Unit + API 35 UI | **PASS** | Verificado en `LauncherRoot.kt` y `L04OrganizerSearchGesturesTest` |
| R1-C: `SafeCalculator` (formato no-cero pequeño `≈ 1.000e-05`), normalización compacta (`miapp` -> `Mi App`), 50 consultas p95 `< 100 ms` sobre 222 apps, ajustes del sistema allowlist | JVM Unit + API 35 UI | **PASS** | Verificado en `L04OrganizerSearchGesturesTest` y `LauncherFoundationInstrumentedTest` |
| R1-D: 3 gestos configurables (Arriba, Derecha, Izquierda) + Restablecer + `pointerInput` keyed en `gestures` (actualización sin reinicio) | API 35 + captura nativa | **PASS** | `api35-l04-r1-control-gestures.png` |
| R1-E: API 35 Instrumented UI | `launcher_d_api35` (API 35) | **PASS** | `4/4` PASS (`0` fallos, `0` omitidos) |
| R1-E: Lint estricto + R8 + Stable unsigned (`2829e61d...`) | Gradle | **PASS** | `0` errores |
| R1-E: Regresión R8 Moto G20 sobre APK L04-R1 (`39091e56...`) | Moto G20 físico | **PASS** | `INSTALL=Success`, `772 ms` mediana (`<= 800 ms`), `79.55 MiB` -> `45.38 MiB` PSS post-reposo, `com.motorola.launcher3` intacto |
| Gate L05 / L06 / L07 (diferidos) | — | **DEFERRED** | L05 widgets/OS dialogs API 35; L06 D·Assist; L07 D·Motion/deadline real |
