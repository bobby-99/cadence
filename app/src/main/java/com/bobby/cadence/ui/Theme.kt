package com.bobby.cadence.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.bobby.cadence.R

/** The four colours an accent is made of: the colour itself, text on top of it, a tinted card and its outline. */
class AccentPalette(val label: String, val main: Color, val on: Color, val card: Color, val line: Color)

/**
 * Accent choices, stored as an index in settings: 0 Blue, 1 Amber, 2 Green, 3 Custom.
 * Custom builds the whole palette from one seed colour ([Accents.fromSeed]), the way Material You does
 * from a wallpaper colour, so every screen, widget and notification follows it.
 */
object Accents {
    const val CUSTOM = 3
    const val DEFAULT_SEED = 0xFF8B5CF6.toInt()

    val presets: List<AccentPalette> = listOf(
        AccentPalette("Blue", Color(0xFF3B82F6), Color(0xFFFFFFFF), Color(0xFF0B1424), Color(0xFF1E3A6E)),
        AccentPalette("Amber", Color(0xFFF2B04A), Color(0xFF1A1405), Color(0xFF1A160D), Color(0xFF4A3A1C)),
        AccentPalette("Green", Color(0xFF34C759), Color(0xFF04150A), Color(0xFF0A1A0F), Color(0xFF1C5A2D)),
    )

    /** Names for the picker, in index order. */
    val labels: List<String> = presets.map { it.label } + "Custom"

    fun resolve(index: Int, seed: Int): AccentPalette =
        if (index == CUSTOM) fromSeed(Color(seed)) else presets.getOrElse(index) { presets[0] }

    /**
     * One seed colour in, a full accent out. The hue is kept, saturation and lightness are tuned so the colour
     * stays vivid and readable on pure black, and the text colour is picked for contrast.
     */
    fun fromSeed(seed: Color): AccentPalette {
        val hsl = FloatArray(3)
        androidx.core.graphics.ColorUtils.colorToHSL(seed.toArgb(), hsl)
        val tuned = floatArrayOf(hsl[0], hsl[1].coerceIn(0.50f, 0.92f), hsl[2].coerceIn(0.54f, 0.66f))
        val main = Color(androidx.core.graphics.ColorUtils.HSLToColor(tuned))
        val on = if (main.luminance() > 0.40f) Color(0xFF0B0B0B) else Color(0xFFFFFFFF)
        val base = Color(0xFF050505)
        return AccentPalette("Custom", main, on, lerp(base, main, 0.11f), lerp(base, main, 0.40f))
    }
}

object C {
    /** current accent; read inside composables so a change recomposes the UI */
    var accentTheme by mutableStateOf(Accents.presets[0])

    val Bg = Color(0xFF000000)
    /** task cards on the black page */
    val Card = Color(0xFF1B1C1D)
    /** sheets, menus and dialogs */
    val Surface = Color(0xFF1C1C1E)
    val SurfaceHi = Color(0xFF2C2C2E)
    val SurfaceTop = Color(0xFF3A3A3C)
    val Stroke = Color(0xFF2C2C2E)
    val Rail = Color(0xFF2C2C2E)
    val Text = Color(0xFFFFFFFF)
    val Dim = Color(0xFF8E8E8F)
    val Faint = Color(0xFF666667)
    /** the unchecked checkbox ring */
    val Ring = Color(0x66FFFFFF)
    val Accent: Color get() = accentTheme.main
    val AccentSoft: Color get() = accentTheme.main.copy(alpha = 0.15f)
    val AccentCard: Color get() = accentTheme.card
    val AccentLine: Color get() = accentTheme.line
    val AccentOn: Color get() = accentTheme.on
    val High = Color(0xFFEF4444)
    val Medium = Color(0xFFEAB308)
    val Low = Color(0xFF22C55E)
    val Done = Color(0xFF22C55E)
    val Danger = Color(0xFFEF4444)
    /** "due today" marker */
    val Today = Color(0xFFEAB308)
    val Scrim = Color(0x99000000)
}

fun priorityColor(p: Int): Color = when (p) {
    3 -> C.High
    2 -> C.Medium
    1 -> C.Low
    else -> C.Faint
}

fun priorityLabel(p: Int): String = when (p) {
    3 -> "High"
    2 -> "Medium"
    1 -> "Low"
    else -> "None"
}

private val Manrope = FontFamily(
    Font(R.font.manrope_regular, FontWeight.Normal),
    Font(R.font.manrope_medium, FontWeight.Medium),
    Font(R.font.manrope_semibold, FontWeight.SemiBold),
    Font(R.font.manrope_bold, FontWeight.Bold),
    Font(R.font.manrope_extrabold, FontWeight.ExtraBold),
)

private val GoogleSans = FontFamily(
    Font(R.font.googlesans_regular, FontWeight.Normal),
    Font(R.font.googlesans_medium, FontWeight.Medium),
    Font(R.font.googlesans_semibold, FontWeight.SemiBold),
    Font(R.font.googlesans_bold, FontWeight.Bold),
    Font(R.font.googlesans_bold, FontWeight.ExtraBold),
)

private val GoogleSansFlex = FontFamily(
    Font(R.font.googlesansflex_regular, FontWeight.Normal),
    Font(R.font.googlesansflex_medium, FontWeight.Medium),
    Font(R.font.googlesansflex_semibold, FontWeight.SemiBold),
    Font(R.font.googlesansflex_bold, FontWeight.Bold),
    Font(R.font.googlesansflex_bold, FontWeight.ExtraBold),
)

/** 0 = Manrope, 1 = Google Sans, 4 = Google Sans Flex, 3 = the person's own file, anything else = the system sans-serif. */
private fun familyFor(choice: Int, custom: java.io.File?): FontFamily = when (choice) {
    0 -> Manrope
    1 -> GoogleSans
    4 -> GoogleSansFlex
    CustomFont.CHOICE ->
        // one file: bold text is synthesised from it, and a variable font shows its default weight
        if (custom != null && custom.exists()) runCatching { FontFamily(Font(custom, FontWeight.Normal)) }.getOrDefault(Manrope) else Manrope
    else -> FontFamily.SansSerif
}

private fun typographyFor(f: FontFamily): Typography {
    fun ts(size: Int, weight: FontWeight, line: Int, spacing: Double = 0.0) = TextStyle(
        fontFamily = f,
        fontWeight = weight,
        fontSize = size.sp,
        lineHeight = line.sp,
        letterSpacing = spacing.sp,
    )
    return Typography(
        displayLarge = ts(32, FontWeight.SemiBold, 36, 0.3),
        headlineLarge = ts(30, FontWeight.SemiBold, 34, 0.3),
        headlineMedium = ts(26, FontWeight.SemiBold, 30, 0.2),
        headlineSmall = ts(20, FontWeight.SemiBold, 26),
        titleLarge = ts(18, FontWeight.SemiBold, 24),
        titleMedium = ts(16, FontWeight.Normal, 20),
        titleSmall = ts(13, FontWeight.SemiBold, 18),
        bodyLarge = ts(16, FontWeight.Normal, 21),
        bodyMedium = ts(14, FontWeight.Normal, 19),
        bodySmall = ts(13, FontWeight.Normal, 17),
        labelLarge = ts(13, FontWeight.SemiBold, 18, 0.1),
        labelMedium = ts(12, FontWeight.Medium, 16, 0.2),
        labelSmall = ts(11, FontWeight.Bold, 14, 1.4),
    )
}

private fun darkScheme() = darkColorScheme(
    primary = C.Accent,
    onPrimary = C.AccentOn,
    primaryContainer = C.AccentSoft,
    onPrimaryContainer = C.Accent,
    secondary = C.Accent,
    onSecondary = C.AccentOn,
    background = C.Bg,
    onBackground = C.Text,
    surface = C.Surface,
    onSurface = C.Text,
    surfaceVariant = C.SurfaceHi,
    onSurfaceVariant = C.Dim,
    surfaceContainer = C.Surface,
    surfaceContainerHigh = C.SurfaceHi,
    surfaceContainerHighest = C.SurfaceTop,
    surfaceContainerLow = C.Surface,
    surfaceContainerLowest = C.Bg,
    outline = C.Stroke,
    outlineVariant = C.Stroke,
    error = C.Danger,
    scrim = C.Scrim,
)

/** The app is dark only, whatever the system theme is. */
@Composable
fun CadenceTheme(font: Int = 0, accent: Int = 0, seed: Int = Accents.DEFAULT_SEED, customFont: String = "", content: @Composable () -> Unit) {
    @Suppress("UNUSED_VARIABLE") val ignored = isSystemInDarkTheme()
    C.accentTheme = remember(accent, seed) { Accents.resolve(accent, seed) }
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val stamp = if (font == CustomFont.CHOICE) CustomFont.file(ctx).lastModified() else 0L
    val family = remember(font, customFont, stamp) { familyFor(font, if (font == CustomFont.CHOICE) CustomFont.file(ctx) else null) }
    MaterialTheme(colorScheme = darkScheme(), typography = typographyFor(family), content = content)
}
