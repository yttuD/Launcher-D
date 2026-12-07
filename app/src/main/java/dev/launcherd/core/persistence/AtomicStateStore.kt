package dev.launcherd.core.persistence

import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import java.util.concurrent.Executors

enum class PendingWidgetPhase { NONE, ALLOCATED, BINDING, CONFIGURING }

enum class GestureAction { NONE, OPEN_DRAWER, OPEN_SEARCH, GO_HOME, GO_FEED, GO_CONTROL }

data class GestureConfig(
    val swipeUpHome: GestureAction = GestureAction.OPEN_DRAWER,
    val swipeRightHome: GestureAction = GestureAction.GO_FEED,
    val swipeLeftHome: GestureAction = GestureAction.GO_CONTROL
)

data class AppCategory(
    val id: String,
    val name: String,
    val colorHex: String = "#66FF00",
    val iconKey: String = "grid"
)

data class DesktopPage(
    val id: String,
    val title: String,
    val apps: List<String> = emptyList()
)

data class LauncherState(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val themeId: String = "orca",
    val hostedWidgetId: Int = INVALID_WIDGET_ID,
    val pendingWidgetId: Int = INVALID_WIDGET_ID,
    val pendingPhase: PendingWidgetPhase = PendingWidgetPhase.NONE,
    val pendingProvider: String = "",
    val widgetHeightDp: Int = 120,
    val favorites: List<String> = emptyList(),
    val dockConfigured: Boolean = false,
    val desktopPages: List<DesktopPage> = emptyList(),
    val categories: List<AppCategory> = emptyList(),
    val categoriesInitialized: Boolean = false,
    val appCategoryOverrides: Map<String, String> = emptyMap(),
    val gestures: GestureConfig = GestureConfig()
) {
    val extraDesktopPages: Int get() = desktopPages.size

    companion object {
        const val CURRENT_SCHEMA_VERSION = 4
        const val INVALID_WIDGET_ID = -1
        const val MAX_FILE_BYTES = 64 * 1024L
        const val MAX_FAVORITES = 8
        const val MAX_EXTRA_PAGES = 3
        const val MAX_APPS_PER_PAGE = 12
        const val MAX_CATEGORIES = 16
        const val MAX_CATEGORY_OVERRIDES = 256
        val ALLOWED_THEMES = setOf("orca", "obsidian", "titanium")
        val ALLOWED_ICON_KEYS = setOf("grid", "work", "media", "chat", "game", "tools", "star", "folder")
    }
}

sealed class LoadOutcome {
    data class Loaded(val state: LauncherState, val recoveredFromBackup: Boolean = false) : LoadOutcome()
    data class UnsupportedFutureSchema(val foundVersion: Int) : LoadOutcome()
    data class IoError(val message: String) : LoadOutcome()
}

/**
 * Process-scoped single-writer atomic state store.
 * Stages writes in the same directory, fsyncs, and replaces via Files.move(ATOMIC_MOVE, REPLACE_EXISTING).
 * Fails closed if ATOMIC_MOVE is unsupported or if either primary OR backup has a future schema or I/O error.
 */
class AtomicStateStore(
    private val baseDir: File,
    private val atomicWriter: (File, ByteArray) -> Unit = ::defaultWriteAtomic
) {
    private val primaryFile = File(baseDir, "launcher_state.dat")
    private val backupFile = File(baseDir, "launcher_state.lkg.dat")
    private val ioExecutor = Executors.newSingleThreadExecutor()
    private var cachedState: LauncherState? = null

    @Synchronized
    fun loadSync(): LoadOutcome {
        val p = parseAndVerify(primaryFile)
        val b = parseAndVerify(backupFile)
        // Fail closed on FutureSchema OR IoFailure in EITHER primary or backup before returning Loaded.
        if (p is ParseResult.FutureSchema) return LoadOutcome.UnsupportedFutureSchema(p.version)
        if (b is ParseResult.FutureSchema) return LoadOutcome.UnsupportedFutureSchema(b.version)
        if (p is ParseResult.IoFailure) return LoadOutcome.IoError(p.reason)
        if (b is ParseResult.IoFailure) return LoadOutcome.IoError(b.reason)
        if (p is ParseResult.Ok) {
            cachedState = p.state
            return LoadOutcome.Loaded(p.state, recoveredFromBackup = false)
        }
        if (b is ParseResult.Ok) {
            cachedState = b.state
            return LoadOutcome.Loaded(b.state, recoveredFromBackup = true)
        }
        val def = LauncherState()
        cachedState = def
        return LoadOutcome.Loaded(def, recoveredFromBackup = false)
    }

    @Synchronized
    fun mutateSync(transform: (LauncherState) -> LauncherState): Result<LauncherState> = runCatching {
        val p = parseAndVerify(primaryFile)
        val b = parseAndVerify(backupFile)
        if (p is ParseResult.FutureSchema || b is ParseResult.FutureSchema) {
            throw IllegalStateException("Refusing to overwrite unsupported future schema")
        }
        if (p is ParseResult.IoFailure || b is ParseResult.IoFailure) {
            throw IllegalStateException("Refusing to write while storage has I/O error")
        }
        val current = cachedState ?: when {
            p is ParseResult.Ok -> p.state
            b is ParseResult.Ok -> b.state
            else -> LauncherState()
        }
        val next = transform(current)
        validateState(next)
        val nextBytes = envelopeFor(next)
        require(nextBytes.size <= LauncherState.MAX_FILE_BYTES) {
            "State envelope exceeds max ${LauncherState.MAX_FILE_BYTES} bytes (${nextBytes.size} bytes)"
        }
        val backupBytes = if (p is ParseResult.Ok) envelopeFor(p.state) else null
        if (backupBytes != null) {
            require(backupBytes.size <= LauncherState.MAX_FILE_BYTES) {
                "Backup envelope exceeds max ${LauncherState.MAX_FILE_BYTES} bytes"
            }
        }
        baseDir.mkdirs()
        if (backupBytes != null) {
            atomicWriter(backupFile, backupBytes)
        }
        atomicWriter(primaryFile, nextBytes)
        cachedState = next
        next
    }

    internal fun validateState(s: LauncherState) {
        require(s.schemaVersion == LauncherState.CURRENT_SCHEMA_VERSION) { "Invalid schemaVersion" }
        require(s.themeId in LauncherState.ALLOWED_THEMES) { "Unsupported themeId: ${s.themeId}" }
        require(s.hostedWidgetId == LauncherState.INVALID_WIDGET_ID || s.hostedWidgetId > 0) {
            "hostedWidgetId must be INVALID (-1) or positive"
        }
        require(s.pendingWidgetId == LauncherState.INVALID_WIDGET_ID || s.pendingWidgetId > 0) {
            "pendingWidgetId must be INVALID (-1) or positive"
        }
        require(s.widgetHeightDp in 60..400) { "widgetHeightDp out of bounds" }
        require(s.favorites.size <= LauncherState.MAX_FAVORITES) { "favorites exceeds max ${LauncherState.MAX_FAVORITES}" }
        require(s.favorites.distinct().size == s.favorites.size) { "duplicate favorites not allowed" }
        for (fav in s.favorites) {
            require(isValidFavoriteKey(fav)) { "Invalid favorite key: $fav" }
        }
        require(s.desktopPages.size <= LauncherState.MAX_EXTRA_PAGES) { "desktopPages exceeds max ${LauncherState.MAX_EXTRA_PAGES}" }
        val pageIds = s.desktopPages.map { it.id }
        require(pageIds.distinct().size == pageIds.size) { "duplicate desktop page IDs not allowed" }
        for (page in s.desktopPages) {
            require(page.id.isNotBlank() && page.id.length <= 16 && page.id.all { it.isLetterOrDigit() || it == '_' || it == '-' }) {
                "Invalid desktop page id: ${page.id}"
            }
            require(page.title.isNotBlank() && page.title.length <= 32 && ';' !in page.title && '~' !in page.title && '|' !in page.title && '=' !in page.title && page.title.none { it.code < 0x20 }) {
                "Invalid desktop page title: ${page.title}"
            }
            require(page.apps.size <= LauncherState.MAX_APPS_PER_PAGE) { "page ${page.id} exceeds max apps" }
            require(page.apps.distinct().size == page.apps.size) { "duplicate apps in page ${page.id}" }
            for (appKey in page.apps) {
                require(isValidFavoriteKey(appKey)) { "Invalid page app key: $appKey" }
            }
        }
        require(s.categories.size <= LauncherState.MAX_CATEGORIES) { "categories exceeds max ${LauncherState.MAX_CATEGORIES}" }
        val catIds = s.categories.map { it.id }
        require(catIds.distinct().size == catIds.size) { "duplicate category IDs not allowed" }
        val hexRegex = Regex("^#[0-9A-Fa-f]{6}$")
        for (cat in s.categories) {
            require(cat.id != "all" && cat.id != "uncategorized") { "Reserved category id: ${cat.id}" }
            require(cat.id.isNotBlank() && cat.id.length <= 20 && cat.id.all { it.isLetterOrDigit() || it == '_' || it == '-' }) {
                "Invalid category id: ${cat.id}"
            }
            require(cat.name.isNotBlank() && cat.name.length <= 24 && cat.name.none { it.code < 0x20 || it in charArrayOf(',', ';', '~', '|', '=') }) {
                "Invalid category name: ${cat.name}"
            }
            require(hexRegex.matches(cat.colorHex)) { "Invalid category colorHex: ${cat.colorHex}" }
            require(cat.iconKey in LauncherState.ALLOWED_ICON_KEYS) { "Invalid category iconKey: ${cat.iconKey}" }
        }
        require(s.appCategoryOverrides.size <= LauncherState.MAX_CATEGORY_OVERRIDES) { "overrides exceeds max" }
        for ((appKey, catId) in s.appCategoryOverrides) {
            require(isValidFavoriteKey(appKey)) { "Invalid override app key: $appKey" }
            require(catId.isNotBlank() && catId.length <= 20 && catId.all { it.isLetterOrDigit() || it == '_' || it == '-' }) {
                "Invalid override category id: $catId"
            }
        }
        if (s.pendingWidgetId == LauncherState.INVALID_WIDGET_ID) {
            require(s.pendingPhase == PendingWidgetPhase.NONE) { "pendingPhase must be NONE when pendingWidgetId is INVALID" }
            require(s.pendingProvider.isEmpty()) { "pendingProvider must be empty when pendingWidgetId is INVALID" }
        } else {
            require(s.pendingPhase != PendingWidgetPhase.NONE) { "pendingPhase cannot be NONE when pendingWidgetId is set" }
            require(s.pendingProvider.isNotBlank() && s.pendingProvider.length <= 256 && '\n' !in s.pendingProvider && '=' !in s.pendingProvider) {
                "pendingProvider invalid when pendingWidgetId is set"
            }
        }
        if (s.hostedWidgetId != LauncherState.INVALID_WIDGET_ID && s.pendingWidgetId != LauncherState.INVALID_WIDGET_ID) {
            require(s.hostedWidgetId != s.pendingWidgetId) { "hostedWidgetId and pendingWidgetId cannot collide" }
        }
    }

    private fun isValidFavoriteKey(key: String): Boolean {
        if (key.isBlank() || key.length > 256) return false
        if (key.any { it.code < 0x20 || it in charArrayOf(',', ';', '~', '|', '=') }) return false
        val colon = key.indexOf(':')
        if (colon <= 0) return false
        val serial = key.substring(0, colon).toLongOrNull() ?: return false
        if (serial < 0L) return false
        val comp = key.substring(colon + 1)
        val slash = comp.indexOf('/')
        return slash > 0 && slash < comp.lastIndex
    }

    fun loadAsync(onResult: (LoadOutcome) -> Unit) {
        ioExecutor.execute { onResult(loadSync()) }
    }

    fun mutateAsync(
        transform: (LauncherState) -> LauncherState,
        onResult: (Result<LauncherState>) -> Unit
    ) {
        ioExecutor.execute { onResult(mutateSync(transform)) }
    }

    private fun envelopeFor(state: LauncherState): ByteArray {
        val payload = serialize(state)
        val checksum = sha256Hex(payload)
        return "sha256=$checksum\n$payload".toByteArray(StandardCharsets.UTF_8)
    }

    private sealed class ParseResult {
        data class Ok(val state: LauncherState) : ParseResult()
        data class FutureSchema(val version: Int) : ParseResult()
        data class IoFailure(val reason: String) : ParseResult()
        data object MissingOrCorrupt : ParseResult()
    }

    private fun readBoundedBytes(file: File, maxBytes: Long): ByteArray? {
        FileInputStream(file).use { fis ->
            val out = ByteArrayOutputStream()
            val buf = ByteArray(4096)
            var total = 0L
            while (true) {
                val read = fis.read(buf)
                if (read == -1) break
                total += read
                if (total > maxBytes) return null
                out.write(buf, 0, read)
            }
            return out.toByteArray()
        }
    }

    private fun parseAndVerify(file: File): ParseResult {
        if (!file.exists()) return ParseResult.MissingOrCorrupt
        if (!file.isFile) return ParseResult.IoFailure("Not a regular file")
        if (file.length() > LauncherState.MAX_FILE_BYTES) return ParseResult.MissingOrCorrupt
        val bytes = try {
            readBoundedBytes(file, LauncherState.MAX_FILE_BYTES) ?: return ParseResult.MissingOrCorrupt
        } catch (e: Exception) {
            return ParseResult.IoFailure(e.message ?: "I/O read error")
        }
        val text = String(bytes, StandardCharsets.UTF_8)
        val nl = text.indexOf('\n')
        if (nl <= 0) return ParseResult.MissingOrCorrupt
        val header = text.substring(0, nl).trim()
        val payload = text.substring(nl + 1)
        if (!header.startsWith("sha256=")) return ParseResult.MissingOrCorrupt
        if (header.removePrefix("sha256=") != sha256Hex(payload)) return ParseResult.MissingOrCorrupt

        val map = mutableMapOf<String, String>()
        for (line in payload.lines()) {
            val eq = line.indexOf('=')
            if (eq > 0) map[line.substring(0, eq).trim()] = line.substring(eq + 1).trim()
        }
        val version = map["schemaVersion"]?.toIntOrNull() ?: return ParseResult.MissingOrCorrupt
        if (version < 0) return ParseResult.MissingOrCorrupt
        if (version > LauncherState.CURRENT_SCHEMA_VERSION) return ParseResult.FutureSchema(version)

        val candidate = if (version == LauncherState.CURRENT_SCHEMA_VERSION) {
            // Strict v4 parsing
            val theme = map["themeId"] ?: return ParseResult.MissingOrCorrupt
            val hosted = map["hostedWidgetId"]?.toIntOrNull() ?: return ParseResult.MissingOrCorrupt
            val pending = map["pendingWidgetId"]?.toIntOrNull() ?: return ParseResult.MissingOrCorrupt
            val phase = map["pendingPhase"]?.let { runCatching { PendingWidgetPhase.valueOf(it) }.getOrNull() }
                ?: return ParseResult.MissingOrCorrupt
            val provider = map["pendingProvider"] ?: ""
            val height = map["widgetHeightDp"]?.toIntOrNull() ?: return ParseResult.MissingOrCorrupt
            val rawFavs = map["favorites"] ?: ""
            val favs = if (rawFavs.isEmpty()) emptyList() else rawFavs.split(",").map { it.trim() }
            val dockConfigured = map["dockConfigured"]?.toBooleanStrictOrNull() ?: favs.isNotEmpty()
            val rawPages = map["desktopPages"] ?: ""
            val pages = parseDesktopPagesStrict(rawPages) ?: return ParseResult.MissingOrCorrupt
            val cats = parseCategoriesStrict(map["categories"] ?: "") ?: return ParseResult.MissingOrCorrupt
            val catsInit = map["categoriesInitialized"]?.toBooleanStrictOrNull() ?: cats.isNotEmpty()
            val overrides = parseOverridesStrict(map["appCategoryOverrides"] ?: "") ?: return ParseResult.MissingOrCorrupt
            val gestures = parseGesturesStrict(map["gestures"] ?: "") ?: return ParseResult.MissingOrCorrupt
            LauncherState(
                schemaVersion = LauncherState.CURRENT_SCHEMA_VERSION,
                themeId = theme,
                hostedWidgetId = hosted,
                pendingWidgetId = pending,
                pendingPhase = phase,
                pendingProvider = provider,
                widgetHeightDp = height,
                favorites = favs,
                dockConfigured = dockConfigured,
                desktopPages = pages,
                categories = cats,
                categoriesInitialized = catsInit,
                appCategoryOverrides = overrides,
                gestures = gestures
            )
        } else if (version == 3) {
            // Strict v3 -> v4 migration
            val theme = map["themeId"] ?: return ParseResult.MissingOrCorrupt
            val hosted = map["hostedWidgetId"]?.toIntOrNull() ?: return ParseResult.MissingOrCorrupt
            val pending = map["pendingWidgetId"]?.toIntOrNull() ?: return ParseResult.MissingOrCorrupt
            val phase = map["pendingPhase"]?.let { runCatching { PendingWidgetPhase.valueOf(it) }.getOrNull() }
                ?: return ParseResult.MissingOrCorrupt
            val provider = map["pendingProvider"] ?: ""
            val height = map["widgetHeightDp"]?.toIntOrNull() ?: return ParseResult.MissingOrCorrupt
            val rawFavs = map["favorites"] ?: ""
            val favs = if (rawFavs.isEmpty()) emptyList() else rawFavs.split(",").map { it.trim() }
            val dockConfigured = map["dockConfigured"]?.toBooleanStrictOrNull() ?: favs.isNotEmpty()
            val rawPages = map["desktopPages"] ?: ""
            val pages = parseDesktopPagesStrict(rawPages) ?: return ParseResult.MissingOrCorrupt
            LauncherState(
                schemaVersion = LauncherState.CURRENT_SCHEMA_VERSION,
                themeId = theme,
                hostedWidgetId = hosted,
                pendingWidgetId = pending,
                pendingPhase = phase,
                pendingProvider = provider,
                widgetHeightDp = height,
                favorites = favs,
                dockConfigured = dockConfigured,
                desktopPages = pages
            )
        } else if (version == 2) {
            // Strict v2 -> v3 migration: reject malformed v2 fields, migrate extraDesktopPages count to stable pages.
            val theme = map["themeId"] ?: return ParseResult.MissingOrCorrupt
            val hosted = map["hostedWidgetId"]?.toIntOrNull() ?: return ParseResult.MissingOrCorrupt
            val pending = map["pendingWidgetId"]?.toIntOrNull() ?: return ParseResult.MissingOrCorrupt
            val phase = map["pendingPhase"]?.let { runCatching { PendingWidgetPhase.valueOf(it) }.getOrNull() }
                ?: return ParseResult.MissingOrCorrupt
            val provider = map["pendingProvider"] ?: ""
            val height = map["widgetHeightDp"]?.toIntOrNull() ?: return ParseResult.MissingOrCorrupt
            val rawFavs = map["favorites"] ?: ""
            val favs = if (rawFavs.isEmpty()) emptyList() else rawFavs.split(",").map { it.trim() }
            val extraCount = map["extraDesktopPages"]?.toIntOrNull() ?: return ParseResult.MissingOrCorrupt
            if (extraCount !in 0..LauncherState.MAX_EXTRA_PAGES) return ParseResult.MissingOrCorrupt
            val pages = (1..extraCount).map { idx -> DesktopPage(id = "p$idx", title = "Página $idx") }
            LauncherState(
                schemaVersion = LauncherState.CURRENT_SCHEMA_VERSION,
                themeId = theme,
                hostedWidgetId = hosted,
                pendingWidgetId = pending,
                pendingPhase = phase,
                pendingProvider = provider,
                widgetHeightDp = height,
                favorites = favs,
                desktopPages = pages
            )
        } else {
            // Legacy v0/v1 -> v3 migration
            val theme = map["themeId"]?.takeIf { it in LauncherState.ALLOWED_THEMES } ?: "orca"
            val hosted = map["hostedWidgetId"]?.toIntOrNull() ?: LauncherState.INVALID_WIDGET_ID
            val pending = if (version == 0) LauncherState.INVALID_WIDGET_ID
                else map["pendingWidgetId"]?.toIntOrNull() ?: LauncherState.INVALID_WIDGET_ID
            val phase = map["pendingPhase"]?.let { runCatching { PendingWidgetPhase.valueOf(it) }.getOrNull() }
                ?: PendingWidgetPhase.NONE
            val provider = map["pendingProvider"] ?: ""
            val height = (map["widgetHeightDp"]?.toIntOrNull() ?: 120).coerceIn(60, 400)
            LauncherState(
                schemaVersion = LauncherState.CURRENT_SCHEMA_VERSION,
                themeId = theme,
                hostedWidgetId = hosted,
                pendingWidgetId = pending,
                pendingPhase = phase,
                pendingProvider = provider,
                widgetHeightDp = height,
                favorites = emptyList(),
                desktopPages = emptyList()
            )
        }

        return runCatching {
            validateState(candidate)
            ParseResult.Ok(candidate)
        }.getOrElse { ParseResult.MissingOrCorrupt }
    }

    private fun serialize(s: LauncherState): String = buildString {
        append("schemaVersion=").append(s.schemaVersion).append('\n')
        append("themeId=").append(s.themeId).append('\n')
        append("hostedWidgetId=").append(s.hostedWidgetId).append('\n')
        append("pendingWidgetId=").append(s.pendingWidgetId).append('\n')
        append("pendingPhase=").append(s.pendingPhase.name).append('\n')
        append("pendingProvider=").append(s.pendingProvider).append('\n')
        append("widgetHeightDp=").append(s.widgetHeightDp).append('\n')
        append("favorites=").append(s.favorites.joinToString(",")).append('\n')
        append("dockConfigured=").append(s.dockConfigured).append('\n')
        append("desktopPages=").append(serializeDesktopPages(s.desktopPages)).append('\n')
        append("categories=").append(serializeCategories(s.categories)).append('\n')
        append("categoriesInitialized=").append(s.categoriesInitialized).append('\n')
        append("appCategoryOverrides=").append(serializeOverrides(s.appCategoryOverrides)).append('\n')
        append("gestures=").append("${s.gestures.swipeUpHome.name}|${s.gestures.swipeRightHome.name}|${s.gestures.swipeLeftHome.name}")
    }

    private fun serializeCategories(cats: List<AppCategory>): String =
        cats.joinToString(";") { "${it.id}~${it.name}~${it.colorHex}~${it.iconKey}" }

    private fun parseCategoriesStrict(raw: String): List<AppCategory>? {
        if (raw.isEmpty()) return emptyList()
        val out = mutableListOf<AppCategory>()
        for (chunk in raw.split(";")) {
            val p = chunk.split("~")
            if (p.size != 4) return null
            out.add(AppCategory(p[0].trim(), p[1].trim(), p[2].trim(), p[3].trim()))
        }
        return out
    }

    private fun serializeOverrides(map: Map<String, String>): String =
        map.entries.joinToString(";") { "${it.key}~${it.value}" }

    private fun parseOverridesStrict(raw: String): Map<String, String>? {
        if (raw.isEmpty()) return emptyMap()
        val out = linkedMapOf<String, String>()
        for (chunk in raw.split(";")) {
            val p = chunk.split("~")
            if (p.size != 2) return null
            out[p[0].trim()] = p[1].trim()
        }
        return out
    }

    private fun parseGesturesStrict(raw: String): GestureConfig? {
        if (raw.isEmpty()) return GestureConfig()
        val p = raw.split("|")
        if (p.size != 3) return null
        val up = runCatching { GestureAction.valueOf(p[0].trim()) }.getOrNull() ?: return null
        val right = runCatching { GestureAction.valueOf(p[1].trim()) }.getOrNull() ?: return null
        val left = runCatching { GestureAction.valueOf(p[2].trim()) }.getOrNull() ?: return null
        return GestureConfig(up, right, left)
    }

    private fun serializeDesktopPages(pages: List<DesktopPage>): String =
        pages.joinToString(";") { p ->
            "${p.id}~${p.title}~${p.apps.joinToString("|")}"
        }

    private fun parseDesktopPagesStrict(raw: String): List<DesktopPage>? {
        if (raw.isEmpty()) return emptyList()
        val out = mutableListOf<DesktopPage>()
        for (chunk in raw.split(";")) {
            val parts = chunk.split("~")
            if (parts.size != 3) return null
            val id = parts[0].trim()
            val title = parts[1].trim()
            val apps = if (parts[2].isEmpty()) emptyList() else parts[2].split("|").map { it.trim() }
            out.add(DesktopPage(id = id, title = title, apps = apps))
        }
        return out
    }

    private fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(StandardCharsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }

    companion object {
        internal fun defaultWriteAtomic(target: File, bytes: ByteArray) {
            val tmp = File(target.parentFile, target.name + ".tmp")
            try {
                FileOutputStream(tmp).use { fos ->
                    fos.write(bytes)
                    fos.flush()
                    fos.fd.sync()
                }
                Files.move(
                    tmp.toPath(),
                    target.toPath(),
                    StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING
                )
            } catch (e: Exception) {
                tmp.delete()
                throw e
            }
        }
    }
}
