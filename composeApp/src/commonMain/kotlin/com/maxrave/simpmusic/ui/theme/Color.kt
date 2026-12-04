package com.maxrave.simpmusic.ui.theme

import androidx.compose.ui.graphics.Color

// ===== Brand =====

/**
 * Brand seed color. The whole Material 3 ColorScheme is generated from this
 * color at runtime — see [AppTheme].
 */
val seed: Color get() = CyberLook.accent

// ===== Semantic colors (not derivable from the color scheme) =====

/** Liked/favorite state (heart buttons, favorite tiles). */
val favoriteColor = Color(0xFFFF2A6D)

/** Currently playing lyric line. */
val lyricActiveColor: Color get() = CyberLook.accent

val shimmerBackground = Color(0x7E383737)
val shimmerLine = Color(0xFF4D4848)

// Light-theme counterparts of the shimmer tokens.
val shimmerBackgroundLight = Color(0x7EDCD8D8)
val shimmerLineLight = Color(0xFFCFC8C8)

val overlay = Color(0x32242424)
val blackMoreOverlay = Color(0x8f242424)

// ===== Desktop shell =====
// Spotify-style layering for the desktop window: the window itself takes the extreme, panels
// step one shade back towards the middle so they read as raised. The light panel is not here —
// it comes from colorScheme.surfaceContainer, which already sits at the right distance.

// Focus mode swaps the neon-tinted shell colours for Apple's plain black and system grey.
val desktopWindowDark: Color get() = if (CyberLook.focus) Color.Black else Color(0xFF05010D)
val desktopWindowLight = Color(0xFFFFFFFF)
val desktopPanelDark: Color get() = if (CyberLook.focus) Color(0xFF1C1C1E) else Color(0xFF0E0820)

// ===== Desktop window controls =====
// The macOS traffic lights. Fixed by convention rather than by theme — users read these by
// colour, so they stay the same in light and dark.

val windowCloseButton = Color(0xFFFF2A6D)
val windowCloseButtonHover = Color(0xFFE54942)
val windowMinimiseButton = Color(0xFFFCEE0A)
val windowMinimiseButtonHover = Color(0xFFE5A93D)
val windowMaximiseButton = Color(0xFF00F0FF)
val windowMaximiseButtonHover = Color(0xFF00B344)

// ===== Legacy — do not add new usages =====

/**
 * Old M3 primary (lavender). Kept only for the SettingScreen storage bar,
 * which stays untouched by owner's decision.
 */
@Deprecated("Legacy storage bar color only — use MaterialTheme.colorScheme.primary in new code")
val md_theme_dark_primary = Color(0xFFB2C5FF)

// ===== Cyberpunk neon palette (CyberSync) =====
/** The neon accent. Named cyan for history: it follows the colour picked in Settings > Neon colour. */
val neonCyan: Color get() = CyberLook.accent

/**
 * A colour code typed in Settings, as 6 hex digits with or without '#' ("#FF6B6B", "ff6b6b").
 * Always opaque: a see-through neon would show the page through every line. Null if not a code.
 */
fun parseNeonHex(text: String?): Color? {
    val code = text?.trim()?.removePrefix("#") ?: return null
    if (code.length != 6 || !code.all { it.isDigit() || it.lowercaseChar() in 'a'..'f' }) return null
    return Color(("FF$code").toLong(16))
}

/** The neon colour a stored setting stands for: a preset's name or a custom "#RRGGBB" code. */
fun neonColorOf(stored: String?): Color = parseNeonHex(stored?.takeIf { it.startsWith("#") }) ?: NeonAccent.from(stored).color

/** The neon accents offered in Settings. Stored by name; a custom colour is stored as "#RRGGBB". */
enum class NeonAccent(
    val label: String,
    val color: Color,
) {
    CYAN("Cyan", Color(0xFF00F0FF)),
    RED("Red", Color(0xFFFF6B6B)),
    BLUE("Blue", Color(0xFF3D8BFF)),
    PURPLE("Purple", Color(0xFFB45CFF)),
    PINK("Pink", Color(0xFFFF5CD6)),
    GREEN("Green", Color(0xFF39FF88)),
    WHITE("White", Color(0xFFF2F2F2)),
    ;

    companion object {
        fun from(name: String?): NeonAccent = entries.firstOrNull { it.name == name } ?: CYAN
    }
}
val neonMagenta = Color(0xFFFF2A6D)
val neonYellow = Color(0xFFFCEE0A)
val neonVoid = Color(0xFF05010D)
