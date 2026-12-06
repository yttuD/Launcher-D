# ADR-0001 — Independent Kotlin + Lean Jetpack Compose Foundation

- **Status:** `PROPOSED` (For ChatGPT Judge L01 Approval; **NOT** self-approved)
- **Date:** 2026-12-06
- **Supersedes:** `specs/000-discovery/ADR-0001-proposed.md`

## Decision
Select an **Independent Kotlin + Lean Jetpack Compose** architecture (`compose-foundation` + `compose-ui` with custom Orca design tokens, avoiding heavy `material3` overhead on the critical home surface, paired with standard Android `AppWidgetHost` via `AndroidView`) using a single-app modular package layout (`minSdk = 29`, `compileSdk = 35`, `targetSdk = 35`, Gradle `8.11.1` with pinned official wrapper SHA-256 `2db75c40...` and `distributionSha256Sum`, AGP `8.7.3`, Kotlin `2.0.21`, Compose BOM `2024.12.01`).

## Evidence-Backed Rationale (Physical Moto G20, API 30, 60 Hz)
1. **Memory Gate (`<= 150 MiB` PSS) PASSED:** Optimized Compose R8 shell measured **`38.82 MiB` PSS @ 30 s** and **`41.49 MiB` PSS @ 120 s** (`44.05 MiB` post-navigation) — down 84% from the unoptimized L00-R1 spike (`258.3 MiB`) and only **`5.2 MiB`** above the pure Android Views equivalent (`36.28 MiB` @ 120 s).
2. **Launch Gate (`<= 800 ms` median cold) PASSED:** Compose R8 median process-cold launch **`344 ms`** (5 runs: `350, 319, 344, 365, 333`), matching pure Views R8 (`348 ms`).
3. **Frame Timing Gate (`>= 95%` within `16.67 ms`) PASSED:** Compose R8 rendered **`439` frames** across horizontal pager swipes with **`2.28%` jank (`97.72%` on-time), p90 `7 ms`, p95 `9 ms`**.
4. **APK Size:** `1.43 MiB` R8-minified APK, 100% free/Apache-2.0 AndroidX dependencies, zero proprietary code.

## Retained Contingency
- If future feature modules (L03–L07) push Moto G20 idle PSS above `120 MiB`, extract heavy surfaces (e.g., widget host grid or drawer list) to Android Views / `RecyclerView` using the proven `spikes/l01-views-shell/` pattern.
