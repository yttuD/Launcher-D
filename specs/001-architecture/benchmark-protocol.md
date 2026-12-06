# L01 — Physical Moto G20 Benchmark Protocol (`specs/001-architecture/benchmark-protocol.md`)

- **Device:** Physical Moto G20 (`moto g(20)`, Android 11 / API 30, `arm64-v8a`, `3,570,364 kB` RAM, 60 Hz display) via authorized wireless ADB. Moto G35 5G is strictly excluded.
- **Matched Build Parity:** Both `spikes/l01-compose-shell` and `spikes/l01-views-shell` are compiled as **R8-minified, resource-shrunk `release` builds** (non-production debug keystore) with identical Gradle 8.11.1 / AGP 8.7.3 / Kotlin 2.0.21 toolchains and equivalent 3-page + `LauncherApps` + `AppWidgetHost` functionality.
- **Launch Separation (A04):**
  1. First-install cold launch (Run #0, ART/shader warmup) is reported **separately**.
  2. Subsequent **5x process-cold launches** (`am force-stop` -> `am start -W`) are recorded individually with median.
  3. Motorola Stock (`com.motorola.launcher3`) is **never** force-stopped; only safe warm/HOME timing and settled idle PSS are recorded, with explicit limitations. Foreground `0 ms` calls are never counted as launches.
- **Memory Protocol (A05):**
  - Capture `dumpsys meminfo <pkg>` (`TOTAL PSS`, `TOTAL RSS`, `SWAP PSS`) after **30 s** and **120 s** of settled foreground idle, plus post-navigation growth check.
  - Engineering Gate: Median idle `TOTAL PSS <= 150 MiB` (`153,600 KiB`) on Moto G20.
- **Frame Timing:**
  - Execute automated swipe/scroll cycles (`input swipe`) to accumulate `>= 100` frames per candidate and capture `dumpsys gfxinfo <pkg>` (`Total frames rendered`, `Janky frames`, `90th/95th percentile`). 60 Hz deadline = `16.67 ms`.
- **Extended Battery Protocol (Deferred to L07):**
  - No battery claims from short runs; L07 will run matched 2-hour screen-on/idle cycles with `dumpsys batterystats --reset` on unplugged hardware.
