package com.contagious.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.contagious.app.model.ThemeMode

@Immutable
data class ContagiousColorPalette(
    val isDark: Boolean,
    val canvas: Color,
    val surface: Color,
    val surfaceElevated: Color,
    val surfaceBorder: Color,
    val emerald: Color,
    val emeraldDark: Color,
    val emeraldContainer: Color,
    val onEmerald: Color,
    val crimson: Color,
    val crimsonSoft: Color,
    val onCrimsonSoft: Color,
    val teaGold: Color,
    val teaGoldSurface: Color,
    val onTeaGoldSurface: Color,
    val onTeaGold: Color,
    val sky: Color,
    val skyContainer: Color,
    val onSky: Color,
    val textPrimary: Color,
    val textSecondary: Color,
    val textMuted: Color,
    val tldrSurface: Color,
    val selectedCategorySurface: Color,
    val selectedJournalSurface: Color,
    val skeletonBase: Color,
    val skeletonHighlight: Color
)

val DarkContagiousPalette = ContagiousColorPalette(
    isDark = true,
    canvas = Color(0xFF07111A),
    surface = Color(0xFF0E1D2B),
    surfaceElevated = Color(0xFF15293B),
    surfaceBorder = Color(0xFF233B52),
    emerald = Color(0xFF34D399),
    emeraldDark = Color(0xFF059669),
    emeraldContainer = Color(0xFF0A3A2B),
    onEmerald = Color(0xFF04261B),
    crimson = Color(0xFFF43F5E),
    crimsonSoft = Color(0xFF3B1320),
    onCrimsonSoft = Color(0xFFFDA4AF),
    teaGold = Color(0xFFF59E0B),
    teaGoldSurface = Color(0xFF2B2110),
    onTeaGoldSurface = Color(0xFFFDE68A),
    onTeaGold = Color(0xFF2A1800),
    sky = Color(0xFF38BDF8),
    skyContainer = Color(0xFF0C2A3E),
    onSky = Color(0xFF06253A),
    textPrimary = Color(0xFFF8FAFC),
    textSecondary = Color(0xFFCBD5E1),
    textMuted = Color(0xFF94A3B8),
    tldrSurface = Color(0xFF0A2620),
    selectedCategorySurface = Color(0xFF0E2F26),
    selectedJournalSurface = Color(0xFF102A3A),
    skeletonBase = Color(0xFF15293B),
    skeletonHighlight = Color(0xFF223C54)
)

val LightContagiousPalette = ContagiousColorPalette(
    isDark = false,
    canvas = Color(0xFFF4F6F9),
    surface = Color(0xFFFFFFFF),
    surfaceElevated = Color(0xFFF1F5F9),
    surfaceBorder = Color(0xFFD8E1EB),
    emerald = Color(0xFF059669),
    emeraldDark = Color(0xFF047857),
    emeraldContainer = Color(0xFFD1FAE5),
    onEmerald = Color(0xFFFFFFFF),
    crimson = Color(0xFFE11D48),
    crimsonSoft = Color(0xFFFFE4E6),
    onCrimsonSoft = Color(0xFF9F1239),
    teaGold = Color(0xFFB45309),
    teaGoldSurface = Color(0xFFFEF3C7),
    onTeaGoldSurface = Color(0xFF78350F),
    onTeaGold = Color(0xFFFFFFFF),
    sky = Color(0xFF0284C7),
    skyContainer = Color(0xFFE0F2FE),
    onSky = Color(0xFFFFFFFF),
    textPrimary = Color(0xFF0F172A),
    textSecondary = Color(0xFF334155),
    textMuted = Color(0xFF64748B),
    tldrSurface = Color(0xFFECFDF5),
    selectedCategorySurface = Color(0xFFECFDF5),
    selectedJournalSurface = Color(0xFFF0F9FF),
    skeletonBase = Color(0xFFE2E8F0),
    skeletonHighlight = Color(0xFFF1F5F9)
)

val LocalContagiousColors = staticCompositionLocalOf { DarkContagiousPalette }

object ContagiousColors {
    val IsDark: Boolean @Composable get() = LocalContagiousColors.current.isDark
    val Canvas: Color @Composable get() = LocalContagiousColors.current.canvas
    val Surface: Color @Composable get() = LocalContagiousColors.current.surface
    val SurfaceElevated: Color @Composable get() = LocalContagiousColors.current.surfaceElevated
    val SurfaceBorder: Color @Composable get() = LocalContagiousColors.current.surfaceBorder
    val Emerald: Color @Composable get() = LocalContagiousColors.current.emerald
    val EmeraldDark: Color @Composable get() = LocalContagiousColors.current.emeraldDark
    val EmeraldContainer: Color @Composable get() = LocalContagiousColors.current.emeraldContainer
    val OnEmerald: Color @Composable get() = LocalContagiousColors.current.onEmerald
    val Crimson: Color @Composable get() = LocalContagiousColors.current.crimson
    val CrimsonSoft: Color @Composable get() = LocalContagiousColors.current.crimsonSoft
    val OnCrimsonSoft: Color @Composable get() = LocalContagiousColors.current.onCrimsonSoft
    val TeaGold: Color @Composable get() = LocalContagiousColors.current.teaGold
    val TeaGoldSurface: Color @Composable get() = LocalContagiousColors.current.teaGoldSurface
    val OnTeaGoldSurface: Color @Composable get() = LocalContagiousColors.current.onTeaGoldSurface
    val OnTeaGold: Color @Composable get() = LocalContagiousColors.current.onTeaGold
    val Sky: Color @Composable get() = LocalContagiousColors.current.sky
    val SkyContainer: Color @Composable get() = LocalContagiousColors.current.skyContainer
    val OnSky: Color @Composable get() = LocalContagiousColors.current.onSky
    val TextPrimary: Color @Composable get() = LocalContagiousColors.current.textPrimary
    val TextSecondary: Color @Composable get() = LocalContagiousColors.current.textSecondary
    val TextMuted: Color @Composable get() = LocalContagiousColors.current.textMuted
    val TldrSurface: Color @Composable get() = LocalContagiousColors.current.tldrSurface
    val SelectedCategorySurface: Color @Composable get() = LocalContagiousColors.current.selectedCategorySurface
    val SelectedJournalSurface: Color @Composable get() = LocalContagiousColors.current.selectedJournalSurface
    val SkeletonBase: Color @Composable get() = LocalContagiousColors.current.skeletonBase
    val SkeletonHighlight: Color @Composable get() = LocalContagiousColors.current.skeletonHighlight
}

val ContagiousTypography = Typography(
    headlineSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Black,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.2).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Bold,
        fontSize = 17.5.sp,
        lineHeight = 23.5.sp,
        letterSpacing = (-0.1).sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 15.5.sp,
        lineHeight = 21.sp
    ),
    titleSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 13.5.sp,
        lineHeight = 18.sp
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.5.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 13.5.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 17.sp
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 13.sp,
        lineHeight = 16.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 12.sp,
        lineHeight = 15.sp
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 10.5.sp,
        lineHeight = 13.sp
    )
)

private val ContagiousDarkScheme = darkColorScheme(
    primary = DarkContagiousPalette.emerald,
    onPrimary = DarkContagiousPalette.onEmerald,
    primaryContainer = DarkContagiousPalette.emeraldContainer,
    onPrimaryContainer = Color(0xFFA7F3D0),
    secondary = DarkContagiousPalette.sky,
    onSecondary = DarkContagiousPalette.onSky,
    secondaryContainer = DarkContagiousPalette.skyContainer,
    onSecondaryContainer = Color(0xFFBAE6FD),
    tertiary = DarkContagiousPalette.teaGold,
    onTertiary = DarkContagiousPalette.onTeaGold,
    tertiaryContainer = DarkContagiousPalette.teaGoldSurface,
    onTertiaryContainer = DarkContagiousPalette.onTeaGoldSurface,
    error = DarkContagiousPalette.crimson,
    onError = Color.White,
    errorContainer = DarkContagiousPalette.crimsonSoft,
    onErrorContainer = DarkContagiousPalette.onCrimsonSoft,
    background = DarkContagiousPalette.canvas,
    onBackground = DarkContagiousPalette.textPrimary,
    surface = DarkContagiousPalette.surface,
    onSurface = DarkContagiousPalette.textPrimary,
    surfaceVariant = DarkContagiousPalette.surfaceElevated,
    onSurfaceVariant = DarkContagiousPalette.textSecondary,
    outline = DarkContagiousPalette.surfaceBorder
)

private val ContagiousLightScheme = lightColorScheme(
    primary = LightContagiousPalette.emerald,
    onPrimary = LightContagiousPalette.onEmerald,
    primaryContainer = LightContagiousPalette.emeraldContainer,
    onPrimaryContainer = Color(0xFF065F46),
    secondary = LightContagiousPalette.sky,
    onSecondary = LightContagiousPalette.onSky,
    secondaryContainer = LightContagiousPalette.skyContainer,
    onSecondaryContainer = Color(0xFF0369A1),
    tertiary = LightContagiousPalette.teaGold,
    onTertiary = LightContagiousPalette.onTeaGold,
    tertiaryContainer = LightContagiousPalette.teaGoldSurface,
    onTertiaryContainer = LightContagiousPalette.onTeaGoldSurface,
    error = LightContagiousPalette.crimson,
    onError = Color.White,
    errorContainer = LightContagiousPalette.crimsonSoft,
    onErrorContainer = LightContagiousPalette.onCrimsonSoft,
    background = LightContagiousPalette.canvas,
    onBackground = LightContagiousPalette.textPrimary,
    surface = LightContagiousPalette.surface,
    onSurface = LightContagiousPalette.textPrimary,
    surfaceVariant = LightContagiousPalette.surfaceElevated,
    onSurfaceVariant = LightContagiousPalette.textSecondary,
    outline = LightContagiousPalette.surfaceBorder
)

@Composable
fun resolveIsDarkTheme(themeMode: ThemeMode): Boolean = when (themeMode) {
    ThemeMode.DARK -> true
    ThemeMode.LIGHT -> false
    ThemeMode.SYSTEM -> isSystemInDarkTheme()
}

@Composable
fun ContagiousTheme(
    themeMode: ThemeMode = ThemeMode.DARK,
    content: @Composable () -> Unit
) {
    val useDark = resolveIsDarkTheme(themeMode)
    val palette = if (useDark) DarkContagiousPalette else LightContagiousPalette
    val colorScheme = if (useDark) ContagiousDarkScheme else ContagiousLightScheme

    CompositionLocalProvider(LocalContagiousColors provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = ContagiousTypography,
            content = content
        )
    }
}
