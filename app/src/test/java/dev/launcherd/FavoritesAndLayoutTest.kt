package dev.launcherd

import dev.launcherd.core.persistence.AtomicStateStore
import dev.launcherd.core.persistence.DesktopPage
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
    fun migratesSchemaV1ToV3PreservingWidgetAndDefaultingFavorites() {
        val payload = "schemaVersion=1\nthemeId=orca\nhostedWidgetId=12\npendingWidgetId=-1\npendingPhase=NONE\npendingProvider=\nwidgetHeightDp=200"
        val hash = sha256(payload)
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
    fun migratesSchemaV2ToV3CreatingStableDesktopPages() {
        val payload = listOf(
            "schemaVersion=2",
            "themeId=orca",
            "hostedWidgetId=-1",
            "pendingWidgetId=-1",
            "pendingPhase=NONE",
            "pendingProvider=",
            "widgetHeightDp=120",
            "favorites=0:com.a/.A,0:com.b/.B",
            "extraDesktopPages=2"
        ).joinToString("\n")
        File(tmp.root, "launcher_state.dat").writeText("sha256=${sha256(payload)}\n$payload")
        val store = AtomicStateStore(tmp.root)
        val loaded = (store.loadSync() as LoadOutcome.Loaded).state
        assertEquals(LauncherState.CURRENT_SCHEMA_VERSION, loaded.schemaVersion)
        assertEquals(listOf("0:com.a/.A", "0:com.b/.B"), loaded.favorites)
        assertEquals(2, loaded.desktopPages.size)
        assertEquals("p1", loaded.desktopPages[0].id)
        assertEquals("p2", loaded.desktopPages[1].id)
    }

    @Test
    fun savesAndValidatesFavoritesAndDesktopPagesWithAppPlacement() {
        val store = AtomicStateStore(tmp.root)
        val favs = listOf("0:com.a/.A", "0:com.b/.B", "0:com.c/.C")
        val pages = listOf(
            DesktopPage("p1", "Trabajo", listOf("0:com.a/.A", "0:com.d/.D")),
            DesktopPage("p2", "Media", emptyList())
        )
        assertTrue(store.mutateSync { it.copy(favorites = favs, desktopPages = pages) }.isSuccess)
        val loaded = (store.loadSync() as LoadOutcome.Loaded).state
        assertEquals(favs, loaded.favorites)
        assertEquals(pages, loaded.desktopPages)

        // Duplicate favorites rejected
        assertTrue(store.mutateSync { it.copy(favorites = listOf("0:com.a/.A", "0:com.a/.A")) }.isFailure)
        // > MAX_FAVORITES rejected
        assertTrue(store.mutateSync { it.copy(favorites = (1..9).map { i -> "0:p$i/.A" }) }.isFailure)
        // > MAX_EXTRA_PAGES rejected
        assertTrue(store.mutateSync {
            it.copy(desktopPages = (1..4).map { i -> DesktopPage("p$i", "Página $i") })
        }.isFailure)
        // Duplicate page IDs rejected
        assertTrue(store.mutateSync {
            it.copy(desktopPages = listOf(DesktopPage("p1", "A"), DesktopPage("p1", "B")))
        }.isFailure)
    }

    private fun sha256(s: String): String =
        MessageDigest.getInstance("SHA-256").digest(s.toByteArray(Charsets.UTF_8)).joinToString("") { "%02x".format(it) }
}
