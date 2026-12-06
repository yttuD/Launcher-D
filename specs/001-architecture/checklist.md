# L01 — Architecture & Security Checklist (`specs/001-architecture/checklist.md`)

- [x] Official Gradle 8.11.1 wrapper JAR verified (`2db75c40782f5e8ba1fc278a5574bab070adccb2d21ca5a6e5ed840888448046`) and `distributionSha256Sum` pinned in both L01 spikes.
- [x] PR #1 merge withheld per Judge rule after detecting older wrapper JAR (`381dff8a...`) in `spikes/l00-r1-compose/`.
- [x] Zero paid dependencies, zero ads, zero telemetry, zero private APIs, zero Moto G35 touches.
- [x] Equivalent Compose R8 (`1.43 MiB`) and Views R8 (`0.09 MiB`) shells built with off-UI-thread `LauncherApps` + `Callback`, launch error handling, `AppWidgetHost` + synthetic `ConfigureActivity` + `updateAppWidgetOptions` + orphan ID cleanup.
- [x] Physical Moto G20 matched comparison executed (Compose R8: `41.49 MiB` PSS @ 120s, `344 ms` median cold, `97.72%` on-time over 439 frames; Views R8: `36.28 MiB` PSS @ 120s, `348 ms` median cold; Motorola stock preserved intact).
- [x] `ADR-0001-foundation-and-ui-stack.md` updated with measured Moto G20 data.
- [x] Separate Worker, Tester, Verifier passes completed under `handoff/l01/` and PR #2 opened without merge.
