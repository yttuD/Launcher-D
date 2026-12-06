# L01 — Requirements-to-Architecture & Test Traceability (`specs/001-architecture/requirements-traceability.md`)

| Req ID | Module | Architectural Component | Verification / Test Gate | Target Lot |
|---|---|---|---|---|
| FR-01 | D·Home | `home` + `RoleManager.ROLE_HOME` | Role set/return/recovery + 3-page swipe without edge-back conflict | L01 Spike / L03 |
| FR-02 | D·Organizer | `organizer` + Room `categories`/`app_assignments` | Unit/DB tests: manual override survives package update & reclassification | L04 |
| FR-03 | D·Search | `search` (local index + bounded math parser) | Incremental latency, accent/typo normalization, zero keystroke network calls | L04 |
| FR-04 | D·Assist | `optional/assist` | Physical check of ChatGPT official handoff; never silent regular chat | L06 / G35 |
| FR-05 | D·Control | `optional/control` | Battery/RAM/storage/thermal read-only display; no task killers or polling | L06 |
| FR-06 | D·Feed | `optional/feed` | Public RSS/Atom bounded cache + official Discover handoff; no Lawnfeed | L06 |
| FR-07 | D·Pulse | `optional/pulse` (`NotificationListenerService`) | Opt-in/revoke, grouped summary dedup, synthetic notifications only | L06 |
| FR-08 | D·Motion | `motion` (`PowerManager` / `ThermalStatus`) | Eco/Balanced/Ultra + reduced-motion + battery-saver degradation | L07 |
| FR-09 | D·Studio | `studio` (`ThemeTokens` + DataStore) | Presets, icon packs, grid, export/import within memory budget | L05 |
| FR-10 | D·Widgets | `widgets` (`AppWidgetHost` + `ADR-0003`) | Bind allow/deny, `ConfigureActivity`, `updateAppWidgetOptions`, resize, remove, recreate | L01 Spike / L05 |
| FR-11 | D·Vault | `vault` (`ADR-0002` JSON + checksum) | Corrupt import rejection, atomic rollback, upgrade preservation | L08 |
| FR-12 | D·Update | `optional/update` (`PackageInstaller`) | Pin package ID + signing cert SHA-256 + release checksum; fail closed | L08 |
| NFR-01 | Cost | Zero-cost ledger (`security-privacy.md`) | Dependency & license audit every PR ($0 mandatory) | All Lots |
| NFR-02 | Privacy | Offline core + permission matrix | Zero telemetry, zero secrets/PII in repo or logs | All Lots |
| NFR-03 | Performance | `benchmark-protocol.md` + G20/G35 gates | G20 PSS `<= 150 MiB`, cold `<= 800 ms`; G35 120 Hz matched stock | L01 / L07 / L09 |
| NFR-04 | Safety | Stock HOME preserved + atomic rollback | Process death, reboot, uninstall recovery | All Lots |
