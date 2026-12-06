package dev.launcherd.core.theme

import androidx.compose.ui.graphics.Color

data class ThemeTokens(
    val id: String,
    val bgPrimary: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val borderSubtle: Color,
    val accentPrimary: Color,
    val accentSecondary: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val onAccent: Color
)

object OrcaPresets {
    // Official Orca Identity (D16)
    val Orca = ThemeTokens(
        id = "orca",
        bgPrimary = Color(0xFF0A0F0A),
        surface = Color(0xFF1A1F1A),
        surfaceElevated = Color(0xFF222B22),
        borderSubtle = Color(0xFF4A634A),
        accentPrimary = Color(0xFF66FF00),
        accentSecondary = Color(0xFF22CC44),
        textPrimary = Color(0xFFE6FFE6),
        textSecondary = Color(0xFFB2CCB2),
        onAccent = Color(0xFF0A0F0A)
    )

    val Obsidian = ThemeTokens(
        id = "obsidian",
        bgPrimary = Color(0xFF000000),
        surface = Color(0xFF111315),
        surfaceElevated = Color(0xFF1C2024),
        borderSubtle = Color(0xFF4B5563),
        accentPrimary = Color(0xFF4ADE80),
        accentSecondary = Color(0xFF22C55E),
        textPrimary = Color(0xFFF3F4F6),
        textSecondary = Color(0xFFA1AAB6),
        onAccent = Color(0xFF000000)
    )

    val Titanium = ThemeTokens(
        id = "titanium",
        bgPrimary = Color(0xFF121417),
        surface = Color(0xFF1D2126),
        surfaceElevated = Color(0xFF282E36),
        borderSubtle = Color(0xFF556274),
        accentPrimary = Color(0xFF7DD3FC),
        accentSecondary = Color(0xFF38BDF8),
        textPrimary = Color(0xFFF1F5F9),
        textSecondary = Color(0xFFA3B1C2),
        onAccent = Color(0xFF0B1117)
    )

    fun byId(id: String): ThemeTokens = when (id) {
        "obsidian" -> Obsidian
        "titanium" -> Titanium
        else -> Orca
    }
}
