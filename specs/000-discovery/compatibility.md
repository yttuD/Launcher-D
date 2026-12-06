# T05 — Android Emulator & Platform Compatibility Analysis

- **Date:** 2026-12-06
- **Emulator Runtime Status:** `NOT_RUN` (`emulator.exe` and AVD system images are not installed in `C:\Android` or `%LOCALAPPDATA%\Android\Sdk`)
- **Static API / SDK Compatibility Status:** `PASS` (documented below; clearly distinguished from runtime verification)

## Runtime vs. Static Evidence Boundary

| Verification Layer | Status | Evidence / Limitation |
|---|---|---|
| Local Android Emulator (API 34/35/36) | `NOT_RUN` | `emulator` binary not installed locally (`evidence/t00-environment.txt`). Installing emulator + system images requires owner/environment setup (~2–4 GB download). |
| Moto G20 Physical Lab | `NOT_RUN` | Device not connected via ADB (`T04`). |
| Moto G35 5G Final Target | `DEFERRED` | Reserved for release-candidate gate per D13. |
| Static SDK / API Compatibility Audit | `PASS` | Verified against installed `android-34`, `android-35`, `android-36` SDKs and candidate `build.gradle*` files. |

## Platform & API Compatibility Matrix (Static Analysis)

| Target / Feature | Relevant Android APIs | Compatibility Notes |
|---|---|---|
| **Moto G20 (Lab)** | Android 11 (API 30) — *to be verified via `adb shell getprop` once connected* | `minSdk 26` or `minSdk 28` covers API 30 safely. All 6 upstream candidates (`minSdk` 24–28) support API 30. |
| **Moto G35 5G (Final)** | Android 14/15 (API 34/35), 120 Hz display — *to be verified at G35 gate* | Requires `targetSdk 35` or `36` for modern Play/Android behavior, edge-to-edge compliance, and predictive back gesture support. |
| **Native HOME Role (FR-01)** | `RoleManager.ROLE_HOME` (API 29+), `ACTION_MAIN` + `CATEGORY_HOME` | Supported cleanly on API 29+ without root or disabling stock launcher. |
| **AppWidget Hosting (FR-10)** | `AppWidgetHost`, `AppWidgetManager`, `ACTION_APPWIDGET_BIND` | Standard public Android API since API 3; `AppWidgetHostView` embeds cleanly inside Jetpack Compose via `AndroidView`. |
| **Notification Counts (FR-07)** | `NotificationListenerService` | Standard public API; requires explicit revocable user consent in Settings. Android 15+ restricts sensitive OTP notifications automatically. |
| **Thermal / Battery Policy (FR-08)** | `PowerManager.isPowerSaveMode`, `PowerManager.getCurrentThermalStatus()` (API 29+) | `getCurrentThermalStatus()` requires API 29+ (graceful fallback on API 28 if `minSdk 28`). |
| **APK Self-Update (FR-12)** | `PackageInstaller` + `REQUEST_INSTALL_PACKAGES` | Standard user-confirmed install flow; no silent install. |

## `minSdk` / `compileSdk` Recommendation (Input for L01)

- **`minSdk = 28` (Android 9) or `29` (Android 10):** Covers Moto G20 (API 30) and Moto G35 (API 34/35) while unlocking `RoleManager` and `PowerManager` thermal APIs cleanly.
- **`compileSdk = 35` or `36`, `targetSdk = 35` or `36`:** Matches locally installed Android SDKs (`android-34`, `android-35`, `android-36`), avoiding the `compileSdk 37` blocker observed in bleeding-edge upstream forks.
