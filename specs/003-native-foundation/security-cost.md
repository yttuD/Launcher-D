# L03-A — Supply Chain, Security & Zero-Cost Ledger (`specs/003-native-foundation/security-cost.md`)

- **Mandatory Cost:** `$0` permanently.
- **Official Gradle Wrapper:** `8.11.1`, JAR SHA-256 `2db75c40782f5e8ba1fc278a5574bab070adccb2d21ca5a6e5ed840888448046` (`MATCH_OFFICIAL=True`), `distributionSha256Sum=f397b287023acdba1e9f6fc5ea72d22dd63669d59ed4a289a29b1a76eee151c6`.
- **Dependency Locking:** `dependencyLocking { lockAllConfigurations() }` enabled in `app/build.gradle.kts`; pinned resolved lockfile committed at `app/gradle.lockfile`.
- **Resolved Graph:** Full resolved dependency graph captured at `specs/003-native-foundation/evidence/a05-resolved-deps.txt`.
- **Permissions:** Zero dangerous runtime permissions, zero `INTERNET` permission in core. Only `<queries>` for `CATEGORY_LAUNCHER`.
- **Flavor Isolation:** Synthetic test widget provider & config activity (`dev.launcherd.experimental.*`) live strictly in `app/src/experimental/` and are excluded from `stable`.
- **Signing & Binaries:** Zero APKs, keystores, IPs, pairing codes, or serials committed to Git.
