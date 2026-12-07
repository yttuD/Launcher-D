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

class AtomicStateStoreTest {
    @get:Rule
    val tmp = TemporaryFolder()

    @Test
    fun saveAndLoadRoundTrip() {
        val store = AtomicStateStore(tmp.root)
        val expected = LauncherState(themeId = "obsidian", hostedWidgetId = 42, widgetHeightDp = 200)
        assertTrue(store.saveSync(expected).isSuccess)
        val loaded = store.load() as LoadOutcome.Loaded
        assertEquals(expected, loaded.state)
    }

    @Test
    fun corruptPrimaryRollsBackToLastKnownGood() {
        val store = AtomicStateStore(tmp.root)
        val good = LauncherState(themeId = "orca", hostedWidgetId = 7, widgetHeightDp = 120)
        assertTrue(store.saveSync(good).isSuccess)
        assertTrue(store.saveSync(good.copy(widgetHeightDp = 200)).isSuccess)
        File(tmp.root, "launcher_state.dat").writeText("sha256=bad\ntruncated")
        val outcome = store.load() as LoadOutcome.Loaded
        assertTrue(outcome.recoveredFromBackup)
        assertEquals(7, outcome.state.hostedWidgetId)
        assertEquals(120, outcome.state.widgetHeightDp)
    }

    @Test
    fun unsupportedFutureSchemaFailsClosedAndIsNeverOverwritten() {
        val payload = "schemaVersion=99\nthemeId=orca\nhostedWidgetId=5\nwidgetHeightDp=120"
        val hash = sha256(payload)
        File(tmp.root, "launcher_state.dat").writeText("sha256=$hash\n$payload")
        val store = AtomicStateStore(tmp.root)
        val outcome = store.load()
        assertTrue(outcome is LoadOutcome.UnsupportedFutureSchema)
        assertEquals(99, (outcome as LoadOutcome.UnsupportedFutureSchema).foundVersion)
        assertTrue(store.saveSync(LauncherState()).isFailure)
    }

    @Test
    fun migratesSchemaV0ToV1() {
        val payload = "schemaVersion=0\nthemeId=titanium\nhostedWidgetId=15\nwidgetHeightDp=160"
        File(tmp.root, "launcher_state.dat").writeText("sha256=${sha256(payload)}\n$payload")
        val store = AtomicStateStore(tmp.root)
        val loaded = (store.load() as LoadOutcome.Loaded).state
        assertEquals(LauncherState.CURRENT_SCHEMA_VERSION, loaded.schemaVersion)
        assertEquals("titanium", loaded.themeId)
        assertEquals(15, loaded.hostedWidgetId)
    }

    private fun sha256(s: String): String =
        MessageDigest.getInstance("SHA-256").digest(s.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
}
