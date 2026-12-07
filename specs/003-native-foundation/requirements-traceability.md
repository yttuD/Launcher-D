# L03-A — Requirements Traceability (`specs/003-native-foundation/requirements-traceability.md`)

| Req | L03-A Scope | Implementation / Evidence | Deferred Lot |
|---|---|---|---|
| FR-01 (D·Home) | **In Scope (Minimal)** | `LauncherRoot.kt` 3-page `HorizontalPager`, `MainActivity.kt` separate `HOME`/`LAUNCHER` filters + `RoleManager.ROLE_HOME` | Full desktop grid L03-B |
| FR-02 (D·Organizer) | **Minimal Drawer** | `AppIndexRepository.kt` off-UI-thread `LauncherApps` + profile-aware `stableKey` | Full categories L04 |
| FR-03..09, 11, 12 | **Out of Scope (Placeholders)** | Explicit placeholders for Feed/Control; `AtomicStateStore` base only | L04–L08 |
| FR-10 (D·Widgets) | **In Scope (Minimal Host)** | `WidgetReconciler.kt`, `MainActivity.kt` durable `pendingWidgetId`, `updateAppWidgetOptions`, `app/src/experimental/` synthetic provider | Full grid/stack L05 |
| NFR-01 (Cost) | **Enforced** | `$0`, Apache-2.0 AndroidX, `app/gradle.lockfile` | All Lots |
| NFR-02 (Privacy) | **Enforced** | Offline core, zero network/sensitive permissions, zero telemetry | All Lots |
| NFR-03 (Performance) | **Measured on G20** | Physical Moto G20 R8 experimental benchmark (`benchmark-results.md`) | Extended battery L07; G35 L09 |
| NFR-04 (Safety) | **Verified** | `AtomicStateStoreTest` (corruption rollback, v0->v1 migration), `WidgetReconciliationTest`, stock HOME preserved | All Lots |
| NFR-05 (UX/A11y) | **Enforced** | Orca D16 tokens & adaptive icon, Spanish-first `contentDescription`, `>= 48dp` targets, `safeDrawingPadding()` | Full polish L03-B+ |
| NFR-06 (Compat) | **Enforced** | `minSdk 29`, `compileSdk 35`, `targetSdk 35` | G35 L09 |
