# L01 — Architecture Specification (`specs/001-architecture/spec.md`)

- **Status:** `PROPOSED` (L01 Architecture & Performance Foundations; no L02 branding or L03 product implementation)
- **Authority:** `coordination/JUDGE_L00_R1_20261206.md`, `coordination/L01_ARCHITECTURE_TASKS.md`
- **Normative Requirements:** FR-01 through FR-12 and NFR-01 through NFR-06 (`specs/000-discovery/spec.md`, `clarifications.md` D01–D15).

## Scope of L01
1. **Single-App Modular Package Architecture:** One Android application module (`:app`) with strict internal package boundaries (`core`, `home`, `organizer`, `search`, `widgets`, `studio`, `motion`, `vault`, `update`, `optional/assist`, `optional/feed`, `optional/control`, `optional/pulse`) to minimize Gradle build overhead and DEX/memory footprint, unless later complexity justifies multi-module extraction.
2. **Offline Core & Optional Network Isolation:** Core launcher (FR-01, FR-02, FR-03 local, FR-05, FR-08, FR-09, FR-10, FR-11) operates 100% offline with zero network permissions required for core flows. Network access is strictly isolated to optional modules (`D·Feed` RSS, `D·Update` GitHub Releases check).
3. **Physical Moto G20 Engineering Gates (A05):**
   - Median idle `TOTAL PSS <= 150 MiB` at settled 30s and 120s (no unexplained sustained growth).
   - Median post-warmup process-cold launch `<= 800 ms` (first-install reported separately).
   - Frame timing target `>= 95%` within refresh deadline (60 Hz: `16.67 ms`; 90 Hz: `11.11 ms` if supported).
   - **Mandatory Contingency:** Compare R8-minified Compose shell vs. equivalent R8-minified Views shell on physical Moto G20 before locking the UI toolkit for L03.
