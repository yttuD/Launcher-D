# Benchmark Results — Launcher-D (L03-B -> L03-B-R1 -> L03-B-R3)

## Histórico preservado + Medición fresca R3 (Moto G20 físico, Android 11, R8 minified)

| Iteración | Cold Start (1.º separado / Mediana 5x) | 30s PSS | Post-ciclos + reposo PSS | Swipe `gfxinfo` | Estado |
| --- | --- | --- | --- | --- | --- |
| **L03-B (histórico baseline)** | `505 ms` mediana | `40.22 MiB` | N/A | `94.93%` non-jank (`p95 = 16 ms`) | Histórico |
| **L03-B-R1 (histórico)** | `900 ms` 1.º / `443 ms` mediana (`900, 449, 396, 443, 406`) | `71.14 MiB` (`72,848 KB`) | N/A | `251` frames, `14` janky (`94.42%`, `p95 = 17 ms`) | Histórico |
| **L03-B-R3 (FRESCO, APK actual)** | `1680 ms` 1.º / **`427 ms` mediana** (`1680, 430, 427, 409, 419`) | **`45.62 MiB`** (`46,717 KB`) | **`53.35 MiB`** (`54,627 KB`, 15s reposo tras 5 ciclos swipe) | `315` frames, `17` janky (**`94.60%` non-jank**, `p95 = 17 ms`) | **FRESCO PASS** (`<= 800 ms`, `<= 150 MiB`, aviso `120 MiB`; proxy `NEAR_GATE`) |

## Hashes SHA-256 de APKs L03-B-R3 (no commiteados en Git)
- `app-experimental-release.apk`: `4d8f7eded8461bd3322c3c99bfd85ff93f03154e07ed770bc593fec05bba3057` (`INSTALL=Performing Streamed Install Success` en Moto G20)
- `app-stable-release-unsigned.apk`: `55ee2fff21ffd1ca37f0794c687fbb7da0757d132bd1837ddf0b88279cb9cba7`

## Stock HOME y límites honestos
- **Moto G20 stock HOME:** intacto (`android/com.android.internal.app.ResolverActivity`).
- **Moto G35 5G:** no tocado (reservado para RC final). No se extrapolan métricas al G35.
- **Deadline / energía real:** diferido a L07 (`gfxinfo` reportado como proxy).
- **Coste:** `$0`.
