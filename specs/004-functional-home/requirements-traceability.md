# L03-B — Requirements Traceability (`specs/004-functional-home/requirements-traceability.md`)

| Req | L03-B Status | Evidence |
|---|---|---|
| FR-01 (D·Home) | **Functional Core Implemented** | Orca clock/date, Feed↔Home(1..4)↔Control pager, Favorites Dock, Edit Mode, Back->Home, swipe-up Drawer |
| FR-02..09, 11, 12 | **Placeholders / Deferred** | Explicit `D·Search (L04)`, `D·Feed (L06)`, `D·Control (L06)` placeholders |
| FR-10 (D·Widgets) | **Retained & Hardened** | `WidgetReconciler`, `MainActivity` durable widget host, experimental-only synthetic provider |
| NFR-01 (Cost) | **Enforced ($0)** | Zero paid deps, Apache-2.0 AndroidX, `gradle/verification-metadata.xml`, `app/gradle.lockfile` |
| NFR-02 (Privacy) | **Enforced** | Zero network/sensitive permissions, zero telemetry, sanitized repo |
| NFR-03 (Performance) | **Measured on Moto G20 R8** | `benchmark-results.md` |
| NFR-04 (Safety) | **Verified** | 15/15 JUnit (v1->v2 migration, IO fail-closed, rollback, favorites bounds), stock HOME intact |
| NFR-05 (UX/A11y) | **Enforced** | Orca D16 tokens, Spanish-first semantics, `>= 48dp` targets, `FlowRow`/scroll 200% |
