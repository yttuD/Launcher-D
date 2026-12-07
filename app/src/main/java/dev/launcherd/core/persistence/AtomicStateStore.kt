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
    val desktopPages: List<DesktopPage> = emptyList()
) {
    val extraDesktopPages: Int get() = desktopPages.size

    companion object {
        const val CURRENT_SCHEMA_VERSION = 3
        const val INVALID_WIDGET_ID = -1
        const val MAX_FILE_BYTES = 64 * 1024L
        const val MAX_FAVORITES = 8
        const val MAX_EXTRA_PAGES = 3
        const val MAX_APPS_PER_PAGE = 12
        val ALLOWED_THEMES = setOf("orca", "obsidian", "titanium")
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
        baseDir.mkdirs()
        if (p is ParseResult.Ok) {
            atomicWriter(backupFile, envelopeFor(p.state))
        }
        atomicWriter(primaryFile, envelopeFor(next))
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
            // Strict v3 parsing: NO silent normalization or fallback of malformed fields.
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
        append("desktopPages=").append(serializeDesktopPages(s.desktopPages))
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
