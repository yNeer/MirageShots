package com.mirageshots.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

object IosColors {
    val SystemBlue = Color(0xFF007AFF)
    val SystemGreen = Color(0xFF34C759)
    val SystemIndigo = Color(0xFF5E5CE6)
    val SystemPink = Color(0xFFFF2D55)
    val SystemOrange = Color(0xFFFF9500)
    val SystemPurple = Color(0xFFAF52DE)

    val LightGroupedBg = Color(0xFFF2F2F7)
    val LightCardBg = Color(0xFFFFFFFF)
    val LightGlassBg = Color(0xD9FFFFFF)
    val LightHairline = Color(0x1F000000)

    val DarkGroupedBg = Color(0xFF000000)
    val DarkCardBg = Color(0xFF1C1C1E)
    val DarkGlassBg = Color(0xCC2C2C2E)
    val DarkHairline = Color(0x2EFFFFFF)
}

private val LightScheme = lightColorScheme(
    primary = IosColors.SystemBlue,
    secondary = IosColors.SystemIndigo,
    background = IosColors.LightGroupedBg,
    surface = IosColors.LightCardBg,
    surfaceVariant = Color(0xFFE5E5EA),
    onBackground = Color(0xFF1C1C1E),
    onSurface = Color(0xFF1C1C1E),
    onSurfaceVariant = Color(0xFF636366),
    outline = IosColors.LightHairline
)

private val DarkScheme = darkColorScheme(
    primary = Color(0xFF0A84FF),
    secondary = Color(0xFF5E5CE6),
    background = IosColors.DarkGroupedBg,
    surface = IosColors.DarkCardBg,
    surfaceVariant = Color(0xFF2C2C2E),
    onBackground = Color(0xFFF2F2F7),
    onSurface = Color(0xFFF2F2F7),
    onSurfaceVariant = Color(0xFFAEAEB2),
    outline = IosColors.DarkHairline
)

private val IosShapes = Shapes(
    small = RoundedCornerShape(14.dp),
    medium = RoundedCornerShape(20.dp),
    large = RoundedCornerShape(26.dp),
    extraLarge = RoundedCornerShape(32.dp)
)

private val IosTypography = Typography(
    displaySmall = TextStyle(
        fontSize = 32.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.6).sp
    ),
    headlineSmall = TextStyle(
        fontSize = 22.sp,
        fontWeight = FontWeight.Bold,
        letterSpacing = (-0.3).sp
    ),
    titleMedium = TextStyle(
        fontSize = 16.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = (-0.2).sp
    ),
    bodyMedium = TextStyle(
        fontSize = 14.sp,
        fontWeight = FontWeight.Normal,
        lineHeight = 20.sp
    ),
    labelMedium = TextStyle(
        fontSize = 12.sp,
        fontWeight = FontWeight.SemiBold,
        letterSpacing = 0.1.sp
    )
)

@Composable
fun MirageShotsTheme(
    darkTheme: Boolean = isSystemInDarkTheme(),
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) DarkScheme else LightScheme,
        shapes = IosShapes,
        typography = IosTypography,
        content = content
    )
}
