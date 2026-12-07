# Handoff — VERIFIER (L03-B-R1)

- **Lote:** `L03-B-R1`
- **Rama:** `feature/l03-b-functional-home`
- **PR:** `#5` (abierto, sin merge, sin avance a L04)

## Verificación independiente de hallazgos F01–F07
- **F01 (Persistencia):** Verificado en `AtomicStateStore.kt` y `AtomicStateStoreTest.kt`. `loadSync()` falla cerrado ante `IoFailure`/`FutureSchema` en primario o respaldo; lectura acotada antes de asignar; `validateState()` en lectura y escritura.
- **F02 (Widgets):** Verificado en `WidgetTransactionCoordinator.kt` (propiedad de `LauncherApp`) y `WidgetTransactionCoordinatorTest.kt`. Callbacks obsoletos descartados por `txToken`; `resize`/`remove` rechazados durante transacción; `newId` nunca borrado antes de limpieza durable.
- **F03 (Evidencia API 35):** Verificado `connectedExperimentalDebugAndroidTest` 2/2 PASS en `launcher_d_api35` (API 35) con `appWidgetIds.size == 0` y `storeReady == true`.
- **F04 (Supply Chain):** Verificado `app/gradle.lockfile` (7 configuraciones) en corrida limpia sin `--write-locks`, `specs/004-functional-home/evidence/b0-sbom.json` (82 deps, OSV.dev `QUERIED_OK`, `0` hallazgos), y lint estricto PASS.
- **F05 (D·Home funcional):** Verificados iconos reales en Dock/Cajón/Páginas con `LruCache <= 8 MiB` e invalidación en `LauncherApps.Callback`, páginas estables v3 con colocación de apps y confirmación al borrar páginas no vacías, y reorden/borrado de favoritos (incluidos no disponibles).
- **F06 (UX edición y capturas):** Verificadas visualmente las 4 capturas nativas reales en `specs/004-functional-home/evidence/screenshots/` (normal, modo edición, cajón con icono oficial Orca, 200% fuente); Back, `onNewIntent`, `rememberSaveable` y banner visible fuera de Lab verificados en código y compilación.
- **F07 (Rendimiento G20 R8):** Regresión acotada en Moto G20: `443 ms` cold median, `71.14 MiB` 30s PSS, `94.42%` non-jank (`p95 = 17 ms`).

## Sanitización de repositorio público
- Cero APKs, keystores, IPs, puertos ADB, códigos de emparejamiento, seriales de dispositivo ni datos personales en los archivos rastreados.
- Moto G35 5G sin tocar. Coste total: `$0`.
- **Dictamen Verifier:** Listo para auditoría del Juez Final (ChatGPT). Sin auto-aprobación ni merge.
