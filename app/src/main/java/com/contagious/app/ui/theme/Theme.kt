package com.contagious.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object ContagiousColors {
    val Canvas = Color(0xFF07111A)
    val Surface = Color(0xFF0E1D2B)
    val SurfaceElevated = Color(0xFF15293B)
    val SurfaceBorder = Color(0xFF233B52)
    val Emerald = Color(0xFF34D399)
    val EmeraldDark = Color(0xFF059669)
    val Crimson = Color(0xFFF43F5E)
    val CrimsonSoft = Color(0xFF3B1320)
    val TeaGold = Color(0xFFF59E0B)
    val TeaGoldSurface = Color(0xFF2B2110)
    val Sky = Color(0xFF38BDF8)
    val TextPrimary = Color(0xFFF8FAFC)
    val TextSecondary = Color(0xFFCBD5E1)
    val TextMuted = Color(0xFF94A3B8)
}

private val ContagiousDarkScheme = darkColorScheme(
    primary = ContagiousColors.Emerald,
    onPrimary = Color(0xFF04261B),
    primaryContainer = Color(0xFF0A3A2B),
    onPrimaryContainer = Color(0xFFA7F3D0),
    secondary = ContagiousColors.Sky,
    onSecondary = Color(0xFF06253A),
    secondaryContainer = Color(0xFF11334D),
    onSecondaryContainer = Color(0xFFBAE6FD),
    tertiary = ContagiousColors.TeaGold,
    onTertiary = Color(0xFF2A1800),
    tertiaryContainer = ContagiousColors.TeaGoldSurface,
    onTertiaryContainer = Color(0xFFFDE68A),
    error = ContagiousColors.Crimson,
    onError = Color.White,
    errorContainer = ContagiousColors.CrimsonSoft,
    onErrorContainer = Color(0xFFFDA4AF),
    background = ContagiousColors.Canvas,
    onBackground = ContagiousColors.TextPrimary,
    surface = ContagiousColors.Surface,
    onSurface = ContagiousColors.TextPrimary,
    surfaceVariant = ContagiousColors.SurfaceElevated,
    onSurfaceVariant = ContagiousColors.TextSecondary,
    outline = ContagiousColors.SurfaceBorder
)

@Composable
fun ContagiousTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = ContagiousDarkScheme,
        content = content
    )
}
