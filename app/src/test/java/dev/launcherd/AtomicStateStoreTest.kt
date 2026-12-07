package dev.launcherd

import dev.launcherd.core.persistence.AtomicStateStore
import dev.launcherd.core.persistence.LauncherState
import dev.launcherd.core.persistence.LoadOutcome
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import java.io.File
import java.security.MessageDigest
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

class AtomicStateStoreTest {
    @get:Rule
    val tmp = TemporaryFolder()

    @Test
    fun saveAndLoadRoundTrip() {
        val store = AtomicStateStore(tmp.root)
        val res = store.mutateSync { it.copy(themeId = "obsidian", hostedWidgetId = 42, widgetHeightDp = 200) }
        assertTrue(res.isSuccess)
        val loaded = store.loadSync() as LoadOutcome.Loaded
        assertEquals("obsidian", loaded.state.themeId)
        assertEquals(42, loaded.state.hostedWidgetId)
        assertEquals(200, loaded.state.widgetHeightDp)
    }

    @Test
    fun corruptPrimaryRollsBackToLastKnownGood() {
        val store = AtomicStateStore(tmp.root)
        assertTrue(store.mutateSync { it.copy(hostedWidgetId = 7, widgetHeightDp = 120) }.isSuccess)
        assertTrue(store.mutateSync { it.copy(widgetHeightDp = 200) }.isSuccess)
        File(tmp.root, "launcher_state.dat").writeText("sha256=bad\ntruncated")
        val outcome = store.loadSync() as LoadOutcome.Loaded
        assertTrue(outcome.recoveredFromBackup)
        assertEquals(7, outcome.state.hostedWidgetId)
        assertEquals(120, outcome.state.widgetHeightDp)
    }

    @Test
    fun unsupportedFutureSchemaInBackupFailsClosedAndIsNeverOverwritten() {
        val payload = "schemaVersion=99\nthemeId=orca\nhostedWidgetId=5\nwidgetHeightDp=120"
        File(tmp.root, "launcher_state.lkg.dat").writeText("sha256=${sha256(payload)}\n$payload")
        val store = AtomicStateStore(tmp.root)
        val outcome = store.loadSync()
        assertTrue(outcome is LoadOutcome.UnsupportedFutureSchema)
        assertEquals(99, (outcome as LoadOutcome.UnsupportedFutureSchema).foundVersion)
        assertTrue(store.mutateSync { it.copy(themeId = "obsidian") }.isFailure)
    }

    @Test
    fun serialAsyncMutationsPreserveAllUpdates() {
        val store = AtomicStateStore(tmp.root)
        val latch = CountDownLatch(5)
        for (i in 1..5) {
            store.mutateAsync({ it.copy(widgetHeightDp = it.widgetHeightDp + 10) }) { latch.countDown() }
        }
        assertTrue(latch.await(5, TimeUnit.SECONDS))
        val loaded = (store.loadSync() as LoadOutcome.Loaded).state
        assertEquals(170, loaded.widgetHeightDp)
    }

    @Test
    fun migratesSchemaV0ToV1() {
        val payload = "schemaVersion=0\nthemeId=titanium\nhostedWidgetId=15\nwidgetHeightDp=160"
        File(tmp.root, "launcher_state.dat").writeText("sha256=${sha256(payload)}\n$payload")
        val store = AtomicStateStore(tmp.root)
        val loaded = (store.loadSync() as LoadOutcome.Loaded).state
        assertEquals(LauncherState.CURRENT_SCHEMA_VERSION, loaded.schemaVersion)
        assertEquals("titanium", loaded.themeId)
        assertEquals(15, loaded.hostedWidgetId)
    }

    @Test
    fun futureBackupWithValidPrimaryStillFailsClosedReadOnly() {
        val store = AtomicStateStore(tmp.root)
        assertTrue(store.mutateSync { it.copy(themeId = "orca", hostedWidgetId = 3) }.isSuccess)
        val futurePayload = "schemaVersion=99\nthemeId=orca\nhostedWidgetId=5\nwidgetHeightDp=120"
        File(tmp.root, "launcher_state.lkg.dat").writeText("sha256=${sha256(futurePayload)}\n$futurePayload")
        val outcome = store.loadSync()
        assertTrue(outcome is LoadOutcome.UnsupportedFutureSchema)
        assertTrue(store.mutateSync { it.copy(themeId = "obsidian") }.isFailure)
    }

    @Test
    fun oversizedFileRejectedBeforeAllocation() {
        val big = ByteArray(70 * 1024) { 'A'.code.toByte() }
        File(tmp.root, "launcher_state.dat").writeBytes(big)
        val store = AtomicStateStore(tmp.root)
        val loaded = store.loadSync() as LoadOutcome.Loaded
        assertEquals(LauncherState(), loaded.state)
    }

    @Test
    fun ioFailureOnPrimaryFailsClosedWithoutBackupFallback() {
        val store = AtomicStateStore(tmp.root)
        assertTrue(store.mutateSync { it.copy(hostedWidgetId = 4) }.isSuccess)
        assertTrue(store.mutateSync { it.copy(hostedWidgetId = 5) }.isSuccess)
        // Replace primary with a directory to force IoFailure ("Not a regular file")
        val primary = File(tmp.root, "launcher_state.dat")
        primary.delete()
        primary.mkdirs()
        val outcome = store.loadSync()
        assertTrue(outcome is dev.launcherd.core.persistence.LoadOutcome.IoError)
        assertTrue(store.mutateSync { it.copy(themeId = "obsidian") }.isFailure)
    }

    @Test
    fun invalidPendingPhaseWithoutIdRejected() {
        val store = AtomicStateStore(tmp.root)
        val res = store.mutateSync {
            it.copy(
                pendingWidgetId = LauncherState.INVALID_WIDGET_ID,
                pendingPhase = dev.launcherd.core.persistence.PendingWidgetPhase.BINDING
            )
        }
        assertTrue(res.isFailure)
    }

    private fun sha256(s: String): String =
        MessageDigest.getInstance("SHA-256").digest(s.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
}
