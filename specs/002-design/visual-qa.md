# L02 — Visual QA Walkthrough (`specs/002-design/visual-qa.md`)

- **Prototype Audited:** `design/launcher-d/prototype/index.html` (offline static HTML/CSS/JS, zero external requests).
- **Viewports Checked:**
  1. `360×800` (Moto G20 logical portrait viewport)
  2. `412×915` (Moto G35 provisional portrait viewport)
- **Checks Performed:**
  - **Overflow:** Zero horizontal overflow on both viewports and at large font scale (`Texto: Grande`).
  - **Contrast:** All Orca, Obsidian, and Titanium text/surface pairs exceed WCAG AA (`>= 4.5:1`); Orca primary pairs exceed AAA (`>= 7.0:1`).
  - **Touch Targets:** All primary controls (`btn`, `search-bar`, `nav-btn`, `app-tile`) verified `>= 48px`.
  - **Keyboard Focus:** Tab navigation exposes high-contrast `2px solid var(--accent)` focus rings on all interactive elements.
  - **Reduced Motion:** Toggling `Motion: Eco (Reducido)` sets `--dur: 0ms` immediately.
  - **Honest Labeling:** Banner explicitly states `PROTOTIPO L02 · DATOS SINTÉTICOS · NO ES ANDROID REAL`; `D·Assist` labeled `Concepto (No verificado)`.
