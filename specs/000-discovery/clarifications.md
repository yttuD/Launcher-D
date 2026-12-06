# Launcher-D — Grill with Docs

Status: product decision round CLOSED (15/15). Discovery authorized; no implementation or base selection approved. D13 supersedes earlier device assignments; D14 confirms D04; D15 is binding.

## D01 — Home paradigm (APPROVED by Product Owner)
- Hybrid with its own identity: modular premium desktop, rapid search, gestures and flexible app organization.
- Smart Launcher premium is a UX reference; implement equivalents independently or use license-compatible open-source code. No proprietary code extraction or paid-feature bypass.
- Target physical device: Moto G35 5G. Wireless ADB testing available through Antigravity; do not commit pairing codes, IP addresses, device identifiers, signing secrets or raw sensitive logs.
- Canonical repository: yttuD/Launcher-D. Currently public; no private-only or incompatible source/assets may be uploaded. Visibility change requires owner decision.
- Distinct branding required. Design direction: dark graphite/green-neon palette inspired by Orcastrator: #0A0F0A background, #1A1F1A surface, #66FF00 primary, #22CC44 secondary, #E6FFE6 light accent. Exact usage, contrast, logo and typography remain proposed, not approved.
- Architecture and final acceptance: ChatGPT. Antigravity: worker, tester, verifier (separate stages and evidence). Physical device testing required for performance claims.

## D02 — Desktop model (APPROVED by Product Owner)
- Modular dashboard plus free desktop; optional additional pages and a categorized app drawer.
- App drawer must support user-managed categories/folders, each with a distinct customizable icon and color, to quickly distinguish groups.
- Automatic categorization, manual ordering, drag-and-drop and accessible labels are proposed acceptance details, pending specification; no reliance on color alone.

## D03 — Navigation and access (APPROVED by Product Owner)
- Hybrid customizable navigation: visible discoverable controls, configurable gestures, quick actions and instant app search.
- Gesture bindings must be individually reassignable and disableable; preserve standard Android navigation and accessibility. Default mappings are provisional, subject to platform feasibility and conflicts with desktop paging.
- Notification shade and screen locking must respect Android restrictions and explicit permission consent; no mandatory accessibility service or device admin for core features.

## D04 — Widget strategy (CONFIRMED by D14)
- Hybrid native Android AppWidget hosting plus lightweight Launcher-D modules, resizing and stacking; exact scope to confirm during specification.

## D04-A — ChatGPT integration (REQUESTED; feasibility spike required)
- Optional D·Assist home widget with premium brand styling, explicit temporary-chat entry as preferred default, and quick question entry if supported by public interfaces.
- Prefer official installed ChatGPT app and its existing authenticated session; do not extract tokens, cookies, credentials, private app data or bypass subscriptions. No API billing or third-party proxy without separate explicit approval.
- Antigravity must test supported Android widgets, public app shortcuts via LauncherApps, documented intents/app links, and share targets on physical Moto G35 through authorized wireless ADB. Use synthetic questions only, do not capture account information, real conversation content or secrets in repository evidence.
- Temporary mode must be verified before sending a question; do not silently fall back to ordinary chat or claim temporary/privacy guarantees when mode cannot be verified. If direct entry unsupported, open official app with clear instructions to activate Temporary Chat, with explicit user confirmation before normal chat or copying text. No UI automation or undocumented private APIs as production dependency.
- No local prompt history, no logging prompt content, no persistent background service, no mandatory accessibility permissions. ChatGPT module optional; rest of launcher works offline. Voice and camera shortcuts subject to supported entry points and permission consent.
- Acceptance states: verified direct temporary-chat entry, verified temporary prefill if supported, or clearly labeled manual handoff; inline responses not approved unless an official supported mechanism is identified. Record actual app version, test results, fallback and limitations; mark NOT_RUN until tested.
- Research: https://help.openai.com/en/articles/8914046-temporary-chat-in-chatgpt ; https://developer.android.com/guide/components/intents-filters

## D05 — Theme and customization (APPROVED by Product Owner)
- Advanced customization inspired by Smart Launcher Pro: theme editor, colors, wallpapers, icon packs, icon shapes and sizes, typography, grid, spacing, corner radius, transparency, widgets, animation settings and visual profiles.
- Support local saving, importing and exporting configurations with schema versioning, validation and safe fallback; no secrets, prompts or device-specific sensitive data in exports. No commercial dependency.
- Proposed initial presets: Orca (brand default), Obsidian, Titanium; final visuals and accessibility contrast pending design review. Avoid always-on effects, expensive blur and live wallpaper dependencies by default. All customization must respect performance budgets and accessible reduced-motion preferences.

## D06 — Motion and performance policy (APPROVED by Product Owner)
- Adaptive performance: premium internal motion with energy-aware and thermal-aware degradation using supported Android APIs; no continuous polling or persistent service for this feature.
- Proposed profiles: Eco, Balanced (default), Ultra (optional); respect system battery saver, reduced-motion and thermal limits, including manual overrides within safe limits. Exact transition durations and effects pending measured design review.
- Use bounded caches, lazy loading, lifecycle-aware updates and avoid unnecessary redraws and continuous animation. Preserve standard system transitions and document platform limitations.
- Physical Moto G35 A/B benchmarks against stock launcher, matched conditions and repeatable scenarios; report frame timing/jank, memory, idle CPU, energy proxy/limitations, refresh rate and thermal state. No unsupported savings claims. Targets and thresholds to be defined in benchmark protocol before implementation.

## D07 — Device optimization and lateral pages (APPROVED by Product Owner)
- Optional lightweight D·Control with supported Android battery, RAM, storage, thermal and display information; settings shortcuts and meaningful recommendations. No root, task killers, persistent polling or false optimization claims. Refresh on visibility/events; label unavailable metrics accurately.
- From central home, drag finger left to reveal right-hand D·Control page; drag finger right to reveal left-hand news page D·Feed, similar to stock Motorola Discover. Horizontal page gestures take precedence over earlier provisional custom mappings; prevent conflicts with Android edge gestures and vertical app drawer. D·Control must be usable as a configurable/resizable widget as well as a dedicated page. Optional page disable/reorder is proposed, pending design review.
- D·Feed requirement: general news, preferably sourced from Google like stock Discover, Launcher-D styling, no launcher-added ads. Google Discover personalization, full custom rendering and removal of provider ads cannot be promised. Evaluate Lawnfeed integration (https://github.com/LawnchairLauncher/lawnfeed) and its license/security/compatibility; do not require root, disabling Play Protect or private credential extraction. If official/safe integration not feasible, propose an independently styled local reader with public RSS/Atom feeds and Google News feeds only if permitted and technically viable; distinguish it clearly from personalized Discover. Official Discover handoff is an alternative. No provider-ad circumvention or scraping of private feeds; no new paid dependency. Cache bounded, lazy refresh on visibility/manual refresh, no mandatory network for core launcher. Actual provider choice remains pending evidence and owner acceptance.
- Reference: https://github.com/LawnchairLauncher/docs/blob/main/help/integrations/google-feed.md ; https://support.google.com/websearch/answer/2819496

## D08 — Search scope (APPROVED by Product Owner)
- D·Search: unified local search of installed apps, categories, supported system settings, launcher actions, shortcuts and safe arithmetic evaluation; explicit external actions to Google and ChatGPT/D·Assist, subject to its temporary-chat feasibility and consent requirements.
- Fast incremental results, accent/case normalization, typo tolerance and deterministic ranking; no broad personal-file/contact indexing, background network searches, persistent query logs or additional sensitive permissions for core search.
- External queries require explicit user selection; never transmit text as the user types. Arithmetic uses a bounded parser, not arbitrary code execution. Exact latency budgets and supported settings/shortcuts pending specification and device testing.

## D09 — Notifications and at-a-glance information (APPROVED by Product Owner)
- D·Pulse: optional customizable notification indicators and active notification counts by app and category, grouped previews, and recent activity widget; quick opening of the associated app or supported notification action.
- Explicit, revocable Android notification-listener permission only when enabled. Core launcher works without it. Event-driven updates, bounded ephemeral state, no permanent notification history by default, no content transmission or logging. Hide sensitive content by default, support per-app exclusion and preview controls; honor Android lock-screen privacy and restricted/sensitive notifications.
- Count active accessible notifications, not unread messages; handle grouped summaries without double counting and clearly indicate unavailable counts. Verify revocation, device reboot, grouped notifications, work profiles and Android restrictions using synthetic test notifications only.

## D10 — App drawer organization rules (APPROVED by Product Owner)
- D·Organizer: automatic local initial classification with editable categories, manual overrides, custom folders, colors and icons; manual choices always win and survive package updates and reclassification. New or unknown apps must remain discoverable; never silently hide or reorganize manually placed apps.
- Support manual and alphabetical sorting; optional frequency sorting only with explicit supported permission. Multiple memberships, hidden apps and new-app inbox are proposed details, not independently confirmed. Preserve accessible category labels; no network or external AI needed for categorization. Include migration and import/export tests, uninstall/reinstall and duplicate-label cases.

## D11 — Setup, backups and recovery (APPROVED by Product Owner)
- Premium optional guided onboarding with skip-to-default path; configure visual preset, desktop, gestures, performance profile and optional modules. Request permissions only at point of use; no mandatory account, network, or sensitive permission for core launcher. Use supported Android HOME role selection; retain stock launcher.
- D·Vault: local versioned export/import of compatible layout, categories, themes, gestures and settings; validated import preview, atomic apply/rollback, last known good configuration, safe reset and upgrade preservation. Exclude credentials, notification contents, ChatGPT prompts, device identifiers and sensitive logs. External widgets and permissions may need rebinding or consent; do not promise unsupported migration. Test corrupt imports, version migration, failed upgrade and recovery.

## D12 — Release and updates (APPROVED by Product Owner)
- D·Update: integrated user-initiated update checks/downloads from approved GitHub releases, optional low-frequency update notifications (opt-in, disabled by default), changelog and Stable/Experimental channels. Installation requires explicit user confirmation through supported Android mechanisms; no silent install. No mandatory account or network for core launcher.
- Pin expected package identity and signing certificate; verify signed artifact, version, checksum from trusted release metadata and compatibility before install. No signing secrets, access tokens or private data in Git. Fail closed on integrity or downgrade errors. Support backup before upgrade and recovery without disabling stock HOME. Private distribution if needed; never embed repository credentials in APK.
- Separate experimental application ID proposed for side-by-side testing, subject to widget/HOME role compatibility; never overwrite stable automatically. Stable promotion requires independent judge approval and physical Moto G35 evidence. No real releases or installs authorized merely by this decision.

## D13 — Delivery priorities and scope (APPROVED by Product Owner)
- Develop by modules with strict verification, experimental builds and independent judge gates; no stable daily-use release before agreed requirements and final target-device acceptance. Preserve all approved functionality; unresolved integrations require documented feasibility and owner-approved fallback.
- Device strategy supersedes earlier per-module Moto G35 physical testing assumptions: Moto G20 is the primary physical development and regression lab; Moto G35 5G is reserved for final release-candidate validation and daily use. Verify actual Android/API, ABI, RAM, display modes and supported ADB transport before choosing minSdk or base. Use contemporary Android emulator coverage during development to mitigate version differences; do not infer G35 compatibility or performance from G20 evidence.
- G20: experimental APK, functional tests, accessibility, stress, memory, idle CPU, recovery and device-specific baseline; use synthetic accounts/data and avoid destructive changes. G35: explicitly scheduled candidate testing, stock-launcher comparison under matched conditions, 120 Hz frame timing where supported, battery/thermal evidence, D·Assist/D·Feed compatibility and final acceptance. No stable promotion until physical G35 gate passes. Use authorized wireless ADB or USB if available; redact pairing information and device identifiers.
- If a specific feature cannot be validated on G20/emulator due to API or installed-app differences, mark NOT_RUN and defer to G35 candidate testing; no silent scope reduction or premature pass.

## D14 — Final widget strategy confirmation (APPROVED by Product Owner)
- D·Widgets: hybrid advanced system with native Android AppWidget hosting and first-party lightweight Launcher-D modules. Support repositioning, resizing, stacking, and supported transparency/visual customization. External providers retain control of their own rendering and allowed dimensions; never promise unrestricted restyling. A visual widget authoring engine is out of initial scope; keep extension points if justified.
- Implement lifecycle-aware hosting, visible-only refresh where controllable, bounded resources, widget bind consent, configuration activities, safe deletion/rebinding and fallback for unavailable providers. Validate stack selection, resizing constraints, process death, rotation/configuration changes, import/restore and provider removal. Do not suppress updates that Android/provider requires; document constraints. Core widgets work offline except explicit external-source features.
- D04 widget strategy is now confirmed by D14; D04-A ChatGPT integration remains subject to feasibility and agreed fallback.

## D15 — Final scope trade-offs and fallback policy (APPROVED by Product Owner)
- Supervised technical autonomy: agents may research, prototype in isolated branches, choose technical solutions and resolve nonmaterial issues within agreed constraints. Escalate material UX/scope changes, sensitive permissions not previously approved, destructive actions, and any cost before proceeding. No agent may self-approve its implementation.
- Launcher-D must remain 100% free to use: no paid API, mandatory subscription, paid dependency, trial-dependent feature, required cloud hosting, advertising or in-app purchase. Use existing local equipment and free/open tooling; no reliance on a quota that would force payment for core functionality. External services are optional and must have free supported paths or be disabled with explicit fallback. Existing optional third-party subscriptions are not a prerequisite and no new billing is authorized.
- For D·Assist/D·Feed and other constrained features, evaluate supported interfaces, document evidence, provide clearly labeled official handoff or free alternative; obtain owner acceptance for material deviations before Stable. Do not claim unavailable behavior or circumvent proprietary restrictions.

## Guardrails
No root, no destructive device changes, no automated claiming of test success. Keep a working fallback launcher; never disable the stock launcher. All changes and evidence tracked by commit. No build or performance result claimed at this stage.
