# T00 — Environment & Device Authorization Audit

- **Date:** 2026-12-06
- **Branch:** `discovery/l00-base-evaluation`
- **Base commit (origin/main):** `b54ad8bb495b26148888aa842a3eedc6c37adc59`
- **Executor:** Antigravity (model: Gemini 4 Neon (Low))
- **Status:** `PASS` (environment audited; physical G20 and Android Emulator currently unavailable -> T04/T05 physical/runtime execution deferred as `NOT_RUN`)

## Local Toolchain (Sanitized)

| Tool / Component | Version / Installed State | Notes |
|---|---|---|
| OS | Microsoft Windows 11 Pro (10.0.26200, 64-bit) | Shell: Windows PowerShell 5.1 |
| Git | `2.50.0.windows.1` | Cloned from `https://github.com/yttuD/Launcher-D.git` |
| GitHub CLI (`gh`) | `2.103.0` | Authenticated via HTTPS (`yttuD`, scopes: `gist, read:org, repo, workflow`) |
| Java (`JAVA_HOME`) | OpenJDK Temurin `21.0.12.1+1-LTS` | Additional JDKs present: JDK 24, Android Studio JBR |
| Android SDK (`ANDROID_HOME`) | `C:\Android` | `cmdline-tools`, `platform-tools`, `cmake`, `licenses` present |
| Android Platforms | `android-34`, `android-35`, `android-36` | Ready for modern Android compilation |
| Android Build-Tools | `34.0.0`, `35.0.0`, `36.0.0` | Ready |
| Android NDK | `26.1.10909125`, `27.1.12297006` | Ready if native deps needed |
| ADB | `1.0.41` (Version `37.0.1-15733141`) | Daemon running on tcp:5037 |
| Android Emulator / AVD | **Not installed** | No `emulator` binary or AVD images found in `C:\Android` or `%LOCALAPPDATA%\Android\Sdk` |

## Device Authorization Status

- **Moto G20 (Lab device):** `NOT_CONNECTED` (`adb devices -l` returned 0 attached devices). Per L00 instructions, no physical installation or HOME changes performed; T04 physical tests marked `NOT_RUN`.
- **Moto G35 5G (Final target):** Reserved for release-candidate validation (D13). Explicitly excluded from L00 testing.
- **Android Emulator:** Not installed locally; T05 emulator runtime execution marked `NOT_RUN` (static API/SDK compatibility documented).

## Raw Sanitized Evidence

See [evidence/t00-environment.txt](../../evidence/t00-environment.txt).
