# L02-R3 — Executable Real Browser QA & Visual Verification (`specs/002-design/visual-qa.md`)

- **Official Brand:** Orca (`APPROVED` per `coordination/BRAND_DECISION_D16.md`).
- **Browser QA Suite (Real CDP Runtime, $0):** `node design/launcher-d/qa/run-browser-qa.mjs` (Node.js `v22.23.4` + local Microsoft Edge via Chrome DevTools Protocol `Emulation.setDeviceMetricsOverride`, `Page.captureScreenshot`, `Input.dispatchTouchEvent`, `Input.dispatchKeyEvent`).
  - **Result:** **13/13 `PASS`** (`specs/002-design/evidence/r3-browser-qa.json`).
  - **Assertions Verified Live in Browser:**
    - Exact CSS viewports (`360×800` & `412×915`, `dpr=1`) matching exact PNG IHDR pixel dimensions (`360×800` & `412×915`).
    - Zero horizontal overflow (`rootScrollW <= rootClientW + 1`) across all 11 captured states, including 200% text scaling (`clockFont` ratio `>= 1.9x`).
    - Reachability of rightmost controls (`Cámara` favorite and `Studio` nav `right <= viewportWidth`).
    - Runtime CDP touch gestures: `Home -> Feed`, `Feed -> Home` (no skip), `Home -> Control`, `Control -> Home`, `Home -> Drawer` (upward swipe), with synchronized `.nav-ctl.active` state.
    - Keyboard `Tab` focus and effective reduced motion (`--dur: 0ms`).
- **Parser & Static Safety Suite (Separate):** `node design/launcher-d/qa/run-qa.mjs` -> **16/16 `PASS`** (`specs/002-design/evidence/r2-automated-qa.json`).
- **Visual Inspection:** Inspected `home-360x800-100.png`, `home-412x915-100.png`, `home-360x800-200.png`, and `widget-edit-360x800.png` — confirmed zero horizontal clipping, zero outer debug toolbar, accurate G20/G35 simulation labels, and clean layout adaptation at 200%.
- **Contact Sheet:** `design/launcher-d/screenshots/contact-sheet.html` (11 states including `widget-edit-360x800.png`).
- **Native Gates:** Moto G20/API35 interactive HOME/widget, full SBOM/locks, and stock comparison remain explicitly relocated to **L03-A** (not claimed `PASS` here).
