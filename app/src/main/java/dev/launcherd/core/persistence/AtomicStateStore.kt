package dev.launcherd.core.persistence

import java.io.File
import java.io.FileOutputStream
import java.nio.charset.StandardCharsets
import java.nio.file.Files
import java.nio.file.StandardCopyOption
import java.security.MessageDigest
import java.util.concurrent.Executors

enum class PendingWidgetPhase { NONE, ALLOCATED, BINDING, CONFIGURING }

data class LauncherState(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val themeId: String = "orca",
    val hostedWidgetId: Int = INVALID_WIDGET_ID,
    val pendingWidgetId: Int = INVALID_WIDGET_ID,
    val pendingPhase: PendingWidgetPhase = PendingWidgetPhase.NONE,
    val pendingProvider: String = "",
    val widgetHeightDp: Int = 120
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
        const val INVALID_WIDGET_ID = -1
        const val MAX_FILE_BYTES = 64 * 1024L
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
 * Fails closed if ATOMIC_MOVE is unsupported or if either primary OR backup contains a newer schema version.
 */
class AtomicStateStore(private val baseDir: File) {
    private val primaryFile = File(baseDir, "launcher_state.dat")
    private val backupFile = File(baseDir, "launcher_state.lkg.dat")
    private val ioExecutor = Executors.newSingleThreadExecutor()
    private var cachedState: LauncherState? = null

    @Synchronized
    fun loadSync(): LoadOutcome {
        val p = parseAndVerify(primaryFile)
        val b = parseAndVerify(backupFile)
        // Protect unsupported future schema in EITHER primary OR backup (read-only mode)
        if (p is ParseResult.FutureSchema) return LoadOutcome.UnsupportedFutureSchema(p.version)
        if (b is ParseResult.FutureSchema) return LoadOutcome.UnsupportedFutureSchema(b.version)
        if (p is ParseResult.Ok) {
            cachedState = p.state
            return LoadOutcome.Loaded(p.state, recoveredFromBackup = false)
        }
        if (b is ParseResult.Ok) {
            cachedState = b.state
            return LoadOutcome.Loaded(b.state, recoveredFromBackup = true)
        }
        if (p is ParseResult.IoFailure) return LoadOutcome.IoError(p.reason)
        if (b is ParseResult.IoFailure) return LoadOutcome.IoError(b.reason)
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
        val current = cachedState ?: when {
            p is ParseResult.Ok -> p.state
            b is ParseResult.Ok -> b.state
            else -> LauncherState()
        }
        val next = transform(current)
        if (next.schemaVersion != LauncherState.CURRENT_SCHEMA_VERSION) {
            throw IllegalArgumentException("Invalid schemaVersion: ${next.schemaVersion}")
        }
        baseDir.mkdirs()
        if (p is ParseResult.Ok) {
            writeAtomic(backupFile, envelopeFor(p.state))
        }
        writeAtomic(primaryFile, envelopeFor(next))
        cachedState = next
        next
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

    private fun writeAtomic(target: File, bytes: ByteArray) {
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

    private fun parseAndVerify(file: File): ParseResult {
        if (!file.exists()) return ParseResult.MissingOrCorrupt
        if (!file.isFile) return ParseResult.IoFailure("Not a regular file")
        // Bound size BEFORE allocating memory
        if (file.length() > LauncherState.MAX_FILE_BYTES) return ParseResult.MissingOrCorrupt
        val text = try {
            file.readText(StandardCharsets.UTF_8)
        } catch (e: Exception) {
            return ParseResult.IoFailure(e.message ?: "I/O read error")
        }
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

        val theme = map["themeId"]?.takeIf { it in setOf("orca", "obsidian", "titanium") } ?: "orca"
        val hosted = map["hostedWidgetId"]?.toIntOrNull() ?: LauncherState.INVALID_WIDGET_ID
        val pending = if (version == 0) LauncherState.INVALID_WIDGET_ID
            else map["pendingWidgetId"]?.toIntOrNull() ?: LauncherState.INVALID_WIDGET_ID
        val phase = map["pendingPhase"]?.let { runCatching { PendingWidgetPhase.valueOf(it) }.getOrNull() }
            ?: PendingWidgetPhase.NONE
        val provider = map["pendingProvider"] ?: ""
        val height = (map["widgetHeightDp"]?.toIntOrNull() ?: 120).coerceIn(60, 400)
        return ParseResult.Ok(
            LauncherState(
                schemaVersion = LauncherState.CURRENT_SCHEMA_VERSION,
                themeId = theme,
                hostedWidgetId = hosted,
                pendingWidgetId = pending,
                pendingPhase = phase,
                pendingProvider = provider,
                widgetHeightDp = height
            )
        )
    }

    private fun serialize(s: LauncherState): String = buildString {
        append("schemaVersion=").append(s.schemaVersion).append('\n')
        append("themeId=").append(s.themeId).append('\n')
        append("hostedWidgetId=").append(s.hostedWidgetId).append('\n')
        append("pendingWidgetId=").append(s.pendingWidgetId).append('\n')
        append("pendingPhase=").append(s.pendingPhase.name).append('\n')
        append("pendingProvider=").append(s.pendingProvider).append('\n')
        append("widgetHeightDp=").append(s.widgetHeightDp)
    }

    private fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(StandardCharsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}
