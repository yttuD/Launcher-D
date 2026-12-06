# T05 — Android Emulator & Platform Compatibility Analysis (L00-R1 Updated)

- **Date:** 2026-12-06
- **Emulator Runtime Status:** `PASS` (Free Android Emulator `37.3.10.0` + `system-images;android-35;default;x86_64` installed via `sdkmanager` with `WHPX(10.0.26200)` active; zero elevation, zero BIOS/hypervisor changes, zero paid tools)
- **Physical Moto G20 Status:** `NOT_RUN` (awaiting owner wireless ADB pairing/connection in T04)
- **Physical Moto G35 5G Status:** `DEFERRED` (reserved for release-candidate gate per D13)

## Emulator Runtime Smoke Test Results (Compatibility ONLY — Not Physical Performance)

| APK Tested | Install | Cold Launch | PID Alive | Emulator PSS (KB) | HOME Registered | Clean Uninstall & Stock HOME Preserved |
|---|---|---|---|---|---|---|
| **Spike Debug** (`dev.launcherd.spike.l00r1.debug`) | `PASS` | `PASS` (`2427 ms`) | `PASS` (`2362`) | `65,277 KB` | `PASS` (`CATEGORY_HOME`) | `PASS` (`QuickstepLauncher`) |
| **Spike Release (Non-Prod)** (`dev.launcherd.spike.l00r1`) | `PASS` | `PASS` (`999 ms`) | `PASS` (`2455`) | `29,301 KB` | `PASS` | `PASS` (`QuickstepLauncher`) |
| **Olauncher Debug** (`app.olauncher.debug`) | `PASS` | `PASS` (`2276 ms`) | `PASS` (`2517`) | `71,328 KB` | `PASS` (role prompt) | `PASS` (`QuickstepLauncher`) |

> **Scope Caveat:** Per `benchmark-protocol.md` and `JUDGE_L00_20261206.md`, emulator timing and PSS verify **API 35 runtime compatibility only**; they do **not** represent Moto G20 or Moto G35 physical performance, frame jank, or battery usage.

## Platform & API Compatibility Summary
- `minSdk = 29` (provisional, subject to actual Moto G20 `ro.build.version.sdk` verification in T04) and `compileSdk = 35` / `targetSdk = 35` cover modern Android APIs (`RoleManager.ROLE_HOME`, `AppWidgetHost`, `LauncherApps`, `PowerManager.getCurrentThermalStatus`, `NotificationListenerService`) using locally installed stable SDKs.

## Raw Sanitized Evidence
See [evidence/t05-emulator-smoke.txt](../../evidence/t05-emulator-smoke.txt).
