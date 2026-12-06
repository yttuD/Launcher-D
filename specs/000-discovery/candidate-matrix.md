# T02 — Android Architecture & Feature Fit Audit

- **Date:** 2026-12-06
- **Scope:** Evaluation of all 7 candidates against Launcher-D requirements FR-01 through FR-12 and NFR-01 through NFR-06 (`specs/000-discovery/spec.md`).
- **Status:** `PASS`

## Feature Fit Matrix (FR-01 to FR-12)

| Requirement | Lawnchair | Neo Launcher | openLauncher | GraceLauncher | Kvaesitso | Olauncher | Independent Kotlin |
|---|---|---|---|---|---|---|---|
| **FR-01 D·Home** (Modular dashboard + lateral pages: left D·Feed, right D·Control, up drawer) | Partial (classic AOSP grid + left feed; right custom page requires heavy AOSP refactor) | Partial (classic grid + left feed; heavy AOSP codebase) | Poor (Niagara single-list paradigm; no multi-page desktop) | Poor (single-list + favorites; no multi-page dashboard) | Partial (search-first + vertical widget feed; not lateral multi-page) | Poor (text-only single screen) | **High** (designed natively for HorizontalPager: D·Feed / D·Home / D·Control + vertical drawer) |
| **FR-02 D·Organizer** (Categorized drawer, custom color/icon folders, manual precedence) | Partial (tabs/folders, AOSP model rigid) | Good (categories/tabs exist in Omega/Neo) | Poor (A-Z rail list only) | Partial (basic folders) | Good (tags/filters, search-centric) | None (flat text list) | **High** (clean Room DB with manual-precedence invariants) |
| **FR-03 D·Search** (Local incremental + arithmetic + explicit external Google/ChatGPT) | Partial (app search + web) | Partial (app search) | Good (ranked fuzzy search) | Basic | **Excellent** (best-in-class local search + calculator) | Basic | **High** (clean local index + bounded math parser + explicit external intents) |
| **FR-04 D·Assist** (Optional ChatGPT temporary-chat widget/handoff) | Custom work | Custom work | Custom work | Custom work | Custom work | None | **High** (first-party module) |
| **FR-05 D·Control** (Right page + resizable widget: battery/RAM/storage/thermal) | Custom work | Custom work | Custom work | Custom work | Custom work | None | **High** (first-party Compose page + widget) |
| **FR-06 D·Feed** (Left news page: Discover/RSS) | Partial (Lawnfeed AIDL client; unlicensed repo) | Partial (AIDL feed bridge) | None | None | None | None | **High** (clean RSS/Atom reader + optional official Discover handoff) |
| **FR-07 D·Pulse** (NotificationListener counts/previews/exclusions) | Partial (dots only) | Partial (dots/badges) | Basic | Partial (home notifications) | Partial (badges) | None | **High** (event-driven `NotificationListenerService` with privacy defaults) |
| **FR-08 D·Motion** (Eco/Balanced/Ultra, thermal/battery-saver aware) | Low (legacy AOSP animations) | Low (legacy AOSP animations) | Medium (Compose) | Medium (Compose) | Medium (Compose) | N/A | **High** (Compose Motion + `PowerManager` / `ThermalStatus` hooks) |
| **FR-09 D·Studio** (Themes, icon packs, typography, grid, Orca/Obsidian/Titanium) | Good (icon packs, grid) | Good (icon packs, themes) | Partial | Good (icon designer, fonts) | Good (themes, icon packs) | Minimal | **High** (token-based Compose theme engine) |
| **FR-10 D·Widgets** (Native `AppWidgetHost` + own modules, resize, stack) | Good (AOSP AppWidgetHost; no native stack) | Good (AOSP AppWidgetHost) | Limited | Partial (home/popup widgets) | Good (widget feed) | None | **High** (standard Android `AppWidgetHost` + Compose stack container) |
| **FR-11 D·Vault** (Onboarding, versioned JSON backup/import/rollback) | Partial (DB backup) | Partial | Partial | Partial | Good (backup/restore) | Basic | **High** (versioned kotlinx.serialization schema + atomic rollback) |
| **FR-12 D·Update** (Signed GitHub Releases check/download/verify) | Custom work | Custom work | Custom work | Custom work | Custom work | None | **High** (first-party SHA-256 + signing cert verification) |

## Architectural Risk Register

| Candidate | Key Architectural Risks |
|---|---|
| **Lawnchair / AOSP Launcher3** | **Very High maintenance burden:** Massive AOSP Java codebase (`hidden-api`, `quickstep`, `wmshell`, `Android.bp`, `protos`, submodules). Requires `compileSdk 37` and AOSP-specific build tooling. Adding Launcher-D's custom lateral pages (D·Control/D·Feed), D·Studio token engine, and widget stacking requires fighting AOSP Launcher3's deeply coupled `Workspace`/`PagedView` Java internals. |
| **Neo Launcher** | **Very High maintenance burden:** Same AOSP Launcher3/Omega complexity + `compileSdk 37.1` + GPL-3.0 copyleft + mixed legacy Java/Kotlin/Dagger. |
| **Kvaesitso** | **Paradigm mismatch + bleeding-edge deps:** Search-first vertical paradigm conflicts with Launcher-D's modular desktop + lateral pages. Uses `compileSdk 37.2`, AGP `9.4.1`, Kotlin `2.4.21`, and Compose `1.14.0-alpha01` (high build fragility). |
| **openLauncher** | **Paradigm mismatch:** Niagara-style single vertical list with alphabet rail; no multi-page desktop, no AppWidget grid/stacking. Requires `compileSdk 37`. |
| **GraceLauncher** | **Paradigm mismatch:** Single-list + favorites + custom clock; lacks multi-page modular desktop and lateral pages. Requires `compileSdk 37`. |
| **Olauncher** | **Too minimal:** XML View-based text-only launcher. Adopting it would mean rewriting >95% of the app while inheriting GPL-3.0. |
| **Independent Kotlin Base** | **Initial scaffolding effort:** Must implement `AppWidgetHost` lifecycle, `LauncherApps` package/shortcut queries, icon-pack loader, and drag-and-drop grid from scratch. Mitigated by standard Jetpack Compose + AndroidX APIs, full control over `minSdk`/`compileSdk` (compatible with local SDK 34-36 and G20 API 30), and zero inherited technical debt. |
