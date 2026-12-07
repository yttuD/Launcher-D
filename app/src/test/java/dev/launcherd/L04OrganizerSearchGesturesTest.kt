package dev.launcherd

import android.content.pm.ApplicationInfo
import dev.launcherd.core.apps.AppEntry
import dev.launcherd.core.organizer.AppOrganizerEngine
import dev.launcherd.core.persistence.AppCategory
import dev.launcherd.core.persistence.AtomicStateStore
import dev.launcherd.core.persistence.DesktopPage
import dev.launcherd.core.persistence.GestureAction
import dev.launcherd.core.persistence.GestureConfig
import dev.launcherd.core.persistence.LoadOutcome
import dev.launcherd.core.search.SafeCalculator
import dev.launcherd.core.search.SearchEngine
import dev.launcherd.core.search.SearchResultItem
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

class L04OrganizerSearchGesturesTest {
    @get:Rule
    val tmp = TemporaryFolder()

    @Test
    fun schemaV4RoundTripPreservesCategoriesOverridesAndGestures() {
        val store = AtomicStateStore(tmp.root)
        val cats = listOf(AppCategory("cat_dev", "Dev", "#66FF00", "work"))
        val overrides = mapOf("0:com.example.app/.Main" to "cat_dev")
        val gestures = GestureConfig(
            swipeUpHome = GestureAction.OPEN_SEARCH,
            swipeRightHome = GestureAction.GO_FEED,
            swipeLeftHome = GestureAction.NONE
        )
        val res = store.mutateSync {
            it.copy(
                favorites = listOf("0:com.example.app/.Main"),
                dockConfigured = true,
                desktopPages = listOf(DesktopPage("p1", "Trabajo")),
                categories = cats,
                appCategoryOverrides = overrides,
                gestures = gestures
            )
        }
        assertTrue(res.isSuccess)
        val loaded = (store.loadSync() as LoadOutcome.Loaded).state
        assertEquals(4, loaded.schemaVersion)
        assertEquals(cats, loaded.categories)
        assertEquals(overrides, loaded.appCategoryOverrides)
        assertEquals(gestures, loaded.gestures)
    }

    @Test
    fun organizerManualOverrideWinsOverAutoAndDeleteMovesToUncategorized() {
        val cats = AppOrganizerEngine.DEFAULT_CATEGORIES
        val gameApp = AppEntry("Chess", "com.game.chess", ".Main", 0L, ApplicationInfo.CATEGORY_GAME)
        assertEquals("cat_games", AppOrganizerEngine.resolveCategoryId(gameApp, cats, emptyMap()))

        // Manual override wins over CATEGORY_GAME
        val overrides = mapOf(gameApp.stableKey to "cat_work")
        assertEquals("cat_work", AppOrganizerEngine.resolveCategoryId(gameApp, cats, overrides))

        // Deleting cat_work moves app to uncategorized (never uninstalls)
        val (afterCats, afterOverrides) = AppOrganizerEngine.deleteCategory("cat_work", cats, overrides)
        assertEquals(AppOrganizerEngine.CATEGORY_UNCATEGORIZED, AppOrganizerEngine.resolveCategoryId(gameApp, afterCats, afterOverrides))
    }

    @Test
    fun safeCalculatorPrecedenceBoundsAndNegativeInjectionCases() {
        assertEquals(14.0, SafeCalculator.evaluate("2 + 3 * 4")!!, 1e-6)
        assertEquals(20.0, SafeCalculator.evaluate("(2 + 3) * 4")!!, 1e-6)
        assertEquals(-3.0, SafeCalculator.evaluate("-5 + 2")!!, 1e-6)
        assertEquals(3.0, SafeCalculator.evaluate("1.5 * 2")!!, 1e-6)

        // Negative & security cases
        assertNull(SafeCalculator.evaluate("10 / 0"))
        assertNull(SafeCalculator.evaluate("1 2 + 3")) // whitespace must not fuse numbers
        assertNull(SafeCalculator.evaluate("1+1; Runtime.getRuntime()"))
        assertNull(SafeCalculator.evaluate("((((((((((1+1))))))))))")) // depth > 8
        assertNull(SafeCalculator.evaluate("1e10 + 1")) // scientific / invalid char
        assertNull(SafeCalculator.evaluate("999999999 * 999999999")) // > 1e9 magnitude
        assertNull(SafeCalculator.evaluate("1+" + "1+".repeat(35) + "1")) // length > 64 / ops > 32
    }

    @Test
    fun searchEngineDiacriticsFuzzyRankingAnd200AppsLatencyBudget() {
        val apps = (1..220).map { i ->
            AppEntry("Synthetic App $i", "com.synth.app$i", ".Main", 0L)
        } + listOf(
            AppEntry("Cámara", "com.android.camera2", ".Camera", 0L),
            AppEntry("Calendar", "com.android.calendar", ".Main", 0L)
        )
        val cats = AppOrganizerEngine.DEFAULT_CATEGORIES

        // NFKD diacritic match
        val camRes = SearchEngine.search("camara", apps, cats)
        assertTrue(camRes.any { it is SearchResultItem.AppResult && it.entry.label == "Cámara" })

        // Bounded fuzzy typo match
        val fuzzyRes = SearchEngine.search("calnedar", apps, cats)
        assertTrue(fuzzyRes.any { it is SearchResultItem.AppResult && it.entry.label == "Calendar" })

        // Calculator integration + explicit Google Web Search + D·Assist Pending L06
        val calcRes = SearchEngine.search("12*4", apps, cats)
        assertTrue(calcRes.first() is SearchResultItem.CalculatorResult)
        assertEquals("48", (calcRes.first() as SearchResultItem.CalculatorResult).formatted)
        assertTrue(calcRes.any { it is SearchResultItem.WebSearchAction })
        assertTrue(calcRes.any { it is SearchResultItem.AssistPendingAction })

        // Warm latency check over 222 apps (50 queries, p95 <= 100ms)
        val timesMs = (1..50).map { qIdx ->
            val t0 = System.nanoTime()
            SearchEngine.search("Synthetic App ${qIdx * 4}", apps, cats)
            (System.nanoTime() - t0) / 1_000_000.0
        }.sorted()
        val p95Ms = timesMs[47]
        assertTrue("Expected search p95 < 100ms over 222 apps, got ${p95Ms}ms", p95Ms < 100.0)

        // Compact normalization ("miapp" matches "Mi App")
        val compactRes = SearchEngine.search("miapp", listOf(AppEntry("Mi App", "com.mi.app", ".Main", 0L)), cats)
        assertTrue(compactRes.any { it is SearchResultItem.AppResult && it.entry.label == "Mi App" })
    }

    @Test
    fun r1aExplicitlyEmptyCategoriesReservedIdsAndTinyCalculatorFormat() {
        val store = AtomicStateStore(tmp.root)
        // Reserved IDs rejected
        assertTrue(store.mutateSync { it.copy(categories = listOf(AppCategory("all", "All"))) }.isFailure)
        assertTrue(store.mutateSync { it.copy(categories = listOf(AppCategory("uncategorized", "U"))) }.isFailure)

        // Explicitly empty categories stay empty (do NOT auto-recreate defaults)
        assertTrue(store.mutateSync { it.copy(categories = emptyList(), categoriesInitialized = true) }.isSuccess)
        val loaded = (store.loadSync() as LoadOutcome.Loaded).state
        assertTrue(loaded.categoriesInitialized)
        assertTrue(AppOrganizerEngine.effectiveCategories(loaded.categories, loaded.categoriesInitialized).isEmpty())

        // Tiny non-zero calculator result does not format as misleading "0"
        val tiny = SafeCalculator.evaluate("1 / 100000")!!
        val fmt = SafeCalculator.formatResult(tiny)
        assertTrue("Expected non-zero indicator for 1/100000, got $fmt", fmt != "0" && fmt.contains("e-05"))
    }
}
