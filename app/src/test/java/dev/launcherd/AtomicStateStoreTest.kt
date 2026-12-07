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

    @Test
    fun backupIoFailureWithValidPrimaryStillFailsClosed() {
        val store = AtomicStateStore(tmp.root)
        assertTrue(store.mutateSync { it.copy(hostedWidgetId = 10) }.isSuccess)
        val backup = File(tmp.root, "launcher_state.lkg.dat")
        backup.delete()
        backup.mkdirs()
        val outcome = store.loadSync()
        assertTrue("Expected IoError when backup has I/O failure even if primary is valid", outcome is LoadOutcome.IoError)
        assertTrue(store.mutateSync { it.copy(themeId = "obsidian") }.isFailure)
    }

    @Test
    fun checksumValidMalformedV2FieldsAreRejectedNotNormalized() {
        val store = AtomicStateStore(tmp.root)
        assertTrue(store.mutateSync { it.copy(hostedWidgetId = 8, themeId = "orca") }.isSuccess)
        assertTrue(store.mutateSync { it.copy(hostedWidgetId = 9, themeId = "obsidian") }.isSuccess)

        // Checksum-valid v2 primary with invalid themeId and non-positive widget ID 0
        val badPayload = listOf(
            "schemaVersion=2",
            "themeId=unknown_theme",
            "hostedWidgetId=0",
            "pendingWidgetId=-1",
            "pendingPhase=NONE",
            "pendingProvider=",
            "widgetHeightDp=120",
            "favorites=",
            "extraDesktopPages=0"
        ).joinToString("\n")
        File(tmp.root, "launcher_state.dat").writeText("sha256=${sha256(badPayload)}\n$badPayload")

        // Must reject malformed primary and recover from valid backup (hostedWidgetId=8)
        val loaded = store.loadSync() as LoadOutcome.Loaded
        assertTrue(loaded.recoveredFromBackup)
        assertEquals(8, loaded.state.hostedWidgetId)
    }

    @Test
    fun invalidPendingIdWithNonePhaseOrEmptyProviderRejected() {
        val store = AtomicStateStore(tmp.root)
        val r1 = store.mutateSync {
            it.copy(
                pendingWidgetId = 12,
                pendingPhase = dev.launcherd.core.persistence.PendingWidgetPhase.NONE,
                pendingProvider = "pkg/cls"
            )
        }
        assertTrue(r1.isFailure)

        val r2 = store.mutateSync {
            it.copy(
                pendingWidgetId = 12,
                pendingPhase = dev.launcherd.core.persistence.PendingWidgetPhase.BINDING,
                pendingProvider = ""
            )
        }
        assertTrue(r2.isFailure)
    }

    @Test
    fun invalidFavoriteKeyFormatRejected() {
        val store = AtomicStateStore(tmp.root)
        assertTrue(store.mutateSync { it.copy(favorites = listOf("not_a_valid_component")) }.isFailure)
        assertTrue(store.mutateSync { it.copy(favorites = listOf("-1:com.a/.A")) }.isFailure)
        assertTrue(store.mutateSync { it.copy(favorites = listOf("0:com.a/.A;inject")) }.isFailure)
        assertTrue(store.mutateSync { it.copy(favorites = listOf("0:com.a/.A~bad")) }.isFailure)
        assertTrue(store.mutateSync { it.copy(favorites = listOf("0:com.a/.A|bad")) }.isFailure)
    }

    @Test
    fun explicitlyEmptyDockRoundTripsWithoutAutoRefill() {
        val store = AtomicStateStore(tmp.root)
        assertTrue(store.mutateSync { it.copy(favorites = emptyList(), dockConfigured = true) }.isSuccess)
        val loaded = (store.loadSync() as LoadOutcome.Loaded).state
        assertTrue(loaded.dockConfigured)
        assertTrue(loaded.favorites.isEmpty())
    }

    @Test
    fun atomicWriteFailurePreservesPreviousDurableState() {
        var failWrites = false
        val store = AtomicStateStore(tmp.root) { target, bytes ->
            if (failWrites) throw java.io.IOException("Injected atomic write failure")
            AtomicStateStore.defaultWriteAtomic(target, bytes)
        }
        assertTrue(store.mutateSync { it.copy(hostedWidgetId = 21, themeId = "titanium") }.isSuccess)
        failWrites = true
        assertTrue(store.mutateSync { it.copy(hostedWidgetId = 99) }.isFailure)
        failWrites = false
        val loaded = store.loadSync() as LoadOutcome.Loaded
        assertEquals(21, loaded.state.hostedWidgetId)
        assertEquals("titanium", loaded.state.themeId)
    }

    private fun sha256(s: String): String =
        MessageDigest.getInstance("SHA-256").digest(s.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
}
