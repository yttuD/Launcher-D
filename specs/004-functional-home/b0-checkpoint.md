# Checkpoint B0 — L03-B-R1 Hardening Gate

- **Fecha UTC:** 2026-12-07
- **Rama:** `feature/l03-b-functional-home`
- **Estado B0:** `PASS` (todas las compuertas F01–F04 verificadas con evidencia fresca)

## 1. F01 — Persistencia Atómica Fail-Closed (`AtomicStateStore`)
- `loadSync()` ahora verifica `FutureSchema` e `IoFailure` en **ambos** archivos (`primary` y `backup`) antes de devolver `Loaded`, igualando la semántica de `mutateSync()`.
- Lectura acotada por flujo real (`readBoundedBytes` <= 64 KiB) antes de asignar memoria.
- `validateState()` se ejecuta tanto en lectura como en escritura: valida `schemaVersion`, `themeId` permitido, IDs de widget positivos o `-1`, invariantes bidireccionales de `pendingWidgetId`/`pendingPhase`/`pendingProvider`, formato/longitud de claves de favoritos y límites de páginas.
- `parseAndVerify()` rechaza campos v2 malformados (sin normalización silenciosa) y cae a respaldo válido o estado por defecto solo ante corrupción, nunca ante error de I/O o esquema futuro.
- **Pruebas unitarias ejecutadas (`AtomicStateStoreTest`):** 14/14 PASS (incluyendo `backupIoFailureWithValidPrimaryStillFailsClosed`, `checksumValidMalformedV2FieldsAreRejectedNotNormalized`, `invalidPendingIdWithNonePhaseOrEmptyProviderRejected`, `invalidFavoriteKeyFormatRejected`, `atomicWriteFailurePreservesPreviousDurableState`).

## 2. F02 — Coordinador de Widgets a Nivel de Proceso (`WidgetTransactionCoordinator`)
- Coordinador único en `LauncherApp` (`WidgetTransactionCoordinator`) que serializa `loadAndReconcileSync`, `startBindSync`, `onBindResultSync`, `onConfigResultSync`, `resizeHostedSync` y `removeHostedSync` contra el estado durable actual.
- Token monotónico `txToken` que descarta callbacks obsoletos sin cancelar una transacción activa posterior.
- Buffer de comandos UI (`WidgetUiCommand`) ante detach/reattach de `MainActivity` (rotación).
- Exclusión mutua estricta: `resizeHosted` y `removeHosted` se rechazan mientras existe una transacción de widget en curso.
- Ante fallo de commit durable, nunca se elimina `newId` antes de una limpieza durable exitosa.
- **Pruebas unitarias ejecutadas (`WidgetTransactionCoordinatorTest`):** 4/4 PASS.

## 3. F03 — Evidencia Nativa Android API 35 (`launcher_d_api35`)
- **Comando:** `$env:ANDROID_SERIAL="emulator-5554"; .\gradlew.bat connectedExperimentalDebugAndroidTest`
- **Resultado:** `2/2 PASSED (0 skipped, 0 failed)` en `launcher_d_api35(AVD) - 15`:
  - `launchesHomeNavigatesPagesOpensDrawerAndBackReturnsHome`: PASS (Home -> Control -> Back -> Drawer -> Back -> `recreate()`).
  - `startupReconciliationLeavesZeroLeakedWidgetIdsAndStoreReady`: PASS (`storeReady == true`, `appWidgetIds.size == 0`, fling horizontal real Home -> Control -> Back).
- **Nota honesta:** Diálogos interactivos del sistema para concesión de rol HOME y bind/config de widgets en dispositivo físico Moto G20 ya fueron aceptados en L03-A-R2; en el emulador API 35 los flujos del sistema no automatizables por UIAutomator no se inflan a PASS.

## 4. F04 — Supply Chain, Lockfiles, Lint y Canal Stable
- **Lockfiles (`app/gradle.lockfile`):** 7 configuraciones bloqueadas (`experimentalReleaseRuntimeClasspath`, `experimentalDebugRuntimeClasspath`, `stableReleaseRuntimeClasspath`, `stableDebugRuntimeClasspath`, `experimentalDebugUnitTestRuntimeClasspath`, `stableDebugUnitTestRuntimeClasspath`, `experimentalDebugAndroidTestRuntimeClasspath`), verificadas en ejecución limpia SIN `--write-locks`.
- **SBOM y revisión de vulnerabilidades (`specs/004-functional-home/evidence/b0-sbom.json`):** 82 dependencias resueltas (directas + transitivas), consultadas contra `https://api.osv.dev/v1/querybatch` ($0) con resultado `QUERIED_OK`, `0` hallazgos.
- **Lint estricto (`abortOnError = true`, `checkReleaseBuilds = true`):** `lintExperimentalDebug` y `lintStableRelease` PASS.
- **Canal Stable:** `signingConfig = null` (APK sin firmar), `IS_EXPERIMENTAL = false`, sin controles ni proveedores de laboratorio.
