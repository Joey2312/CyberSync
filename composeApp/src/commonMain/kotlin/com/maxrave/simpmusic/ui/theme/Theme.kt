package com.maxrave.simpmusic.ui.theme

import com.maxrave.simpmusic.utils.IdleShutdown
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.Modifier
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialExpressiveTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material.ripple.RippleAlpha
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.LocalRippleConfiguration
import androidx.compose.material3.RippleConfiguration
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.unit.dp
import com.materialkolor.PaletteStyle
import com.materialkolor.rememberDynamicColorScheme
import com.maxrave.domain.manager.DataStoreManager
import com.maxrave.simpmusic.expect.ui.SystemBarAppearanceEffect
import com.maxrave.simpmusic.expect.ui.platformDynamicColorScheme

/**
 * Semantic colors that sit outside the Material 3 ColorScheme.
 * Read them via [LocalAppColors] inside composables.
 */
@Immutable
data class AppColors(
    val favorite: Color,
    val lyricActive: Color,
    val shimmerBackground: Color,
    val shimmerLine: Color,
    val overlay: Color,
    val overlayHeavy: Color,
)

private val DarkAppColors =
    AppColors(
        favorite = favoriteColor,
        lyricActive = lyricActiveColor,
        shimmerBackground = shimmerBackground,
        shimmerLine = shimmerLine,
        overlay = overlay,
        overlayHeavy = blackMoreOverlay,
    )

// Overlays stay dark in both themes: they cover artwork, where content is always light.
private val LightAppColors =
    DarkAppColors.copy(
        shimmerBackground = shimmerBackgroundLight,
        shimmerLine = shimmerLineLight,
    )

val LocalAppColors = staticCompositionLocalOf { DarkAppColors }

/** The one corner every rounded artwork takes — covers, thumbnails, sleeves — as Spotify's 4dp. */
val ArtworkShape = RoundedCornerShape(4.dp)

/** True in dark theme. Provided by [AppTheme] so platform glass (blur/tint) can adapt reliably. */
val LocalIsDarkTheme = staticCompositionLocalOf { true }

/**
 * Whether liquid-glass surfaces may actually draw glass.
 *
 * Provided by [AppTheme] from the user's setting; the default is true so previews and anything
 * composed outside [AppTheme] keep today's look. The setting row is Android-only, so Desktop always
 * provides true — its capsule player and detail-screen buttons are glass by design, with no switch.
 */
val LocalLiquidGlassEnabled = staticCompositionLocalOf { true }

/**
 * The dark scheme to use for immersive screens while the app itself is on the light theme.
 * Provided by [AppTheme], consumed by [ForceDarkContent]; null only outside of [AppTheme].
 */
val LocalForcedDarkColorScheme = staticCompositionLocalOf<ColorScheme?> { null }

/** Parses "RRGGBB" or "AARRGGBB" (optionally "#"-prefixed) into a [Color]; null if malformed. */
fun parseThemeColorHex(hex: String): Color? {
    val clean = hex.trim().removePrefix("#")
    val argb =
        when (clean.length) {
            6 -> "FF$clean"
            8 -> clean
            else -> return null
        }
    return argb.toLongOrNull(16)?.let { Color(it) }
}

/**
 * Neutral surfaces for the light theme, on a pure neutral-grey ramp (R=G=B, no seed tint);
 * primary/secondary/tertiary stay seed-derived. The page background is #FAFAFA (neutral tone 98,
 * the Material 3 stance) rather than pure white: a full-bleed #FFFFFF expanse glares on a large
 * desktop window, and even Apple — who pins systemBackground to white — puts #F2F2F7 behind
 * list pages. Pure white is kept for surfaceBright/surfaceContainerLowest so cards and sheets
 * still have a brighter-than-page tier to lift onto. Dark keeps the generated neutrals (a tone-6
 * page), not AMOLED pure black.
 */
private fun ColorScheme.withNeutralLightSurfaces(): ColorScheme =
    copy(
        background = Color(0xFFFAFAFA),
        onBackground = Color(0xFF1B1B1B),
        surface = Color(0xFFFAFAFA),
        onSurface = Color(0xFF1B1B1B),
        surfaceVariant = Color(0xFFE2E2E2),
        onSurfaceVariant = Color(0xFF474747),
        surfaceTint = primary,
        surfaceBright = Color(0xFFFFFFFF),
        surfaceDim = Color(0xFFDADADA),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerLow = Color(0xFFF7F7F7),
        surfaceContainer = Color(0xFFF1F1F1),
        surfaceContainerHigh = Color(0xFFECECEC),
        surfaceContainerHighest = Color(0xFFE6E6E6),
        outline = Color(0xFF777777),
        outlineVariant = Color(0xFFC7C7C7),
        inverseSurface = Color(0xFF303030),
        inverseOnSurface = Color(0xFFF1F1F1),
    )

/** Cyberpunk dark: void-black surfaces with a violet tint, neon cyan / magenta / yellow accents. */
private fun ColorScheme.withCyberpunkDark(): ColorScheme =
    copy(
        primary = neonCyan,
        onPrimary = lerp(Color.Black, neonCyan, 0.1f),
        primaryContainer = lerp(neonVoid, neonCyan, 0.25f),
        onPrimaryContainer = neonCyan,
        secondary = neonMagenta,
        onSecondary = Color(0xFF1F0010),
        secondaryContainer = Color(0xFF4A0A24),
        onSecondaryContainer = Color(0xFFFFB3C8),
        tertiary = neonYellow,
        onTertiary = Color(0xFF1C1A00),
        tertiaryContainer = Color(0xFF3D3900),
        onTertiaryContainer = neonYellow,
        background = neonVoid,
        onBackground = Color(0xFFE6F7FF),
        surface = neonVoid,
        onSurface = Color(0xFFE6F7FF),
        surfaceVariant = Color(0xFF1C1433),
        onSurfaceVariant = Color(0xFF9FB3D1),
        surfaceTint = neonCyan,
        surfaceBright = Color(0xFF2A2047),
        surfaceDim = neonVoid,
        surfaceContainerLowest = Color(0xFF030008),
        surfaceContainerLow = Color(0xFF0B0619),
        surfaceContainer = Color(0xFF110A24),
        surfaceContainerHigh = Color(0xFF18102F),
        surfaceContainerHighest = Color(0xFF20163B),
        outline = Color(0xFF5A4A8A),
        outlineVariant = Color(0xFF2E2350),
    )

@OptIn(ExperimentalMaterial3ExpressiveApi::class, ExperimentalMaterial3Api::class)
@Composable
fun AppTheme(
    themeMode: String = DataStoreManager.THEME_MODE_DARK,
    themeColorSource: String = DataStoreManager.THEME_COLOR_DEFAULT,
    customThemeColor: Color? = null,
    liquidGlassEnabled: Boolean = true,
    focusMode: Boolean = false,
    content:
        @Composable()
        () -> Unit,
) {
    // E-ink is the dark cyber look printed through a flipping filter, so it always starts from that
    // look: dark, default palette, no Focus mode, whatever the theme and colour settings say.
    val eink = CyberLook.eink
    // Which e-ink: the Theme setting picks a black page (dark) or a white one (light).
    val einkDark = isDarkTheme(themeMode)
    SideEffect { CyberLook.einkDark = einkDark }
    // E-ink is a layer on Focus mode: Focus supplies the plain light or dark page, the filter turns it to ink.
    val focusMode = focusMode || eink
    // Focus mode follows the theme setting (dark by default) in Apple's colours. `isDark` stays the
    // "cyberpunk styling" flag, so it is off for the whole of Focus mode, dark or light.
    val themeDark = isDarkTheme(themeMode)
    val isDark = themeDark && !focusMode
    val focusDark = focusMode && themeDark
    // CyberSync: the cyberpunk palette is the default look; custom/wallpaper colours still win.
    val neon = eink || themeColorSource == DataStoreManager.THEME_COLOR_DEFAULT
    val wallpaperScheme =
        if (!eink && themeColorSource == DataStoreManager.THEME_COLOR_WALLPAPER) {
            platformDynamicColorScheme(isDark)
        } else {
            null
        }
    val seedColor =
        if (!eink && themeColorSource == DataStoreManager.THEME_COLOR_CUSTOM) {
            customThemeColor ?: seed
        } else {
            seed
        }
    // Light pins the neutrals to a neutral-grey ramp (the seed otherwise tints them warm/cream);
    // dark keeps the generated neutrals as they are.
    val colorScheme =
        (if (focusMode) (if (focusDark) AppleDarkScheme else AppleLightScheme) else null)
            ?: wallpaperScheme
            ?: rememberDynamicColorScheme(
                seedColor = seedColor,
                isDark = isDark,
                style = PaletteStyle.TonalSpot,
                modifyColorScheme = { cs -> if (isDark) (if (neon) cs.withCyberpunkDark() else cs) else cs.withNeutralLightSurfaces() },
            )
    // Immersive screens stay dark even at light theme (see [ForceDarkContent]). Resolve their scheme
    // once here instead of letting every such subtree build a palette of its own.
    val forcedDarkScheme =
        if (isDark) {
            colorScheme
        } else {
            rememberDynamicColorScheme(
                seedColor = seedColor,
                isDark = true,
                style = PaletteStyle.TonalSpot,
                modifyColorScheme = { cs -> if (neon) cs.withCyberpunkDark() else cs },
            )
        }
    // On white e-ink paper the status and navigation bar icons must be dark.
    SystemBarAppearanceEffect(if (eink) einkDark else isDark || focusDark)
    CyberLook.on = isDark
    CyberLook.focus = focusMode
    MaterialExpressiveTheme(
        shapes = if (focusMode) AppleShapes else CyberShapes,
        colorScheme = colorScheme,
        content = {
            CompositionLocalProvider(
                LocalRippleConfiguration provides SoftRippleConfiguration,
                LocalContentColor provides colorScheme.onSurfaceVariant,
                LocalAppColors provides if (isDark || focusDark) DarkAppColors else LightAppColors,
                LocalIsDarkTheme provides isDark,
                LocalForcedDarkColorScheme provides forcedDarkScheme,
                LocalLiquidGlassEnabled provides (liquidGlassEnabled && !focusMode && !eink),
            ) {
                // Every press, move or scroll anywhere counts as use for the idle shutdown. Observed
                // on the Initial pass and never consumed, so nothing underneath notices.
                Box(
                    Modifier
                        .pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    awaitPointerEvent(PointerEventPass.Initial)
                                    IdleShutdown.touch()
                                }
                            }
                        }.eink(eink, einkDark),
                    propagateMinConstraints = true,
                ) {
                    content()
                    if (eink) EinkRefreshFlash()
                }
            }
        },
        typography = typo(colorScheme),
    )
}

/**
 * A quieter ripple than the Material default, applied app-wide.
 *
 * Material 3's own alphas are tuned for light surfaces; on the near-black background this app
 * uses they read as a grey flash rather than a touch response. Each value is roughly 40% of
 * the default — enough to register the touch, not enough to wash the surface.
 *
 * The colour is left unspecified on purpose, so the ripple keeps deriving from LocalContentColor
 * and stays correct inside [ForceDarkContent] subtrees, which run a different scheme.
 *
 * This reaches bare `Modifier.clickable` too, not just Material components: MaterialTheme
 * already provides `material3.ripple()` as LocalIndication, and that is the one indication that
 * reads this configuration. Nothing extra has to be provided for it.
 *
 * The (color, rippleAlpha) constructor is deprecated in favour of one that also takes a `focus`,
 * but that three-argument version is internal to material3, and the two public replacements —
 * (color) and (focus, color) — drop rippleAlpha entirely. Adjusting ripple alpha therefore has
 * no non-deprecated path in this version, so the warning is suppressed rather than designed
 * around. Revisit once material3 opens up the full constructor.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Suppress("DEPRECATION")
private val SoftRippleConfiguration =
    RippleConfiguration(
        // Colour is deliberately left alone. Ripple derives it from LocalContentColor, which is
        // light on the dark theme and dark on the light one — always contrasting with what it
        // covers. Pinning a dark grey here instead made the ripple paint *darker* than the black
        // surface underneath, so a tap read as a sooty smudge rather than a highlight.
        // Alpha is the only lever that softens without changing which way the contrast runs.
        rippleAlpha =
            RippleAlpha(
                draggedAlpha = 0.06f,
                focusedAlpha = 0.04f,
                hoveredAlpha = 0.03f,
                pressedAlpha = 0.04f,
            ),
    )

/**
 * Wraps immersive screens — artist, album, playlist, local playlist, podcast and the players — which
 * always draw over dark artwork and must therefore render dark even on the light theme.
 *
 * [LocalForceDarkText] alone is not enough: it only recolors text through [typo]. Icons, buttons and
 * every other Material default read [LocalContentColor] and [MaterialTheme.colorScheme], which at
 * light theme resolve to dark-on-light and turn grey and unreadable over the artwork. Providing the
 * dark scheme here fixes the whole subtree in one place.
 */
@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun ForceDarkContent(content: @Composable () -> Unit) {
    // Focus mode's dark pages are Apple's dark look, not the cyberpunk one.
    val focus = CyberLook.focus
    val darkScheme = if (focus) AppleDarkScheme else LocalForcedDarkColorScheme.current ?: MaterialTheme.colorScheme
    MaterialExpressiveTheme(
        shapes = if (focus) AppleShapes else CyberShapes,
        colorScheme = darkScheme,
        content = {
            CompositionLocalProvider(
                LocalForceDarkText provides true,
                // The cyberpunk styling keys off this; Focus mode keeps it out of the dark pages too.
                LocalIsDarkTheme provides !focus,
                LocalContentColor provides darkScheme.onSurfaceVariant,
                LocalAppColors provides DarkAppColors,
                content = content,
            )
        },
        typography = typo(darkScheme, forceDark = true),
    )
}

/**
 * Resolves the stored theme mode to a plain boolean.
 *
 * Pulled out of [AppTheme] so chrome living *outside* it can ask the same question — the desktop
 * title bar is drawn before AppTheme is entered, so it has no MaterialTheme to read and would
 * otherwise need its own copy of this `when`.
 */
@Composable
fun isDarkTheme(themeMode: String): Boolean =
    when (themeMode) {
        DataStoreManager.THEME_MODE_LIGHT -> false
        DataStoreManager.THEME_MODE_SYSTEM -> isSystemInDarkTheme()
        else -> true
    }

/** iOS system colours (light): white pages, grouped grey, Apple Music's red as the accent. */
private val AppleLightScheme =
    lightColorScheme(
        primary = Color(0xFFFA243C),
        onPrimary = Color.White,
        primaryContainer = Color(0xFFFFE4E8),
        onPrimaryContainer = Color(0xFF5C0010),
        secondary = Color(0xFF8E8E93),
        onSecondary = Color.White,
        secondaryContainer = Color(0xFFE5E5EA),
        onSecondaryContainer = Color.Black,
        tertiary = Color(0xFF007AFF),
        onTertiary = Color.White,
        background = Color.White,
        onBackground = Color.Black,
        surface = Color.White,
        onSurface = Color.Black,
        surfaceVariant = Color(0xFFF2F2F7),
        onSurfaceVariant = Color(0xFF8A8A8E),
        surfaceContainerLowest = Color.White,
        surfaceContainerLow = Color(0xFFF9F9FB),
        surfaceContainer = Color(0xFFF2F2F7),
        surfaceContainerHigh = Color(0xFFEBEBF0),
        surfaceContainerHighest = Color(0xFFE5E5EA),
        outline = Color(0xFFC6C6C8),
        outlineVariant = Color(0xFFE5E5EA),
        error = Color(0xFFFF3B30),
        onError = Color.White,
    )

/** Apple's continuous-looking rounding: 10 on rows and fields, 12 on cards, 14 on sheets. */
private val AppleShapes =
    Shapes(
        extraSmall = RoundedCornerShape(6.dp),
        small = RoundedCornerShape(10.dp),
        medium = RoundedCornerShape(12.dp),
        large = RoundedCornerShape(14.dp),
        extraLarge = RoundedCornerShape(20.dp),
    )

/** iOS system colours (dark), for the pages that always draw dark. */
private val AppleDarkScheme =
    darkColorScheme(
        primary = Color(0xFFFF375F),
        onPrimary = Color.White,
        primaryContainer = Color(0xFF4A0A16),
        onPrimaryContainer = Color(0xFFFFD9DF),
        secondary = Color(0xFF8E8E93),
        onSecondary = Color.Black,
        secondaryContainer = Color(0xFF2C2C2E),
        onSecondaryContainer = Color.White,
        tertiary = Color(0xFF0A84FF),
        onTertiary = Color.White,
        background = Color.Black,
        onBackground = Color.White,
        surface = Color.Black,
        onSurface = Color.White,
        surfaceVariant = Color(0xFF1C1C1E),
        onSurfaceVariant = Color(0xFF98989F),
        surfaceContainerLowest = Color.Black,
        surfaceContainerLow = Color(0xFF111113),
        surfaceContainer = Color(0xFF1C1C1E),
        surfaceContainerHigh = Color(0xFF242426),
        surfaceContainerHighest = Color(0xFF2C2C2E),
        outline = Color(0xFF38383A),
        outlineVariant = Color(0xFF2C2C2E),
        error = Color(0xFFFF453A),
        onError = Color.White,
    )
