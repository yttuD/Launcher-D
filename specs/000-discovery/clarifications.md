# Launcher-D — Grill with Docs

Status: discovery; no implementation or base selection approved.

## D01 — Home paradigm (APPROVED by Product Owner)
- Hybrid with its own identity: modular premium desktop, rapid search, gestures and flexible app organization.
- Smart Launcher premium is a UX reference; implement equivalents independently or use license-compatible open-source code. No proprietary code extraction or paid-feature bypass.
- Target physical device: Moto G35 5G. Wireless ADB testing available through Antigravity; do not commit pairing codes, IP addresses, device identifiers, signing secrets or raw sensitive logs.
- Canonical repository: yttuD/Launcher-D. Currently public; no private-only or incompatible source/assets may be uploaded. Visibility change requires owner decision.
- Distinct branding required. Design direction: dark graphite/green-neon palette inspired by Orcastrator: #0A0F0A background, #1A1F1A surface, #66FF00 primary, #22CC44 secondary, #E6FFE6 light accent. Exact usage, contrast, logo and typography remain proposed, not approved.
- Architecture and final acceptance: ChatGPT. Antigravity: worker, tester, verifier (separate stages and evidence). Physical device testing required for performance claims.

## D02 — Desktop model (OPEN)
Recommended: one primary dashboard with configurable modules, optional additional pages, and a categorized searchable app drawer. Decision pending Product Owner response.

## Guardrails
No root, no destructive device changes, no automated claiming of test success. Keep a working fallback launcher; never disable the stock launcher. All changes and evidence tracked by commit. No build or performance result claimed at this stage.
