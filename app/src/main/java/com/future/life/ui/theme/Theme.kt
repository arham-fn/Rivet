package com.future.life.ui.theme

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.future.life.data.prefs.ThemeMode
import com.future.life.data.prefs.UserPreferences
import kotlin.math.max
import kotlin.math.min

@Immutable
data class FuturePalette(
    val id: String,
    val name: String,
    val tagline: String,
    val primary: Color,
    val secondary: Color,
    val tertiary: Color,
    val lightBackground: Color,
    val lightSurface: Color,
    val darkBackground: Color,
    val darkSurface: Color
)

val FuturePalettes: List<FuturePalette> = listOf(
    FuturePalette(
        id = "graphite_cyan",
        name = "Graphite Cyan",
        tagline = "Industrial graphite, precision cyan, success lime",
        primary = Color(0xFF12D9E8),
        secondary = Color(0xFFB5DF69),
        tertiary = Color(0xFFE5AD55),
        lightBackground = Color(0xFFEDF2F4),
        lightSurface = Color(0xFFF8FAFB),
        darkBackground = Color(0xFF090C10),
        darkSurface = Color(0xFF121720)
    ),
    FuturePalette(
        id = "midnight_lime",
        name = "Midnight Lime",
        tagline = "Deep slate, signal lime, cyan accents",
        primary = Color(0xFFB5DF69),
        secondary = Color(0xFF12D9E8),
        tertiary = Color(0xFFE5AD55),
        lightBackground = Color(0xFFF1F5EE),
        lightSurface = Color(0xFFFAFCF8),
        darkBackground = Color(0xFF080B09),
        darkSurface = Color(0xFF121814)
    ),
    FuturePalette(
        id = "arctic_steel",
        name = "Arctic Steel",
        tagline = "Brushed steel, ice cyan, calm slate",
        primary = Color(0xFF66E4F5),
        secondary = Color(0xFF97A5AF),
        tertiary = Color(0xFFB5DF69),
        lightBackground = Color(0xFFEDF1F4),
        lightSurface = Color(0xFFF7FAFC),
        darkBackground = Color(0xFF0B0F14),
        darkSurface = Color(0xFF161D26)
    ),
    FuturePalette(
        id = "ember_workshop",
        name = "Ember Workshop",
        tagline = "Charcoal bench, amber glow, crisp bone",
        primary = Color(0xFFE5AD55),
        secondary = Color(0xFFE56C72),
        tertiary = Color(0xFF12D9E8),
        lightBackground = Color(0xFFF5F0E8),
        lightSurface = Color(0xFFFDFBF7),
        darkBackground = Color(0xFF0E0C0A),
        darkSurface = Color(0xFF191512)
    ),
    FuturePalette(
        id = "monochrome",
        name = "Monochrome",
        tagline = "Pure editorial contrast, zero noise",
        primary = Color(0xFFEDF3F5),
        secondary = Color(0xFF97A5AF),
        tertiary = Color(0xFF12D9E8),
        lightBackground = Color(0xFFF0F1F2),
        lightSurface = Color(0xFFFFFFFF),
        darkBackground = Color(0xFF090A0C),
        darkSurface = Color(0xFF14161A)
    ),
    FuturePalette(
        id = "warm_paper",
        name = "Warm Paper",
        tagline = "Drafting card, ink black, muted cyan",
        primary = Color(0xFF147E8B),
        secondary = Color(0xFFE5AD55),
        tertiary = Color(0xFF5F7355),
        lightBackground = Color(0xFFEBE7DE),
        lightSurface = Color(0xFFF6F4EE),
        darkBackground = Color(0xFF10100E),
        darkSurface = Color(0xFF1A1916)
    ),
    FuturePalette(
        id = "electric_violet",
        name = "Electric Violet",
        tagline = "Deep obsidian, vivid violet, cool cyan",
        primary = Color(0xFF8B6BFF),
        secondary = Color(0xFF12D9E8),
        tertiary = Color(0xFFB5DF69),
        lightBackground = Color(0xFFF2F0F7),
        lightSurface = Color(0xFFFFFFFF),
        darkBackground = Color(0xFF0A0912),
        darkSurface = Color(0xFF141222)
    ),
    FuturePalette(
        id = "signal_red",
        name = "Signal Red",
        tagline = "Tactical carbon, signal crimson, steel",
        primary = Color(0xFFE56C72),
        secondary = Color(0xFF97A5AF),
        tertiary = Color(0xFFE5AD55),
        lightBackground = Color(0xFFF6F1F1),
        lightSurface = Color(0xFFFFFFFF),
        darkBackground = Color(0xFF0E0A0B),
        darkSurface = Color(0xFF1A1315)
    ),
    FuturePalette(
        id = "deep_teal",
        name = "Deep Teal",
        tagline = "Abyss slate, deep teal, warm sand",
        primary = Color(0xFF14A8B8),
        secondary = Color(0xFFE5AD55),
        tertiary = Color(0xFFB5DF69),
        lightBackground = Color(0xFFEDF4F5),
        lightSurface = Color(0xFFFFFFFF),
        darkBackground = Color(0xFF071012),
        darkSurface = Color(0xFF101C20)
    ),
    FuturePalette(
        id = "solar_gold",
        name = "Solar Gold",
        tagline = "Dark slate, solar gold, muted cyan",
        primary = Color(0xFFE5B54B),
        secondary = Color(0xFF12D9E8),
        tertiary = Color(0xFFE56C72),
        lightBackground = Color(0xFFF6F3EB),
        lightSurface = Color(0xFFFFFFFF),
        darkBackground = Color(0xFF0D0B07),
        darkSurface = Color(0xFF18150F)
    ),
    FuturePalette(
        id = "rose_quartz",
        name = "Rose Quartz",
        tagline = "Soft graphite, rose accent, cool slate",
        primary = Color(0xFFE07A9F),
        secondary = Color(0xFF97A5AF),
        tertiary = Color(0xFF12D9E8),
        lightBackground = Color(0xFFF6F1F3),
        lightSurface = Color(0xFFFFFFFF),
        darkBackground = Color(0xFF0F0A0D),
        darkSurface = Color(0xFF1A1317)
    ),
    FuturePalette(
        id = "cobalt_blue",
        name = "Cobalt Blue",
        tagline = "Cool night, cobalt signal, ice grey",
        primary = Color(0xFF3E7BFA),
        secondary = Color(0xFF12D9E8),
        tertiary = Color(0xFFB5DF69),
        lightBackground = Color(0xFFEFF3F8),
        lightSurface = Color(0xFFFFFFFF),
        darkBackground = Color(0xFF080B12),
        darkSurface = Color(0xFF121824)
    ),
    FuturePalette(
        id = "copper_alloy",
        name = "Copper Alloy",
        tagline = "Industrial iron, brushed copper, bone",
        primary = Color(0xFFD68A59),
        secondary = Color(0xFF97A5AF),
        tertiary = Color(0xFF14A8B8),
        lightBackground = Color(0xFFF5F1EC),
        lightSurface = Color(0xFFFFFFFF),
        darkBackground = Color(0xFF0E0B09),
        darkSurface = Color(0xFF191411)
    ),
    FuturePalette(
        id = "glacier_mint",
        name = "Glacier Mint",
        tagline = "Crisp arctic light, mint accent, steel",
        primary = Color(0xFF34C7A9),
        secondary = Color(0xFF12D9E8),
        tertiary = Color(0xFF97A5AF),
        lightBackground = Color(0xFFEEF5F3),
        lightSurface = Color(0xFFFFFFFF),
        darkBackground = Color(0xFF080F0E),
        darkSurface = Color(0xFF111C1A)
    ),
    FuturePalette(
        id = "neon_void",
        name = "Neon Void",
        tagline = "Obsidian void, electric cyan, hot magenta",
        primary = Color(0xFF00F0FF),
        secondary = Color(0xFFFF2E88),
        tertiary = Color(0xFFC6FF00),
        lightBackground = Color(0xFFEBF2F6),
        lightSurface = Color(0xFFF9FCFE),
        darkBackground = Color(0xFF05070B),
        darkSurface = Color(0xFF0D121B)
    ),
    FuturePalette(
        id = "ink_cardboard",
        name = "Ink & Cardboard",
        tagline = "Raw board, hard ink, signal orange",
        primary = Color(0xFFE8562D),
        secondary = Color(0xFF3D62D8),
        tertiary = Color(0xFF687A45),
        lightBackground = Color(0xFFE5E2DA),
        lightSurface = Color(0xFFF3F1EB),
        darkBackground = Color(0xFF101111),
        darkSurface = Color(0xFF1B1D1D)
    ),
    FuturePalette(
        id = "dayframe",
        name = "Dayframe",
        tagline = "Cold-tech ink, ice cyan, signal lime",
        primary = Color(0xFF66E4F5),
        secondary = Color(0xFFB7F36B),
        tertiary = Color(0xFF8B9DFF),
        lightBackground = Color(0xFFF1F6F8),
        lightSurface = Color(0xFFFBFDFE),
        darkBackground = Color(0xFF080D13),
        darkSurface = Color(0xFF111E2A)
    ),
    FuturePalette(
        id = "moss",
        name = "Ink & Moss",
        tagline = "Warm paper, deep green, quiet terracotta",
        primary = Color(0xFF2F5D50),
        secondary = Color(0xFFB86B3D),
        tertiary = Color(0xFF7B568A),
        lightBackground = Color(0xFFF2EEE6),
        lightSurface = Color(0xFFFBF9F4),
        darkBackground = Color(0xFF111513),
        darkSurface = Color(0xFF1A201D)
    ),
    FuturePalette(
        id = "ember",
        name = "Terracotta",
        tagline = "Sun-baked clay and soft linen",
        primary = Color(0xFFA44B2E),
        secondary = Color(0xFFC08A2E),
        tertiary = Color(0xFF5F7355),
        lightBackground = Color(0xFFF6EEE7),
        lightSurface = Color(0xFFFDF9F5),
        darkBackground = Color(0xFF18120F),
        darkSurface = Color(0xFF241B17)
    ),
    FuturePalette(
        id = "tide",
        name = "Ocean Ink",
        tagline = "Sea-glass blue with a hint of amber",
        primary = Color(0xFF285E78),
        secondary = Color(0xFFC77B4A),
        tertiary = Color(0xFF5C7A6A),
        lightBackground = Color(0xFFEDF2F4),
        lightSurface = Color(0xFFF9FCFD),
        darkBackground = Color(0xFF0E151A),
        darkSurface = Color(0xFF182127)
    ),
    FuturePalette(
        id = "mulberry",
        name = "Mulberry",
        tagline = "Plum ink, dusty rose, sage",
        primary = Color(0xFF6B3F6E),
        secondary = Color(0xFFB26A58),
        tertiary = Color(0xFF4C7A6B),
        lightBackground = Color(0xFFF4EFF4),
        lightSurface = Color(0xFFFCF9FC),
        darkBackground = Color(0xFF161218),
        darkSurface = Color(0xFF221C25)
    ),
    FuturePalette(
        id = "graphite",
        name = "Graphite",
        tagline = "Editorial greys with brass accents",
        primary = Color(0xFF333A40),
        secondary = Color(0xFFB07A3C),
        tertiary = Color(0xFF5A6E86),
        lightBackground = Color(0xFFF1F0EC),
        lightSurface = Color(0xFFFAF9F6),
        darkBackground = Color(0xFF111214),
        darkSurface = Color(0xFF1C1E21)
    ),
    FuturePalette(
        id = "eucalyptus",
        name = "Eucalyptus",
        tagline = "Soft sage, clay, and morning mist",
        primary = Color(0xFF4A6B57),
        secondary = Color(0xFFC48B59),
        tertiary = Color(0xFF6A7C8C),
        lightBackground = Color(0xFFEFF2EC),
        lightSurface = Color(0xFFF9FBF7),
        darkBackground = Color(0xFF101612),
        darkSurface = Color(0xFF1A211C)
    )
)

val CustomChartColors = listOf(
    Color(0xFFE8562D),
    Color(0xFF3D62D8),
    Color(0xFFB54832),
    Color(0xFF687A45),
    Color(0xFFC9972C),
    Color(0xFF5E7C8A)
)

val LocalFutureIsDark = staticCompositionLocalOf { false }
val LocalFutureCompact = staticCompositionLocalOf { false }
val LocalFutureChartColors = staticCompositionLocalOf { CustomChartColors }
val LocalFutureReducedMotion = staticCompositionLocalOf { false }
val LocalFutureOneHanded = staticCompositionLocalOf { false }
val LocalFutureHaptics = staticCompositionLocalOf { true }
val LocalFutureSounds = staticCompositionLocalOf { false }

private val Ink = Color(0xFF060A0E)
private val Paper = Color(0xFFF8FBFD)

/** Returns the WCAG 2.1 contrast ratio between two opaque colours (1f..21f). */
fun contrastRatio(a: Color, b: Color): Float {
    val la = a.luminance()
    val lb = b.luminance()
    val lighter = max(la, lb)
    val darker = min(la, lb)
    return (lighter + 0.05f) / (darker + 0.05f)
}

/** Picks whichever of near-white / near-ink reads more clearly on [color]. */
fun contrastOn(color: Color): Color {
    return if (contrastRatio(Paper, color) >= contrastRatio(Ink, color)) Paper else Ink
}

/**
 * Shifts [color] toward white or ink until it reaches [minRatio] against [background].
 * Hue is preserved as much as possible; when the direction is not forced it moves away
 * from the background's own luminance.
 */
fun ensureContrast(
    color: Color,
    background: Color,
    minRatio: Float = 4.5f,
    lighten: Boolean? = null
): Color {
    if (contrastRatio(color, background) >= minRatio) return color
    val preferLight = lighten ?: (background.luminance() < 0.4f)
    val end = if (preferLight) Paper else Ink
    val steps = 48
    for (i in 1..steps) {
        val candidate = lerp(color, end, i / steps.toFloat())
        if (contrastRatio(candidate, background) >= minRatio) return candidate
    }
    return contrastOn(background)
}

private fun mix(a: Color, b: Color, amount: Float): Color = lerp(a, b, amount.coerceIn(0f, 1f))

private fun isDarkColor(color: Color): Boolean = color.luminance() < 0.38f

private fun deriveSurface(background: Color): Color {
    return if (isDarkColor(background)) {
        mix(background, Color.White, 0.065f)
    } else {
        mix(background, Color.White, 0.62f)
    }
}

private fun accentRole(seed: Color, background: Color, surface: Color, darkCanvas: Boolean): Color {
    fun ok(c: Color) = contrastRatio(c, background) >= 4.5f && contrastRatio(c, surface) >= 4.5f
    if (ok(seed)) return seed
    val end = if (darkCanvas) Paper else Ink
    val steps = 48
    for (i in 1..steps) {
        val candidate = lerp(seed, end, i / steps.toFloat())
        if (ok(candidate)) return candidate
    }
    return ensureContrast(seed, background, 4.5f, darkCanvas)
}

private fun mutedText(onColor: Color, surface: Color, background: Color, darkSurface: Boolean, darkCanvas: Boolean): Color {
    var c = mix(onColor, surface, 0.30f)
    if (contrastRatio(c, surface) < 4.6f) c = ensureContrast(c, surface, 4.6f, darkSurface)
    if (contrastRatio(c, background) < 4.6f) c = ensureContrast(c, background, 4.6f, darkCanvas)
    return c
}

fun paletteById(id: String): FuturePalette = FuturePalettes.firstOrNull { it.id == id } ?: FuturePalettes.first()

fun resolveBackground(prefs: UserPreferences, palette: FuturePalette, modeDark: Boolean): Color {
    val base = prefs.customBackground?.let { Color(it) } ?: if (modeDark) palette.darkBackground else palette.lightBackground
    if (prefs.calmMode || prefs.customBackground != null) return base
    val hour = java.time.LocalTime.now().hour
    val tint = when (hour) {
        in 5..8 -> Color(0xFFFFD8A8)   // subtle dawn warmth
        in 17..20 -> Color(0xFFE8B49A) // subtle dusk amber
        else -> return base
    }
    return mix(base, tint, if (modeDark) 0.025f else 0.05f)
}

fun resolveSurface(prefs: UserPreferences, palette: FuturePalette, modeDark: Boolean): Color {
    prefs.customSurface?.let { return Color(it) }
    if (prefs.customBackground != null) return deriveSurface(Color(prefs.customBackground))
    return if (modeDark) palette.darkSurface else palette.lightSurface
}

fun resolveAccent(prefs: UserPreferences, palette: FuturePalette): Color =
    prefs.customAccent?.let { Color(it) } ?: palette.primary

fun buildColorScheme(prefs: UserPreferences, systemDark: Boolean): Pair<ColorScheme, Boolean> {
    val modeDark = when (prefs.themeMode) {
        ThemeMode.SYSTEM -> systemDark
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }
    val palette = paletteById(prefs.paletteId)
    val background = resolveBackground(prefs, palette, modeDark)
    val surface = resolveSurface(prefs, palette, modeDark)
    val canvasDark = isDarkColor(background)
    val surfaceDark = isDarkColor(surface)

    // Accents are tuned per canvas so dark themes get luminous accents and light
    // themes get deep, legible ones — never dark-on-dark or neon-on-paper.
    val primary = accentRole(resolveAccent(prefs, palette), background, surface, canvasDark)
    val secondary = accentRole(palette.secondary, background, surface, canvasDark)
    val tertiary = accentRole(palette.tertiary, background, surface, canvasDark)

    val onBackground = if (canvasDark) contrastOn(background) else Color(0xFF17232C)
    val onSurface = if (surfaceDark) contrastOn(surface) else Color(0xFF17232C)
    val onPrimary = contrastOn(primary)
    val onSecondary = contrastOn(secondary)
    val onTertiary = contrastOn(tertiary)

    val primaryContainer = if (surfaceDark) mix(surface, primary, 0.17f) else mix(Color(0xFFD9F3F5), primary, 0.12f)
    val secondaryContainer = mix(surface, secondary, if (surfaceDark) 0.17f else 0.12f)
    val tertiaryContainer = mix(surface, tertiary, if (surfaceDark) 0.17f else 0.12f)
    val onPrimaryContainer = ensureContrast(primary, primaryContainer, 4.5f, surfaceDark)
    val onSecondaryContainer = ensureContrast(secondary, secondaryContainer, 4.5f, surfaceDark)
    val onTertiaryContainer = ensureContrast(tertiary, tertiaryContainer, 4.5f, surfaceDark)

    val surfaceVariant = if (surfaceDark) mix(surface, onSurface, 0.07f) else Color(0xFFE8EDF1)
    val onSurfaceVariant = if (surfaceDark) mutedText(onSurface, surface, background, true, canvasDark) else Color(0xFF526574)
    val outline = if (surfaceDark) ensureContrast(mix(onSurface, surface, 0.52f), surface, 3.0f, true) else Color(0xFF647786)
    val outlineVariant = if (surfaceDark) mix(onSurface, surface, 0.76f) else Color(0xFFD4DDE4)

    val errorSeed = if (canvasDark) Color(0xFFF28B82) else Color(0xFFB3261E)
    val error = ensureContrast(errorSeed, background, 4.5f, canvasDark)
    val errorContainer = mix(surface, error, if (surfaceDark) 0.18f else 0.12f)
    val onError = contrastOn(error)
    val onErrorContainer = ensureContrast(error, errorContainer, 4.5f, surfaceDark)

    val inverseSurface = if (canvasDark) mix(background, Color.White, 0.88f) else mix(background, Color.Black, 0.86f)
    val inverseOnSurface = contrastOn(inverseSurface)
    val inversePrimary = ensureContrast(primary, inverseSurface, 4.5f, inverseSurface.luminance() < 0.4f)

    val lowest: Color
    val low: Color
    val container: Color
    val high: Color
    val highest: Color
    val bright: Color
    val dim: Color
    if (surfaceDark) {
        lowest = mix(surface, background, 0.65f)
        low = surface
        container = mix(surface, background, 0.35f)
        high = mix(surface, onSurface, 0.055f)
        highest = mix(surface, onSurface, 0.10f)
        bright = mix(surface, Color.White, 0.10f)
        dim = background
    } else {
        lowest = surface
        low = mix(surface, background, 0.50f)
        container = mix(background, surface, 0.35f)
        high = surfaceVariant
        highest = mix(surface, onSurface, 0.09f)
        bright = surface
        dim = mix(surface, background, 0.55f)
    }

    val scheme = if (canvasDark) {
        darkColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            inversePrimary = inversePrimary,
            secondary = secondary,
            onSecondary = onSecondary,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = onSecondaryContainer,
            tertiary = tertiary,
            onTertiary = onTertiary,
            tertiaryContainer = tertiaryContainer,
            onTertiaryContainer = onTertiaryContainer,
            background = background,
            onBackground = onBackground,
            surface = surface,
            onSurface = onSurface,
            surfaceVariant = surfaceVariant,
            onSurfaceVariant = onSurfaceVariant,
            surfaceTint = primary,
            inverseSurface = inverseSurface,
            inverseOnSurface = inverseOnSurface,
            error = error,
            onError = onError,
            errorContainer = errorContainer,
            onErrorContainer = onErrorContainer,
            outline = outline,
            outlineVariant = outlineVariant,
            scrim = Color.Black,
            surfaceBright = bright,
            surfaceDim = dim,
            surfaceContainerLowest = lowest,
            surfaceContainerLow = low,
            surfaceContainer = container,
            surfaceContainerHigh = high,
            surfaceContainerHighest = highest
        )
    } else {
        lightColorScheme(
            primary = primary,
            onPrimary = onPrimary,
            primaryContainer = primaryContainer,
            onPrimaryContainer = onPrimaryContainer,
            inversePrimary = inversePrimary,
            secondary = secondary,
            onSecondary = onSecondary,
            secondaryContainer = secondaryContainer,
            onSecondaryContainer = onSecondaryContainer,
            tertiary = tertiary,
            onTertiary = onTertiary,
            tertiaryContainer = tertiaryContainer,
            onTertiaryContainer = onTertiaryContainer,
            background = background,
            onBackground = onBackground,
            surface = surface,
            onSurface = onSurface,
            surfaceVariant = surfaceVariant,
            onSurfaceVariant = onSurfaceVariant,
            surfaceTint = primary,
            inverseSurface = inverseSurface,
            inverseOnSurface = inverseOnSurface,
            error = error,
            onError = onError,
            errorContainer = errorContainer,
            onErrorContainer = onErrorContainer,
            outline = outline,
            outlineVariant = outlineVariant,
            scrim = Color.Black,
            surfaceBright = bright,
            surfaceDim = dim,
            surfaceContainerLowest = lowest,
            surfaceContainerLow = low,
            surfaceContainer = container,
            surfaceContainerHigh = high,
            surfaceContainerHighest = highest
        )
    }
    return scheme to canvasDark
}

fun buildChartColors(scheme: ColorScheme): List<Color> {
    val dark = scheme.surface.luminance() < 0.4f
    val extras = listOf(
        Color(0xFFB54832),
        Color(0xFFC9972C),
        Color(0xFF5E7C8A)
    )
    return listOf(
        scheme.primary,
        scheme.secondary,
        scheme.tertiary
    ) + extras.map { ensureContrast(it, scheme.surface, 3.0f, dark) }
}

@Composable
private fun animatedRole(target: Color, label: String): Color {
    val value by animateColorAsState(
        targetValue = target,
        animationSpec = tween(durationMillis = 420, easing = FastOutSlowInEasing),
        label = label
    )
    return value
}

@Composable
private fun animateScheme(target: ColorScheme, dark: Boolean): ColorScheme {
    val primary = animatedRole(target.primary, "primary")
    val onPrimary = animatedRole(target.onPrimary, "onPrimary")
    val primaryContainer = animatedRole(target.primaryContainer, "primaryContainer")
    val onPrimaryContainer = animatedRole(target.onPrimaryContainer, "onPrimaryContainer")
    val inversePrimary = animatedRole(target.inversePrimary, "inversePrimary")
    val secondary = animatedRole(target.secondary, "secondary")
    val onSecondary = animatedRole(target.onSecondary, "onSecondary")
    val secondaryContainer = animatedRole(target.secondaryContainer, "secondaryContainer")
    val onSecondaryContainer = animatedRole(target.onSecondaryContainer, "onSecondaryContainer")
    val tertiary = animatedRole(target.tertiary, "tertiary")
    val onTertiary = animatedRole(target.onTertiary, "onTertiary")
    val tertiaryContainer = animatedRole(target.tertiaryContainer, "tertiaryContainer")
    val onTertiaryContainer = animatedRole(target.onTertiaryContainer, "onTertiaryContainer")
    val background = animatedRole(target.background, "background")
    val onBackground = animatedRole(target.onBackground, "onBackground")
    val surface = animatedRole(target.surface, "surface")
    val onSurface = animatedRole(target.onSurface, "onSurface")
    val surfaceVariant = animatedRole(target.surfaceVariant, "surfaceVariant")
    val onSurfaceVariant = animatedRole(target.onSurfaceVariant, "onSurfaceVariant")
    val surfaceTint = animatedRole(target.surfaceTint, "surfaceTint")
    val inverseSurface = animatedRole(target.inverseSurface, "inverseSurface")
    val inverseOnSurface = animatedRole(target.inverseOnSurface, "inverseOnSurface")
    val error = animatedRole(target.error, "error")
    val onError = animatedRole(target.onError, "onError")
    val errorContainer = animatedRole(target.errorContainer, "errorContainer")
    val onErrorContainer = animatedRole(target.onErrorContainer, "onErrorContainer")
    val outline = animatedRole(target.outline, "outline")
    val outlineVariant = animatedRole(target.outlineVariant, "outlineVariant")
    val surfaceBright = animatedRole(target.surfaceBright, "surfaceBright")
    val surfaceDim = animatedRole(target.surfaceDim, "surfaceDim")
    val lowest = animatedRole(target.surfaceContainerLowest, "containerLowest")
    val low = animatedRole(target.surfaceContainerLow, "containerLow")
    val container = animatedRole(target.surfaceContainer, "container")
    val high = animatedRole(target.surfaceContainerHigh, "containerHigh")
    val highest = animatedRole(target.surfaceContainerHighest, "containerHighest")

    return if (dark) {
        darkColorScheme(
            primary = primary, onPrimary = onPrimary,
            primaryContainer = primaryContainer, onPrimaryContainer = onPrimaryContainer,
            inversePrimary = inversePrimary,
            secondary = secondary, onSecondary = onSecondary,
            secondaryContainer = secondaryContainer, onSecondaryContainer = onSecondaryContainer,
            tertiary = tertiary, onTertiary = onTertiary,
            tertiaryContainer = tertiaryContainer, onTertiaryContainer = onTertiaryContainer,
            background = background, onBackground = onBackground,
            surface = surface, onSurface = onSurface,
            surfaceVariant = surfaceVariant, onSurfaceVariant = onSurfaceVariant,
            surfaceTint = surfaceTint,
            inverseSurface = inverseSurface, inverseOnSurface = inverseOnSurface,
            error = error, onError = onError,
            errorContainer = errorContainer, onErrorContainer = onErrorContainer,
            outline = outline, outlineVariant = outlineVariant,
            scrim = Color.Black,
            surfaceBright = surfaceBright, surfaceDim = surfaceDim,
            surfaceContainerLowest = lowest, surfaceContainerLow = low,
            surfaceContainer = container, surfaceContainerHigh = high,
            surfaceContainerHighest = highest
        )
    } else {
        lightColorScheme(
            primary = primary, onPrimary = onPrimary,
            primaryContainer = primaryContainer, onPrimaryContainer = onPrimaryContainer,
            inversePrimary = inversePrimary,
            secondary = secondary, onSecondary = onSecondary,
            secondaryContainer = secondaryContainer, onSecondaryContainer = onSecondaryContainer,
            tertiary = tertiary, onTertiary = onTertiary,
            tertiaryContainer = tertiaryContainer, onTertiaryContainer = onTertiaryContainer,
            background = background, onBackground = onBackground,
            surface = surface, onSurface = onSurface,
            surfaceVariant = surfaceVariant, onSurfaceVariant = onSurfaceVariant,
            surfaceTint = surfaceTint,
            inverseSurface = inverseSurface, inverseOnSurface = inverseOnSurface,
            error = error, onError = onError,
            errorContainer = errorContainer, onErrorContainer = onErrorContainer,
            outline = outline, outlineVariant = outlineVariant,
            scrim = Color.Black,
            surfaceBright = surfaceBright, surfaceDim = surfaceDim,
            surfaceContainerLowest = lowest, surfaceContainerLow = low,
            surfaceContainer = container, surfaceContainerHigh = high,
            surfaceContainerHighest = highest
        )
    }
}

private val Serif = ArchivoDisplay
private val Sans = PlexSans

val FutureTypography = Typography(
    displayLarge = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 48.sp, lineHeight = 50.sp, letterSpacing = (-1.5).sp, fontFeatureSettings = "tnum"),
    displayMedium = TextStyle(fontFamily = Serif, fontWeight = FontWeight.ExtraBold, fontSize = 40.sp, lineHeight = 42.sp, letterSpacing = (-1.0).sp, fontFeatureSettings = "tnum"),
    displaySmall = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 34.sp, lineHeight = 36.sp, letterSpacing = (-0.6).sp, fontFeatureSettings = "tnum"),
    headlineLarge = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 30.sp, lineHeight = 34.sp, letterSpacing = (-0.4).sp, fontFeatureSettings = "tnum"),
    headlineMedium = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 24.sp, lineHeight = 28.sp, letterSpacing = (-0.3).sp, fontFeatureSettings = "tnum"),
    headlineSmall = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 22.sp, lineHeight = 26.sp, fontFeatureSettings = "tnum"),
    titleLarge = TextStyle(fontFamily = Serif, fontWeight = FontWeight.Bold, fontSize = 20.sp, lineHeight = 24.sp, fontFeatureSettings = "tnum"),
    titleMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 16.sp, lineHeight = 22.sp),
    titleSmall = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 20.sp),
    bodyLarge = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Normal, fontSize = 16.sp, lineHeight = 24.sp),
    bodyMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Normal, fontSize = 14.sp, lineHeight = 21.sp),
    bodySmall = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Normal, fontSize = 12.sp, lineHeight = 16.sp),
    labelLarge = TextStyle(fontFamily = Sans, fontWeight = FontWeight.SemiBold, fontSize = 14.sp, lineHeight = 18.sp, letterSpacing = 0.1.sp, fontFeatureSettings = "tnum"),
    labelMedium = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Medium, fontSize = 12.sp, lineHeight = 16.sp, letterSpacing = 0.3.sp, fontFeatureSettings = "tnum"),
    labelSmall = TextStyle(fontFamily = Sans, fontWeight = FontWeight.Medium, fontSize = 11.sp, lineHeight = 14.sp, letterSpacing = 0.5.sp, fontFeatureSettings = "tnum")
)

val FutureShapes = Shapes(
    extraSmall = RoundedCornerShape(FutureRadii.cell),
    small = RoundedCornerShape(FutureRadii.control),
    medium = RoundedCornerShape(FutureRadii.card),
    large = RoundedCornerShape(FutureRadii.card),
    extraLarge = RoundedCornerShape(FutureRadii.dock)
)

@Composable
fun FutureTheme(prefs: UserPreferences, animate: Boolean = true, content: @Composable () -> Unit) {
    val systemDark = isSystemInDarkTheme()
    val reducedMotion = rememberReducedMotion() || prefs.calmMode
    val (targetScheme, dark) = buildColorScheme(prefs, systemDark)
    // Skip 35 simultaneous root animateColorAsState calls for smoother 60/120fps scrolling.
    val scheme = targetScheme
    val charts = buildChartColors(scheme)
    CompositionLocalProvider(
        LocalFutureIsDark provides dark,
        LocalFutureCompact provides prefs.compactMode,
        LocalFutureChartColors provides charts,
        LocalFutureReducedMotion provides reducedMotion,
        LocalFutureOneHanded provides prefs.oneHandedMode,
        LocalFutureHaptics provides (!prefs.calmMode && prefs.hapticsEnabled),
        LocalFutureSounds provides (!prefs.calmMode && prefs.soundsEnabled)
    ) {
        MaterialTheme(
            colorScheme = scheme,
            typography = FutureTypography,
            shapes = FutureShapes,
            content = content
        )
    }
}
