# ADR-0001 (PROPOSED, L00-R1) — Launcher-D Code Foundation Selection

- **Status:** `PROPOSED` (Pending ChatGPT Judge / Architect decision; **NOT** self-approved)
- **Date:** 2026-12-06
- **Revision:** L00-R1 (updated with real physical Moto G20 T04 + API 35 Emulator T05 measurements; separates **Measured**, **Projected**, and **Unknown** per `JUDGE_L00_20261206.md` J03).

## Evidence-Backed Evaluation Matrix

| Candidate | Gates (Lic/Sec/Cost) | Build & Repeatability (Measured) | Emulator API 35 Runtime (Measured) | Physical Moto G20 (Measured, API 30) | Paradigm / Feature Fit (Projected) | Maintainability & Risk |
|---|---|---|---|---|---|---|
| **Independent Kotlin + Compose** (`spikes/l00-r1-compose`) | `PASS` (Provisional; Apache-2.0 AndroidX) | `PASS` — Debug `21.34 MB` (bit-for-bit repeatable), Release R8 `1.52 MB` | `PASS` — Cold `999 ms`, `29.3 MB` PSS, `CATEGORY_HOME` | `PASS` — Median cold **`717 ms`** (5 runs), **`258.3 MB` PSS** | **High (Projected):** Built natively for 3-page pager + drawer + `AppWidgetHost` + D·Studio | **Medium risk:** Must optimize Compose PSS on 3.4 GB RAM devices (258 MB spike vs. 77 MB Olauncher) and build widget/grid from scratch; evaluate Views/hybrid if needed. |
| **Olauncher** (`480d8973`) | `PASS` (GPL-3.0 on distribution) | `PASS` — Debug `7.00 MB` (**bit-for-bit repeatable**) | `PASS` — Cold `2276 ms` (debug), `71.3 MB` PSS | `PASS` — Median cold **`1238 ms`** (debug, 5 runs), **`76.9 MB` PSS** | **Very Low (Projected):** Text-only XML; >95% rewrite required | Low memory footprint, but wrong paradigm |
| **GraceLauncher** (`e86aecf7`) | `PASS` (GPL-3.0 on distribution) | `PASS` (1 run, Debug `55.89 MB`, not repeated) | `NOT_RUN` | `NOT_RUN` | **Low-Med (Projected):** Single-list + clock; lacks lateral multi-page desktop | Medium (Compose + Room, `compileSdk 37`, heavy debug APK) |
| **openLauncher** (`d980dbc9`) | `PASS` (GPL-3.0 on distribution) | `PASS` (1 run, Debug `13.32 MB`, not repeated) | `NOT_RUN` | `NOT_RUN` | **Low (Projected):** Niagara single-list paradigm | Low-Med (Compose + Hilt + Room, `compileSdk 37`) |
| **Kvaesitso** (`04643d1e`) | `PASS` (GPL-3.0 on distribution) | `NOT_RUN` (alpha toolchain) | `NOT_RUN` | `NOT_RUN` | **Medium (Projected):** Search-first vertical feed | High fragility (`AGP 9.4.1`, `Compose 1.14.0-alpha01`, `compileSdk 37.2`) |
| **Lawnchair** (`2fcbb58b`) | `PASS` (Apache-2.0) | `NOT_RUN` (AOSP tree) | `NOT_RUN` | `NOT_RUN` | **Medium (Projected):** Classic AOSP grid | Very High (AOSP `hidden-api`, `quickstep`, `wmshell`) |
| **Neo Launcher** (`01c5bcc1`) | `PASS` (GPL-3.0 on distribution) | `NOT_RUN` (AOSP tree) | `NOT_RUN` | `NOT_RUN` | **Medium (Projected):** Classic AOSP grid | Very High (AOSP/Omega legacy Java/Kotlin) |

## Proposed Recommendation (Pending Judge Approval)

- **Primary Recommendation:** **Independent Kotlin + Jetpack Compose Foundation** (`minSdk = 29`, `compileSdk = 35`, `targetSdk = 35`), verified buildable (`1.52 MB` minified release APK), API 35 emulator-compatible (`T05`), and physical Moto G20 API 30-compatible (`T04`, `717 ms` median cold launch).
- **Explicit Risk / Action for L01:** The Compose spike measured `258.3 MB` TOTAL PSS on Moto G20 (vs. `76.9 MB` for XML-based Olauncher). L01/L03 must include memory profiling and a strict PSS budget (`<= 150 MB` idle target on G20), keeping a Views/hybrid shell option open if Compose memory cannot be bounded.
