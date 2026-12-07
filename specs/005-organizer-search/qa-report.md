# QA Report — Launcher-D L04-R2

- **PR:** `#6` (abierto, sin merge, sin L05) | **Rama:** `feature/l04-organizer-search` | **Coste:** `$0` | **Moto G35:** No tocado

| Etapa / Caso | Dispositivo / Entorno | Estado | Detalle |
| --- | --- | --- | --- |
| R2-A: Clave de trabajo por generación (`$gen:$cacheKey`) + finalización atómica en `AppIndexRepository`; guard `<= 64 KiB` en escritura | JVM Unit (`experimentalDebug` + `stableDebug`, sin `--write-locks`) | **PASS** | `33/33` por variante (`66` ejecuciones, `0` fallos) |
| R2-B: D·Organizer con punto de color + glifo visual real, renombrar/editar color/icono, selector explícito de destino | Código (`LauncherRoot.kt`) + JVM Unit | **PASS** | Verificado en `L04OrganizerSearchGesturesTest` y compilación/lint |
| R2-C: Búsqueda preindexada fuera del hilo principal (`Dispatchers.Default`, cancelable latest-query-wins) + arbitraje real de gestos horizontales/verticales | JVM Unit + API 35 UI | **PASS** | `gesturesConfigureReassignAndResetInControl` PASS en API 35 |
| R2-D: API 35 Instrumented UI | `launcher_d_api35` (API 35) | **PASS** | `5/5` PASS (`0` fallos, `0` omitidos); intento anterior de `input text 12*4` en `BasicTextField` falló vía UIAutomator y se documenta honestamente |
| R2-D: Capturas verificadas con `mCurrentFocus=dev.launcherd` | API 35 | **PASS** | `api35-l04-r2-control-gestures.png` (3 gestos reales) y `api35-l04-r2-home-nav.png`; retirada captura errónea del stock de R1 |
| R2-D: Regresión R8 Moto G20 sobre APK L04-R2 (`19ec4994...`) | Moto G20 físico | **PASS** | `INSTALL=Success`, 1.º `2833 ms`, **mediana 5 posteriores `417 ms`** (`<= 800 ms`), `54.75 MiB` -> `64.42 MiB` PSS, `com.motorola.launcher3` intacto |
| R2-E: Lint estricto + R8 + Stable unsigned (`f6600c17...`) | Gradle | **PASS** | `0` errores |
| Gates diferidos (L05 / L06 / L07) | — | **DEFERRED** | L05 widgets/OS dialogs API 35; L06 D·Assist; L07 D·Motion/deadline real |
