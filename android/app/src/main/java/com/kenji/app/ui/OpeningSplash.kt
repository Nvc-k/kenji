package com.kenji.app.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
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
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@Composable
fun OpeningSplash(
    onFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val scale = remember { Animatable(0.82f) }
    val alpha = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        val scaleJob = launch {
            scale.animateTo(
                targetValue = 1f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioLowBouncy,
                    stiffness = Spring.StiffnessMediumLow,
                ),
            )
        }
        val alphaJob = launch {
            alpha.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 220),
            )
        }
        scaleJob.join()
        alphaJob.join()
        delay(180)
        onFinished()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(KenjiColors.Canvas),
        contentAlignment = Alignment.Center,
    ) {
        Canvas(
            modifier = Modifier
                .size(116.dp)
                .graphicsLayer {
                    scaleX = scale.value
                    scaleY = scale.value
                    this.alpha = alpha.value
                },
        ) {
            val w = size.width
            val h = size.height
            val cx = w / 2f
            val cy = h / 2f
            val radius = w * 0.48f

            // #232323 circle with subtle #343330 hairline border
            drawCircle(
                color = KenjiColors.Surface,
                radius = radius,
                center = Offset(cx, cy),
            )
            drawCircle(
                color = KenjiColors.Border,
                radius = radius,
                center = Offset(cx, cy),
                style = Stroke(width = 1.5.dp.toPx()),
            )

            // Scale factor from 512x512 launcher vector coordinates
            val s = w / 512f

            // Left vertical pill/monolith (#F2F0EB)
            drawRoundRect(
                color = KenjiColors.Primary,
                topLeft = Offset(158f * s, 152f * s),
                size = Size(44f * s, 208f * s),
                cornerRadius = CornerRadius(22f * s, 22f * s),
            )

            // Upper-right folded wing (#A8A6A1)
            val upperWing = Path().apply {
                moveTo(224f * s, 256f * s)
                lineTo(312f * s, 158f * s)
                cubicTo(320f * s, 149f * s, 334f * s, 149f * s, 343f * s, 157f * s)
                cubicTo(352f * s, 165f * s, 352f * s, 179f * s, 344f * s, 188f * s)
                lineTo(256f * s, 286f * s)
                close()
            }
            drawPath(path = upperWing, color = KenjiColors.Secondary)

            // Lower-right crisp off-white check/leg (#F2F0EB)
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
