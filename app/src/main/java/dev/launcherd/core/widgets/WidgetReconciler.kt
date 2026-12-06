package dev.launcherd.core.widgets

import dev.launcherd.core.persistence.LauncherState

data class ReconciliationResult(
    val nextState: LauncherState,
    val orphanIdsToDelete: List<Int>
)

object WidgetReconciler {
    /**
     * Reconciles allocated AppWidgetHost IDs against persisted LauncherState.
     * - Any pendingWidgetId left over after process death is marked for deletion.
     * - Any host ID not matching a valid hostedWidgetId is marked as orphan for deletion.
     * - If hostedWidgetId's provider no longer exists, clears hostedWidgetId and deletes it.
     */
    fun reconcile(
        state: LauncherState,
        hostAllocatedIds: IntArray,
        hasValidProvider: (Int) -> Boolean
    ): ReconciliationResult {
        val orphans = mutableListOf<Int>()
        var nextHosted = state.hostedWidgetId

        if (state.pendingWidgetId != LauncherState.INVALID_WIDGET_ID) {
            orphans.add(state.pendingWidgetId)
        }
        if (nextHosted != LauncherState.INVALID_WIDGET_ID && !hasValidProvider(nextHosted)) {
            orphans.add(nextHosted)
            nextHosted = LauncherState.INVALID_WIDGET_ID
        }
        for (id in hostAllocatedIds) {
            if (id != nextHosted && id !in orphans) {
                orphans.add(id)
            }
        }
        val nextState = state.copy(
            hostedWidgetId = nextHosted,
            pendingWidgetId = LauncherState.INVALID_WIDGET_ID
        )
        return ReconciliationResult(nextState, orphans)
    }

    /**
     * Commits a newly configured replacement widget: returns the old hostedWidgetId
     * to delete ONLY AFTER replacement succeeds (never before!).
     */
    fun commitReplacement(state: LauncherState, newWidgetId: Int): Pair<LauncherState, Int?> {
        val oldToDelete = state.hostedWidgetId.takeIf {
            it != LauncherState.INVALID_WIDGET_ID && it != newWidgetId
        }
        val next = state.copy(
            hostedWidgetId = newWidgetId,
            pendingWidgetId = LauncherState.INVALID_WIDGET_ID
        )
        return next to oldToDelete
    }
}
