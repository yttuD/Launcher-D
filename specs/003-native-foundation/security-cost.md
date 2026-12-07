# L03-A-R2 — Supply Chain, Security & Zero-Cost Ledger (`specs/003-native-foundation/security-cost.md`)

- **Mandatory Cost:** `$0` permanently.
- **Official Gradle Wrapper:** `8.11.1`, JAR SHA-256 `2db75c40782f5e8ba1fc278a5574bab070adccb2d21ca5a6e5ed840888448046` (`MATCH_OFFICIAL=True`), `distributionSha256Sum=f397b287023acdba1e9f6fc5ea72d22dd63669d59ed4a289a29b1a76eee151c6`.
- **Restored Dependency Locking (R04):** Runtime classpaths (`experimentalReleaseRuntimeClasspath`, `experimentalDebugRuntimeClasspath`, `stableReleaseRuntimeClasspath`) locked in `app/gradle.lockfile`.
- **Flavor & Signing Isolation (R04):** `experimental` uses lab debug signing and `BuildConfig.IS_EXPERIMENTAL = true`; `stable` sets `signingConfig = null` (`app-stable-release-unsigned.apk` verified unsigned, `1,573,008 bytes`) and `BuildConfig.IS_EXPERIMENTAL = false`, excluding `app/src/experimental/` synthetic widget providers.
- **Strict Lint:** `abortOnError = true`, `checkReleaseBuilds = true` (`PASS`).
- **Permissions:** Zero dangerous runtime permissions, zero `INTERNET` permission in core. Zero APKs, keystores, IPs, pairing codes, or serials committed to Git.
