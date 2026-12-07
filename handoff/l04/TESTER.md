# Handoff — TESTER (L04-R2)

- **Lote:** `L04-R2` | **L04-R2 Evidence SHA:** `6ec5192e323b5b8e22800e29b51d5df850c6448f`

## Resultados reales ejecutados
- **JVM Unit (`experimentalDebug` + `stableDebug`, sin `--write-locks`):** `33/33` PASS por variante (`66` ejecuciones, `0` fallos).
- **Android Instrumented (`launcher_d_api35`, API 35):** `5/5` PASS (`0` fallos, `0` omitidos), incluyendo `gesturesConfigureReassignAndResetInControl` (interacción real en `D·Control`: `Gesto arriba Buscar` -> `Arriba: OPEN_SEARCH` -> `Restablecer` -> `Arriba: OPEN_DRAWER`). Nota honesta: el intento previo de inyectar texto en Compose `BasicTextField` vía UIAutomator (`input text 12*4`) falló en 3 intentos y queda documentado.
- **Capturas nativas verificadas (`mCurrentFocus=dev.launcherd.experimental.debug/dev.launcherd.MainActivity`):**
  - `specs/005-organizer-search/evidence/screenshots/api35-l04-r2-control-gestures.png` (3 gestos reales en `D·Control`, inspeccionada visualmente)
  - `specs/005-organizer-search/evidence/screenshots/api35-l04-r2-home-nav.png` (D·Home con 5 botones de navegación sin truncar)
  - Retirada la captura errónea del launcher stock de R1 (`api35-l04-r1-control-gestures.png`).
- **Moto G20 físico — Regresión R8 FRESCA sobre APK L04-R2 (`19ec49948a28a455f2955e988ec5949c155afd4e9a36de321bb4328a0a7a1778`):**
  - `INSTALL=Performing Streamed Install Success`
  - 1.º arranque separado: `2833 ms`; **5 arranques process-cold posteriores:** `879, 417, 417, 479, 409 ms` -> **mediana `417 ms`** (`<= 800 ms` PASS)
  - 30s PSS: **`54.75 MiB`** (`56,061 KB`); post-5 ciclos swipe + 15s reposo: **`64.42 MiB`** (`65,965 KB`) — PASS (`<= 150 MiB`, bajo aviso `120 MiB`)
  - `gfxinfo`: `310` frames, `20` janky (`93.55%`, `p95 = 19 ms`, proxy)
  - Stock Motorola HOME verificado intacto: `com.motorola.launcher3/com.android.launcher3.CustomizationPanelLauncher`
- **Lint estricto (`experimentalDebug` + `stableRelease`) + Release R8 + Stable unsigned (`f6600c17...`):** PASS.
