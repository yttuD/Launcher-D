# L03-B — Functional Orca D·Home Specification (`specs/004-functional-home/spec.md`)

- **Status:** `IN_PROGRESS` (L03-B Functional Home; L04 remains blocked until ChatGPT Judge approval)
- **Authority:** `coordination/JUDGE_L03_A_R3_20261207.md`, `coordination/L03_B_FUNCTIONAL_HOME_TASKS.md`
- **B0 Checkpoint Commit SHA:** `d9fdc15b325cc200c6834805f697a1e9d088f93f`
- **Scope Implemented (B1):**
  - Clean ordinary Orca Home UI: live reactive clock & Spanish date (`ACTION_TIME_TICK`), explicit `D·Search (pendiente L04)` pill, clean modular widget slot, **Favorites Dock** (up to 8 apps, stable `userSerial:pkg/cls` keys, zero duplicates, unavailable app badge without silent loss), atomic **Edit Mode** (long-press or accessible **"Editar"** button: add/remove favorites, add/remove `0..3` optional extra desktop pages, atomic Guardar/Cancelar).
  - Experimental diagnostic controls (`Rol HOME`, `Ajustes HOME`, `Widget`, `Tamaño`, `Quitar`) cleanly isolated inside an explicit **"Lab"** toggle (`BuildConfig.IS_EXPERIMENTAL == true` only; absent in `Stable`).
  - Atomic schema v2 persistence with automatic **v0/v1 -> v2 migration** (`AtomicStateStore.kt`).
- **Out of Scope (Explicitly Deferred):** Smart categories/search/gestures (L04), full widget picker/stack/D·Studio (L05), real Feed/Control/Assist/Pulse (L06), long battery/stock comparison (L07), Moto G35 (L09).
