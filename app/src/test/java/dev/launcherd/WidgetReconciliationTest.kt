package dev.launcherd

import dev.launcherd.core.persistence.LauncherState
import dev.launcherd.core.persistence.PendingWidgetPhase
import dev.launcherd.core.widgets.WidgetReconciler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetReconciliationTest {
    @Test
    fun preservesPendingIdDuringActivityRotation() {
        val state = LauncherState(hostedWidgetId = 10, pendingWidgetId = 11, pendingPhase = PendingWidgetPhase.BINDING)
        val res = WidgetReconciler.reconcile(
            state = state,
            hostAllocatedIds = intArrayOf(10, 11),
            hasActiveInFlightTx = true,
            hasValidProvider = { it == 10 }
        )
        assertEquals(11, res.nextState.pendingWidgetId)
        assertTrue(res.ownedOrphanIdsToDelete.isEmpty())
    }

    @Test
    fun deletesOwnedPendingAndOrphanIdsAfterProcessDeath() {
        val state = LauncherState(hostedWidgetId = 10, pendingWidgetId = 11, pendingPhase = PendingWidgetPhase.BINDING)
        val res = WidgetReconciler.reconcile(
            state = state,
            hostAllocatedIds = intArrayOf(10, 11, 99),
            hasActiveInFlightTx = false,
            hasValidProvider = { it == 10 }
        )
        assertEquals(10, res.nextState.hostedWidgetId)
        assertEquals(LauncherState.INVALID_WIDGET_ID, res.nextState.pendingWidgetId)
        assertTrue(res.ownedOrphanIdsToDelete.containsAll(listOf(11, 99)))
        assertEquals(2, res.ownedOrphanIdsToDelete.size)
    }

    @Test
    fun neverDeletesUnownedPersistedHostedId() {
        val state = LauncherState(hostedWidgetId = 777)
        val res = WidgetReconciler.reconcile(
            state = state,
            hostAllocatedIds = intArrayOf(),
            hasActiveInFlightTx = false,
            hasValidProvider = { false }
        )
        assertEquals(LauncherState.INVALID_WIDGET_ID, res.nextState.hostedWidgetId)
        assertTrue(res.ownedOrphanIdsToDelete.isEmpty())
    }

    @Test
    fun prepareReplacementCommitPreservesOldUntilDurableSave() {
        val state = LauncherState(hostedWidgetId = 10, pendingWidgetId = 12)
        val (next, oldToDelete) = WidgetReconciler.prepareReplacementCommit(state, 12)
        assertEquals(12, next.hostedWidgetId)
        assertEquals(LauncherState.INVALID_WIDGET_ID, next.pendingWidgetId)
        assertEquals(10, oldToDelete)
    }
}
