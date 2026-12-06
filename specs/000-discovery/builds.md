# T03 — Reproducible Builds of Feasible Top Candidates

- **Date:** 2026-12-06
- **Build Host:** Windows 11 Pro (64-bit), OpenJDK Temurin `21.0.12.1+1-LTS`, `ANDROID_HOME=C:\Android`
- **Isolation:** Cloned shallowly (`--depth 1`) into `D:\D-Launcher-eval\` strictly outside the product repository (`D:\D-Launcher`). No upstream code or APK binaries committed to Git.
- **Command Executed (all 3):** `.\gradlew.bat assembleDebug --no-daemon`
- **Status:** `PASS` (3/3 feasible finalists compiled cleanly with exit code 0)

## Build Results Table

| Candidate | Pinned Commit SHA | Exit Code | Cold Build Duration | Debug APK Size | APK SHA-256 | Notes |
|---|---|---|---|---|---|---|
| **Olauncher** | `480d8973193f3e6d46144fcd57a809b69775aa83` | `0` (`PASS`) | `167.2 s` | `7,335,216 bytes` (7.00 MB) | `FBB1AC4F97EA9266EECDA34D260D242A8C078A4C3DA9966284C3F6E9FECB3D14` | `compileSdk 36`, XML Views |
| **openLauncher** | `d980dbc9cd14517324386c08413b8176b4c9f5a2` | `0` (`PASS`) | `294.8 s` | `13,963,244 bytes` (13.32 MB) | `8C1289562426048D05DC4B1FBEDB6CB12D87736C7639D435174FBC83076D33D6` | `compileSdk 37` (auto-provisioned by AGP), Jetpack Compose + Hilt + Room |
| **GraceLauncher** | `e86aecf7a04744de308d7e168a313d9b03ca2fe1` | `0` (`PASS`) | `368.7 s` | `58,603,197 bytes` (55.89 MB) | `6CE0E37D9C60146523BDD459297091A22F9FFC18BF28BB6DBC73A47C3E35D030` | `compileSdk 37`, Jetpack Compose + Room; notably large debug APK |

## Candidates Not Built in L00 (Rationale)

- **Lawnchair / Neo Launcher:** Massive AOSP Launcher3 monorepos with submodules, `hidden-api`, `quickstep`, and `wmshell` overhead; excluded from the 3-finalist build cap due to low architectural fit for Launcher-D's modular lateral-page paradigm (see `candidate-matrix.md`).
- **Kvaesitso:** Multi-module project pinned to bleeding-edge alpha toolchain (`AGP 9.4.1`, `Kotlin 2.4.21`, `Compose 1.14.0-alpha01`, `compileSdk 37.2`); excluded from the 3-finalist build cap due to paradigm mismatch and alpha dependency fragility.

## Raw Sanitized Evidence

See [evidence/t03-builds.txt](../../evidence/t03-builds.txt).
