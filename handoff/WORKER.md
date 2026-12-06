# Handoff — WORKER (L00-R1 Rework)

- **Lot:** L00-R1 — Discovery Corrections & Verification
- **Branch:** `discovery/l00-base-evaluation`
- **Integrated `origin/main` SHA:** `909b087e54e8f3343bd09f93ddb5570bfb9c4c8f` (preserving `coordination/JUDGE_L00_20261206.md` and `coordination/STATUS.md`)
- **Evidence Commit SHA (mechanically verified):** `c99f169ba9e5dbf9279535512408dd5f6ccd0c2a`
- **Model Used:** Gemini 4 Neon (Low)
- **Date:** 2026-12-06

## L00-R1 Rework Executed (Addressing J01–J07)
1. **J01 (Traceability & PR hygiene):** Corrected malformed SHA references; verified `c99f169ba9e5dbf9279535512408dd5f6ccd0c2a` mechanically via `git cat-file -e` and `git merge-base --is-ancestor`; fixed PR #1 body (no literal `$finalSha`, no self-referential packet hash).
2. **J02 (Repeatability & SDK 37 reconciliation):** Ran clean repeat build of `Olauncher` (`480d8973193f3e6d46144fcd57a809b69775aa83`, bit-for-bit identical) and 2 clean runs (`debug` + `release` R8 non-prod) of the disposable spike; reconciled `android-37.0` auto-provisioning in [builds.md](../specs/000-discovery/builds.md) and [t03-repeat-and-spike-builds.txt](../evidence/t03-repeat-and-spike-builds.txt).
3. **J03 (Disposable Compose Spike & Evidence-Backed ADR):** Built `spikes/l00-r1-compose/` (AGP `8.7.3`, Kotlin `2.0.21`, Compose BOM `2024.12.01`, `minSdk 29`, `compileSdk 35`, `targetSdk 35`, HOME role, `LauncherApps`, 3-page pager + drawer, `AppWidgetHost` + synthetic `SpikeTestWidgetProvider`). Replaced projected scores in [ADR-0001-proposed.md](../specs/000-discovery/ADR-0001-proposed.md) with measured vs. projected/unknown rubric.
4. **J04 (Emulator T05 & Moto G20 T04):**
   - **T05 (`PASS`):** Installed free Android Emulator `37.3.10.0` + `system-images;android-35;default;x86_64` via `sdkmanager` (`WHPX(10.0.26200)` usable, zero elevation/BIOS changes). Ran smoke tests on Spike Debug, Spike Release (non-prod, `999 ms` cold, `29.3 MB` PSS), and Olauncher Debug -> [compatibility.md](../specs/000-discovery/compatibility.md), [t05-emulator-smoke.txt](../evidence/t05-emulator-smoke.txt).
   - **T04 (`NOT_RUN`):** Wireless ADB connection to Moto G20 failed (`failed to connect`); awaiting owner pairing code + current IP:port and explicit consent.
5. **J05 & J06 (Licenses & Integrations):** Refined GPL-3.0 public-distribution obligations, Lawnfeed non-incorporation wording, ChatGPT Temporary Chat experimental caveat, and Google News/RSS caveats in [security-cost.md](../specs/000-discovery/security-cost.md) and [integrations.md](../specs/000-discovery/integrations.md).
