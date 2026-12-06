# L01 — System Architecture (`specs/001-architecture/architecture.md`)

## 1. Component Boundaries (Single-App Modular Package Layout)

```mermaid
flowchart TD
    UI["UI Shell (D·Home 3-Page Pager + Drawer)"]
    UI --> HOME["home (Desktop Grid & Paging)"]
    UI --> ORG["organizer (Categories & Manual Precedence)"]
    UI --> SRCH["search (Local Index + Bounded Math)"]
    UI --> WDG["widgets (AppWidgetHost + Stacker)"]
    UI --> STU["studio (Provisional Orca Token Engine)"]
    UI --> MOT["motion (Eco/Balanced/Ultra Policy)"]
    UI --> VLT["vault (Versioned JSON Backup/Rollback)"]
    UI --> OPT["Optional Modules (Isolated)"]
    OPT --> AST["optional/assist (D·Assist Handoff)"]
    OPT --> FED["optional/feed (D·Feed RSS / Discover Handoff)"]
    OPT --> CTL["optional/control (D·Control Metrics)"]
    OPT --> PLS["optional/pulse (D·Pulse NotificationListener)"]
    OPT --> UPD["optional/update (D·Update Signed GitHub Check)"]
    HOME & ORG & WDG & VLT --> DB["Room SQLite + DataStore"]
```

## 2. Core Engineering Contracts
- **HOME & `LauncherApps`:** Separate `CATEGORY_HOME` and `CATEGORY_LAUNCHER` intent filters; `LauncherApps.getActivityList` executed on bounded background dispatcher; immutable `AppEntry` DTOs (never retaining `LauncherActivityInfo` references); `LauncherApps.Callback` updates index on package add/remove/change; `try/catch` around `startMainActivity` for stale/uninstalled apps.
- **Bounded Icon Cache:** `LruCache<ComponentName, Bitmap>` capped at `<= 12 MiB` (scaled to exact icon `dp` size, never full-res decoding on UI thread), trimmed on `onTrimMemory(TRIM_MEMORY_UI_HIDDEN)`.
- **Gestures, Insets & Accessibility:** Respect Android system gesture insets (`WindowInsets.Type.systemGestures()` / `safeDrawingPadding()`) so lateral D·Feed/D·Control swipes never conflict with system edge-back; all interactive elements expose Spanish-first `contentDescription`, `>= 48dp` touch targets, and honor `Settings.Global.ANIMATOR_DURATION_SCALE` (reduced motion).
- **Provisional Orca Token Architecture (A07 — No L02 Branding):** Semantic tokens (`bgPrimary=#0A0F0A`, `surface=#1A1F1A`, `accentPrimary=#66FF00`, `accentSecondary=#22CC44`, `textPrimary=#E6FFE6`) abstracted behind a `ThemeTokens` contract; final typography, logo, and WCAG AA/AAA contrast audit deferred to L02.
- **Network Isolation:** Core launcher operates 100% offline. Only `optional/feed` and `optional/update` perform opt-in network requests.
