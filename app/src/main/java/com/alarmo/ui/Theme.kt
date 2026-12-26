package com.alarmo.ui

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.SolidColor
import com.alarmo.R
import com.alarmo.data.AppSettings
import com.alarmo.data.AccentColor
import com.alarmo.data.ThemeMode
import java.time.LocalTime
import java.time.format.DateTimeFormatter

/**
 * A quiet, mostly monochrome palette: the foreground color does the work of an accent
 * (switches, selected days, primary buttons), so the UI reads as black-on-white or
 * white-on-black. Color is kept for meaning only: red for delete/wrong, green for OK.
 */
@Immutable
data class Palette(
    val isDark: Boolean,
    val background: Color,
    val card: Color,
    val cardRaised: Color,
    val key: Color,
    val outline: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textDisabled: Color,
    val onPrimary: Color,
    /** Fill for switches, buttons and selections, and the color drawn on top of it. */
    val accent: Color = textPrimary,
    val onAccent: Color = onPrimary,
    /** How big accent surfaces are painted: the accent color, or a gradient for rainbow. */
    val accentFill: Brush = SolidColor(accent),
    /** See-through color of the faint unicorn silhouettes behind the screens; null for none. */
    val silhouette: Color? = null,
    val success: Color,
    val error: Color,
    val scrim: Color,
)

val DarkPalette = Palette(
    isDark = true,
    background = Color(0xFF0A0A0B),
    card = Color(0xFF151517),
    cardRaised = Color(0xFF1E1E21),
    key = Color(0xFF26262A),
    outline = Color(0xFF2C2C30),
    textPrimary = Color(0xFFF4F4F5),
    textSecondary = Color(0xFF8E8E95),
    textDisabled = Color(0xFF4A4A50),
    onPrimary = Color(0xFF0A0A0B),
    success = Color(0xFF34C759),
    error = Color(0xFFFF5449),
    scrim = Color(0xCC000000),
)

val LightPalette = Palette(
    isDark = false,
    background = Color(0xFFF4F4F2),
    card = Color(0xFFFFFFFF),
    cardRaised = Color(0xFFEDEDEA),
    key = Color(0xFFE6E6E3),
    outline = Color(0xFFDDDDD9),
    textPrimary = Color(0xFF111112),
    textSecondary = Color(0xFF6C6C72),
    textDisabled = Color(0xFFB8B8BC),
    onPrimary = Color(0xFFFFFFFF),
    success = Color(0xFF1F9D4C),
    error = Color(0xFFD93A2F),
    scrim = Color(0x66000000),
)

/** Orange accents taken from the launcher icon, tuned for contrast on each background. */
val DarkOrangePalette = DarkPalette.copy(accent = Color(0xFFF28C52), onAccent = Color(0xFF0A0A0B), accentFill = SolidColor(Color(0xFFF28C52)))
val LightOrangePalette = LightPalette.copy(accent = Color(0xFFD95F2B), onAccent = Color(0xFFFFFFFF), accentFill = SolidColor(Color(0xFFD95F2B)))

/** Pink, tuned for contrast on each background. */
val DarkPinkPalette = DarkPalette.copy(accent = Color(0xFFFF7AB6), onAccent = Color(0xFF0A0A0B), accentFill = SolidColor(Color(0xFFFF7AB6)))
val LightPinkPalette = LightPalette.copy(accent = Color(0xFFDB2777), onAccent = Color(0xFFFFFFFF), accentFill = SolidColor(Color(0xFFDB2777)))

/** Rainbow unicorn: pastel rainbow fills with dark text on them; lavender where one color is needed. */
private fun rainbow(vararg c: Long) = Brush.horizontalGradient(c.map { Color(it) })
val DarkUnicornPalette = DarkPalette.copy(
    accent = Color(0xFFB197FC), onAccent = Color(0xFF0A0A0B),
    accentFill = rainbow(0xFFFF8FB1, 0xFFFFC078, 0xFFFFE066, 0xFF8CE99A, 0xFF74C0FC, 0xFFB197FC),
    silhouette = Color.White.copy(alpha = 0.035f),
)
val LightUnicornPalette = LightPalette.copy(
    accent = Color(0xFF7950F2), onAccent = Color(0xFF111112),
    accentFill = rainbow(0xFFF783AC, 0xFFFFA94D, 0xFFFCC419, 0xFF69DB7C, 0xFF4DABF7, 0xFF9775FA),
    silhouette = Color.White.copy(alpha = 0.6f),
)

val LocalPalette = staticCompositionLocalOf { DarkPalette }

/** Theme-aware colors, read from whichever palette is active. */
object AppColors {
    val Background @Composable get() = LocalPalette.current.background
    val Card @Composable get() = LocalPalette.current.card
    val CardRaised @Composable get() = LocalPalette.current.cardRaised
    val Key @Composable get() = LocalPalette.current.key
    val Outline @Composable get() = LocalPalette.current.outline
    val TextPrimary @Composable get() = LocalPalette.current.textPrimary
    val TextSecondary @Composable get() = LocalPalette.current.textSecondary
    val TextDisabled @Composable get() = LocalPalette.current.textDisabled
    /** "Primary" fill: switches on, main buttons, selections. White/black, or orange. */
    val Accent @Composable get() = LocalPalette.current.accent
    val Action @Composable get() = LocalPalette.current.accent
    val OnAction @Composable get() = LocalPalette.current.onAccent
    /** Paint for big accent surfaces (buttons, switches, selections): solid, or rainbow. */
    val AccentFill @Composable get() = LocalPalette.current.accentFill
    val Success @Composable get() = LocalPalette.current.success
    val Error @Composable get() = LocalPalette.current.error
    val Info @Composable get() = LocalPalette.current.textPrimary
    val Scrim @Composable get() = LocalPalette.current.scrim
}

val Inter = FontFamily(
    Font(R.font.inter_light, FontWeight.Light),
    Font(R.font.inter_regular, FontWeight.Normal),
    Font(R.font.inter_medium, FontWeight.Medium),
    Font(R.font.inter_semibold, FontWeight.SemiBold),
    Font(R.font.inter_bold, FontWeight.Bold),
)

/** Tabular figures so times don't shift width as digits change. */
val ClockStyle = TextStyle(fontFamily = Inter, fontWeight = FontWeight.Light, fontFeatureSettings = "tnum", letterSpacing = (-1).sp)

private fun typography(): Typography {
    val base = Typography()
    fun TextStyle.inter() = copy(fontFamily = Inter, letterSpacing = 0.sp)
    return Typography(
        displayLarge = base.displayLarge.inter(), displayMedium = base.displayMedium.inter(), displaySmall = base.displaySmall.inter(),
        headlineLarge = base.headlineLarge.inter(), headlineMedium = base.headlineMedium.inter(), headlineSmall = base.headlineSmall.inter(),
        titleLarge = base.titleLarge.inter(), titleMedium = base.titleMedium.inter(), titleSmall = base.titleSmall.inter(),
        bodyLarge = base.bodyLarge.inter(), bodyMedium = base.bodyMedium.inter(), bodySmall = base.bodySmall.inter(),
        labelLarge = base.labelLarge.inter(), labelMedium = base.labelMedium.inter(), labelSmall = base.labelSmall.inter(),
    )
}

@Composable
fun isAppInDarkTheme(): Boolean {
    val settings by AppSettings.state.collectAsState()
    return when (settings.themeMode) {
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
}

@Composable
fun appAccent(): AccentColor = AppSettings.state.collectAsState().value.accent

@Composable
fun appCustomAccent(): Color = Color(AppSettings.state.collectAsState().value.customAccent)

@Composable
fun AlarmoTheme(
    dark: Boolean = isAppInDarkTheme(),
    accent: AccentColor = appAccent(),
    custom: Color = appCustomAccent(),
    content: @Composable () -> Unit,
) {
    val p = when (accent) {
        AccentColor.MONO -> if (dark) DarkPalette else LightPalette
        AccentColor.ORANGE -> if (dark) DarkOrangePalette else LightOrangePalette
        AccentColor.PINK -> if (dark) DarkPinkPalette else LightPinkPalette
        AccentColor.UNICORN -> if (dark) DarkUnicornPalette else LightUnicornPalette
        AccentColor.CUSTOM -> (if (dark) DarkPalette else LightPalette)
            .copy(accent = custom, onAccent = onColorFor(custom), accentFill = SolidColor(custom))
    }
    val scheme = if (dark) darkColorScheme() else lightColorScheme()
    MaterialTheme(
        colorScheme = scheme.copy(
            primary = p.accent,
            onPrimary = p.onAccent,
            secondary = p.textPrimary,
            background = p.background,
            surface = p.background,
            surfaceContainer = p.card,
            surfaceContainerHigh = p.cardRaised,
            surfaceContainerHighest = p.cardRaised,
            surfaceContainerLow = p.card,
            onBackground = p.textPrimary,
            onSurface = p.textPrimary,
            onSurfaceVariant = p.textSecondary,
            outline = p.outline,
            outlineVariant = p.outline,
            error = p.error,
        ),
        typography = typography(),
    ) {
        CompositionLocalProvider(LocalPalette provides p, content = content)
    }
}

private val clock12 = DateTimeFormatter.ofPattern("h:mm a")

/** "4:48 AM" */
fun formatTime(hour: Int, minute: Int): String = LocalTime.of(hour, minute).format(clock12)
