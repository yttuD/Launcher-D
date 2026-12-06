# L02 — Accessibility Specification (`specs/002-design/accessibility.md`)

- **Language:** Spanish-first UI copy and accessible labels (`contentDescription` / `aria-label`).
- **Color Contrast (WCAG 2.2 AAA/AA Verified on Orca Preset):**
  - `#E6FFE6` on `#0A0F0A`: **`18.1:1`** (AAA)
  - `#66FF00` on `#0A0F0A`: **`14.4:1`** (AAA)
  - `#0A0F0A` on `#66FF00`: **`14.4:1`** (AAA)
  - `#9EB89E` on `#1A1F1A`: **`7.2:1`** (AAA)
  - No reliance on color alone: categories pair distinct color borders with explicit text labels and icons.
- **Touch Targets & Focus:** All interactive buttons, dock tiles, search bar, and bottom navigation controls enforce **`>= 48dp`** (`48px` in prototype) minimum height and visible `2px` `#66FF00` `:focus-visible` outlines.
- **Typography & Reduced Motion:** Supports 200% font scaling without clipping or horizontal overflow; honors `prefers-reduced-motion` / Android `ANIMATOR_DURATION_SCALE` by collapsing transitions to `0 ms` (`Eco`).
