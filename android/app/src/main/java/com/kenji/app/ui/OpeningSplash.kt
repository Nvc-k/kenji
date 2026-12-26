package com.kenji.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun OpeningSplash(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scale = remember { Animatable(0.90f) }
    val alpha = remember { Animatable(0f) }
    val containerAlpha = remember { Animatable(1f) }
    val containerTranslationY = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        val enterScale = launch {
            scale.animateTo(
                targetValue = 1f,
                animationSpec = KenjiMotion.SmoothSpring,
            )
        }
        val enterAlpha = launch {
            alpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 150, easing = FastOutSlowInEasing),
            )
        }
        delay(320L)
        enterScale.cancel()
        enterAlpha.cancel()

        val exitScale = launch {
            scale.animateTo(
                targetValue = 1.04f,
                animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
            )
        }
        val exitShift = launch {
            containerTranslationY.animateTo(
                targetValue = -12f,
                animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
            )
        }
        val exitAlpha = launch {
            containerAlpha.animateTo(
                targetValue = 0f,
                animationSpec = tween(durationMillis = 160, easing = FastOutSlowInEasing),
            )
        }
        exitScale.join()
        exitShift.join()
        exitAlpha.join()
        onFinished()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                this.alpha = containerAlpha.value
            }
            .background(KenjiColors.Canvas),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            modifier = Modifier
                .size(88.dp)
                .graphicsLayer {
                    scaleX = scale.value
                    scaleY = scale.value
                    translationY = containerTranslationY.value.dp.toPx()
                    this.alpha = alpha.value
                },
        ) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f

            // Borderless #2A2925 circle
            drawCircle(
                color = KenjiColors.SurfaceCardTop,
                radius = w * 0.5f,
                center = Offset(cx, cy),
            )

            // Folded-ribbon K scaled from 512x512 coordinates
            val s = w / 512f

            // Left vertical monolith (#F2F0EB)
            drawRoundRect(
                color = KenjiColors.Primary,
                topLeft = Offset(158f * s, 152f * s),
                size = Size(44f * s, 208f * s),
                cornerRadius = CornerRadius(22f * s, 22f * s),
            )

            // Upper-right folded wing (#A6A39D)
            val upperWing = Path().apply {
                moveTo(224f * s, 256f * s)
                lineTo(312f * s, 158f * s)
                cubicTo(320f * s, 149f * s, 334f * s, 149f * s, 343f * s, 157f * s)
                cubicTo(352f * s, 165f * s, 352f * s, 179f * s, 344f * s, 188f * s)
                lineTo(256f * s, 286f * s)
                close()
            }
            drawPath(path = upperWing, color = KenjiColors.Secondary)

            // Lower-right leg (#F2F0EB)
            val lowerLeg = Path().apply {
                moveTo(224f * s, 256f * s)
                lineTo(256f * s, 226f * s)
                lineTo(344f * s, 324f * s)
                cubicTo(352f * s, 333f * s, 352f * s, 347f * s, 343f * s, 355f * s)
                cubicTo(334f * s, 363f * s, 320f * s, 363f * s, 312f * s, 354f * s)
                close()
            }
            drawPath(path = lowerLeg, color = KenjiColors.Primary)
        }
    }
}
