package dev.launcherd

import dev.launcherd.core.persistence.AtomicStateStore
import dev.launcherd.core.persistence.LauncherState
import dev.launcherd.core.persistence.PendingWidgetPhase
import dev.launcherd.core.widgets.WidgetHostBridge
import dev.launcherd.core.widgets.WidgetProviderMeta
import dev.launcherd.core.widgets.WidgetTransactionCoordinator
import dev.launcherd.core.widgets.WidgetUiCommand
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.IOException

class WidgetTransactionCoordinatorTest {
    @get:Rule
    val tmp = TemporaryFolder()

    private class FakeWidgetHost : WidgetHostBridge {
        private var nextId = 100
        val allocated = mutableSetOf<Int>()
        val deleted = mutableListOf<Int>()
        val providers = mutableMapOf<Int, WidgetProviderMeta>()
        var autoBind = false
        var lastOptions: Triple<Int, Int, Int>? = null

        override fun allocateAppWidgetId(): Int {
            val id = nextId++
            allocated.add(id)
            return id
        }

        override fun deleteAppWidgetId(appWidgetId: Int) {
            allocated.remove(appWidgetId)
            providers.remove(appWidgetId)
            deleted.add(appWidgetId)
        }

        override fun getAppWidgetIds(): IntArray = allocated.toIntArray()

        override fun bindAppWidgetIdIfAllowed(appWidgetId: Int, providerShortName: String): Boolean {
            if (!autoBind) return false
            providers[appWidgetId] = WidgetProviderMeta(providerShortName, null)
            return true
        }

        override fun getProviderMeta(appWidgetId: Int): WidgetProviderMeta? = providers[appWidgetId]

        override fun updateAppWidgetOptions(appWidgetId: Int, widthDp: Int, heightDp: Int) {
            lastOptions = Triple(appWidgetId, widthDp, heightDp)
        }
    }

    @Test
    fun staleBindCallbackCannotCancelActiveTransaction() {
        val store = AtomicStateStore(tmp.root)
        val host = FakeWidgetHost()
        val coord = WidgetTransactionCoordinator(store, host)
        coord.loadAndReconcileSync()

        var cmd1: WidgetUiCommand? = null
        coord.attach { _, cmd -> if (cmd != null) cmd1 = cmd }
        coord.startBindSync("dev.launcherd/.WidgetA", 280)
        val launch1 = cmd1 as WidgetUiCommand.LaunchBind

        // Cancel tx1 cleanly
        coord.onBindResultSync(launch1.txToken, resultOk = false, returnedId = launch1.widgetId, widthDp = 280)
        assertEquals(LauncherState.INVALID_WIDGET_ID, coord.currentSnapshot().state.pendingWidgetId)

        // Start tx2
        var cmd2: WidgetUiCommand? = null
        coord.attach { _, cmd -> if (cmd != null) cmd2 = cmd }
        coord.startBindSync("dev.launcherd/.WidgetA", 280)
        val launch2 = cmd2 as WidgetUiCommand.LaunchBind
        assertTrue(launch2.txToken > launch1.txToken)

        // Deliver a STALE callback with launch1.txToken -> MUST NOT cancel tx2!
        coord.onBindResultSync(launch1.txToken, resultOk = false, returnedId = launch1.widgetId, widthDp = 280)
        assertEquals(launch2.widgetId, coord.currentSnapshot().state.pendingWidgetId)
        assertEquals(PendingWidgetPhase.BINDING, coord.currentSnapshot().state.pendingPhase)
    }

    @Test
    fun resizeAndRemoveRejectedWhileBindTransactionInFlight() {
        val store = AtomicStateStore(tmp.root)
        val host = FakeWidgetHost()
        host.autoBind = true
        val coord = WidgetTransactionCoordinator(store, host)
        coord.loadAndReconcileSync()

        // First widget committed
        coord.startBindSync("dev.launcherd/.WidgetA", 280)
        val firstId = coord.currentSnapshot().state.hostedWidgetId
        assertTrue(firstId > 0)

        // Start second replacement bind that requires system dialog
        host.autoBind = false
        coord.startBindSync("dev.launcherd/.WidgetA", 280)
        assertEquals(PendingWidgetPhase.BINDING, coord.currentSnapshot().state.pendingPhase)

        // Resize and remove MUST be rejected while tx is active
        val afterResize = coord.resizeHostedSync(280)
        assertEquals(120, afterResize.state.widgetHeightDp)
        assertTrue(afterResize.statusMessage.contains("en curso"))

        val afterRemove = coord.removeHostedSync()
        assertEquals(firstId, afterRemove.state.hostedWidgetId)
        assertTrue(afterRemove.statusMessage.contains("en curso"))
    }

    @Test
    fun failedCommitDoesNotDeleteNewIdBeforeDurableCleanup() {
        var failWrites = false
        val store = AtomicStateStore(tmp.root) { target, bytes ->
            if (failWrites) throw IOException("Disk full")
            AtomicStateStore.defaultWriteAtomic(target, bytes)
        }
        val host = FakeWidgetHost()
        val coord = WidgetTransactionCoordinator(store, host)
        coord.loadAndReconcileSync()

        var launch: WidgetUiCommand.LaunchBind? = null
        coord.attach { _, cmd -> if (cmd is WidgetUiCommand.LaunchBind) launch = cmd }
        coord.startBindSync("dev.launcherd/.WidgetA", 280)
        assertNotNull(launch)
        val pendingId = launch!!.widgetId
        host.providers[pendingId] = WidgetProviderMeta("dev.launcherd/.WidgetA", null)

        // Inject write failure during commit AND rollback
        failWrites = true
        val afterFail = coord.onBindResultSync(launch!!.txToken, resultOk = true, returnedId = pendingId, widthDp = 280)
        // newId must NOT be deleted when durable rollback also failed
        assertFalse(pendingId in host.deleted)
        assertTrue(pendingId in host.allocated)
        assertTrue(afterFail.statusMessage.contains("reconciliación"))
    }

    @Test
    fun buffersUiCommandAcrossActivityDetachAndReattach() {
        val store = AtomicStateStore(tmp.root)
        val host = FakeWidgetHost()
        val coord = WidgetTransactionCoordinator(store, host)
        coord.loadAndReconcileSync()

        // No listener attached when startBind runs (simulates rotation gap)
        val id1 = coord.attach { _, _ -> }
        coord.detach(id1)
        coord.startBindSync("dev.launcherd/.WidgetA", 280)

        var delivered: WidgetUiCommand? = null
        coord.attach { _, cmd -> delivered = cmd }
        assertTrue(delivered is WidgetUiCommand.LaunchBind)
    }

    @Test
    fun saveLayoutSurvivesActivityRecreationAndSubsequentWidgetBind() {
        val store = AtomicStateStore(tmp.root)
        val host = FakeWidgetHost()
        host.autoBind = true
        val coord = WidgetTransactionCoordinator(store, host)
        coord.loadAndReconcileSync()

        val favs = listOf("0:com.a/.A", "0:com.b/.B")
        val pages = listOf(dev.launcherd.core.persistence.DesktopPage("p1", "Trabajo", listOf("0:com.c/.C")))
        assertTrue(coord.saveLayoutSync(favs, pages, dockConfigured = true).isSuccess)

        // Simulate Activity recreation in same process: new attach BEFORE old detach
        var recreatedState: LauncherState? = null
        val oldListener = coord.attach { _, _ -> }
        val newListener = coord.attach { snap, _ -> recreatedState = snap.state }
        coord.detach(oldListener) // Must NOT clear newListener!

        assertEquals(favs, recreatedState?.favorites)
        assertEquals(pages, recreatedState?.desktopPages)
        assertTrue(recreatedState?.dockConfigured == true)

        // Subsequent widget bind must preserve saved layout and notify newListener
        coord.startBindSync("dev.launcherd/.WidgetA", 280)
        assertEquals(favs, recreatedState?.favorites)
        assertEquals(pages, recreatedState?.desktopPages)
        assertTrue((recreatedState?.hostedWidgetId ?: -1) > 0)
        coord.detach(newListener)
    }

    @Test
    fun duplicateBindCallbackDuringConfiguringPhaseDoesNotCancelConfig() {
        val store = AtomicStateStore(tmp.root)
        val host = FakeWidgetHost()
        val coord = WidgetTransactionCoordinator(store, host)
        coord.loadAndReconcileSync()

        var lastCmd: WidgetUiCommand? = null
        coord.attach { _, cmd -> if (cmd != null) lastCmd = cmd }
        coord.startBindSync("dev.launcherd/.WidgetCfg", 280)
        val bindCmd = lastCmd as WidgetUiCommand.LaunchBind
        host.providers[bindCmd.widgetId] = WidgetProviderMeta("dev.launcherd/.WidgetCfg", "dev.launcherd/.CfgActivity")

        // First bind result transitions cleanly to CONFIGURING
        coord.onBindResultSync(bindCmd.txToken, resultOk = true, returnedId = bindCmd.widgetId, widthDp = 280)
        assertEquals(PendingWidgetPhase.CONFIGURING, coord.currentSnapshot().state.pendingPhase)
        assertTrue(lastCmd is WidgetUiCommand.LaunchConfig)

        // Duplicate/late bind failure callback MUST be ignored because phase is now CONFIGURING
        coord.onBindResultSync(bindCmd.txToken, resultOk = false, returnedId = bindCmd.widgetId, widthDp = 280)
        assertEquals(PendingWidgetPhase.CONFIGURING, coord.currentSnapshot().state.pendingPhase)
        assertEquals(bindCmd.widgetId, coord.currentSnapshot().state.pendingWidgetId)

        // Completing config commits widget cleanly
        coord.onConfigResultSync(bindCmd.txToken, resultOk = true, returnedId = bindCmd.widgetId, widthDp = 280)
        assertEquals(bindCmd.widgetId, coord.currentSnapshot().state.hostedWidgetId)
        assertEquals(PendingWidgetPhase.NONE, coord.currentSnapshot().state.pendingPhase)
    }
}
