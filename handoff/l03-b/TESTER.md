# Handoff — TESTER (L03-B-R2)

- **Lote:** `L03-B-R2`
- **B0 Checkpoint SHA:** `2398f28282592b48bf297571601d9ae6a56a2eac`
- **L03-B-R2 Evidence SHA:** `5f1c1acaea51b7960379893b4ac4eaf99f0281c4`

## Resultados reales ejecutados
- **JVM Unit (`experimentalDebug` + `stableDebug`, sin `--write-locks`):** `28/28` PASS por variante (`56` ejecuciones, `0` fallos). Incluye `saveLayoutSurvivesActivityRecreationAndSubsequentWidgetBind`, `invalidFavoriteKeyFormatRejected` y `explicitlyEmptyDockRoundTripsWithoutAutoRefill`.
- **Android Instrumented (`launcher_d_api35`, API 35):** `3/3` PASS (`0` fallos, `0` omitidos). Incluye `editModeSaveEmptyDockAndAddPageSurviveActivityRecreation` (UI real: Editar -> + Página -> Guardar -> `Dock vacío` -> `scenario.recreate()` en el mismo proceso -> conserva `dockConfigured=true`, `0` favoritos y `1` página extra).
- **Lint estricto (`experimentalDebug` + `stableRelease`):** PASS.
- **Release R8 APKs:** `experimentalRelease` (`f32c14d4...`) y `stableRelease` unsigned (`ff335790...`) PASS.
- **Capturas nativas reales (API 35, verificadas visualmente):** cero truncamiento de `Guardar` en `api35-02-edit-mode.png` y cero truncamiento de `Editar` / `Control` a 200% en `api35-04-font-200.png`.
- **Limitaciones honestas (`NOT_RUN`):** diálogos OS interactivos HOME/Widget en emulador API 35 no automatizados; regresión R8 en Moto G20 no re-ejecutada en R2 por desconexión mDNS (histórico L03-B y R1 preservado en `benchmark-results.md`).
