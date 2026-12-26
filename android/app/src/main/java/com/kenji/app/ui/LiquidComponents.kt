package com.kenji.app.ui

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp

fun Modifier.liquidPress(
    interactionSource: MutableInteractionSource,
    enabled: Boolean = true,
): Modifier = composed {
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && enabled) 0.95f else 1f,
        animationSpec = KenjiMotion.liquidSpring,
        label = "liquid_press_scale",
    )
    this.graphicsLayer {
        scaleX = scale
        scaleY = scale
    }
}

enum class LiquidButtonStyle {
    PRIMARY,
    SECONDARY,
    DANGER,
}

@Composable
fun LiquidCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 20.dp,
    isHighlighted: Boolean = false,
    isAlert: Boolean = false,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val shape: Shape = RoundedCornerShape(cornerRadius)

    val bgBrush = when {
        isAlert -> Brush.verticalGradient(listOf(KenjiColors.DangerSurfaceTop, KenjiColors.DangerSurfaceBottom))
        else -> Brush.verticalGradient(listOf(KenjiColors.SurfaceTop, KenjiColors.SurfaceBottom))
    }

    val borderBrush = when {
        isAlert -> Brush.verticalGradient(
            listOf(KenjiColors.DangerBorder, KenjiColors.DangerBorder, KenjiColors.ShadowBottom),
        )
        isHighlighted -> Brush.verticalGradient(
            listOf(KenjiColors.Primary, KenjiColors.Secondary, KenjiColors.Border),
        )
        else -> Brush.verticalGradient(
            listOf(KenjiColors.SpecularTop, KenjiColors.SideEdge, KenjiColors.ShadowBottom),
        )
    }

    val interactionSource = remember { MutableInteractionSource() }
    val interactiveModifier = if (onClick != null) {
        Modifier
            .liquidPress(interactionSource = interactionSource, enabled = enabled)
            .clip(shape)
            .background(brush = bgBrush, shape = shape)
            .border(width = 1.dp, brush = borderBrush, shape = shape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = KenjiColors.Ripple),
                enabled = enabled,
            ) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
    } else {
        Modifier
            .clip(shape)
            .background(brush = bgBrush, shape = shape)
            .border(width = 1.dp, brush = borderBrush, shape = shape)
    }

    Column(
        modifier = modifier
            .then(interactiveModifier)
            .padding(contentPadding),
        content = content,
    )
}

@Composable
fun LiquidButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    style: LiquidButtonStyle = LiquidButtonStyle.PRIMARY,
    enabled: Boolean = true,
    cornerRadius: Dp = 16.dp,
    minHeight: Dp = 48.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    content: @Composable RowScope.() -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(cornerRadius)

    val bgBrush = when {
        !enabled -> Brush.verticalGradient(listOf(KenjiColors.PressedBottom, KenjiColors.SurfaceBottom))
        style == LiquidButtonStyle.PRIMARY -> Brush.verticalGradient(
            listOf(KenjiColors.PrimaryTop, KenjiColors.PrimaryBottom),
        )
        style == LiquidButtonStyle.DANGER -> Brush.verticalGradient(
            listOf(KenjiColors.DangerSurfaceTop, KenjiColors.DangerSurfaceBottom),
        )
        else -> Brush.verticalGradient(listOf(KenjiColors.SurfaceTop, KenjiColors.SurfaceBottom))
    }

    val borderBrush = when {
        !enabled -> Brush.verticalGradient(listOf(KenjiColors.Border, KenjiColors.ShadowBottom))
        style == LiquidButtonStyle.PRIMARY -> Brush.verticalGradient(
            listOf(KenjiColors.PrimaryTop, KenjiColors.PrimaryBottom),
        )
        style == LiquidButtonStyle.DANGER -> Brush.verticalGradient(
            listOf(KenjiColors.DangerBorder, KenjiColors.ShadowBottom),
        )
        else -> Brush.verticalGradient(
            listOf(KenjiColors.SpecularTop, KenjiColors.SideEdge, KenjiColors.ShadowBottom),
        )
    }

    val contentColor = when {
        !enabled -> KenjiColors.Muted
        style == LiquidButtonStyle.PRIMARY -> KenjiColors.Canvas
        style == LiquidButtonStyle.DANGER -> KenjiColors.Danger
        else -> KenjiColors.Primary
    }

    Box(
        modifier = modifier
            .heightIn(min = minHeight)
            .liquidPress(interactionSource = interactionSource, enabled = enabled)
            .clip(shape)
            .background(brush = bgBrush, shape = shape)
            .border(width = 1.dp, brush = borderBrush, shape = shape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = KenjiColors.Ripple),
                enabled = enabled,
            ) {
                haptics.performHapticFeedback(
                    if (style == LiquidButtonStyle.PRIMARY) HapticFeedbackType.LongPress
                    else HapticFeedbackType.TextHandleMove,
                )
                onClick()
            }
            .padding(contentPadding),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            ProvideTextStyle(
                value = MaterialTheme.typography.labelMedium.copy(
                    color = contentColor,
                    fontWeight = FontWeight.SemiBold,
                ),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                    content = content,
                )
            }
        }
    }
}

@Composable
fun LiquidChip(
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    isAlert: Boolean = false,
    isEmphasized: Boolean = false,
    minHeight: Dp = 44.dp,
    cornerRadius: Dp = 12.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
    content: @Composable RowScope.() -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val interactionSource = remember { MutableInteractionSource() }
    val shape = RoundedCornerShape(cornerRadius)

    val bgBrush = when {
        selected && isAlert -> Brush.verticalGradient(listOf(KenjiColors.Danger, KenjiColors.Danger))
        selected -> Brush.verticalGradient(listOf(KenjiColors.PrimaryTop, KenjiColors.PrimaryBottom))
        else -> Brush.verticalGradient(listOf(KenjiColors.PressedTop, KenjiColors.PressedBottom))
    }

    val borderBrush = when {
        selected && isAlert -> Brush.verticalGradient(listOf(KenjiColors.Danger, KenjiColors.DangerBorder))
        selected -> Brush.verticalGradient(listOf(KenjiColors.PrimaryTop, KenjiColors.PrimaryBottom))
        isEmphasized -> Brush.verticalGradient(listOf(KenjiColors.Secondary, KenjiColors.Border))
        else -> Brush.verticalGradient(listOf(KenjiColors.SpecularTop, KenjiColors.ShadowBottom))
    }

    val contentColor = when {
        selected -> KenjiColors.Canvas
        isEmphasized -> KenjiColors.Primary
        else -> KenjiColors.Secondary
    }

    Box(
        modifier = modifier
            .heightIn(min = minHeight)
            .liquidPress(interactionSource = interactionSource)
            .clip(shape)
            .background(brush = bgBrush, shape = shape)
            .border(width = 1.dp, brush = borderBrush, shape = shape)
            .clickable(
                interactionSource = interactionSource,
                indication = ripple(color = KenjiColors.Ripple),
            ) {
                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            }
            .padding(contentPadding),
        contentAlignment = Alignment.Center,
    ) {
        CompositionLocalProvider(LocalContentColor provides contentColor) {
            ProvideTextStyle(
                value = MaterialTheme.typography.labelMedium.copy(
                    color = contentColor,
                    fontWeight = if (selected || isEmphasized) FontWeight.SemiBold else FontWeight.Medium,
                ),
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                    content = content,
                )
            }
        }
    }
}
