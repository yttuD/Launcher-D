package dev.launcherd.core.organizer

import android.content.pm.ApplicationInfo
import dev.launcherd.core.apps.AppEntry
import dev.launcherd.core.persistence.AppCategory

object AppOrganizerEngine {
    const val CATEGORY_ALL = "all"
    const val CATEGORY_UNCATEGORIZED = "uncategorized"

    val DEFAULT_CATEGORIES = listOf(
        AppCategory("cat_work", "Trabajo", "#66FF00", "work"),
        AppCategory("cat_chat", "Social", "#38BDF8", "chat"),
        AppCategory("cat_media", "Media", "#F472B6", "media"),
        AppCategory("cat_games", "Juegos", "#FACC15", "game"),
        AppCategory("cat_tools", "Utilidades", "#A78BFA", "tools")
    )

    fun effectiveCategories(customCategories: List<AppCategory>, initialized: Boolean): List<AppCategory> =
        if (!initialized && customCategories.isEmpty()) DEFAULT_CATEGORIES else customCategories

    /**
     * Resolves the single primary category ID for an app.
     * Priority:
     * 1. Manual override (ALWAYS wins over automatic rules, survives update/reinstall).
     * 2. Deterministic Android ApplicationInfo.category mapping.
     * 3. Fallback: CATEGORY_UNCATEGORIZED.
     */
    fun resolveCategoryId(
        entry: AppEntry,
        categories: List<AppCategory>,
        manualOverrides: Map<String, String>
    ): String {
        val validIds = categories.mapTo(HashSet()) { it.id }
        val manual = manualOverrides[entry.stableKey]
        if (manual != null && (manual == CATEGORY_UNCATEGORIZED || manual in validIds)) {
            return manual
        }
        val autoId = when (entry.appCategory) {
            ApplicationInfo.CATEGORY_PRODUCTIVITY -> "cat_work"
            ApplicationInfo.CATEGORY_SOCIAL -> "cat_chat"
            ApplicationInfo.CATEGORY_AUDIO,
            ApplicationInfo.CATEGORY_VIDEO,
            ApplicationInfo.CATEGORY_IMAGE -> "cat_media"
            ApplicationInfo.CATEGORY_GAME -> "cat_games"
            ApplicationInfo.CATEGORY_MAPS,
            ApplicationInfo.CATEGORY_NEWS -> "cat_tools"
            else -> CATEGORY_UNCATEGORIZED
        }
        return if (autoId in validIds) autoId else CATEGORY_UNCATEGORIZED
    }

    fun filterApps(
        apps: List<AppEntry>,
        selectedCategoryId: String,
        categories: List<AppCategory>,
        manualOverrides: Map<String, String>
    ): List<AppEntry> {
        if (selectedCategoryId == CATEGORY_ALL) return apps
        return apps.filter { resolveCategoryId(it, categories, manualOverrides) == selectedCategoryId }
    }

    /**
     * Deleting a category moves its manually-assigned apps to CATEGORY_UNCATEGORIZED (never uninstalls).
     */
    fun deleteCategory(
        categoryId: String,
        categories: List<AppCategory>,
        manualOverrides: Map<String, String>
    ): Pair<List<AppCategory>, Map<String, String>> {
        val nextCats = categories.filterNot { it.id == categoryId }
        val nextOverrides = manualOverrides.mapValues { (_, cid) ->
            if (cid == categoryId) CATEGORY_UNCATEGORIZED else cid
        }
        return nextCats to nextOverrides
    }
}
