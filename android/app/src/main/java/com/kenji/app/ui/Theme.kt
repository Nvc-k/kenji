package com.kenji.app.ui

import androidx.compose.animation.core.spring
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.ExperimentalTextApi
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontVariation
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.sp
import com.kenji.app.R

object KenjiColors {
    val Backdrop = Color(0xFF161512)
    val Canvas = Color(0xFF21201C)
    val SurfaceInset = Color(0xFF1A1916)
    val SurfaceCard = Color(0xFF272623)
    val SurfaceCardTop = Color(0xFF2A2925)
    val SurfaceElevated = Color(0xFF2F2E2A)
    val DockBackground = Color(0xFF2B2A26)
    val DockActivePill = Color(0xFF3A3934)
    val HairlineTop = Color(0xFF3D3C38)
    val HairlineSubtle = Color(0xFF31302C)
    val DockTopRim = Color(0xFF403F3B)
    val Primary = Color(0xFFF2F0EB)
    val OnPrimary = Color(0xFF1B1A17)
    val Secondary = Color(0xFFA6A39D)
    val Muted = Color(0xFF6F6D68)
    val Sage = Color(0xFF8FA895)
    val SageSurface = Color(0xFF202621)
    val SageRim = Color(0xFF39473C)
    val Frozen = Color(0xFF8FA4B8)
    val FrozenSurface = Color(0xFF1E2329)
    val FrozenRim = Color(0xFF36424F)
    val Terracotta = Color(0xFFC97A6E)
    val TerracottaSurface = Color(0xFF2B201E)
    val TerracottaRim = Color(0xFF4E3430)
    val Danger = Terracotta
    val DangerSurface = TerracottaSurface
    val DangerRim = TerracottaRim

    // Backward-compatible aliases during screen transition
    val Surface = SurfaceCard
    val SurfaceTop = SurfaceCardTop
    val SurfaceBottom = SurfaceCard
    val Pressed = SurfaceElevated
    val PressedTop = SurfaceElevated
    val PressedBottom = SurfaceCard
    val SpecularTop = HairlineTop
    val SideEdge = HairlineSubtle
    val ShadowBottom = Backdrop
    val Border = HairlineSubtle
    val PrimaryTop = Primary
    val PrimaryBottom = Color(0xFFE5E2DC)
    val DangerSurfaceTop = DangerSurface
    val DangerSurfaceBottom = DangerSurface
    val DangerBorder = DangerRim
    val Ripple = Color(0x0DF2F0EB)
}

object KenjiMotion {
    val PressSpring = spring<Float>(dampingRatio = 0.85f, stiffness = 504f)
    val PillSpring = spring<Float>(dampingRatio = 0.86f, stiffness = 322f)
    val SheetSpring = spring<Float>(dampingRatio = 0.86f, stiffness = 340f)
    val ExpandSpring = spring<Float>(dampingRatio = 0.88f, stiffness = 280f)
    val SmoothSpring = spring<Float>(dampingRatio = 1.00f, stiffness = 220f)
    val SmoothSizeSpring = spring<IntSize>(dampingRatio = 0.86f, stiffness = 300f)
    val JellySpring = spring<Float>(dampingRatio = 0.78f, stiffness = 340f)
    val JellyOffsetSpring = spring<IntOffset>(dampingRatio = 0.82f, stiffness = 300f)

    // Backward-compatible aliases
    val expressiveSpring = spring<IntSize>(dampingRatio = 0.88f, stiffness = 224f)
    val crispSpring = SmoothSpring
    val liquidSpring = PressSpring
    val navPillSpring = spring<Dp>(dampingRatio = 0.86f, stiffness = 322f)
}

@OptIn(ExperimentalTextApi::class)
val KenjiSans = FontFamily(
    Font(
        resId = R.font.inter_variable,
        weight = FontWeight.Normal,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(400),
            FontVariation.Setting("opsz", 14f),
        ),
    ),
    Font(
        resId = R.font.inter_variable,
        weight = FontWeight.Medium,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(500),
            FontVariation.Setting("opsz", 12f),
        ),
    ),
    Font(
        resId = R.font.inter_variable,
        weight = FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(600),
            FontVariation.Setting("opsz", 16f),
        ),
    ),
    Font(
        resId = R.font.inter_variable,
        weight = FontWeight.Bold,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(700),
            FontVariation.Setting("opsz", 22f),
        ),
    ),
)

val KenjiMono = FontFamily(
    Font(resId = R.font.jetbrains_mono_regular, weight = FontWeight.Normal),
    Font(resId = R.font.jetbrains_mono_medium, weight = FontWeight.Medium),
)

@OptIn(ExperimentalTextApi::class)
val KenjiSerif = FontFamily(
    Font(
        resId = R.font.newsreader_variable,
        weight = FontWeight.Normal,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(400),
            FontVariation.Setting("opsz", 20f),
        ),
    ),
    Font(
        resId = R.font.newsreader_variable,
        weight = FontWeight.Medium,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(500),
            FontVariation.Setting("opsz", 24f),
        ),
    ),
    Font(
        resId = R.font.newsreader_variable,
        weight = FontWeight.SemiBold,
        variationSettings = FontVariation.Settings(
            FontVariation.weight(600),
            FontVariation.Setting("opsz", 24f),
        ),
    ),
)

val KenjiTabular = TextStyle(
    fontFamily = KenjiSans,
    fontFeatureSettings = "tnum",
)

val KenjiTabularCounter = TextStyle(
    fontFamily = KenjiSans,
    fontWeight = FontWeight.SemiBold,
    fontSize = 13.sp,
    lineHeight = 16.sp,
    fontFeatureSettings = "tnum",
)

val KenjiTypographyMono = TextStyle(
    fontFamily = KenjiMono,
    fontWeight = FontWeight.Normal,
    fontSize = 12.sp,
    lineHeight = 16.sp,
    fontFeatureSettings = "tnum",
)

// Backward-compatible alias
val TabularMono = TextStyle(
    fontFamily = KenjiMono,
    fontFeatureSettings = "tnum",
)

private val KenjiColorScheme = darkColorScheme(
    primary = KenjiColors.Primary,
    onPrimary = KenjiColors.OnPrimary,
    secondary = KenjiColors.Secondary,
    onSecondary = KenjiColors.Canvas,
    background = KenjiColors.Canvas,
    onBackground = KenjiColors.Primary,
    surface = KenjiColors.SurfaceCard,
    onSurface = KenjiColors.Primary,
    surfaceVariant = KenjiColors.SurfaceElevated,
    onSurfaceVariant = KenjiColors.Secondary,
    outline = KenjiColors.HairlineSubtle,
    error = KenjiColors.Danger,
    onError = KenjiColors.OnPrimary,
)

private val KenjiTypography = Typography(
    displaySmall = TextStyle(
        fontFamily = KenjiSans,
        fontWeight = FontWeight.Bold,
        fontSize = 28.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.6).sp,
        fontFeatureSettings = "tnum",
    ),
    headlineMedium = TextStyle(
        fontFamily = KenjiSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 24.sp,
        lineHeight = 28.sp,
        letterSpacing = (-0.4).sp,
    ),
    titleLarge = TextStyle(
        fontFamily = KenjiSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 20.sp,
        lineHeight = 25.sp,
        letterSpacing = (-0.2).sp,
    ),
    titleMedium = TextStyle(
        fontFamily = KenjiSans,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp,
        letterSpacing = (-0.2).sp,
    ),
    bodyMedium = TextStyle(
        fontFamily = KenjiSans,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 19.sp,
    ),
    labelMedium = TextStyle(
        fontFamily = KenjiSans,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp,
    ),
    labelSmall = TextStyle(
        fontFamily = KenjiSans,
        fontWeight = FontWeight.Medium,
        fontSize = 11.sp,
        lineHeight = 14.sp,
        letterSpacing = 0.6.sp,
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
