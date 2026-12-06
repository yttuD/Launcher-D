package dev.launcherd

import dev.launcherd.core.persistence.LauncherState
import dev.launcherd.core.widgets.WidgetReconciler
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class WidgetReconciliationTest {
    @Test
    fun reconcilesPendingAndOrphanIdsAfterProcessDeath() {
        val state = LauncherState(hostedWidgetId = 10, pendingWidgetId = 11)
        val res = WidgetReconciler.reconcile(
            state = state,
            hostAllocatedIds = intArrayOf(10, 11, 99),
            hasValidProvider = { it == 10 }
        )
        assertEquals(10, res.nextState.hostedWidgetId)
        assertEquals(LauncherState.INVALID_WIDGET_ID, res.nextState.pendingWidgetId)
        assertTrue(res.orphanIdsToDelete.containsAll(listOf(11, 99)))
        assertEquals(2, res.orphanIdsToDelete.size)
    }

    @Test
    fun clearsHostedWidgetWhenProviderRemoved() {
        val state = LauncherState(hostedWidgetId = 10)
        val res = WidgetReconciler.reconcile(
            state = state,
            hostAllocatedIds = intArrayOf(10),
            hasValidProvider = { false }
        )
        assertEquals(LauncherState.INVALID_WIDGET_ID, res.nextState.hostedWidgetId)
        assertEquals(listOf(10), res.orphanIdsToDelete)
    }

    @Test
    fun commitReplacementDeletesOldOnlyAfterSuccess() {
        val state = LauncherState(hostedWidgetId = 10, pendingWidgetId = 12)
        val (next, oldToDelete) = WidgetReconciler.commitReplacement(state, 12)
        assertEquals(12, next.hostedWidgetId)
        assertEquals(LauncherState.INVALID_WIDGET_ID, next.pendingWidgetId)
        assertEquals(10, oldToDelete)
    }
}
