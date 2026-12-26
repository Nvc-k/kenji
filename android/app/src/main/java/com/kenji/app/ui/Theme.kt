package com.kenji.app.ui

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.sp

object KenjiColors {
    val Canvas = Color(0xFF21201C)
    val Surface = Color(0xFF232323)
    val Pressed = Color(0xFF2B2A27)
    val Border = Color(0xFF343330)
    val Primary = Color(0xFFF2F0EB)
    val Secondary = Color(0xFFA8A6A1)
    val Muted = Color(0xFF6E6C68)
    val Danger = Color(0xFFC96A5B)
}

object KenjiMotion {
    val expressiveSpring = spring<IntSize>(
        dampingRatio = Spring.DampingRatioLowBouncy,
        stiffness = Spring.StiffnessMediumLow,
    )
    val crispSpring = spring<Float>(
        dampingRatio = Spring.DampingRatioNoBouncy,
        stiffness = Spring.StiffnessMedium,
    )
}

val TabularMono = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontFeatureSettings = "tnum",
)

private val KenjiColorScheme = darkColorScheme(
    primary = KenjiColors.Primary,
    onPrimary = KenjiColors.Canvas,
    secondary = KenjiColors.Secondary,
    onSecondary = KenjiColors.Canvas,
    background = KenjiColors.Canvas,
    onBackground = KenjiColors.Primary,
    surface = KenjiColors.Surface,
    onSurface = KenjiColors.Primary,
    surfaceVariant = KenjiColors.Pressed,
    onSurfaceVariant = KenjiColors.Secondary,
    outline = KenjiColors.Border,
    error = KenjiColors.Danger,
    onError = KenjiColors.Canvas,
)

private val KenjiTypography = Typography(
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp,
        letterSpacing = (-0.2).sp,
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = FontFamily.Monospace,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        fontFeatureSettings = "tnum",
    ),
)

@Composable
fun KenjiTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = KenjiColorScheme,
        typography = KenjiTypography,
        content = content,
    )
}
