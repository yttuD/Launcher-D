# T04 — Moto G20 Baseline & Candidate Performance Results

- **Date:** 2026-12-06
- **Device Target (Lab):** Moto G20 (`adb devices -l` -> 0 attached devices)
- **Device Target (Final):** Moto G35 5G (explicitly deferred per D13; not tested in L00)
- **Status:** `NOT_RUN` (Blocked on physical Moto G20 USB/wireless ADB connection and owner consent)

## Verification Summary

| Scenario (per `benchmark-protocol.md`) | Moto G20 Stock Baseline | Candidate Builds | Status | Reason |
|---|---|---|---|---|
| Device metadata capture (OS/API, ABI, RAM, refresh rate, thermal) | — | — | `NOT_RUN` | Moto G20 not connected via ADB |
| Cold / warm HOME launch | — | — | `NOT_RUN` | Moto G20 not connected via ADB |
| App drawer open / close | — | — | `NOT_RUN` | Moto G20 not connected via ADB |
| App search incremental latency | — | — | `NOT_RUN` | Moto G20 not connected via ADB |
| Lateral page swipe | — | — | `NOT_RUN` | Moto G20 not connected via ADB |
| Frame timing / jank (`dumpsys gfxinfo`) | — | — | `NOT_RUN` | Moto G20 not connected via ADB |
| Memory PSS (`dumpsys meminfo`) | — | — | `NOT_RUN` | Moto G20 not connected via ADB |
| Idle CPU / process restart recovery | — | — | `NOT_RUN` | Moto G20 not connected via ADB |
| Battery / energy proxy | — | — | `NOT_RUN` | Moto G20 not connected; short runs not conclusive per protocol |

## Compliance Notes

- Per Constitution §VI and `benchmark-protocol.md`, **zero metrics have been invented or extrapolated**.
- No APK was installed and no HOME role was modified.
- **Unblock requirement:** Owner connects Moto G20 via authorized USB or wireless ADB with explicit consent to install experimental debug APKs while preserving stock HOME.
