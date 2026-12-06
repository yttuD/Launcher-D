# T07 — Security, Privacy, Cost & License Risk Review

- **Date:** 2026-12-06
- **Status:** `PASS`

## 1. Zero-Cost Compliance (Constitution §I / NFR-01)

- **Mandatory Costs:** `$0` across all 7 evaluated candidates and recommended architecture.
- **Build & Tooling:** Local Windows 11 + OpenJDK 21 + Android SDK + GitHub public repository + GitHub Releases (free tier).
- **External Integrations:**
  - D·Assist: Official installed ChatGPT app handoff only (no paid OpenAI API).
  - D·Feed: Public RSS/Atom feeds + optional official Google App handoff (no paid news APIs).
  - D·Update: GitHub Releases JSON/APK download (free, no paid CDN or backend).
- **Hard Blocker Guardrail:** Any future PR introducing a paid SDK, API key requiring billing, ad network, or trial-gated dependency must be rejected.

## 2. Hard Blockers Identified in L00

| Blocker ID | Subject | Severity | Finding |
|---|---|---|---|
| **BLK-01** | `LawnchairLauncher/lawnfeed` | **HIGH (Hard Blocker)** | No `LICENSE` file exists in repository root (`39ab76bad5d7be6b8d0f3519124d96f1b01ca9b4`). Incorporating or redistributing its code violates Constitution §III. Additionally relies on undocumented Google App AIDL overlay. |
| **BLK-02** | `compileSdk 37` in upstream candidates | **MEDIUM (Build Blocker)** | Lawnchair, Neo Launcher, openLauncher, GraceLauncher, and Kvaesitso all target `compileSdk 37` (or `37.1`/`37.2`), which is not installed in the local SDK (`android-34`..`36`). |
| **BLK-03** | GPL-3.0 Copyleft in 5 of 6 upstream forks | **MEDIUM (License Constraint)** | Neo Launcher, openLauncher, GraceLauncher, Kvaesitso, and Olauncher are `GPL-3.0`. Forking them requires Launcher-D to be `GPL-3.0`. Acceptable only if owner explicitly chooses GPL-3.0; Independent Kotlin Base preserves full licensing flexibility (Apache-2.0 or GPL-3.0). |

## 3. Privacy & Security Controls (Constitution §II / NFR-02)

- **Public Repo Sanitization:** All L00 docs and evidence files audited to contain zero device serials, IP addresses, ADB pairing codes, personal accounts, signing keys, or APK binaries.
- **Signing Material:** Release keystores and passwords must remain strictly outside Git (local encrypted storage or GitHub Actions secrets only when authorized in L08+).
- **Permissions Minimization:** Core launcher requires zero runtime sensitive permissions. `NotificationListenerService` (D·Pulse) and `REQUEST_INSTALL_PACKAGES` (D·Update) are strictly opt-in at point of use.
- **D·Update Integrity (FR-12):** Must pin package ID + SHA-256 of signing certificate + release checksum; fail closed on mismatch or version downgrade.
