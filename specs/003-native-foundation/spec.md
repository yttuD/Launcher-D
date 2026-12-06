# L03-A — Native Android Foundation Specification (`specs/003-native-foundation/spec.md`)

- **Status:** `IN_PROGRESS` (L03-A Native Foundation; L03-B and L04 remain blocked until ChatGPT Judge approval)
- **Authority:** `coordination/JUDGE_L02_R3_20261206.md`, `coordination/L03_A_NATIVE_TASKS.md`, `coordination/BRAND_DECISION_D16.md`
- **Architecture:** Single-app modular Kotlin + Lean Jetpack Compose (`compose-ui`, `compose-foundation`, zero `material3` on home surface), `minSdk = 29`, `compileSdk = 35`, `targetSdk = 35`, Gradle `8.11.1` (official wrapper SHA-256 `2db75c40...` + pinned `distributionSha256Sum`), AGP `8.7.3`, Kotlin `2.0.21`, Compose BOM `2024.12.01`.
- **Identity:** Official **Orca** adaptive icon (`ic_launcher_foreground.xml`, `ic_launcher_background.xml`, `ic_launcher_monochrome.xml`) and semantic tokens (`OrcaTokens.kt`).
- **Channel Separation:** `experimental` flavor (`dev.launcherd.experimental`) for lab testing; `stable` flavor (`dev.launcherd`) reserved (synthetic test widget strictly confined to `app/src/experimental/`).
- **Cost:** `$0` permanently. Zero network permissions, zero telemetry, zero ads, zero proprietary code.
