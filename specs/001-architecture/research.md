# L01 — Stack, Provenance & Licensing Research (`specs/001-architecture/research.md`)

## 1. Gradle Wrapper Provenance Audit (A01)
- **Official Gradle 8.11.1 `bin.zip` SHA-256:** `f397b287023acdba1e9f6fc5ea72d22dd63669d59ed4a289a29b1a76eee151c6` (source: `https://services.gradle.org/distributions/gradle-8.11.1-bin.zip.sha256`).
- **Official Gradle 8.11.1 `gradle-wrapper.jar` SHA-256:** `2db75c40782f5e8ba1fc278a5574bab070adccb2d21ca5a6e5ed840888448046` (source: `https://services.gradle.org/distributions/gradle-8.11.1-wrapper.jar.sha256`).
- **PR #1 Finding (Merge Blocked per Judge Rule):** `spikes/l00-r1-compose/gradle/wrapper/gradle-wrapper.jar` (copied from Olauncher) had SHA-256 `381dff8aa434499aa93bc25572b049c8c586a67faff2c02f375e4f23e17e49de` (older wrapper JAR, does not match official 8.11.1). Per `JUDGE_L00_R1_20261206.md`, PR #1 merge was withheld and reported as a blocker.
- **L01 Resolution:** Both `spikes/l01-compose-shell/` and `spikes/l01-views-shell/` generated fresh wrappers via `gradle wrapper --gradle-version 8.11.1 --gradle-distribution-sha256-sum f397b287...` and verified `gradle-wrapper.jar` SHA-256 = `2db75c40782f5e8ba1fc278a5574bab070adccb2d21ca5a6e5ed840888448046` (`MATCH_OFFICIAL=True`).

## 2. Project License Options (For Owner Decision)
- **Apache-2.0 (Recommended for Independent Base):** Permissive, matches AndroidX/Kotlin/Gradle ecosystem, allows clean open-source contributions with explicit patent grant.
- **GPL-3.0:** Strong copyleft; guarantees all distributed forks remain open-source.
- Zero proprietary or incompatible dependencies introduced.
