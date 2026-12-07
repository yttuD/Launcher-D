# QA Report — Launcher-D L04

- **Base PR #5 Merge SHA:** `b4ef0b12e28e8afcfa2c01aaec68c85fd14bebbf`
- **Rama:** `feature/l04-organizer-search` | **Coste:** `$0` | **Moto G35:** No tocado

| Etapa / Caso | Dispositivo / Entorno | Estado | Detalle |
| --- | --- | --- | --- |
| L04-A: Esquema v4, migración v0–v3, cola de iconos acotada | JVM Unit (`experimentalDebug` + `stableDebug`, sin `--write-locks`) | **PASS** | `32/32` por variante (`64` ejecuciones, `0` fallos) |
| L04-B: D·Organizer (categorías, override manual, delete -> `Sin clasificar`) | JVM Unit + API 35 UI | **PASS** | Verificado en `L04OrganizerSearchGesturesTest` y `LauncherFoundationInstrumentedTest` |
| L04-C: D·Search (NFKD, fuzzy, >=222 apps, SafeCalculator + negativos) | JVM Unit + API 35 UI | **PASS** | Precedencia, `/0`, `1 2`, profundidad, magnitud e inyección rechazados |
| L04-D: Gestos configurables en D·Control | JVM Unit + compilación | **PASS** | Persistencia v4 y dispatch en `LauncherRoot` |
| L04-E: API 35 Instrumented UI | `launcher_d_api35` (API 35) | **PASS** | `4/4` PASS (`0` fallos, `0` omitidos) |
| L04-E: Lint estricto + R8 + Stable unsigned | Gradle | **PASS** | `lintExperimentalDebug`, `lintStableRelease`, `assembleStableRelease` unsigned |
| L04-E: Regresión R8 Moto G20 | Moto G20 físico | **PASS** | `465 ms` mediana, `44.02 MiB` -> `51.69 MiB` PSS, `94.62%` non-jank (`p95 = 16 ms`), stock HOME intacto |
| Gate L05 (diferido): Diálogos OS HOME/widget en API 35 | API 35 | **DEFERRED_L05** | Registrado como gate explícito de L05 |
