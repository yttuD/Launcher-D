# Launcher-D — product specification v0.1
Status: requirements baseline; architecture and feasibility pending. D01–D15 in clarifications.md are normative. Priority: all listed modules required for Stable except explicitly accepted material fallback; no scope reduction by worker.
| ID | Module | Acceptance summary |
|---|---|---|
| FR-01 | D·Home | Native HOME selection, modular dashboard, additional pages; swipe right from center to left news, swipe left to right control; up opens drawer; visible controls and configurable gestures without system conflicts. |
| FR-02 | D·Organizer | Local automatic initial grouping, editable colored/icon categories, manual precedence, new apps discoverable, persistence across updates, accessible labels, manual/alphabetical sort. |
| FR-03 | D·Search | Fast local incremental search for apps/categories/settings/shortcuts, typo/accent tolerance, bounded arithmetic, explicit external Google/ChatGPT action only. |
| FR-04 | D·Assist | Optional ChatGPT official app handoff with existing session; verify Temporary Chat entry/prefill if supported; no silent regular chat, prompt history, credentials or paid API. Material fallback owner-approved. |
| FR-05 | D·Control | Dedicated right page and resizable widget, available battery/RAM/storage/thermal/display metrics, settings shortcuts, useful recommendations; no fake boosters, task killers or root. |
| FR-06 | D·Feed | Left news page, Google preference; own visual treatment where supported, no launcher ads; investigate Discover and permitted RSS alternatives; no provider ad circumvention, private feed extraction or invented personalization. |
| FR-07 | D·Pulse | Optional revocable notification access; active counts by app/category, previews with privacy defaults, recent widget, exclusions, event-based updates, no permanent history default. |
| FR-08 | D·Motion | Adaptive Eco/Balanced/Ultra, respect battery saver, thermal and reduced motion, no perpetual render/polling; validate frame timing and resource budget. |
| FR-09 | D·Studio | Local themes, icon packs, typography, layout, colors, effects, widgets, profiles, import/export; proposed Orca/Obsidian/Titanium; advanced options within performance and platform limits. |
| FR-10 | D·Widgets | Native AppWidget hosting + lightweight own modules, reposition/resize/stack, lifecycle, permissions, provider removal and rebinding, supported appearance options. No visual widget builder in initial scope. |
| FR-11 | D·Vault | Optional guided onboarding, skip, versioned local backup/import preview, atomic restoration, last-known-good/reset, update preservation; no secrets and rebind external widgets if needed. |
| FR-12 | D·Update | User-initiated signed APK update check/download, optional low-frequency opt-in notice, changelog, Stable/Experimental, signature/identity/version checks and explicit installation. No embedded Git credentials. |
| NFR-01 | Cost | Zero mandatory paid services, libraries, assets, infrastructure or subscriptions; local tooling. |
| NFR-02 | Privacy | Offline core, no telemetry, minimize permissions and state; no secrets or personal data in evidence. |
| NFR-03 | Performance | G20 baseline and G35 final matched stock benchmark; frame/CPU/memory/energy evidence with limitations; thresholds fixed before implementation. |
| NFR-04 | Safety | No root, stock HOME remains, recover after process death, reboot, corrupt config and upgrade failures. |
| NFR-05 | UX | Premium visual system, accessible and Spanish-first (language choice proposed), motion controls; review real screenshots, not just mockups. |
| NFR-06 | Compatibility | Verify actual G20/G35 API/ABI; modern emulator coverage, platform-gated features and no unsupported claims. |
## Pending acceptance details
Final palette/logo/type, feature-specific performance thresholds, optional module details, notification/usage permissions, news provider, ChatGPT supported entry points, private/public distribution implications and licensing. Exact branding not yet approved. D13 device sequence supersedes earlier G35 testing. D14 confirms D04. D15 mandates zero cost and supervised autonomy.
