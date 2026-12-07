package dev.launcherd.core.widgets

import dev.launcherd.core.persistence.LauncherState
import dev.launcherd.core.persistence.PendingWidgetPhase

data class ReconciliationResult(
    val nextState: LauncherState,
    val ownedOrphanIdsToDelete: List<Int>
)

object WidgetReconciler {
    /**
     * Reconciles ONLY host-owned IDs (present in hostAllocatedIds).
     * - If hasActiveInFlightTx is true (activity rotation during external bind/config dialog),
     *   preserves pendingWidgetId so the in-flight dialog can complete cleanly!
     * - If hasActiveInFlightTx is false (fresh process start / crash recovery),
     *   marks any stale pendingWidgetId (if owned by host) for deletion.
     * - Never deletes an ID not in hostAllocatedIds.
     */
    fun reconcile(
        state: LauncherState,
        hostAllocatedIds: IntArray,
        hasActiveInFlightTx: Boolean,
        hasValidProvider: (Int) -> Boolean
    ): ReconciliationResult {
        val ownedSet = hostAllocatedIds.toSet()
        val orphans = mutableListOf<Int>()
        var nextHosted = state.hostedWidgetId
        var nextPending = state.pendingWidgetId
        var nextPhase = state.pendingPhase
        var nextProvider = state.pendingProvider

        if (nextPending != LauncherState.INVALID_WIDGET_ID && !hasActiveInFlightTx) {
            if (nextPending in ownedSet) orphans.add(nextPending)
            nextPending = LauncherState.INVALID_WIDGET_ID
            nextPhase = PendingWidgetPhase.NONE
            nextProvider = ""
        }

        if (nextHosted != LauncherState.INVALID_WIDGET_ID) {
            if (nextHosted !in ownedSet) {
                // Persisted ID is not owned by this host: clear state without deleting unowned ID
                nextHosted = LauncherState.INVALID_WIDGET_ID
            } else if (!hasValidProvider(nextHosted)) {
                orphans.add(nextHosted)
                nextHosted = LauncherState.INVALID_WIDGET_ID
            }
        }

        for (id in ownedSet) {
            if (id != nextHosted && id != nextPending && id !in orphans) {
                orphans.add(id)
            }
        }

        val nextState = state.copy(
            hostedWidgetId = nextHosted,
            pendingWidgetId = nextPending,
            pendingPhase = nextPhase,
            pendingProvider = nextProvider
        )
        return ReconciliationResult(nextState, orphans)
    }

    /**
     * Prepares replacement commit: returns (nextState, oldHostedIdToDeleteAfterDurableSave).
     * Caller MUST persist nextState durably BEFORE deleting oldHostedIdToDeleteAfterDurableSave.
     */
    fun prepareReplacementCommit(state: LauncherState, newWidgetId: Int): Pair<LauncherState, Int?> {
        val oldToDelete = state.hostedWidgetId.takeIf {
            it != LauncherState.INVALID_WIDGET_ID && it != newWidgetId
        }
        val next = state.copy(
            hostedWidgetId = newWidgetId,
            pendingWidgetId = LauncherState.INVALID_WIDGET_ID,
            pendingPhase = PendingWidgetPhase.NONE,
            pendingProvider = ""
        )
        return next to oldToDelete
    }
}
