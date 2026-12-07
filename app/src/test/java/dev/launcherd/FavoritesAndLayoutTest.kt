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

class FavoritesAndLayoutTest {
    @get:Rule
    val tmp = TemporaryFolder()

    @Test
    fun migratesSchemaV1ToV2PreservingWidgetAndDefaultingFavorites() {
        val payload = "schemaVersion=1\nthemeId=orca\nhostedWidgetId=12\npendingWidgetId=-1\npendingPhase=NONE\npendingProvider=\nwidgetHeightDp=200"
        val hash = MessageDigest.getInstance("SHA-256")
            .digest(payload.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
        File(tmp.root, "launcher_state.dat").writeText("sha256=$hash\n$payload")
        val store = AtomicStateStore(tmp.root)
        val loaded = (store.loadSync() as LoadOutcome.Loaded).state
        assertEquals(LauncherState.CURRENT_SCHEMA_VERSION, loaded.schemaVersion)
        assertEquals(12, loaded.hostedWidgetId)
        assertEquals(200, loaded.widgetHeightDp)
        assertTrue(loaded.favorites.isEmpty())
        assertEquals(0, loaded.extraDesktopPages)
    }

    @Test
    fun savesAndValidatesFavoritesAndExtraPagesBounds() {
        val store = AtomicStateStore(tmp.root)
        val favs = listOf("0:com.a/.A", "0:com.b/.B", "0:com.c/.C")
        assertTrue(store.mutateSync { it.copy(favorites = favs, extraDesktopPages = 2) }.isSuccess)
        val loaded = (store.loadSync() as LoadOutcome.Loaded).state
        assertEquals(favs, loaded.favorites)
        assertEquals(2, loaded.extraDesktopPages)

        // Duplicate favorites rejected
        assertTrue(store.mutateSync { it.copy(favorites = listOf("0:com.a/.A", "0:com.a/.A")) }.isFailure)
        // > MAX_FAVORITES rejected
        assertTrue(store.mutateSync { it.copy(favorites = (1..9).map { i -> "0:p$i/.A" }) }.isFailure)
        // > MAX_EXTRA_PAGES rejected
        assertTrue(store.mutateSync { it.copy(extraDesktopPages = 4) }.isFailure)
    }
}
