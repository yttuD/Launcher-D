package dev.launcherd.core.persistence

import java.io.File
import java.io.FileOutputStream
import java.nio.charset.StandardCharsets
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
    }
}

sealed class LoadOutcome {
    data class Loaded(val state: LauncherState, val recoveredFromBackup: Boolean = false) : LoadOutcome()
    data class UnsupportedFutureSchema(val foundVersion: Int) : LoadOutcome()
}

/**
 * Single-writer serialized atomic state store.
 * Uses write-to-temp + fsync + backup-before-replace without deleting primary before a valid
 * replacement is staged. Fails closed on unsupported newer schema versions (never overwrites).
 */
class AtomicStateStore(private val baseDir: File) {
    private val primaryFile = File(baseDir, "launcher_state.dat")
    private val backupFile = File(baseDir, "launcher_state.lkg.dat")
    private val tempFile = File(baseDir, "launcher_state.tmp")
    private val ioExecutor = Executors.newSingleThreadExecutor()

    @Synchronized
    fun load(): LoadOutcome {
        when (val p = parseAndVerify(primaryFile)) {
            is ParseResult.Ok -> return LoadOutcome.Loaded(p.state, recoveredFromBackup = false)
            is ParseResult.FutureSchema -> return LoadOutcome.UnsupportedFutureSchema(p.version)
            ParseResult.InvalidOrMissing -> Unit
        }
        when (val b = parseAndVerify(backupFile)) {
            is ParseResult.Ok -> return LoadOutcome.Loaded(b.state, recoveredFromBackup = true)
            is ParseResult.FutureSchema -> return LoadOutcome.UnsupportedFutureSchema(b.version)
            ParseResult.InvalidOrMissing -> Unit
        }
        return LoadOutcome.Loaded(LauncherState(), recoveredFromBackup = false)
    }

    @Synchronized
    fun saveSync(state: LauncherState): Result<Unit> = runCatching {
        // Never overwrite an unsupported future schema file on disk
        if (parseAndVerify(primaryFile) is ParseResult.FutureSchema) {
            throw IllegalStateException("Refusing to overwrite unsupported newer schema")
        }
        baseDir.mkdirs()
        val payload = serialize(state)
        val checksum = sha256Hex(payload)
        val envelope = "sha256=$checksum\n$payload"

        // Stage and fsync temp file BEFORE touching primary or backup
        FileOutputStream(tempFile).use { fos ->
            fos.write(envelope.toByteArray(StandardCharsets.UTF_8))
            fos.flush()
            fos.fd.sync()
        }
        // Snapshot current valid primary to last-known-good backup
        if (primaryFile.exists() && parseAndVerify(primaryFile) is ParseResult.Ok) {
            primaryFile.copyTo(backupFile, overwrite = true)
        }
        // Atomic replace (renameTo; if OS rejects rename-over-existing, copy temp into primary safely while backup holds LKG)
        if (!tempFile.renameTo(primaryFile)) {
            tempFile.copyTo(primaryFile, overwrite = true)
            tempFile.delete()
        }
    }.onFailure {
        tempFile.delete()
    }

    fun saveAsync(state: LauncherState, onResult: (Result<Unit>) -> Unit) {
        ioExecutor.execute { onResult(saveSync(state)) }
    }

    fun shutdown() {
        ioExecutor.shutdown()
    }

    private sealed class ParseResult {
        data class Ok(val state: LauncherState) : ParseResult()
        data class FutureSchema(val version: Int) : ParseResult()
        data object InvalidOrMissing : ParseResult()
    }

    private fun parseAndVerify(file: File): ParseResult {
        if (!file.exists() || !file.isFile || file.length() > 64 * 1024) return ParseResult.InvalidOrMissing
        val text = try { file.readText(StandardCharsets.UTF_8) } catch (_: Exception) { return ParseResult.InvalidOrMissing }
        val nl = text.indexOf('\n')
        if (nl <= 0) return ParseResult.InvalidOrMissing
        val header = text.substring(0, nl).trim()
        val payload = text.substring(nl + 1)
        if (!header.startsWith("sha256=")) return ParseResult.InvalidOrMissing
        if (header.removePrefix("sha256=") != sha256Hex(payload)) return ParseResult.InvalidOrMissing

        val map = mutableMapOf<String, String>()
        for (line in payload.lines()) {
            val eq = line.indexOf('=')
            if (eq > 0) map[line.substring(0, eq).trim()] = line.substring(eq + 1).trim()
        }
        val version = map["schemaVersion"]?.toIntOrNull() ?: return ParseResult.InvalidOrMissing
        if (version < 0) return ParseResult.InvalidOrMissing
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
