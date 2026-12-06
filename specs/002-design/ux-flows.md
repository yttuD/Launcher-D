# L02 — UX Flows & Interactive Prototype Coverage (`specs/002-design/ux-flows.md`)

- **Interactive Prototype:** `design/launcher-d/prototype/index.html` (100% offline, zero CDN, synthetic fixture data explicitly labeled; not production Android).

## Spatial Navigation Model
- **Center (`D·Home`):** Modular clock, `D·Search` bar (incremental local filter + bounded arithmetic), `D·Assist` concept card (explicitly labeled *Concepto / No verificado*, manual handoff), `D·Pulse` recent activity with privacy-hidden default, favorites dock with active count badges.
- **Swipe Right -> Left Page (`D·Feed`):** Public RSS/Atom reader in Orca styling (zero launcher-added ads) + explicit "Abrir Google Discover oficial" handoff; offline/empty/error states supported.
- **Swipe Left -> Right Page (`D·Control`):** Synthetic read-only battery/RAM/storage/display cards + `D·Vault` (JSON v1 export/import/rollback) + `D·Update` (Stable/Experimental SHA-256 verification).
- **Swipe Up / Drawer Button (`D·Organizer`):** Categorized app drawer with distinct color + icon chips (*Todas*, *Comunicación*, *Productividad*, *Utilidades*), manual precedence preserved across updates.
- **System Safety:** Respects Android edge-back gesture insets; onboarding always offers immediate "Omitir" (skip-to-default).
