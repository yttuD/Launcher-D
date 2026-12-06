# L02 — Design System & Adaptive Motion (`specs/002-design/design-system.md`)

- **Token Source of Truth:** `design/launcher-d/tokens/tokens.json`
- **Target Implementation:** Lean Jetpack Compose (`compose-foundation` + `compose-ui`, custom accessible primitives, zero `material3` overhead on the home surface).

## 1. Semantic Theme Presets
- **Orca (Default):** `#0A0F0A` bg, `#1A1F1A` surface, `#66FF00` primary accent, `#22CC44` secondary, `#E6FFE6` light text.
- **Obsidian (AMOLED Stealth):** Pure `#000000` bg, `#111315` surface, `#4ADE80` accent.
- **Titanium (Refined Neutral):** `#121417` bg, `#1D2126` surface, `#7DD3FC` cool accent.

## 2. Adaptive Motion Policy (`D·Motion`, FR-08)
| Profile | Page Transition | Drawer Transition | Blur / Continuous Anim | Trigger |
|---|---|---|---|---|
| **Eco** | `0 ms` (instant) | `0 ms` | Disabled | User choice, Android Battery Saver, `ANIMATOR_DURATION_SCALE == 0`, or thermal `>= MODERATE` |
| **Balanced (Default)** | `220 ms` (`cubic-bezier(0.2, 0, 0, 1)`) | `200 ms` | Disabled | Default everyday mode |
| **Ultra (Optional)** | `280 ms` (`cubic-bezier(0.16, 1, 0.3, 1)`) | `260 ms` | Disabled by default (opt-in only on capable hardware) | User opt-in when not thermally throttled |

- **Zero continuous background animations, zero live polling, zero expensive blur by default.**
