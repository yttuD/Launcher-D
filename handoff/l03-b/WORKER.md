# Handoff — WORKER (L03-B-R1)

- **Lote:** `L03-B-R1` (REWORK sobre PR #5)
- **Rama:** `feature/l03-b-functional-home`
- **B0 Checkpoint SHA:** `2398f28282592b48bf297571601d9ae6a56a2eac`
- **B1 + Evidence SHA:** `47fb08efa3b39b470addd29603a2cc14662f7517`
- **Coste acumulado:** `$0`

## Cambios implementados

### Compuerta B0 (F01–F04) — Commit `2398f28282592b48bf297571601d9ae6a56a2eac`
- **F01 (`AtomicStateStore.kt`):** `loadSync()` verifica `FutureSchema` e `IoFailure` en ambos archivos (`primary` y `backup`) antes de devolver `Loaded`; lectura acotada por stream (`readBoundedBytes <= 64 KiB`); `validateState()` ejecutado en lectura y escritura sin normalización silenciosa de campos malformados.
- **F02 (`WidgetTransactionCoordinator.kt`, `LauncherApp.kt`, `MainActivity.kt`):** Coordinador de widgets a nivel de proceso con token monotónico (`txToken`), buffer de comandos UI ante rotación, exclusión mutua estricta en `startBind`/`resizeHosted`/`removeHosted`, y prohibición de borrar `newId` antes de limpieza durable.
- **F03 (`LauncherFoundationInstrumentedTest.kt`):** Pruebas instrumentadas ampliadas en emulador API 35 verificando `storeReady == true`, `appWidgetIds.size == 0` y fling horizontal real Home -> Control -> Back.
- **F04 (`app/build.gradle.kts`, `app/gradle.lockfile`, `specs/004-functional-home/evidence/b0-sbom.json`):** 7 configuraciones bloqueadas verificadas sin `--write-locks`, SBOM de 82 dependencias resueltas y consulta gratuita a OSV.dev (`QUERIED_OK`, `0` hallazgos).

### Escritorio Funcional B1 (F05–F06) — Commit `47fb08efa3b39b470addd29603a2cc14662f7517`
- **Iconos reales (`AppIndexRepository.kt`):** Caché `LruCache<String, Bitmap>` acotada a `<= 8 MiB`, decodificación fuera del hilo UI (`getBadgedIcon`, `maxPx = 96`), clave `stableKey@densityDpi`, invalidación en cambios de paquetes y fallback local.
- **Páginas de escritorio reales y esquema v3 (`AtomicStateStore.kt`, `LauncherRoot.kt`):** `DesktopPage(id, title, apps)` con IDs estables, migración v0/v1/v2 -> v3, colocación de apps sin colisiones, alta/reorden/eliminación de páginas con confirmación explícita si la página no está vacía, reordenamiento de favoritos (`↑`/`↓`) y eliminación de apps no disponibles.
- **UX de edición y navegación (`LauncherRoot.kt`, `MainActivity.kt`):** Modo edición solo se cierra si el guardado durable tiene éxito; borrador preservado ante rotación (`rememberSaveable`); banner de estado/error visible fuera de Lab (incluido Stable); Back cierra Edición -> Cajón -> vuelve a Home; `onNewIntent` resetea a D·Home central.
