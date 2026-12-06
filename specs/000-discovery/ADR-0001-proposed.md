# ADR-0001 (PROPOSED) — Launcher-D Code Foundation Selection

- **Status:** `PROPOSED` (Pending ChatGPT Judge / Architect decision; **NOT** self-approved by Antigravity)
- **Date:** 2026-12-06
- **Context:** L00 Discovery evaluation of 6 upstream open-source Android launchers vs. an independent Kotlin + Jetpack Compose foundation.

## Weighted Scoring Matrix (Provisional)

Per `specs/000-discovery/plan.md`:
- **Pass/Fail Gates:** License compatibility, Security/Privacy, Zero Cost.
- **Weighted Criteria (Max 100):** Compatibility (25), Feature Fit (25), Performance Evidence (20), Maintainability (15), Customization (10), Build Reproducibility (5).
- **Uncertainty Rule:** Physical Moto G20 and Emulator performance tests are `NOT_RUN` in L00. Therefore, **Performance Evidence (20 pts) is marked `UNKNOWN` (not 0 and not invented)**, and all totals are **PROVISIONAL (out of 80 measured points)**.

| Candidate | Gates (Lic/Sec/Cost) | Compat (25) | Feature Fit (25) | Perf Evidence (20) | Maint (15) | Custom (10) | Build Repro (5) | Provisional Score (/80) |
|---|---|---|---|---|---|---|---|---|
| **Independent Kotlin + Compose Base** | `PASS` | 24 | 24 | `UNKNOWN` | 14 | 10 | 5 | **77 / 80** *(Provisional)* |
| **GraceLauncher** (`e86aecf7`) | `PASS` (GPL-3.0) | 20 | 12 | `UNKNOWN` | 11 | 8 | 5 | **56 / 80** *(Provisional)* |
| **openLauncher** (`d980dbc9`) | `PASS` (GPL-3.0) | 21 | 10 | `UNKNOWN` | 12 | 5 | 5 | **53 / 80** *(Provisional)* |
| **Kvaesitso** (`04643d1e`) | `PASS` (GPL-3.0) | 18 | 14 | `UNKNOWN` | 9 | 7 | 2 *(unbuilt, alpha deps)* | **50 / 80** *(Provisional)* |
| **Lawnchair** (`2fcbb58b`) | `PASS` (Apache-2.0) | 18 | 14 | `UNKNOWN` | 5 | 8 | 2 *(unbuilt, AOSP)* | **47 / 80** *(Provisional)* |
| **Neo Launcher** (`01c5bcc1`) | `PASS` (GPL-3.0) | 17 | 14 | `UNKNOWN` | 5 | 8 | 2 *(unbuilt, AOSP)* | **46 / 80** *(Provisional)* |
| **Olauncher** (`480d8973`) | `PASS` (GPL-3.0) | 22 | 4 | `UNKNOWN` | 10 | 2 | 5 | **43 / 80** *(Provisional)* |

## Proposed Recommendation (For Judge Decision)

**Primary Recommendation:** **Independent Kotlin + Jetpack Compose Foundation** (with standard Android `AppWidgetHost` + `LauncherApps` + Room + `kotlinx.serialization`).

### Rationale
1. **Exact Paradigm Fit (FR-01 to FR-12):** None of the 6 upstream candidates implements Launcher-D's core hybrid layout (modular dashboard + left D·Feed + right D·Control + categorized colored drawer + widget stacking + Orcastrator-inspired D·Studio token system). Forking any of them would require ripping out their core UX paradigm while inheriting their technical debt.
2. **Maintainability & Clean Licensing:** Avoids AOSP Launcher3's massive `hidden-api`/`wmshell`/`quickstep` Java burden (Lawnchair/Neo), Kvaesitso's bleeding-edge alpha Compose/AGP stack, and mandatory GPL-3.0 copyleft (preserving owner freedom to choose Apache-2.0 or GPL-3.0).
3. **Device & SDK Control:** Allows pinning stable `minSdk = 28` or `29` and `compileSdk = 35` or `36`, cleanly targeting Moto G20 (lab) and Moto G35 5G (final) with zero paid dependencies.

### Viable Alternative (If Judge Prefers Forking)
- **GraceLauncher (`e86aecf7`)** or **openLauncher (`d980dbc9`)** as a reference/starting point for Kotlin + Jetpack Compose + Room scaffolding (both verified to compile cleanly locally in T03), accepting GPL-3.0 and significant UI paradigm refactoring.

## Open Uncertainties & Risks
- Physical Moto G20 baseline (`T04`) and Android Emulator runtime (`T05`) are `NOT_RUN`; performance evidence (20 pts) remains `UNKNOWN` until physical device testing is executed.
- D·Assist (`https://chatgpt.com/?temporary-chat=true`) App Link behavior on physical Android remains unverified until G20/G35 testing.
- Building `AppWidgetHost` resizing/stacking and drag-and-drop grid from scratch requires disciplined modularization in L03–L05.
