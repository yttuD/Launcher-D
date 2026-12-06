# T01 — Upstream Candidate Verification & License Matrix

- **Date:** 2026-12-06
- **Method:** Verified live via GitHub REST API (`gh api`) against canonical repositories; no README-only assumptions.
- **Status:** `PASS`

## Verified Candidate Repositories (Pinned Commits)

| # | Candidate | Canonical URL | Branch | Pinned Commit SHA | Last Commit Date (UTC) | Primary Lang | License (Verified) | Stars | Archived |
|---|---|---|---|---|---|---|---|---|---|
| 1 | **Lawnchair** (AOSP Launcher3) | https://github.com/LawnchairLauncher/lawnchair | `16-dev` | `2fcbb58baa0b939395f04f4a7af5e1d6864c20f1` | 2026-12-06T00:19:56Z | Java / Kotlin | **Apache-2.0** (`LICENSE.txt`, AOSP + Lawnchair copyright) | 14,099 | No |
| 2 | **Neo Launcher** | https://github.com/NeoApplications/Neo-Launcher | `main` | `01c5bcc16c8f34f55b29bdb77b9845c130d9b76b` | 2026-12-06T16:09:35Z | Java / Kotlin | **GPL-3.0** (`LICENSE`) | 2,176 | No |
| 3 | **openLauncher** | https://github.com/bonfiglioalessio/openLauncher | `main` | `d980dbc9cd14517324386c08413b8176b4c9f5a2` | 2026-12-04T16:21:13Z | Kotlin | **GPL-3.0** (`LICENSE`) | 30 | No |
| 4 | **GraceLauncher** | https://github.com/Galaxy-rio/GraceLauncher | `master` | `e86aecf7a04744de308d7e168a313d9b03ca2fe1` | 2026-12-06T00:17:43Z | Kotlin | **GPL-3.0** (`LICENSE`) | 434 | No |
| 5 | **Kvaesitso** | https://github.com/MM2-0/Kvaesitso | `main` | `04643d1e45b540093bacaf3e0106f012060156f9` | 2026-12-06T15:01:25Z | Kotlin | **GPL-3.0** (`LICENSE.txt`) | 5,457 | No |
| 6 | **Olauncher** | https://github.com/tanujnotes/Olauncher | `master` | `480d8973193f3e6d46144fcd57a809b69775aa83` | 2026-11-20T04:19:27Z | Kotlin | **GPL-3.0** (`LICENSE`) | 4,036 | No |
| 7 | **Independent Kotlin Base** | N/A (Greenfield) | N/A | N/A | N/A | Kotlin + Compose | **Owner-chosen** (e.g. Apache-2.0 or GPL-3.0) | N/A | N/A |

### Companion Integration Repo Checked (for T06)
| Repo | Canonical URL | Branch | Pinned Commit SHA | Last Push (UTC) | License (Verified) |
|---|---|---|---|---|---|
| **Lawnfeed** | https://github.com/LawnchairLauncher/lawnfeed | `master` | `39ab76bad5d7be6b8d0f3519124d96f1b01ca9b4` | 2026-02-15T14:44:24Z | **NONE / Unlicensed** (no `LICENSE` file in root -> all rights reserved by default; hard blocker for direct code incorporation) |

## SDK, UI Toolkit & Key Dependency Matrix

| Candidate | `minSdk` | `targetSdk` | `compileSdk` | UI Stack | Key Dependencies / Build Complexity |
|---|---|---|---|---|---|
| **Lawnchair** | 26 | 37 | 37 | AOSP Launcher3 Views + Jetpack Compose | Huge AOSP tree (`quickstep`, `wmshell`, `hidden-api`, `platform_frameworks_libs_systemui`, `protos`, `dagger`, submodules). |
| **Neo Launcher** | 26 (30 for flavor) | 37 | 37.1 | AOSP Launcher3 Views + Compose | Heavy AOSP/Omega fork (`hidden-api`, `libs_systemui`, `wmshell`, Dagger Hilt, Room, `protos`). |
| **openLauncher** | 26 | 36 | 37 | 100% Jetpack Compose + Material 3 | Lightweight (`activity-compose`, `navigation-compose`, Room, Hilt, KSP). Niagara-inspired single-list paradigm. |
| **GraceLauncher** | 28 | 37 | 37 | 100% Jetpack Compose + Material 3 | Clean single-module (`compose-animation`, `navigation-compose`, Room, KSP). Minimalist app list + custom clock/icons. |
| **Kvaesitso** | 26 | 37 | 37.2 | 100% Jetpack Compose + Material 3 | Multi-module (`app`, `core`, `data`, `libs`, `plugins`, `services`), AGP 9.4.1, Kotlin 2.4.21, Compose `1.14.0-alpha01` (bleeding-edge alpha deps). Search-first paradigm. |
| **Olauncher** | 24 | 36 | 36 | Classic Android XML Views (`appcompat`) | Ultra-minimalist text-only launcher; zero widgets, zero icon packs, zero dashboard. |
| **Independent Kotlin Base** | 28 or 29 (configurable, covers G20 Android 11/API 30 & G35 Android 14/15) | 35 or 36 | 35 or 36 | Jetpack Compose + Android View interop (`AppWidgetHostView`) | Full control over AGP/Kotlin/Compose stable versions, zero inherited copyleft/AOSP debt, clean modular architecture. |

## License & Cost Gate (Pass/Fail)

- **Zero Cost Gate:** All 7 candidates are 100% free/open-source with zero paid APIs or mandatory subscriptions (`PASS`).
- **License Compatibility:**
  - **Apache-2.0 (Lawnchair / Greenfield):** Permissive; allows Apache-2.0 or GPL-3.0 project licensing; requires preserving AOSP/Lawnchair notices.
  - **GPL-3.0 (Neo, openLauncher, Grace, Kvaesitso, Olauncher):** Strong copyleft; forking any of these mandates releasing Launcher-D under GPL-3.0 as well. Compatible with a public open-source repo (`yttuD/Launcher-D`), provided no incompatible proprietary code is mixed.
  - **Lawnfeed:** **FAIL** for code incorporation (no license file present).
