# L02 — Execution Plan (`specs/002-design/plan.md`)

1. **B01:** Merge approved PR #2 into `main` (PR #1 remains closed without merge) and create `design/l02-brand-system`.
2. **B02–B03:** Design 3 distinct brand directions, produce editable SVG assets (`design/launcher-d/brand/`), and define semantic tokens (`design/launcher-d/tokens/tokens.json`).
3. **B04–B05:** Build offline interactive HTML/CSS/JS prototype (`design/launcher-d/prototype/index.html`) and execute visual/accessibility QA across 360×800 (Moto G20) and 412×915 (Moto G35 provisional) viewports.
4. **B06:** Execute Moto G20 5-sample PSS (30 s & 120 s) + CPU measurement on `l01-compose-shell` (R8), document NFR-05/06 traceability, Room/DataStore crash-safe journal protocol, widget ID reconciliation, and dependency SBOM.
5. **B07:** Separate Worker, Tester, Verifier passes under `handoff/l02/`, push `design/l02-brand-system`, and open PR #3 against `main` without merging.
