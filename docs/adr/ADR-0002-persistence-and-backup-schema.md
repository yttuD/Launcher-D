# ADR-0002 — Local Persistence, State & Versioned Backup Schema (D·Vault)

- **Status:** `PROPOSED` (Pending ChatGPT Judge approval in L01)
- **Date:** 2026-12-06
- **Related Requirements:** FR-02 (D·Organizer), FR-09 (D·Studio), FR-10 (D·Widgets), FR-11 (D·Vault), NFR-02 (Privacy), NFR-04 (Safety)

## Decision
1. **Preferences & Theme Tokens:** Use **Jetpack DataStore (Preferences)** for scalar settings (active visual preset, motion profile, gesture bindings, onboarding completion, opt-in update channel).
2. **Relational Domain Data:** Use **Room (SQLite)** for structured/relational entities:
   - `categories` (id, name, iconKey, colorHex, sortOrder, isSystemDefault)
   - `app_assignments` (packageName, componentName, categoryId, manualOverride: Boolean, updatedAt) — enforces D10 invariant: `manualOverride = true` always wins over automatic classification and survives package updates.
   - `desktop_items` (id, pageIndex, itemType [APP|FOLDER|WIDGET], gridX, gridY, spanX, spanY, appWidgetId, stackGroupId)
3. **Versioned Export/Import (`D·Vault`):**
   - Format: UTF-8 JSON serialized via `kotlinx.serialization` with explicit `schemaVersion: Int` (starting at `1`) and `checksumSha256`.
   - **Strict Exclusions:** Zero credentials, notification contents, ChatGPT prompts, device identifiers, or sensitive logs.
   - **Atomic Apply & Rollback:** Import validates schema -> displays preview -> snapshots current config as `last_known_good.json` -> applies inside a single Room transaction + DataStore batch -> rolls back automatically on any error. External `appWidgetId` bindings are marked for user rebinding on new devices/installs.
