package dev.launcherd.core.search

import dev.launcherd.core.apps.AppEntry
import dev.launcherd.core.persistence.AppCategory
import java.text.Normalizer
import java.util.Locale
import kotlin.math.min

sealed class SearchResultItem {
    abstract val id: String
    abstract val score: Int

    data class CalculatorResult(override val id: String, val expression: String, val formatted: String, override val score: Int = 120) : SearchResultItem()
    data class AppResult(override val id: String, val entry: AppEntry, override val score: Int) : SearchResultItem()
    data class CategoryResult(override val id: String, val category: AppCategory, override val score: Int) : SearchResultItem()
    data class ActionResult(override val id: String, val actionId: String, val label: String, override val score: Int) : SearchResultItem()
    data class WebSearchAction(override val id: String, val query: String, override val score: Int = 5) : SearchResultItem()
    data class AssistPendingAction(override val id: String, val query: String, override val score: Int = 1) : SearchResultItem()
}

object SearchEngine {
    private val DIACRITICS = Regex("\\p{InCombiningDiacriticalMarks}+")
    private val SEPARATORS = Regex("[\\s._\\-/]+")

    private val LAUNCHER_ACTIONS = listOf(
        "edit_home" to "Editar escritorio",
        "open_gestures" to "Configurar gestos",
        "open_drawer" to "Abrir D·Organizer (Cajón)",
        "open_home_settings" to "Ajustes de Inicio",
        "open_wifi_settings" to "Ajustes de Wi-Fi",
        "open_display_settings" to "Ajustes de Pantalla"
    )

    fun normalize(input: String): String {
        val decomposed = Normalizer.normalize(input, Normalizer.Form.NFKD)
        val noAccents = DIACRITICS.replace(decomposed, "")
        return noAccents.lowercase(Locale.ROOT).trim()
    }

    data class PreindexedApp(
        val entry: AppEntry,
        val normLabel: String,
        val compactLabel: String,
        val tokens: List<String>
    )

    fun preindexApps(apps: List<AppEntry>): List<PreindexedApp> = apps.map { app ->
        val norm = normalize(app.label)
        PreindexedApp(
            entry = app,
            normLabel = norm,
            compactLabel = SEPARATORS.replace(norm, ""),
            tokens = SEPARATORS.split(norm).filter { it.isNotEmpty() }
        )
    }

    fun search(
        rawQuery: String,
        apps: List<AppEntry>,
        categories: List<AppCategory>
    ): List<SearchResultItem> = searchPreindexed(rawQuery, preindexApps(apps), categories)

    fun searchPreindexed(
        rawQuery: String,
        preindexed: List<PreindexedApp>,
        categories: List<AppCategory>
    ): List<SearchResultItem> {
        val trimmed = rawQuery.trim()
        if (trimmed.isEmpty()) return emptyList()
        val q = normalize(trimmed)
        if (q.isEmpty()) return emptyList()
        val compactQ = SEPARATORS.replace(q, "")

        val results = mutableListOf<SearchResultItem>()

        // 1. Safe bounded calculator
        SafeCalculator.evaluate(trimmed)?.let { value ->
            results.add(
                SearchResultItem.CalculatorResult(
                    id = "calc:$trimmed",
                    expression = trimmed,
                    formatted = SafeCalculator.formatResult(value)
                )
            )
        }

        // 2. Apps (preindexed NFKD + compact + tokens)
        for (item in preindexed) {
            val s = scorePreindexed(q, compactQ, item.normLabel, item.compactLabel, item.tokens)
            if (s > 0) {
                results.add(SearchResultItem.AppResult("app:${item.entry.stableKey}", item.entry, s))
            }
        }

        // 3. Categories
        for (cat in categories) {
            val s = scoreText(q, cat.name)
            if (s > 0) {
                results.add(SearchResultItem.CategoryResult("cat:${cat.id}", cat, s - 2))
            }
        }

        // 4. Launcher-D local actions
        for ((actId, label) in LAUNCHER_ACTIONS) {
            val s = scoreText(q, label)
            if (s > 0) {
                results.add(SearchResultItem.ActionResult("act:$actId", actId, label, s - 4))
            }
        }

        // 5. Explicit Google Web Search (NEVER transmits on typing — only opens browser intent on explicit tap)
        results.add(SearchResultItem.WebSearchAction("web:$trimmed", trimmed))
        // 6. D·Assist (explicitly marked pending L06)
        results.add(SearchResultItem.AssistPendingAction("assist:$trimmed", trimmed))

        return results.sortedWith(compareByDescending<SearchResultItem> { it.score }.thenBy { it.id })
    }

    private fun scorePreindexed(
        normQuery: String,
        compactQ: String,
        target: String,
        compactTarget: String,
        tokens: List<String>
    ): Int {
        if (target.isEmpty()) return 0
        if (target == normQuery || (compactQ.isNotEmpty() && compactTarget == compactQ)) return 100
        if (target.startsWith(normQuery) || (compactQ.isNotEmpty() && compactTarget.startsWith(compactQ))) return 80
        if (tokens.any { it.startsWith(normQuery) }) return 60
        if (normQuery in target || (compactQ.length >= 3 && compactQ in compactTarget)) return 40
        if (normQuery.length >= 4) {
            val maxDist = if (normQuery.length >= 7) 2 else 1
            for (tok in tokens) {
                if (kotlin.math.abs(tok.length - normQuery.length) <= maxDist &&
                    boundedLevenshtein(normQuery, tok, maxDist) <= maxDist
                ) {
                    return 20
                }
            }
        }
        return 0
    }

    internal fun scoreText(normQuery: String, targetRaw: String): Int {
        val target = normalize(targetRaw)
        if (target.isEmpty()) return 0
        val compactQ = SEPARATORS.replace(normQuery, "")
        val compactTarget = SEPARATORS.replace(target, "")
        if (target == normQuery || (compactQ.isNotEmpty() && compactTarget == compactQ)) return 100
        if (target.startsWith(normQuery) || (compactQ.isNotEmpty() && compactTarget.startsWith(compactQ))) return 80
        val tokens = SEPARATORS.split(target).filter { it.isNotEmpty() }
        if (tokens.any { it.startsWith(normQuery) }) return 60
        if (normQuery in target || (compactQ.length >= 3 && compactQ in compactTarget)) return 40
        // Conservative bounded fuzzy: only for queries >= 4 chars, max distance 1 (or 2 for >= 7 chars)
        if (normQuery.length >= 4) {
            val maxDist = if (normQuery.length >= 7) 2 else 1
            for (tok in tokens) {
                if (kotlin.math.abs(tok.length - normQuery.length) <= maxDist &&
                    boundedLevenshtein(normQuery, tok, maxDist) <= maxDist
                ) {
                    return 20
                }
            }
        }
        return 0
    }

    private fun boundedLevenshtein(a: String, b: String, maxDist: Int): Int {
        if (kotlin.math.abs(a.length - b.length) > maxDist) return maxDist + 1
        var prev = IntArray(b.length + 1) { it }
        var curr = IntArray(b.length + 1)
        for (i in 1..a.length) {
            curr[0] = i
            var rowMin = curr[0]
            for (j in 1..b.length) {
                val cost = if (a[i - 1] == b[j - 1]) 0 else 1
                curr[j] = min(min(curr[j - 1] + 1, prev[j] + 1), prev[j - 1] + cost)
                if (curr[j] < rowMin) rowMin = curr[j]
            }
            if (rowMin > maxDist) return maxDist + 1
            val tmp = prev; prev = curr; curr = tmp
        }
        return prev[b.length]
    }
}
