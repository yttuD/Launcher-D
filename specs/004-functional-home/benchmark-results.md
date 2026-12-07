# Benchmark Results — Launcher-D (L03-B -> L03-B-R1 -> L03-B-R2)

## Histórico preservado (Moto G20 físico, Android 11, R8 minified)

| Iteración | Cold Start Mediana (5x) | 30s PSS | Swipe `gfxinfo` | Notas |
| --- | --- | --- | --- | --- |
| **L03-B (baseline provisional)** | `505 ms` | `40.22 MiB` | `94.93%` non-jank (`p95 = 16 ms`) | Sin iconos reales de apps ni caché de bitmaps |
| **L03-B-R1 (con iconos reales + LruCache <= 8 MiB)** | `443 ms` (`900, 449, 396, 443, 406 ms`) | `71.14 MiB` (`72,848 KB`) | `251` frames, `14` janky (`94.42%` non-jank, `p95 = 17 ms`) | Dentro de umbrales (`<= 800 ms`, `<= 150 MiB`, aviso `120 MiB`); `94.42%` proxy `NEAR_GATE` |
| **L03-B-R2 (APK actual)** | Ver nota abajo | Ver nota abajo | Ver nota abajo | Mismo motor de iconos y persistencia; G20 desconectado por rotación mDNS tras `emu kill` |

## Hashes SHA-256 de APKs L03-B-R2 (no commiteados en Git)
- `app-experimental-release.apk`: `f32c14d45a2ba2d0a8844d6534172a122cd9dc83d54853a0f833e8b05d8dd94d`
- `app-stable-release-unsigned.apk`: `ff335790f2cc39dc7b65f775e1f2c7564d0a60fdb0bdb8be2b5ecdc0e43c1779`

## Alcance honesto
- **Moto G35 5G:** No tocado (reservado para RC final). No se extrapolan métricas al G35.
- **Coste:** `$0`.
