# Launcher-D Constitution v1.0
Ratified by the product owner decisions D01–D15; canonical clarifications: specs/000-discovery/clarifications.md. This constitution governs all lots.
## I. Zero cost
No recurring or one-time software/service charges required for building, installing or using the product on existing equipment. No subscriptions, paid APIs, ads, trials as dependencies or obligatory hosted services. Optional integrations must have a no-additional-cost supported path; otherwise disable with explicit fallback and obtain owner acceptance for material deviations.
## II. Device and privacy safety
Native Android HOME, no root, no disabling stock launcher, no destructive ADB commands, no extracting credentials/private app data, no mandatory sensitive permissions. Explicit consent before sensitive features; no telemetry, prompt/notification logging or unnecessary background services. Public repo: redact identifiers, addresses, tokens, account data, signing secrets, screenshots and logs. Use synthetic data.
## III. Evidence before architecture
No base, language/UI toolkit or minSdk approved until discovery compares pinned upstream revisions, licensing, build reproducibility, device compatibility, feature fit and measurable performance. Prefer simple maintainable architecture and license-compatible source; preserve notices. Do not copy proprietary paid code/assets or bypass restrictions.
## IV. Quality and experience
Premium Orcastrator-inspired identity; accessible labels, contrast, touch targets and reduced motion. Offline core; local persistence, bounded caches, lifecycle-aware updates, no speculative optimization claims. Device testing: G20 lab, modern Android emulator, G35 final target; stock comparisons matched on each device.
## V. Agents and gates
Owner decides material scope/UX, costs, sensitive permissions and destructive operations. ChatGPT owns architecture, specifications, task authorizations and final verdict. Antigravity acts as worker/tester/verifier in separate phases with reproducible evidence. No self-approval. Work in isolated branches; no merges, releases, signing for distribution or G35 install without appropriate explicit authorization. Main tracks approved coordination docs; source changes via reviewed PRs.
## VI. Acceptance and change control
Every requirement maps to tests/evidence and PASS/FAIL/NOT_RUN/BLOCKED; no invented metrics. Judge verdict APPROVED/REWORK/BLOCKED. Critical defects or required NOT_RUN block Stable. Explicit owner acceptance for material alternatives. Versioned backups, compatibility and recovery before upgrades. Decisions and ADRs recorded with commit references.
