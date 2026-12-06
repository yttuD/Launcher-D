# T07 — Security, Privacy, Cost & License Risk Review (L00-R1 Updated)

- **Date:** 2026-12-06
- **Status:** `PASS` (dependency/license gate for greenfield remains **PROVISIONAL** until final L01 dependency lock)

## 1. Zero-Cost Compliance (Constitution §I / NFR-01)
- **Mandatory Costs:** `$0` (local Windows 11 + OpenJDK 21 + Android SDK + free AOSP Android 35 Emulator + GitHub public repository/Releases).
- No paid APIs, subscriptions, ad networks, or trial-gated dependencies.

## 2. License Provenance & Precision (J05)
- **GPL-3.0 Upstream Candidates** (`Neo-Launcher`, `openLauncher`, `GraceLauncher`, `Kvaesitso`, `Olauncher`): Private modification of GPL-3.0 code does not itself require publication; however, **public distribution** of covered derivatives (including via a public GitHub repo or distributed APKs) carries GPL-3.0 copyleft obligations (source release under GPL-3.0, notice preservation). Reference: https://www.gnu.org/licenses/gpl-faq.html.
- **Apache-2.0 (`Lawnchair`):** Permissive; requires preserving AOSP/Lawnchair copyright and `NOTICE`/`LICENSE.txt`.
- **Lawnfeed (`39ab76bad5d7be6b8d0f3519124d96f1b01ca9b4`):** Lack of a verified license/permission in the repo root combined with reliance on an undocumented Google App overlay -> **no incorporation** (do not infer definitive legal status from missing root `LICENSE` alone; verify explicit permission/notices before any reuse).
- **Independent Kotlin + Compose Spike (`spikes/l00-r1-compose/`):** Uses standard AndroidX / Kotlin Apache-2.0 dependencies; final production dependency/license gate remains **PROVISIONAL** until L01.

## 3. SDK Inventory Reconciliation (J05)
- **At T00:** `C:\Android\platforms` had `android-34`, `android-35`, `android-36`.
- **After T03:** AGP auto-provisioned `android-37.0` during `openLauncher`/`GraceLauncher` builds.
- **Disposable Spike:** Explicitly pinned to `compileSdk = 35`, `targetSdk = 35`, `minSdk = 29` (provisional subject to Moto G20 verification).

## 4. Privacy & Sanitization Controls (NFR-02)
- Zero APK binaries, keystores, signing secrets, IP addresses, ADB pairing codes, or personal device identifiers committed to Git.
