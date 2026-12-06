# L00-R1 Disposable Discovery Spike (Kotlin + Jetpack Compose)

> **WARNING:** This is a **disposable discovery spike** authorized exclusively under `coordination/JUDGE_L00_20261206.md` (L00-R1). It is **NOT** authorized product code and **NOT** L01 implementation.

## Scope Verified
- Native Android HOME intent filter (`CATEGORY_HOME` / `CATEGORY_DEFAULT`) + public `RoleManager.ROLE_HOME` / `ACTION_HOME_SETTINGS` recovery.
- `LauncherApps` activity listing and launching.
- 3-page `HorizontalPager` (Left Feed placeholder, Center Home + Widget area, Right Control placeholder) + App Drawer modal/sheet.
- `AppWidgetHost` interop inside Jetpack Compose (`AndroidView`): bind, configure, resize, remove, and persistence across process restart, paired with a built-in synthetic `SpikeTestWidgetProvider`.
- Stable pinned toolchain: AGP `8.7.3`, Kotlin `2.0.21`, Compose BOM `2024.12.01`, `minSdk = 29` (provisional), `compileSdk = 35`, `targetSdk = 35`.
- Zero paid dependencies, zero private APIs, zero production signing.
