# T06 — D·Assist & D·Feed Platform and Provider Feasibility (L00-R1 Updated)

- **Date:** 2026-12-06
- **Status:** `PASS` (research & interface boundaries; physical verification on Moto G20/G35 remains `NOT_RUN` / `DEFERRED` per D04-A and D13)

---

## 1. D·Assist — ChatGPT Official App Integration (FR-04 / D04-A)

- **Contract Reality (J06):** OpenAI's Help Center (https://help.openai.com/en/articles/8914046-temporary-chat-in-chatgpt) documents **manual Temporary Chat** in the ChatGPT product, **not** a guaranteed Android deep-link or prefill contract.
- **Experimental Candidate:** `https://chatgpt.com/?temporary-chat=true` and `LauncherApps.getShortcuts()` on `com.openai.chatgpt` must be treated strictly as **experimental candidates to verify on physical hardware**, never as guaranteed capabilities.
- **Strict Privacy/Safety Rule:** Never transmit or prefill a user query before Temporary Chat mode is verified; prefer unpersonalized/incognito intent where supported. Provider personalization, retention policies, and app availability cannot be guaranteed by Launcher-D.
- **Guaranteed Safe Fallback:** Clearly labeled manual handoff to the official installed ChatGPT app with explicit instructions to enable Temporary Chat (zero local prompt history, zero paid API, zero private API/UI automation). Material fallback acceptance by the product owner remains open.

---

## 2. D·Feed — Left News Page Integration (FR-06 / D07)

- **Lawnfeed (`LawnchairLauncher/lawnfeed`, `39ab76bad5d7be6b8d0f3519124d96f1b01ca9b4`):** **DO NOT INCORPORATE.** No root `LICENSE` file or verified reuse permission was found, and it relies on an undocumented Google App AIDL overlay (`ILauncherOverlay`).
- **Public RSS / Atom Reader (including Google News RSS) — Candidate, Not Guaranteed:**
  - Candidate free local reader with full Launcher-D styling, bounded cache, and zero launcher-added ads.
  - **Caveats (J06):** Not equivalent to personalized Google Discover; Google News RSS is a third-party public endpoint whose permanent availability/format cannot be guaranteed; external linked articles/feeds may contain their own provider ads.
- **Official Google Discover Handoff:** Explicit free button/shortcut to open the installed Google App.
- **Owner Acceptance:** Material substitution of personalized Discover with a local RSS reader or official handoff remains open for explicit product owner acceptance.
