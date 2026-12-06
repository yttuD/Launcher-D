# ADR-0001 (PROPOSED, L00-R1) — Launcher-D Code Foundation Selection

- **Status:** `PROPOSED` (Pending ChatGPT Judge / Architect decision; **NOT** self-approved)
- **Date:** 2026-12-06
- **Revision:** L00-R1 (replaces projected/unmeasured scores from L00 with an evidence-backed rubric separating **Measured**, **Projected**, and **Unknown**, per `JUDGE_L00_20261206.md` J03).

## Evidence-Backed Evaluation Matrix

> **Scoring Discipline (J03):** Capabilities that are not yet built or tested on physical hardware are marked **Projected** or **UNKNOWN** — never scored as measured proof. Compose is **not** assumed automatically superior to Views; physical Moto G20 benchmarking (T04) is required before finalizing architecture or L01 performance thresholds.

| Candidate | Gates (Lic/Sec/Cost) | Build & Repeatability (Measured) | Emulator API 35 Runtime (Measured) | Physical Moto G20 Perf (Measured) | Paradigm / Feature Fit (Projected) | Maintainability & Risk |
|---|---|---|---|---|---|---|
| **Independent Kotlin + Compose** (`spikes/l00-r1-compose`) | `PASS` (Provisional; Apache-2.0 AndroidX) | `PASS` — Debug `21.34 MB` (bit-for-bit repeatable), Release R8 `1.52 MB` | `PASS` — Cold `999 ms` (release), `29.3 MB` PSS, `CATEGORY_HOME` verified | `UNKNOWN` (`NOT_RUN` — awaiting G20) | **High (Projected):** Built natively for 3-page pager + drawer + `AppWidgetHost` + D·Studio | **Medium risk:** Must build widget resize/stack, icon-pack loader, and drag-and-drop grid from scratch; if Compose janks on G20, evaluate Views/hybrid. |
| **GraceLauncher** (`e86aecf7`) | `PASS` (GPL-3.0 on distribution) | `PASS` (1 run, Debug `55.89 MB`, not repeated) | `NOT_RUN` | `UNKNOWN` (`NOT_RUN`) | **Low-Med (Projected):** Single-list + clock; lacks lateral multi-page desktop | Medium (Compose + Room, `compileSdk 37`, heavy debug APK) |
| **openLauncher** (`d980dbc9`) | `PASS` (GPL-3.0 on distribution) | `PASS` (1 run, Debug `13.32 MB`, not repeated) | `NOT_RUN` | `UNKNOWN` (`NOT_RUN`) | **Low (Projected):** Niagara single-list paradigm | Low-Med (Compose + Hilt + Room, `compileSdk 37`) |
| **Olauncher** (`480d8973`) | `PASS` (GPL-3.0 on distribution) | `PASS` — Debug `7.00 MB` (**bit-for-bit repeatable**) | `PASS` — Cold `2276 ms` (debug), `71.3 MB` PSS | `UNKNOWN` (`NOT_RUN`) | **Very Low (Projected):** Text-only XML; >95% rewrite required | Low codebase size, but wrong paradigm |
| **Kvaesitso** (`04643d1e`) | `PASS` (GPL-3.0 on distribution) | `NOT_RUN` (alpha toolchain) | `NOT_RUN` | `UNKNOWN` (`NOT_RUN`) | **Medium (Projected):** Search-first vertical feed | High fragility (`AGP 9.4.1`, `Compose 1.14.0-alpha01`, `compileSdk 37.2`) |
| **Lawnchair** (`2fcbb58b`) | `PASS` (Apache-2.0) | `NOT_RUN` (AOSP tree) | `NOT_RUN` | `UNKNOWN` (`NOT_RUN`) | **Medium (Projected):** Classic AOSP grid | Very High (AOSP `hidden-api`, `quickstep`, `wmshell`) |
| **Neo Launcher** (`01c5bcc1`) | `PASS` (GPL-3.0 on distribution) | `NOT_RUN` (AOSP tree) | `NOT_RUN` | `UNKNOWN` (`NOT_RUN`) | **Medium (Projected):** Classic AOSP grid | Very High (AOSP/Omega legacy Java/Kotlin) |

## Proposed Recommendation (Provisional, Pending Judge & T04 G20 Evidence)

- **Provisional Primary Recommendation:** **Independent Kotlin + Jetpack Compose Foundation** (with standard Android `AppWidgetHost` + `LauncherApps` + Room), proven buildable (`1.52 MB` minified release APK) and API 35 runtime-compatible via the disposable spike `spikes/l00-r1-compose/`.
- **Contingency:** If physical Moto G20 benchmarking (T04) reveals Compose frame-timing regressions on API 30 / low-RAM hardware, compare a minimal Android Views or hybrid shell before locking L01.
- **L01 Numeric Thresholds:** Deferred until real Moto G20 stock baseline is captured in T04 (no fabricated thresholds).
