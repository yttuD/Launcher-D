# L03-A-R3 — Supply Chain, Security & Zero-Cost Ledger (`specs/003-native-foundation/security-cost.md`)

- **Mandatory Cost:** `$0` permanently.
- **Official Gradle Wrapper:** `8.11.1`, JAR SHA-256 `2db75c40782f5e8ba1fc278a5574bab070adccb2d21ca5a6e5ed840888448046` (`MATCH_OFFICIAL=True`), `distributionSha256Sum=f397b287023acdba1e9f6fc5ea72d22dd63669d59ed4a289a29b1a76eee151c6`.
- **Dependency Verification & Locks (C3):**
  - `gradle/verification-metadata.xml` generated with SHA-256 checksums for build/runtime/test/aapt2 artifacts from Google Maven & MavenCentral.
  - `app/gradle.lockfile` locks `experimentalReleaseRuntimeClasspath`, `experimentalDebugRuntimeClasspath`, and `stableReleaseRuntimeClasspath`.
  - Structured SBOM & vulnerability review at `specs/003-native-foundation/evidence/c3-sbom.json` (zero known Critical/High CVEs; Apache-2.0 runtime, EPL-1.0 test-only JUnit).
- **Flavor & Signing Isolation:** `experimental` R8 APK (`1.53 MiB`, `1A425E54...`) uses lab debug signing; `stable` R8 APK (`1,573,008 bytes`, `8EC2122E...`) is unsigned (`signingConfig = null`) and excludes `app/src/experimental/`.
- **Strict Lint:** `abortOnError = true`, `checkReleaseBuilds = true` (`PASS`).
- **Sanitization:** Zero APKs, keystores, IPs, pairing codes, or serials committed to Git.
