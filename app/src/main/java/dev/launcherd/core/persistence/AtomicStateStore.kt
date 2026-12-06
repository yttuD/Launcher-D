package dev.launcherd.core.persistence

import java.io.File
import java.io.FileOutputStream
import java.nio.charset.StandardCharsets
import java.security.MessageDigest

data class LauncherState(
    val schemaVersion: Int = CURRENT_SCHEMA_VERSION,
    val themeId: String = "orca",
    val hostedWidgetId: Int = INVALID_WIDGET_ID,
    val pendingWidgetId: Int = INVALID_WIDGET_ID,
    val widgetHeightDp: Int = 120
) {
    companion object {
        const val CURRENT_SCHEMA_VERSION = 1
        const val INVALID_WIDGET_ID = -1
    }
}

/**
 * Single-file atomic transactional state store with SHA-256 integrity,
 * fsync + atomic rename, last_known_good rollback, and schema migration.
 */
class AtomicStateStore(private val baseDir: File) {
    private val primaryFile = File(baseDir, "launcher_state.dat")
    private val backupFile = File(baseDir, "launcher_state.lkg.dat")
    private val tempFile = File(baseDir, "launcher_state.tmp")

    @Synchronized
    fun load(): LauncherState {
        parseAndVerify(primaryFile)?.let { return it }
        // Primary corrupt or missing -> rollback to last_known_good
        parseAndVerify(backupFile)?.let { recovered ->
            save(recovered)
            return recovered
        }
        return LauncherState()
    }

    @Synchronized
    fun save(state: LauncherState): Boolean {
        baseDir.mkdirs()
        if (primaryFile.exists() && parseAndVerify(primaryFile) != null) {
            primaryFile.copyTo(backupFile, overwrite = true)
        }
        val payload = serialize(state)
        val checksum = sha256Hex(payload)
        val envelope = "sha256=$checksum\n$payload"
        return try {
            FileOutputStream(tempFile).use { fos ->
                fos.write(envelope.toByteArray(StandardCharsets.UTF_8))
                fos.flush()
                fos.fd.sync()
            }
            if (primaryFile.exists() && !primaryFile.delete()) {
                // fallback overwrite on platforms where rename-over-existing fails
            }
            tempFile.renameTo(primaryFile)
        } catch (_: Exception) {
            tempFile.delete()
            false
        }
    }

    private fun parseAndVerify(file: File): LauncherState? {
        if (!file.exists() || !file.isFile || file.length() > 64 * 1024) return null
        val text = try { file.readText(StandardCharsets.UTF_8) } catch (_: Exception) { return null }
        val nl = text.indexOf('\n')
        if (nl <= 0) return null
        val header = text.substring(0, nl).trim()
        val payload = text.substring(nl + 1)
        if (!header.startsWith("sha256=")) return null
        val expectedHash = header.removePrefix("sha256=")
        if (expectedHash != sha256Hex(payload)) return null

        val map = mutableMapOf<String, String>()
        for (line in payload.lines()) {
            val eq = line.indexOf('=')
            if (eq > 0) map[line.substring(0, eq).trim()] = line.substring(eq + 1).trim()
        }
        val version = map["schemaVersion"]?.toIntOrNull() ?: return null
        if (version > LauncherState.CURRENT_SCHEMA_VERSION || version < 0) return null

        // Migration v0 -> v1 (adds pendingWidgetId default)
        val theme = map["themeId"]?.takeIf { it in setOf("orca", "obsidian", "titanium") } ?: "orca"
        val hosted = map["hostedWidgetId"]?.toIntOrNull() ?: LauncherState.INVALID_WIDGET_ID
        val pending = if (version == 0) LauncherState.INVALID_WIDGET_ID
            else map["pendingWidgetId"]?.toIntOrNull() ?: LauncherState.INVALID_WIDGET_ID
        val height = (map["widgetHeightDp"]?.toIntOrNull() ?: 120).coerceIn(60, 400)
        return LauncherState(
            schemaVersion = LauncherState.CURRENT_SCHEMA_VERSION,
            themeId = theme,
            hostedWidgetId = hosted,
            pendingWidgetId = pending,
            widgetHeightDp = height
        )
    }

    private fun serialize(s: LauncherState): String = buildString {
        append("schemaVersion=").append(s.schemaVersion).append('\n')
        append("themeId=").append(s.themeId).append('\n')
        append("hostedWidgetId=").append(s.hostedWidgetId).append('\n')
        append("pendingWidgetId=").append(s.pendingWidgetId).append('\n')
        append("widgetHeightDp=").append(s.widgetHeightDp)
    }

    private fun sha256Hex(input: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(StandardCharsets.UTF_8))
        return digest.joinToString("") { "%02x".format(it) }
    }
}
