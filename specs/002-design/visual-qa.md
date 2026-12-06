# L02-R2 — Executable Visual QA & Real Screenshot Inspection (`specs/002-design/visual-qa.md`)

- **Official Brand Ratified:** Orca (`coordination/BRAND_DECISION_D16.md`)
- **Automated QA Suite:** `node design/launcher-d/qa/run-qa.mjs` (Node.js `v22.23.4`, `$0`) -> **16/16 `PASS`** (`specs/002-design/evidence/r2-automated-qa.json`), including `"1 2"` whitespace-boundary rejection, division by zero, max length/ops/depth/magnitude, injection text, and static absence of `eval`/`Function`/`innerHTML`.
- **Spatial Gestures Verified in Source:** `Feed <-> Home <-> Control` (never skipping Home), swipe up from Home -> `Drawer`, `pointercancel` handling, edge-zone (`24px`) & form-control exclusions, active navigation indicator synchronized on all transitions.

## Real Phone-Only Browser Screenshots (`design/launcher-d/screenshots/`, Zero External Toolbar)
Captured via Microsoft Edge Headless (`--headless=new --disable-gpu --force-device-scale-factor=1 --hide-scrollbars`) in `?embed=1` phone-only mode:
- `home-360x800-100.png` & `home-360x800-200.png` (Moto G20 `360×800` Sim, 100% & 200% `rem` text)
- `home-412x915-100.png` & `home-412x915-200.png` (Moto G35 `412×915` Sim, 100% & 200% `rem` text)
- `drawer-360x800.png` (distinct SVG category icons & colors), `control-360x800.png`, `studio-360x800.png`, `onboarding-360x800.png`, `vault-360x800.png`, `feed-error-360x800.png`
- Contact sheet: `design/launcher-d/screenshots/contact-sheet.html`
- **Honest Viewport Scale Note:** On Windows hosts with >100% OS display scaling, Chromium headless `--window-size` can still apply system DPI; both `360×800` and `412×915` simulation labels (`Moto G20 (360×800 Sim)` and `Moto G35 (412×915 Sim)`) are verified accurate in the inspected PNGs, with zero outer debug toolbar.
- **Native Gates Relocation:** Per `JUDGE_L02_R1_20261206.md`, native Android G20/API35 widget/HOME/SBOM/benchmark gates are explicitly relocated to **L03-A** (not claimed `PASS` here).
