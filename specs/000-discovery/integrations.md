# T06 — D·Assist & D·Feed Platform and Provider Feasibility

- **Date:** 2026-12-06
- **Status:** `PASS` (research and platform interface audit complete; physical device verification on G20/G35 marked `NOT_RUN` / `DEFERRED` per D04-A and D13)

---

## 1. D·Assist — ChatGPT Official App Integration (FR-04 / D04-A)

### Public Android Interfaces Evaluated
1. **Official ChatGPT App (`com.openai.chatgpt`) — LauncherApps Shortcuts & Deep Links:**
   - Android `LauncherApps.getShortcuts()` allows a default HOME launcher to query published static/dynamic `ShortcutInfo` items from `com.openai.chatgpt` without root or private APIs.
   - Official web/app URL for Temporary Chat: `https://chatgpt.com/?temporary-chat=true` (documented in OpenAI Help Center: https://help.openai.com/en/articles/8914046-temporary-chat-in-chatgpt).
   - **Critical caveat (unverified on physical device):** Whether the installed Android ChatGPT app intercepts `https://chatgpt.com/?temporary-chat=true` via App Links and reliably opens in verified Temporary Chat mode (vs. falling back to a browser or normal chat) **cannot be assumed without physical device testing**.
2. **Android Share Target (`ACTION_SEND`, `text/plain`):**
   - Passing text via `ACTION_SEND` does **not** guarantee Temporary Chat mode. Per D04-A, Launcher-D must **never** silently fall back to ordinary chat or claim temporary privacy guarantees when mode cannot be verified.
3. **Inline Responses / API:**
   - OpenAI API requires paid billing -> **prohibited** by Constitution §I (Zero cost).
   - Private/undocumented APIs, token/cookie extraction, or UI automation -> **prohibited** by Constitution §II and D04-A.

### Recommended Implementation Strategy & Fallback (Pending Owner/Judge Acceptance)
- **Tier 1 (Preferred, if verified on G20/G35):** Launch verified `https://chatgpt.com/?temporary-chat=true` App Link or official `LauncherApps` temporary-chat shortcut.
- **Tier 2 (Guaranteed Safe Fallback):** Clearly labeled manual handoff button in D·Assist widget that opens the official `com.openai.chatgpt` app with an explicit on-screen reminder to toggle Temporary Chat, plus optional user-confirmed clipboard copy (never automatic, zero local prompt history/logging).
- **Physical Test Status:** `NOT_RUN` (deferred to G20 lab / G35 candidate gate with synthetic prompts only).

---

## 2. D·Feed — Left News Page Integration (FR-06 / D07)

### Options Evaluated

| Option | Technical Mechanism | License / Security / Cost | Verdict |
|---|---|---|---|
| **A. Lawnfeed (`LawnchairLauncher/lawnfeed`)** | Companion APK exposing Google App's `ILauncherOverlay` AIDL bridge | **HARD BLOCKER:** Repo `39ab76bad5d7be6b8d0f3519124d96f1b01ca9b4` has **no `LICENSE` file** (all rights reserved). Relies on undocumented Google App overlay binding, requires sideloading a separate bridge APK, breaks frequently on Google App updates, and offers zero Launcher-D visual styling. | **REJECTED** |
| **B. Public RSS / Atom Reader (including Google News RSS)** | Native local Kotlin RSS/Atom parser fetching public feeds (`https://news.google.com/rss?...` and user-selectable public feeds) | **100% Free, zero API keys, full Launcher-D Orca styling**, bounded local cache, lazy refresh on page visibility/manual pull, offline fallback, zero ads added by launcher. Clearly labeled as "Noticias / RSS" (not personalized Google Discover). | **RECOMMENDED PRIMARY** |
| **C. Official Google Discover Handoff** | Explicit shortcut/button to open the installed Google App (`com.google.android.googlequicksearchbox`) | 100% free, safe, no private APIs, no ad circumvention. Cannot be rendered inline in Launcher-D styling. | **RECOMMENDED COMPLEMENTARY OPTION** |

### Physical Test Status
- Live network/feed rendering and Google App handoff on G20/G35: `NOT_RUN` (deferred to implementation/lab phase).
