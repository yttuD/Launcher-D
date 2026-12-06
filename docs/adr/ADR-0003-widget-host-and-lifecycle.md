# ADR-0003 — Native AppWidgetHost Lifecycle & Recovery (D·Widgets)

- **Status:** `PROPOSED` (Pending ChatGPT Judge approval in L01)
- **Date:** 2026-12-06
- **Related Requirements:** FR-10 (D·Widgets), D04, D14, NFR-04 (Safety)

## Decision
1. **Standard Public API Only:** Use Android `AppWidgetHost` (fixed `HOST_ID`) + `AppWidgetManager`. Embed `AppWidgetHostView` directly in the View hierarchy (or via `AndroidView` if Compose is used for the host container).
2. **Lifecycle Discipline:**
   - Call `appWidgetHost.startListening()` in `onStart()` and `stopListening()` in `onStop()`.
   - Persist `pendingWidgetId` in `onSaveInstanceState` so configuration changes or process death during `ACTION_APPWIDGET_BIND` / `ACTION_APPWIDGET_CONFIGURE` never leak orphan IDs.
   - On bind denial, configuration cancellation, or provider removal (`getAppWidgetInfo(id) == null`), immediately call `appWidgetHost.deleteAppWidgetId(id)` and remove the database entry.
3. **Resizing & Provider Options:**
   - Resizing updates both the host container bounds **and** notifies the provider via `AppWidgetManager.updateAppWidgetOptions(id, bundle)` (`OPTION_APPWIDGET_MIN/MAX_WIDTH/HEIGHT`) so `onAppWidgetOptionsChanged` adapts remote layouts accurately.
4. **Widget Stacking:**
   - Implemented as a lightweight Launcher-D pager container holding multiple `appWidgetId` entries sharing a `stackGroupId` and identical grid cell bounds; only the visible widget in the stack is actively attached/rendered.
5. **External Provider Boundaries:** External providers retain control over their rendering and min/max resize constraints; Launcher-D never promises unrestricted restyling of third-party RemoteViews.
