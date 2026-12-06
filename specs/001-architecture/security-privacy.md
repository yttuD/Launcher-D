# L01 — Security, Privacy, Threat Model & Zero-Cost Ledger (`specs/001-architecture/security-privacy.md`)

## 1. Zero-Cost Ledger (NFR-01)
| Category | Tool / Dependency | License | Mandatory Cost |
|---|---|---|---|
| Build System | Gradle `8.11.1` (official wrapper SHA-256 `2db75c40...`, `distributionSha256Sum` pinned) | Apache-2.0 | `$0` |
| Toolchain | OpenJDK 21 Temurin, AGP `8.7.3`, Kotlin `2.0.21`, AndroidX | Apache-2.0 / GPLv2+CE | `$0` |
| Hosting / CI / Updates | GitHub Public Repo & GitHub Releases | Free Tier | `$0` |
| Optional Integrations | ChatGPT official app handoff; public RSS/Atom; Google App handoff | Free / Public | `$0` |

## 2. Permission Matrix (Least Privilege)
- **Core Launcher:** `0` dangerous runtime permissions. Only `<queries>` for `CATEGORY_LAUNCHER` (standard Android 11+ package visibility).
- **D·Pulse (Optional):** `BIND_NOTIFICATION_LISTENER_SERVICE` — explicit opt-in, revocable, zero permanent notification history by default, sensitive content hidden.
- **D·Update (Optional):** `REQUEST_INSTALL_PACKAGES` — explicit opt-in, user-confirmed installation only.
- **Prohibited:** Root, `SYSTEM_ALERT_WINDOW`, `BIND_ACCESSIBILITY_SERVICE` (for core), `BIND_DEVICE_ADMIN`, `READ_CONTACTS`, `READ_EXTERNAL_STORAGE`.

## 3. Threat Model & Mitigations
| Threat | Mitigation |
|---|---|
| Malicious/tampered APK update (FR-12) | Pin expected `applicationId` + release signing certificate SHA-256 + APK SHA-256 from release metadata; fail closed on mismatch or version downgrade. |
| Corrupt/malicious `D·Vault` import (FR-11) | Strict JSON schema validation, bounded file size, atomic transaction with `last_known_good.json` rollback; never import executable paths or secrets. |
| Supply-chain compromise via Gradle Wrapper | Pin `distributionSha256Sum` in `gradle-wrapper.properties` and verify `gradle-wrapper.jar` against official Gradle release SHA-256 (`2db75c40...`). |
| Accidental PII/secret leak in public repo | Automated Verifier `git grep` + `git ls-files` checks for IPs, serials, pairing codes, tokens, APKs, and keystores before every push. |
