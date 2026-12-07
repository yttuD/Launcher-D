# L03-B — Execution Plan (`specs/004-functional-home/plan.md`)

1. **B00:** Verify PR #4 exact head (`9087ae67...`), merge into `main`, create `feature/l03-b-functional-home`.
2. **B0 (Mandatory Entry Gate):** Harden `AtomicStateStore` (`IoFailure` fail-closed, strict state invariants), run 13/13 JUnit + strict lint, commit separate B0 checkpoint (`d9fdc15b...`).
3. **B1 (Functional Orca D·Home):** Upgrade `AtomicStateStore` to schema v2 (`favorites`, `extraDesktopPages` + v1->v2 migration), build clean Orca D·Home with Favorites Dock, Edit Mode (Guardar/Cancelar), optional extra pages, and isolated Experimental Lab toggle.
4. **B2 (QA & Moto G20 Benchmark):** Run 15/15 JUnit unit tests, strict lint, R8 Experimental & Stable unsigned builds, and physical Moto G20 R8 benchmark (5x cold, 30s PSS, swipe `gfxinfo`, stock Motorola HOME intact).
5. **B3 (Delivery):** Author `specs/004-functional-home/*`, separate Worker/Tester/Verifier handoffs under `handoff/l03-b/`, verify mechanically, push `feature/l03-b-functional-home`, and open PR #5 without merging.
