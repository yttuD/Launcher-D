# T03 — Reproducible Builds of Feasible Candidates & Disposable Spike (L00 + L00-R1)

- **Date:** 2026-12-06
- **Build Host:** Windows 11 Pro (64-bit), OpenJDK Temurin `21.0.12.1+1-LTS`, `ANDROID_HOME=C:\Android`
- **SDK Reconciliation (J05):** At T00, `C:\Android\platforms` contained `android-34`, `android-35`, `android-36`. During T03, AGP auto-provisioned `android-37.0` when compiling `openLauncher` and `GraceLauncher`. Current inventory: `android-34`, `android-35`, `android-36`, `android-37.0`.
- **Important Distinction (J02):** Successful compilation (`EXIT=0`) is separated from build repeatability (clean repeat run), runtime compatibility (T05), and physical performance (T04).
- **Status:** `PASS`

## 1. Upstream Finalists (Isolated Clones in `D:\D-Launcher-eval\`)

| Candidate | Pinned Commit SHA | Command | Run #1 (`EXIT=0`) | Clean Repeat (`EXIT=0`) | Debug APK Size | SHA-256 & Repeatability |
|---|---|---|---|---|---|---|
| **Olauncher** | `480d8973193f3e6d46144fcd57a809b69775aa83` | `.\gradlew.bat clean assembleDebug --no-daemon` | `167.2 s` | `72.7 s` | `7,335,216 bytes` (7.00 MB) | `FBB1AC4F97EA9266EECDA34D260D242A8C078A4C3DA9966284C3F6E9FECB3D14` (**Bit-for-bit identical**) |
| **openLauncher** | `d980dbc9cd14517324386c08413b8176b4c9f5a2` | `.\gradlew.bat assembleDebug --no-daemon` | `294.8 s` | Not repeated (1 run) | `13,963,244 bytes` (13.32 MB) | `8C1289562426048D05DC4B1FBEDB6CB12D87736C7639D435174FBC83076D33D6` |
| **GraceLauncher** | `e86aecf7a04744de308d7e168a313d9b03ca2fe1` | `.\gradlew.bat assembleDebug --no-daemon` | `368.7 s` | Not repeated (1 run) | `58,603,197 bytes` (55.89 MB) | `6CE0E37D9C60146523BDD459297091A22F9FFC18BF28BB6DBC73A47C3E35D030` |

## 2. Disposable Independent Kotlin + Compose Spike (`spikes/l00-r1-compose/`)

- **Toolchain:** Gradle `8.11.1`, AGP `8.7.3`, Kotlin `2.0.21`, Compose BOM `2024.12.01`, `minSdk = 29`, `compileSdk = 35`, `targetSdk = 35`.
- **Command:** `.\gradlew.bat clean assembleDebug assembleRelease --no-daemon` (release uses R8 minification + debug keystore for non-production discovery comparison only).

| Build Variant | Run #1 Duration | Run #2 Clean Repeat | APK Size | Repeatability Observation |
|---|---|---|---|---|
| **Spike Debug** | `256.4 s` (combined) | `81.4 s` (combined) | `22,379,843 bytes` (21.34 MB) | `FA4101587747206A2B685BDFE4DA8E864A951BE6321015FCAD60510047054212` (**Bit-for-bit identical**) |
| **Spike Release (Non-Prod)** | `256.4 s` (combined) | `81.4 s` (combined) | `1,596,347 bytes` (1.52 MB) | Identical byte size; SHA-256 differs (`4A503871...` vs `67AECE27...`) due to standard APK zip/signing timestamps |

## Raw Sanitized Evidence
- Original L00 evidence (preserved): [evidence/t03-builds.txt](../../evidence/t03-builds.txt)
- L00-R1 repeat & spike evidence: [evidence/t03-repeat-and-spike-builds.txt](../../evidence/t03-repeat-and-spike-builds.txt)
