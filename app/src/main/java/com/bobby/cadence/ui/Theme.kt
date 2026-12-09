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

/**
 * One look of the app: the page, the cards and the greys. The accent colour is chosen separately and works with every theme.
 * Index in settings: 0 AMOLED black, 1 Dark, 2 Graphite, 3 Light, 4 Midnight, 5 Mocha.
 */
class ThemePalette(
    val label: String, val light: Boolean,
    val bg: Color, val card: Color, val surface: Color, val surfaceHi: Color, val surfaceTop: Color, val stroke: Color,
    val text: Color, val dim: Color, val faint: Color, val ring: Color, val scrim: Color,
    val group: Color, val divider: Color, val track: Color, val switchOff: Color,
)

object Themes {
    const val LIGHT = 3

    val all: List<ThemePalette> = listOf(
        ThemePalette(
            "AMOLED black", false,
            Color(0xFF000000), Color(0xFF1B1C1D), Color(0xFF1C1C1E), Color(0xFF2C2C2E), Color(0xFF3A3A3C), Color(0xFF2C2C2E),
            Color(0xFFFFFFFF), Color(0xFF8E8E8F), Color(0xFF666667), Color(0x66FFFFFF), Color(0x99000000),
            Color(0xFF1C1D1F), Color(0xFF2E2F31), Color(0xFF2A2B2D), Color(0xFF39393D),
        ),
        ThemePalette(
            "Dark", false,
            Color(0xFF121214), Color(0xFF1F2024), Color(0xFF232428), Color(0xFF2E3036), Color(0xFF3B3D44), Color(0xFF34363B),
            Color(0xFFFFFFFF), Color(0xFF9A9BA1), Color(0xFF70727A), Color(0x66FFFFFF), Color(0x99000000),
            Color(0xFF1F2024), Color(0xFF34363B), Color(0xFF2E3036), Color(0xFF43454C),
        ),
        ThemePalette(
            "Graphite", false,
            Color(0xFF2A2C30), Color(0xFF383B41), Color(0xFF3D4046), Color(0xFF484B52), Color(0xFF565A62), Color(0xFF4A4D54),
            Color(0xFFFFFFFF), Color(0xFFB4B6BD), Color(0xFF8A8D95), Color(0x66FFFFFF), Color(0x99000000),
            Color(0xFF383B41), Color(0xFF4A4D54), Color(0xFF484B52), Color(0xFF5A5E66),
        ),
        ThemePalette(
            "Light", true,
            Color(0xFFF4F4F6), Color(0xFFFFFFFF), Color(0xFFFFFFFF), Color(0xFFECECF0), Color(0xFFDDDDE3), Color(0xFFD9D9DE),
            Color(0xFF111114), Color(0xFF62626A), Color(0xFF9A9AA2), Color(0x66000000), Color(0x66000000),
            Color(0xFFFFFFFF), Color(0xFFE4E4E8), Color(0xFFE4E4E9), Color(0xFFC9C9D0),
        ),
        ThemePalette(
            "Midnight", false,
            Color(0xFF0B1226), Color(0xFF162044), Color(0xFF1A2550), Color(0xFF232F61), Color(0xFF2E3B73), Color(0xFF2A3770),
            Color(0xFFFFFFFF), Color(0xFF9AA5CC), Color(0xFF6F7AA3), Color(0x66FFFFFF), Color(0x99000000),
            Color(0xFF162044), Color(0xFF2A3770), Color(0xFF232F61), Color(0xFF3A4680),
        ),
        ThemePalette(
            "Mocha", false,
            Color(0xFF1A1512), Color(0xFF2A211B), Color(0xFF2E251F), Color(0xFF3A2F27), Color(0xFF48392F), Color(0xFF44382F),
            Color(0xFFFFFFFF), Color(0xFFA89B90), Color(0xFF7C7066), Color(0x66FFFFFF), Color(0x99000000),
            Color(0xFF2A211B), Color(0xFF44382F), Color(0xFF3A2F27), Color(0xFF54463B),
        ),
    )

    /**
     * The look in use. [pick] is the chosen theme. With [followSystem] on, a light phone gets the Light theme and a dark phone
     * gets the chosen one (AMOLED black when the chosen one is Light).
     */
    fun effective(pick: Int, followSystem: Boolean, systemDark: Boolean): Int {
        val p = pick.coerceIn(0, all.lastIndex)
        return if (!followSystem) p else if (!systemDark) LIGHT else if (p == LIGHT) 0 else p
    }
}

/** The accent a little deeper, so it reads on a light page. */
private fun AccentPalette.forLight(): AccentPalette {
    val deeper = lerp(this.main, Color.Black, 0.24f)
    val onDeeper = if (deeper.luminance() > 0.40f) Color(0xFF0B0B0B) else Color(0xFFFFFFFF)
    return AccentPalette(label, deeper, onDeeper, lerp(Color.White, deeper, 0.10f), lerp(Color.White, deeper, 0.38f))
}

object C {
    /** current accent; read inside composables so a change recomposes the UI */
    var accentTheme by mutableStateOf(Accents.presets[0])
    /** current theme; read inside composables so a change recomposes the UI */
    var palette by mutableStateOf(Themes.all[0])

    private val accentNow: AccentPalette get() = if (palette.light) accentTheme.forLight() else accentTheme

    val Bg: Color get() = palette.bg
    /** task cards on the page */
    val Card: Color get() = palette.card
    /** sheets, menus and dialogs */
    val Surface: Color get() = palette.surface
    val SurfaceHi: Color get() = palette.surfaceHi
    val SurfaceTop: Color get() = palette.surfaceTop
    val Stroke: Color get() = palette.stroke
    val Rail: Color get() = palette.stroke
    val Text: Color get() = palette.text
    val Dim: Color get() = palette.dim
    val Faint: Color get() = palette.faint
    /** the unchecked checkbox ring */
    val Ring: Color get() = palette.ring
    /** settings groups, their hairlines, slider tracks and the switch when it is off */
    val Group: Color get() = palette.group
    val Divider: Color get() = palette.divider
    val Track: Color get() = palette.track
    val SwitchOff: Color get() = palette.switchOff
    /** white on a dark theme, black on a light one: for soft overlays like the tab bar capsule and thin lines */
    val Overlay: Color get() = if (palette.light) Color.Black else Color.White
    val Accent: Color get() = accentNow.main
    val AccentSoft: Color get() = accentNow.main.copy(alpha = 0.15f)
    val AccentCard: Color get() = accentNow.card
    val AccentLine: Color get() = accentNow.line
    val AccentOn: Color get() = accentNow.on
    val High = Color(0xFFEF4444)
    val Medium = Color(0xFFEAB308)
    val Low = Color(0xFF22C55E)
    val Done = Color(0xFF22C55E)
    val Danger = Color(0xFFEF4444)
    /** "due today" marker */
    val Today = Color(0xFFEAB308)
    val Scrim: Color get() = palette.scrim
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

private fun schemeFor(p: ThemePalette): androidx.compose.material3.ColorScheme {
    val base = if (p.light) androidx.compose.material3.lightColorScheme() else darkColorScheme()
    return base.copy(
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
}

/** Applies the chosen theme, accent and typeface to everything inside. */
@Composable
fun CadenceTheme(
    font: Int = 0, accent: Int = 0, seed: Int = Accents.DEFAULT_SEED, customFont: String = "",
    theme: Int = 0, followSystem: Boolean = false, paintWindow: Boolean = true, content: @Composable () -> Unit,
) {
    val systemDark = isSystemInDarkTheme()
    C.accentTheme = remember(accent, seed) { Accents.resolve(accent, seed) }
    C.palette = Themes.all[Themes.effective(theme, followSystem, systemDark)]
    val ctx = androidx.compose.ui.platform.LocalContext.current
    val stamp = if (font == CustomFont.CHOICE) CustomFont.file(ctx).lastModified() else 0L
    val family = remember(font, customFont, stamp) { familyFor(font, if (font == CustomFont.CHOICE) CustomFont.file(ctx) else null) }

    // the bars around the app: dark icons on a light page, and the window itself takes the page colour (no black flash behind it)
    val view = androidx.compose.ui.platform.LocalView.current
    val light = C.palette.light
    val bg = C.Bg
    androidx.compose.runtime.SideEffect {
        var c: android.content.Context = view.context
        while (c is android.content.ContextWrapper && c !is android.app.Activity) c = c.baseContext
        val window = (c as? android.app.Activity)?.window ?: return@SideEffect
        val ctl = androidx.core.view.WindowCompat.getInsetsController(window, view)
        ctl.isAppearanceLightStatusBars = light
        ctl.isAppearanceLightNavigationBars = light
        if (paintWindow) window.setBackgroundDrawable(android.graphics.drawable.ColorDrawable(bg.toArgb()))
    }
    MaterialTheme(colorScheme = schemeFor(C.palette), typography = typographyFor(family), content = content)
}
