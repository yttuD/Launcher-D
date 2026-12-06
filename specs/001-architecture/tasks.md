# L01 — Task Register (`specs/001-architecture/tasks.md`)

| ID | Task | Deliverable / Evidence | Status |
|---|---|---|---|
| A01 | Verify PR #1 wrapper provenance, branch `architecture/l01-foundation` | Official Gradle 8.11.1 wrapper SHA-256 verified (`2db75c40...`); PR #1 merge withheld (`BLOCKED`) due to older wrapper JAR (`381dff8a...`) | `PASS` (PR #1 merge `BLOCKED` per Judge rule) |
| A02 | ADR-0001..0003 & pinned stack/license/dependency rules | `docs/adr/ADR-0001..0003`, `specs/001-architecture/research.md` | `PASS` |
| A03 | Architecture boundaries, flows, permissions & traceability | `architecture.md`, `requirements-traceability.md`, `checklist.md` | `PASS` |
| A04 | Matched Moto G20 benchmark harness (Stock vs Compose R8 vs Views R8) | `benchmark-protocol.md`, `benchmark-results.md`, `evidence/a04-moto-g20-benchmark.txt` | `PASS` |
| A05 | Physical Moto G20 memory (`<=150 MiB` PSS) & launch (`<=800 ms`) gate | Compose R8: `41.49 MiB` PSS @ 120s, `344 ms` median cold, `97.72%` on-time (439 frames) | `PASS` |
| A06 | Functional spikes (HOME, LauncherApps, AppWidgetHost + ConfigureActivity) | `spikes/l01-compose-shell/`, `spikes/l01-views-shell/` | `PASS` |
| A07 | Provisional Orca token architecture, threat model & zero-cost ledger | `security-privacy.md`, `architecture.md` | `PASS` |
| A08 | Separate Worker/Tester/Verifier passes + PR #2 against `main` | `handoff/l01/*`, PR #2 | `PASS` |
