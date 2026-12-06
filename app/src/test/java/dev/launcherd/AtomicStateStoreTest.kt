package dev.launcherd

import dev.launcherd.core.persistence.AtomicStateStore
import dev.launcherd.core.persistence.LauncherState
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
        assertTrue(store.save(expected))
        assertEquals(expected, store.load())
    }

    @Test
    fun corruptPrimaryRollsBackToLastKnownGood() {
        val store = AtomicStateStore(tmp.root)
        val good = LauncherState(themeId = "orca", hostedWidgetId = 7, widgetHeightDp = 120)
        assertTrue(store.save(good))
        assertTrue(store.save(good.copy(widgetHeightDp = 200))) // ensures lkg exists
        // Inject crash/truncation corruption into primary file
        File(tmp.root, "launcher_state.dat").writeText("sha256=bad\ntruncated")
        val recovered = store.load()
        assertEquals(7, recovered.hostedWidgetId)
        assertEquals(120, recovered.widgetHeightDp)
    }

    @Test
    fun migratesSchemaV0ToV1() {
        val payload = "schemaVersion=0\nthemeId=titanium\nhostedWidgetId=15\nwidgetHeightDp=160"
        val hash = MessageDigest.getInstance("SHA-256")
            .digest(payload.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
        File(tmp.root, "launcher_state.dat").writeText("sha256=$hash\n$payload")
        val store = AtomicStateStore(tmp.root)
        val loaded = store.load()
        assertEquals(LauncherState.CURRENT_SCHEMA_VERSION, loaded.schemaVersion)
        assertEquals("titanium", loaded.themeId)
        assertEquals(15, loaded.hostedWidgetId)
        assertEquals(LauncherState.INVALID_WIDGET_ID, loaded.pendingWidgetId)
    }
}
