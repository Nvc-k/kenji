package com.kenji.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.ui.draw.drawBehind
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.MutableTransitionState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.OverscrollEffect
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ProvideTextStyle
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.ContentDrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.pointer.SuspendingPointerInputModifierNode
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.node.CompositionLocalConsumerModifierNode
import androidx.compose.ui.node.DelegatingNode
import androidx.compose.ui.node.DrawModifierNode
import androidx.compose.ui.node.ModifierNodeElement
import androidx.compose.ui.node.SemanticsModifierNode
import androidx.compose.ui.node.currentValueOf
import androidx.compose.ui.node.invalidateDraw
import androidx.compose.ui.platform.InspectorInfo
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.SemanticsPropertyReceiver
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.Lucide
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.ui.draw.shadow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import kotlin.math.abs

val LocalSheetProgressUpdater = staticCompositionLocalOf<(Float) -> Unit> { {} }

@Stable
class SheetPortalState {
    @Stable
    internal class Entry(
        visible: Boolean,
        onDismiss: () -> Unit,
        onProgressChange: (Float) -> Unit,
        topRightAction: (@Composable BoxScope.() -> Unit)? = null,
        content: @Composable () -> Unit,
    ) {
        var visible by mutableStateOf(visible)
        var onDismiss by mutableStateOf(onDismiss)
        var onProgressChange by mutableStateOf(onProgressChange)
        var topRightAction by mutableStateOf(topRightAction)
        var content by mutableStateOf(content)
    }

    internal val entries = mutableStateMapOf<Any, Entry>()
    internal val progressMap = mutableStateMapOf<Any, Float>()

    val maxProgress: Float
        get() = progressMap.values.maxOrNull() ?: 0f

    internal fun register(key: Any, entry: Entry) {
        entries[key] = entry
    }

    internal fun remove(key: Any) {
        entries.remove(key)
        progressMap.remove(key)
    }

    internal fun updateProgress(key: Any, progress: Float) {
        if (progress <= 0.001f) {
            progressMap.remove(key)
        } else {
            progressMap[key] = progress
        }
    }
}

val LocalSheetPortal = staticCompositionLocalOf<SheetPortalState?> { null }

@Composable
fun rememberSheetPortalState(): SheetPortalState = remember { SheetPortalState() }

@Composable
fun KenjiSheetHost(
    portal: SheetPortalState,
    modifier: Modifier = Modifier,
) {
    val shellUpdater = LocalSheetProgressUpdater.current
    Box(modifier = modifier.fillMaxSize()) {
        portal.entries.entries.forEach { (entryKey, entry) ->
            key(entryKey) {
                KenjiSheetOverlayContent(
                    visible = entry.visible,
                    onDismiss = entry.onDismiss,
                    onProgressChange = { p ->
                        portal.updateProgress(entryKey, p)
                        shellUpdater(portal.maxProgress)
                        entry.onProgressChange(p)
                    },
                    topRightAction = entry.topRightAction,
                    content = entry.content,
                )
            }
        }
    }
}

fun buildNotchedTopRightPath(
    size: Size,
    topLeftRadius: Float,
    bottomRadius: Float,
    notchWidth: Float,
    notchHeight: Float,
    shoulderRadius: Float,
    filletRadius: Float,
): Path {
    val path = Path()
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return path

    val nw = notchWidth.coerceIn(0f, w * 0.8f)
    val nh = notchHeight.coerceIn(0f, h * 0.8f)
    if (nw <= 0f || nh <= 0f) {
        val tl = topLeftRadius.coerceIn(0f, minOf(w, h) / 2f)
        val br = bottomRadius.coerceIn(0f, minOf(w, h) / 2f)
        path.addRoundRect(
            RoundRect(
                left = 0f,
                top = 0f,
                right = w,
                bottom = h,
                topLeftCornerRadius = CornerRadius(tl, tl),
                topRightCornerRadius = CornerRadius(tl, tl),
                bottomRightCornerRadius = CornerRadius(br, br),
                bottomLeftCornerRadius = CornerRadius(br, br),
            ),
        )
        return path
    }

    var rs = shoulderRadius.coerceAtLeast(0f)
    var rf = filletRadius.coerceAtLeast(0f)
    val maxSum = minOf(nh, nw)
    if (rs + rf > maxSum && rs + rf > 0f) {
        val scale = maxSum / (rs + rf)
        rs *= scale
        rf *= scale
    }

    val tl = topLeftRadius.coerceIn(0f, minOf((w - nw - rs).coerceAtLeast(0f), h / 2f))
    val br = bottomRadius.coerceIn(0f, minOf(w / 2f, (h - nh - rs).coerceAtLeast(0f), h / 2f))

    path.moveTo(tl, 0f)
    path.lineTo(w - nw - rs, 0f)
    if (rs > 0f) {
        path.arcTo(
            rect = Rect(w - nw - 2f * rs, 0f, w - nw, 2f * rs),
            startAngleDegrees = -90f,
            sweepAngleDegrees = 90f,
            forceMoveTo = false,
        )
    }
    path.lineTo(w - nw, nh - rf)
    if (rf > 0f) {
        path.arcTo(
            rect = Rect(w - nw, nh - 2f * rf, w - nw + 2f * rf, nh),
            startAngleDegrees = 180f,
            sweepAngleDegrees = -90f,
            forceMoveTo = false,
        )
    }
    path.lineTo(w - rs, nh)
    if (rs > 0f) {
        path.arcTo(
            rect = Rect(w - 2f * rs, nh, w, nh + 2f * rs),
            startAngleDegrees = -90f,
            sweepAngleDegrees = 90f,
            forceMoveTo = false,
        )
    }
    path.lineTo(w, h - br)
    if (br > 0f) {
        path.arcTo(
            rect = Rect(w - 2f * br, h - 2f * br, w, h),
            startAngleDegrees = 0f,
            sweepAngleDegrees = 90f,
            forceMoveTo = false,
        )
    } else {
        path.lineTo(w, h)
    }
    path.lineTo(br, h)
    if (br > 0f) {
        path.arcTo(
            rect = Rect(0f, h - 2f * br, 2f * br, h),
            startAngleDegrees = 90f,
            sweepAngleDegrees = 90f,
            forceMoveTo = false,
        )
    } else {
        path.lineTo(0f, h)
    }
    path.lineTo(0f, tl)
    if (tl > 0f) {
        path.arcTo(
            rect = Rect(0f, 0f, 2f * tl, 2f * tl),
            startAngleDegrees = 180f,
            sweepAngleDegrees = 90f,
            forceMoveTo = false,
        )
    }
    path.close()
    return path
}

class KenjiNotchedTopRightShape(
    private val topLeftRadius: Dp = 28.dp,
    private val bottomRadius: Dp = 28.dp,
    private val notchWidth: Dp = 68.dp,
    private val notchHeight: Dp = 60.dp,
    private val shoulderRadius: Dp = 20.dp,
    private val filletRadius: Dp = 24.dp,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline = with(density) {
        Outline.Generic(
            buildNotchedTopRightPath(
                size = size,
                topLeftRadius = topLeftRadius.toPx(),
                bottomRadius = bottomRadius.toPx(),
                notchWidth = notchWidth.toPx(),
                notchHeight = notchHeight.toPx(),
                shoulderRadius = shoulderRadius.toPx(),
                filletRadius = filletRadius.toPx(),
            ),
        )
    }
}

/**
 * Builds an asymmetric top-right corner button path whose inner left/bottom walls
 * maintain a uniform gap against [buildNotchedTopRightPath] and whose top-left and
 * bottom-right ends flare into concave ears echoing the card's notch shoulders.
 */
fun buildScheduleEarButtonPath(
    size: Size,
    earWidth: Float,
    earHeight: Float,
    topRightRadius: Float,
    bottomLeftRadius: Float,
    earTipRadius: Float,
): Path {
    val path = Path()
    val w = size.width
    val h = size.height
    if (w <= 0f || h <= 0f) return path

    val ew = earWidth.coerceIn(0f, w * 0.3f)
    val eh = earHeight.coerceIn(0f, h * 0.4f)
    val bodyW = (w - ew).coerceAtLeast(1f)
    val bodyH = (h - eh).coerceAtLeast(1f)
    val tr = topRightRadius.coerceIn(0f, minOf(bodyW, bodyH) / 2f)
    val bl = bottomLeftRadius.coerceIn(0f, minOf(bodyW, bodyH) / 2f)
    val tip = earTipRadius.coerceIn(0f, minOf(ew, eh) * 0.45f)
    val flareH = minOf(eh * 1.45f, (bodyH - bl).coerceAtLeast(tip)).coerceAtLeast(tip)
    val flareW = minOf(ew * 1.45f, (bodyW - tr).coerceAtLeast(tip)).coerceAtLeast(tip)

    path.moveTo(tip, 0f)
    path.lineTo(w - tr, 0f)
    if (tr > 0f) {
        path.arcTo(
            rect = Rect(w - 2f * tr, 0f, w, 2f * tr),
            startAngleDegrees = -90f,
            sweepAngleDegrees = 90f,
            forceMoveTo = false,
        )
    }
    path.lineTo(w, h - tip)
    path.quadraticTo(w, h, w - tip * 0.35f, h - tip * 0.35f)
    path.cubicTo(
        w - tip * 0.2f,
        bodyH + eh * 0.35f,
        w - flareW * 0.45f,
        bodyH,
        w - flareW,
        bodyH,
    )
    path.lineTo(ew + bl, bodyH)
    if (bl > 0f) {
        path.arcTo(
            rect = Rect(ew, bodyH - 2f * bl, ew + 2f * bl, bodyH),
            startAngleDegrees = 90f,
            sweepAngleDegrees = 90f,
            forceMoveTo = false,
        )
    }
    path.lineTo(ew, flareH)
    path.cubicTo(
        ew,
        flareH * 0.45f,
        ew * 0.35f,
        tip * 0.2f,
        tip * 0.35f,
        tip * 0.35f,
    )
    path.quadraticTo(0f, 0f, tip, 0f)
    path.close()
    return path
}

class ScheduleEarButtonShape(
    private val earWidth: Dp = 10.dp,
    private val earHeight: Dp = 10.dp,
    private val topRightRadius: Dp = 26.dp,
    private val bottomLeftRadius: Dp = 13.dp,
    private val earTipRadius: Dp = 2.dp,
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density,
    ): Outline = with(density) {
        Outline.Generic(
            buildScheduleEarButtonPath(
                size = size,
                earWidth = earWidth.toPx(),
                earHeight = earHeight.toPx(),
                topRightRadius = topRightRadius.toPx(),
                bottomLeftRadius = bottomLeftRadius.toPx(),
                earTipRadius = earTipRadius.toPx(),
            ),
        )
    }
}

fun Modifier.opaqueGlassNotchedCard(
    topLeftRadius: Dp = 28.dp,
    bottomRadius: Dp = 28.dp,
    notchWidth: Dp = 122.dp,
    notchHeight: Dp = 46.dp,
    shoulderRadius: Dp = 18.dp,
    filletRadius: Dp = 20.dp,
): Modifier = this.drawWithCache {
    val fillBrush = Brush.verticalGradient(listOf(KenjiColors.SurfaceCardTop, KenjiColors.SurfaceCard))
    val strokeWidthPx = 0.75.dp.toPx()
    val rimBrush = Brush.verticalGradient(
        colorStops = arrayOf(
            0f to KenjiColors.HairlineTop,
            0.28f to Color.Transparent,
        ),
        startY = 0f,
        endY = size.height.coerceAtLeast(1f),
    )
    val path = buildNotchedTopRightPath(
        size = size,
        topLeftRadius = topLeftRadius.toPx(),
        bottomRadius = bottomRadius.toPx(),
        notchWidth = notchWidth.toPx(),
        notchHeight = notchHeight.toPx(),
        shoulderRadius = shoulderRadius.toPx(),
        filletRadius = filletRadius.toPx(),
    )
    val stroke = Stroke(width = strokeWidthPx)
    onDrawBehind {
        drawPath(path = path, brush = fillBrush)
        drawPath(path = path, brush = rimBrush, style = stroke)
    }
}

fun Modifier.opaqueGlassAsymmetricCard(
    topStart: Dp,
    topEnd: Dp,
    bottomEnd: Dp,
    bottomStart: Dp,
): Modifier = this.drawWithCache {
    val fillBrush = Brush.verticalGradient(listOf(KenjiColors.SurfaceCardTop, KenjiColors.SurfaceCard))
    val strokeWidthPx = 0.75.dp.toPx()
    val halfStroke = strokeWidthPx / 2f
    val rimBrush = Brush.verticalGradient(
        colorStops = arrayOf(
            0f to KenjiColors.HairlineTop,
            0.28f to Color.Transparent,
        ),
        startY = 0f,
        endY = size.height.coerceAtLeast(1f),
    )
    val tl = topStart.toPx()
    val tr = topEnd.toPx()
    val br = bottomEnd.toPx()
    val bl = bottomStart.toPx()
    val outerPath = Path().apply {
        addRoundRect(
            RoundRect(
                left = 0f,
                top = 0f,
                right = size.width,
                bottom = size.height,
                topLeftCornerRadius = CornerRadius(tl, tl),
                topRightCornerRadius = CornerRadius(tr, tr),
                bottomRightCornerRadius = CornerRadius(br, br),
                bottomLeftCornerRadius = CornerRadius(bl, bl),
            ),
        )
    }
    val innerPath = Path().apply {
        addRoundRect(
            RoundRect(
                left = halfStroke,
                top = halfStroke,
                right = (size.width - halfStroke).coerceAtLeast(halfStroke),
                bottom = (size.height - halfStroke).coerceAtLeast(halfStroke),
                topLeftCornerRadius = CornerRadius((tl - halfStroke).coerceAtLeast(0f), (tl - halfStroke).coerceAtLeast(0f)),
                topRightCornerRadius = CornerRadius((tr - halfStroke).coerceAtLeast(0f), (tr - halfStroke).coerceAtLeast(0f)),
                bottomRightCornerRadius = CornerRadius((br - halfStroke).coerceAtLeast(0f), (br - halfStroke).coerceAtLeast(0f)),
                bottomLeftCornerRadius = CornerRadius((bl - halfStroke).coerceAtLeast(0f), (bl - halfStroke).coerceAtLeast(0f)),
            ),
        )
    }
    val stroke = Stroke(width = strokeWidthPx)
    onDrawBehind {
        drawPath(path = outerPath, brush = fillBrush)
        drawPath(path = innerPath, brush = rimBrush, style = stroke)
    }
}

fun Modifier.opaqueGlassCard(
    cornerRadius: Dp = 22.dp,
    isDanger: Boolean = false,
): Modifier = this.drawWithCache {
    val cr = CornerRadius(cornerRadius.toPx(), cornerRadius.toPx())
    val fillBrush = if (isDanger) {
        Brush.verticalGradient(listOf(KenjiColors.DangerSurface, KenjiColors.DangerSurface))
    } else {
        Brush.verticalGradient(listOf(KenjiColors.SurfaceCardTop, KenjiColors.SurfaceCard))
    }
    val strokeWidthPx = 0.75.dp.toPx()
    val halfStroke = strokeWidthPx / 2f
    val specularColor = if (isDanger) KenjiColors.DangerRim else KenjiColors.HairlineTop
    val rimBrush = Brush.verticalGradient(
        colorStops = arrayOf(
            0f to specularColor,
            0.28f to Color.Transparent,
        ),
        startY = 0f,
        endY = size.height.coerceAtLeast(1f),
    )
    val innerW = (size.width - strokeWidthPx).coerceAtLeast(0f)
    val innerH = (size.height - strokeWidthPx).coerceAtLeast(0f)
    val innerCr = CornerRadius(
        (cr.x - halfStroke).coerceAtLeast(0f),
        (cr.y - halfStroke).coerceAtLeast(0f),
    )
    onDrawBehind {
        drawRoundRect(
            brush = fillBrush,
            cornerRadius = cr,
        )
        drawRoundRect(
            brush = rimBrush,
            topLeft = Offset(halfStroke, halfStroke),
            size = Size(innerW, innerH),
            cornerRadius = innerCr,
            style = Stroke(width = strokeWidthPx),
        )
    }
}

fun Modifier.liquidPress(
    enabled: Boolean = true,
    onClick: () -> Unit,
): Modifier = this then LiquidPressElement(enabled = enabled, onClick = onClick)

private data class LiquidPressElement(
    val enabled: Boolean,
    val onClick: () -> Unit,
) : ModifierNodeElement<LiquidPressNode>() {
    override fun create(): LiquidPressNode = LiquidPressNode(enabled = enabled, onClick = onClick)

    override fun update(node: LiquidPressNode) {
        node.update(enabled = enabled, onClick = onClick)
    }

    override fun InspectorInfo.inspectableProperties() {
        name = "liquidPress"
        properties["enabled"] = enabled
    }
}

private class LiquidPressNode(
    var enabled: Boolean,
    var onClick: () -> Unit,
) : DelegatingNode(),
    DrawModifierNode,
    CompositionLocalConsumerModifierNode,
    SemanticsModifierNode {

    private val scaleAnim = Animatable(1f)
    private val overlayAnim = Animatable(0f)

    init {
        delegate(
            SuspendingPointerInputModifierNode {
                detectTapGestures(
                    onPress = {
                        if (!enabled) return@detectTapGestures
                        val pressScale = coroutineScope.launch {
                            scaleAnim.animateTo(0.965f, KenjiMotion.PressSpring) { invalidateDraw() }
                        }
                        val pressOverlay = coroutineScope.launch {
                            overlayAnim.animateTo(0.05f, KenjiMotion.PressSpring) { invalidateDraw() }
                        }
                        tryAwaitRelease()
                        pressScale.cancel()
                        pressOverlay.cancel()
                        coroutineScope.launch {
                            scaleAnim.animateTo(1f, KenjiMotion.PressSpring) { invalidateDraw() }
                        }
                        coroutineScope.launch {
                            overlayAnim.animateTo(0f, KenjiMotion.PressSpring) { invalidateDraw() }
                        }
                    },
                    onTap = {
                        if (!enabled) return@detectTapGestures
                        currentValueOf(LocalHapticFeedback)
                            .performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onClick()
                    },
                )
            },
        )
    }

    fun update(enabled: Boolean, onClick: () -> Unit) {
        this.enabled = enabled
        this.onClick = onClick
    }

    override fun ContentDrawScope.draw() {
        val scaleValue = scaleAnim.value
        if (scaleValue != 1f) {
            scale(scaleX = scaleValue, scaleY = scaleValue, pivot = center) {
                this@draw.drawContent()
            }
        } else {
            drawContent()
        }
        val alpha = overlayAnim.value
        if (alpha > 0.001f) {
            drawRect(Color.White.copy(alpha = alpha))
        }
    }

    override fun SemanticsPropertyReceiver.applySemantics() {
        if (enabled) {
            onClick {
                this@LiquidPressNode.onClick()
                true
            }
        }
    }
}

@Composable
fun KenjiInsetGroup(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    isDanger: Boolean = false,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = modifier.opaqueGlassCard(cornerRadius = cornerRadius, isDanger = isDanger),
        content = content,
    )
}

@Composable
fun KenjiHairlineDivider(
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = 16.dp)
            .height(0.5.dp)
            .background(KenjiColors.HairlineSubtle),
    )
}

@Composable
fun <T> KenjiSegmentedControl(
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    accentColor: (T) -> Color = { KenjiColors.Primary },
    modifier: Modifier = Modifier,
) {
    if (options.isEmpty()) return
    val haptics = LocalHapticFeedback.current
    val selectedIndex = options.indexOf(selected).coerceAtLeast(0)
    val density = LocalDensity.current

    BoxWithConstraints(
        modifier = modifier
            .height(36.dp)
            .background(KenjiColors.SurfaceInset, RoundedCornerShape(14.dp))
            .padding(3.dp),
    ) {
        val segmentWidthDp = maxWidth / options.size
        val segmentWidthPx = with(density) { segmentWidthDp.toPx() }
        val thumbOffsetPx by animateFloatAsState(
            targetValue = selectedIndex * segmentWidthPx,
            animationSpec = KenjiMotion.PillSpring,
            label = "segment_thumb_offset",
        )

        Box(
            modifier = Modifier
                .width(segmentWidthDp)
                .height(30.dp)
                .graphicsLayer {
                    translationX = thumbOffsetPx
                }
                .drawWithCache {
                    val cr = CornerRadius(11.dp.toPx(), 11.dp.toPx())
                    val strokePx = 0.75.dp.toPx()
                    val half = strokePx / 2f
                    val rim = Brush.verticalGradient(
                        0f to KenjiColors.HairlineTop,
                        0.45f to Color.Transparent,
                    )
                    onDrawBehind {
                        drawRoundRect(
                            color = KenjiColors.SurfaceElevated,
                            cornerRadius = cr,
                        )
                        drawRoundRect(
                            brush = rim,
                            topLeft = Offset(half, half),
                            size = Size((size.width - strokePx).coerceAtLeast(0f), (size.height - strokePx).coerceAtLeast(0f)),
                            cornerRadius = CornerRadius((cr.x - half).coerceAtLeast(0f), (cr.y - half).coerceAtLeast(0f)),
                            style = Stroke(width = strokePx),
                        )
                    }
                },
        )

        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            options.forEach { option ->
                val isSelected = option == selected
                val textColor by animateColorAsState(
                    targetValue = if (isSelected) accentColor(option) else KenjiColors.Secondary,
                    animationSpec = spring(dampingRatio = 1.0f, stiffness = 158f),
                    label = "segment_text_color",
                )
                val interactionSource = remember { MutableInteractionSource() }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null,
                        ) {
                            if (!isSelected) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelect(option)
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = label(option),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = textColor,
                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium,
                        ),
                    )
                }
            }
        }
    }
}

@Stable
class NoteEditorRequest(
    val label: String,
    val placeholder: String,
    val initialValue: String,
    val singleLine: Boolean,
    val isMono: Boolean,
    val onValueChange: (String) -> Unit,
)

@Stable
class NoteEditorPortalState {
    var activeRequest by mutableStateOf<NoteEditorRequest?>(null)
        internal set
    var blurProgress by mutableFloatStateOf(0f)
        internal set

    fun open(
        label: String,
        placeholder: String,
        initialValue: String,
        singleLine: Boolean = false,
        isMono: Boolean = false,
        onValueChange: (String) -> Unit,
    ) {
        activeRequest = NoteEditorRequest(
            label = label,
            placeholder = placeholder,
            initialValue = initialValue,
            singleLine = singleLine,
            isMono = isMono,
            onValueChange = onValueChange,
        )
    }

    fun close() {
        activeRequest = null
    }
}

val LocalNoteEditorPortal = staticCompositionLocalOf<NoteEditorPortalState?> { null }

@Composable
fun rememberNoteEditorPortalState(): NoteEditorPortalState = remember { NoteEditorPortalState() }

@Composable
fun KenjiNoteEditorHost(
    portal: NoteEditorPortalState,
    modifier: Modifier = Modifier,
) {
    val active = portal.activeRequest
    val visible = active != null
    var lastRequest by remember { mutableStateOf<NoteEditorRequest?>(null) }
    if (active != null) {
        lastRequest = active
    }

    val progress = remember { Animatable(0f) }
    val isOverlayActive by remember {
        derivedStateOf { visible || progress.value > 0.002f }
    }

    LaunchedEffect(progress) {
        snapshotFlow { progress.value.coerceIn(0f, 1f) }
            .collectLatest { p ->
                portal.blurProgress = p
            }
    }

    val keyboard = LocalSoftwareKeyboardController.current
    LaunchedEffect(visible) {
        if (!visible) {
            keyboard?.hide()
        }
        progress.animateTo(
            targetValue = if (visible) 1f else 0f,
            animationSpec = if (visible) KenjiMotion.JellySpring else KenjiMotion.SheetSpring,
        )
        if (!visible) {
            lastRequest = null
        }
    }

    DisposableEffect(Unit) {
        onDispose {
            portal.blurProgress = 0f
        }
    }

    BackHandler(enabled = visible) {
        portal.close()
    }

    val req = lastRequest
    if (isOverlayActive && req != null) {
        val focusRequester = remember { FocusRequester() }
        var tfv by remember(req) {
            mutableStateOf(
                TextFieldValue(
                    text = req.initialValue,
                    selection = TextRange(req.initialValue.length),
                ),
            )
        }

        LaunchedEffect(req) {
            focusRequester.requestFocus()
            keyboard?.show()
        }

        val dismissInteraction = remember { MutableInteractionSource() }
        Box(
            modifier = modifier
                .fillMaxSize()
                .drawBehind {
                    val p = progress.value.coerceIn(0f, 1f)
                    if (p > 0.001f) {
                        drawRect(KenjiColors.Backdrop.copy(alpha = 0.62f * p))
                    }
                }
                .clickable(
                    interactionSource = dismissInteraction,
                    indication = null,
                ) {
                    portal.close()
                }
                .imePadding()
                .padding(horizontal = 20.dp),
            contentAlignment = Alignment.Center,
        ) {
            val cardShape = RoundedCornerShape(24.dp)
            val cardInteraction = remember { MutableInteractionSource() }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .graphicsLayer {
                        val p = progress.value.coerceIn(0f, 1f)
                        val s = 0.90f + 0.10f * p
                        scaleX = s
                        scaleY = s
                        alpha = p
                        translationY = (1f - p) * 24.dp.toPx()
                    }
                    .clip(cardShape)
                    .background(KenjiColors.SurfaceElevated)
                    .border(1.dp, KenjiColors.HairlineTop, cardShape)
                    .clickable(
                        interactionSource = cardInteraction,
                        indication = null,
                    ) {}
                    .padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = req.label.ifBlank { "NOTE" }.uppercase(),
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = KenjiColors.Secondary,
                            letterSpacing = 0.8.sp,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(modifier = Modifier.width(12.dp))
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(14.dp))
                            .background(KenjiColors.Sage)
                            .liquidPress { portal.close() }
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "Done",
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = KenjiColors.OnPrimary,
                                fontWeight = FontWeight.SemiBold,
                            ),
                        )
                    }
                }

                val textStyle: TextStyle = if (req.isMono) {
                    KenjiTypographyMono.copy(
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                        color = KenjiColors.Primary,
                    )
                } else {
                    MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 15.sp,
                        lineHeight = 22.sp,
                        color = KenjiColors.Primary,
                    )
                }
                val inputShape = RoundedCornerShape(16.dp)
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = if (req.singleLine) 52.dp else 128.dp, max = 240.dp)
                        .clip(inputShape)
                        .background(KenjiColors.SurfaceInset)
                        .border(1.dp, KenjiColors.SageRim.copy(alpha = 0.7f), inputShape)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    contentAlignment = Alignment.TopStart,
                ) {
                    if (tfv.text.isEmpty() && req.placeholder.isNotEmpty()) {
                        Text(
                            text = req.placeholder,
                            style = textStyle.copy(color = KenjiColors.Muted),
                            maxLines = if (req.singleLine) 1 else Int.MAX_VALUE,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    BasicTextField(
                        value = tfv,
                        onValueChange = { next ->
                            tfv = next
                            req.onValueChange(next.text)
                        },
                        singleLine = req.singleLine,
                        textStyle = textStyle,
                        cursorBrush = SolidColor(KenjiColors.Sage),
                        modifier = Modifier
                            .fillMaxWidth()
                            .focusRequester(focusRequester),
                    )
                }
            }
        }
    }
}

@Composable
fun KenjiNotePopupField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String = "",
    singleLine: Boolean = false,
    isMono: Boolean = false,
    modifier: Modifier = Modifier,
) {
    KenjiTonalField(
        value = value,
        onValueChange = onValueChange,
        label = label,
        placeholder = placeholder,
        singleLine = singleLine,
        isMono = isMono,
        openInPopup = true,
        modifier = modifier,
    )
}

@Composable
fun KenjiTonalField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String = "",
    singleLine: Boolean = true,
    isMono: Boolean = false,
    keyboardOptions: KeyboardOptions = KeyboardOptions.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default,
    openInPopup: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val notePortal = LocalNoteEditorPortal.current
    val usePopup = openInPopup && notePortal != null
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        if (label.isNotEmpty()) {
            Text(
                text = label.uppercase(),
                style = MaterialTheme.typography.labelSmall.copy(
                    color = KenjiColors.Muted,
                    letterSpacing = 0.6.sp,
                ),
            )
        }
        val textStyle: TextStyle = if (isMono) {
            KenjiTypographyMono.copy(
                fontSize = 14.sp,
                lineHeight = 20.sp,
                color = KenjiColors.Primary,
            )
        } else {
            MaterialTheme.typography.bodyMedium.copy(
                color = KenjiColors.Primary,
            )
        }
        val fieldShape = RoundedCornerShape(14.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(fieldShape)
                .background(KenjiColors.SurfaceInset)
                .then(
                    if (usePopup) {
                        Modifier.liquidPress {
                            notePortal?.open(
                                label = label,
                                placeholder = placeholder,
                                initialValue = value,
                                singleLine = singleLine,
                                isMono = isMono,
                                onValueChange = onValueChange,
                            )
                        }
                    } else {
                        Modifier
                    },
                )
                .padding(horizontal = 14.dp, vertical = 12.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            if (usePopup) {
                Text(
                    text = value.ifEmpty { placeholder },
                    style = textStyle.copy(
                        color = if (value.isEmpty()) KenjiColors.Muted else KenjiColors.Primary,
                    ),
                    maxLines = if (singleLine) 1 else 3,
                    overflow = TextOverflow.Ellipsis,
                )
            } else {
                if (value.isEmpty() && placeholder.isNotEmpty()) {
                    Text(
                        text = placeholder,
                        style = textStyle.copy(color = KenjiColors.Muted),
                        maxLines = if (singleLine) 1 else Int.MAX_VALUE,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                BasicTextField(
                    value = value,
                    onValueChange = onValueChange,
                    singleLine = singleLine,
                    textStyle = textStyle,
                    cursorBrush = SolidColor(KenjiColors.Primary),
                    keyboardOptions = keyboardOptions,
                    keyboardActions = keyboardActions,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
fun KenjiCapsuleButton(
    text: String,
    onClick: () -> Unit,
    isPrimary: Boolean = true,
    enabled: Boolean = true,
    containerColor: Color? = null,
    contentColor: Color? = null,
    modifier: Modifier = Modifier,
) {
    val bgColor = when {
        !enabled -> KenjiColors.SurfaceCard
        containerColor != null -> containerColor
        isPrimary -> KenjiColors.Primary
        else -> KenjiColors.SurfaceElevated
    }
    val textColor = when {
        !enabled -> KenjiColors.Muted
        contentColor != null -> contentColor
        isPrimary -> KenjiColors.OnPrimary
        else -> KenjiColors.Primary
    }
    Box(
        modifier = modifier
            .height(52.dp)
            .liquidPress(enabled = enabled, onClick = onClick)
            .background(bgColor, RoundedCornerShape(26.dp))
            .then(
                if (!isPrimary && enabled) {
                    Modifier.border(1.dp, KenjiColors.HairlineTop, RoundedCornerShape(26.dp))
                } else {
                    Modifier
                }
            )
            .padding(horizontal = 20.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            style = MaterialTheme.typography.bodyMedium.copy(
                color = textColor,
                fontWeight = FontWeight.SemiBold,
            ),
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
class RubberBandOverscrollEffect(
    private val scope: CoroutineScope,
    private val maxPullPx: Float = 260f,
) : OverscrollEffect {
    private val overscrollY = Animatable(0f)

    override val isInProgress: Boolean
        get() = abs(overscrollY.value) > 0.5f

    override val effectModifier: Modifier = Modifier.graphicsLayer {
        translationY = overscrollY.value
    }

    override fun applyToScroll(
        delta: Offset,
        source: NestedScrollSource,
        performScroll: (Offset) -> Offset,
    ): Offset {
        val current = overscrollY.value
        var remainingDelta = delta
        var consumedByOverscroll = 0f

        if (abs(current) > 0.5f && delta.y != 0f && (current > 0f) != (delta.y > 0f)) {
            val next = if (abs(delta.y) >= abs(current)) 0f else current + delta.y
            consumedByOverscroll = next - current
            remainingDelta = Offset(delta.x, delta.y - consumedByOverscroll)
            scope.launch { overscrollY.snapTo(next) }
        }

        val consumedByContent = performScroll(remainingDelta)
        val unconsumedY = remainingDelta.y - consumedByContent.y

        if (abs(unconsumedY) > 0.5f && source == NestedScrollSource.UserInput) {
            val currentVal = overscrollY.value
            val damping = 0.32f / (1f + abs(currentVal) / maxPullPx)
            val next = (currentVal + unconsumedY * damping).coerceIn(-maxPullPx, maxPullPx)
            scope.launch { overscrollY.snapTo(next) }
        }

        return Offset(consumedByContent.x, delta.y)
    }

    override suspend fun applyToFling(
        velocity: Velocity,
        performFling: suspend (Velocity) -> Velocity,
    ) {
        val remaining = performFling(velocity)
        if (abs(overscrollY.value) > 0.5f || abs(remaining.y) > 0f) {
            overscrollY.animateTo(
                targetValue = 0f,
                animationSpec = KenjiMotion.SmoothSpring,
                initialVelocity = remaining.y * 0.25f,
            )
        }
    }
}

@Composable
fun rememberRubberBandOverscrollEffect(): RubberBandOverscrollEffect {
    val scope = rememberCoroutineScope()
    return remember(scope) { RubberBandOverscrollEffect(scope) }
}

@Composable
fun KenjiSheetOverlay(
    visible: Boolean,
    onDismiss: () -> Unit,
    onProgressChange: (Float) -> Unit = {},
    topRightAction: (@Composable BoxScope.() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val portal = LocalSheetPortal.current
    if (portal == null) {
        KenjiSheetOverlayContent(
            visible = visible,
            onDismiss = onDismiss,
            onProgressChange = onProgressChange,
            topRightAction = topRightAction,
            content = content,
        )
        return
    }

    val entryKey = remember { Any() }
    val currentOnDismiss by rememberUpdatedState(onDismiss)
    val currentOnProgressChange by rememberUpdatedState(onProgressChange)
    val currentTopRightAction by rememberUpdatedState(topRightAction)
    val currentContent by rememberUpdatedState(content)
    val hasTopRightAction = topRightAction != null

    val entry = remember(entryKey) {
        SheetPortalState.Entry(
            visible = visible,
            onDismiss = { currentOnDismiss() },
            onProgressChange = { p -> currentOnProgressChange(p) },
            topRightAction = if (hasTopRightAction) { { currentTopRightAction?.invoke(this) } } else null,
            content = { currentContent() },
        )
    }

    SideEffect {
        entry.topRightAction = if (hasTopRightAction) { { currentTopRightAction?.invoke(this) } } else null
    }

    LaunchedEffect(visible) {
        entry.visible = visible
    }

    DisposableEffect(portal, entryKey) {
        portal.register(entryKey, entry)
        onDispose {
            portal.remove(entryKey)
        }
    }
}

@Composable
fun <T> KenjiDropdown(
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    var triggerWidthPx by remember { mutableIntStateOf(0) }
    var triggerHeightPx by remember { mutableIntStateOf(0) }
    val gapPx = with(density) { 4.dp.roundToPx() }
    val dropdownWidthDp = with(density) { triggerWidthPx.toDp() }

    Box(modifier = modifier) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .onSizeChanged {
                    triggerWidthPx = it.width
                    triggerHeightPx = it.height
                }
                .clip(RoundedCornerShape(14.dp))
                .background(KenjiColors.SurfaceInset)
                .border(1.dp, KenjiColors.HairlineSubtle, RoundedCornerShape(14.dp))
                .clickable { onExpandedChange(!expanded) }
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = label(selected),
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = KenjiColors.Primary,
                    fontWeight = FontWeight.Medium,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Text(
                text = "▾",
                style = MaterialTheme.typography.bodyMedium.copy(color = KenjiColors.Secondary),
            )
        }

        if (expanded) {
            Popup(
                alignment = Alignment.TopStart,
                offset = IntOffset(0, triggerHeightPx + gapPx),
                properties = PopupProperties(focusable = true),
                onDismissRequest = { onExpandedChange(false) },
            ) {
                val visibleState = remember {
                    MutableTransitionState(false).apply { targetState = true }
                }
                AnimatedVisibility(
                    visibleState = visibleState,
                    enter = fadeIn(tween(150)) + expandVertically(
                        animationSpec = spring(dampingRatio = 0.88f, stiffness = 280f),
                        expandFrom = Alignment.Top,
                    ),
                    exit = fadeOut(tween(120)) + shrinkVertically(
                        animationSpec = spring(dampingRatio = 0.88f, stiffness = 280f),
                        shrinkTowards = Alignment.Top,
                    ),
                ) {
                    Column(
                        modifier = Modifier
                            .then(if (triggerWidthPx > 0) Modifier.width(dropdownWidthDp) else Modifier)
                            .graphicsLayer { transformOrigin = TransformOrigin(0.5f, 0f) }
                            .shadow(8.dp, RoundedCornerShape(16.dp))
                            .clip(RoundedCornerShape(16.dp))
                            .background(KenjiColors.SurfaceElevated)
                            .border(1.dp, KenjiColors.HairlineTop, RoundedCornerShape(16.dp)),
                    ) {
                        options.forEachIndexed { idx, opt ->
                            val isSelected = opt == selected
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 48.dp)
                                    .background(if (isSelected) KenjiColors.SageSurface else Color.Transparent)
                                    .clickable {
                                        onSelect(opt)
                                        onExpandedChange(false)
                                    }
                                    .padding(horizontal = 14.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = label(opt),
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        color = if (isSelected) KenjiColors.Sage else KenjiColors.Primary,
                                        fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                    ),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f),
                                )
                                if (isSelected) {
                                    Icon(
                                        imageVector = Lucide.Check,
                                        contentDescription = "Selected",
                                        tint = KenjiColors.Sage,
                                        modifier = Modifier.size(15.dp),
                                    )
                                }
                            }
                            if (idx < options.lastIndex) {
                                KenjiHairlineDivider()
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun KenjiSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val trackColor by animateColorAsState(
        targetValue = if (checked) KenjiColors.SageSurface else KenjiColors.SurfaceInset,
        animationSpec = spring(dampingRatio = 1.00f, stiffness = 158f),
        label = "switch_track",
    )
    val rimColor by animateColorAsState(
        targetValue = if (checked) KenjiColors.SageRim else KenjiColors.HairlineSubtle,
        animationSpec = spring(dampingRatio = 1.00f, stiffness = 158f),
        label = "switch_rim",
    )
    val thumbColor by animateColorAsState(
        targetValue = if (checked) KenjiColors.Sage else KenjiColors.Muted,
        animationSpec = spring(dampingRatio = 1.00f, stiffness = 158f),
        label = "switch_thumb",
    )
    val travelPx = with(density) { 18.dp.toPx() }
    val thumbOffset by animateFloatAsState(
        targetValue = if (checked) travelPx else 0f,
        animationSpec = KenjiMotion.PillSpring,
        label = "switch_offset",
    )

    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(width = 44.dp, height = 26.dp)
                .clip(CircleShape)
                .background(trackColor)
                .border(1.dp, rimColor, CircleShape)
                .padding(3.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .graphicsLayer { translationX = thumbOffset }
                    .clip(CircleShape)
                    .background(thumbColor),
            )
        }
    }
}

@Composable
private fun KenjiSheetOverlayContent(
    visible: Boolean,
    onDismiss: () -> Unit,
    onProgressChange: (Float) -> Unit = {},
    topRightAction: (@Composable BoxScope.() -> Unit)? = null,
    content: @Composable () -> Unit,
) {
    val progress = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val shellUpdater = LocalSheetProgressUpdater.current
    var sheetHeightPx by remember { mutableFloatStateOf(900f) }
    var dismissVelocity by remember { mutableFloatStateOf(0f) }
    val isSheetActive by remember {
        derivedStateOf { visible || progress.value > 0.002f }
    }

    LaunchedEffect(progress) {
        snapshotFlow { progress.value.coerceIn(0f, 1f) }
            .collectLatest { p ->
                onProgressChange(p)
                shellUpdater(p)
            }
    }

    LaunchedEffect(visible) {
        val initialVel = if (!visible) {
            dismissVelocity.also { dismissVelocity = 0f }
        } else {
            dismissVelocity = 0f
            0f
        }
        progress.animateTo(
            targetValue = if (visible) 1f else 0f,
            animationSpec = KenjiMotion.SheetSpring,
            initialVelocity = initialVel,
        )
    }

    DisposableEffect(Unit) {
        onDispose {
            onProgressChange(0f)
            shellUpdater(0f)
        }
    }

    BackHandler(enabled = visible) {
        onDismiss()
    }

    if (isSheetActive) {
        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.BottomCenter,
        ) {
            val scrimInteraction = remember { MutableInteractionSource() }
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawBehind {
                        val p = progress.value.coerceIn(0f, 1f)
                        if (p > 0.001f) {
                            drawRect(KenjiColors.Backdrop.copy(alpha = 0.58f * p))
                        }
                    }
                    .clickable(
                        interactionSource = scrimInteraction,
                        indication = null,
                    ) {
                        onDismiss()
                    },
            )

            val dragState = rememberDraggableState { deltaY ->
                val height = sheetHeightPx.coerceAtLeast(300f)
                val next = (progress.value - deltaY / height).coerceIn(0f, 1f)
                scope.launch { progress.snapTo(next) }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .onSizeChanged {
                        if (it.height > 0) {
                            sheetHeightPx = it.height.toFloat()
                        }
                    }
                    .graphicsLayer {
                        val p = progress.value.coerceIn(0f, 1f)
                        translationY = (1f - p) * sheetHeightPx
                        alpha = (p * 4f).coerceIn(0f, 1f)
                    }
                    .draggable(
                        state = dragState,
                        orientation = Orientation.Vertical,
                        onDragStopped = { velocity ->
                            val height = sheetHeightPx.coerceAtLeast(300f)
                            val normalizedVelocity = (-velocity / height).coerceIn(-8f, 8f)
                            if (progress.value < 0.68f || velocity > 900f) {
                                dismissVelocity = normalizedVelocity
                                onDismiss()
                            } else {
                                scope.launch {
                                    progress.animateTo(
                                        targetValue = 1f,
                                        animationSpec = KenjiMotion.SheetSpring,
                                        initialVelocity = normalizedVelocity,
                                    )
                                }
                            }
                        },
                    ),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .drawWithCache {
                            val r = 28.dp.toPx()
                            val strokePx = 0.75.dp.toPx()
                            val half = strokePx / 2f
                            val rimBrush = Brush.verticalGradient(
                                0f to KenjiColors.HairlineTop,
                                0.18f to Color.Transparent,
                            )
                            val stroke = Stroke(width = strokePx)
                            if (topRightAction != null) {
                                val notchedPath = buildNotchedTopRightPath(
                                    size = size,
                                    topLeftRadius = r,
                                    bottomRadius = 0f,
                                    notchWidth = 68.dp.toPx(),
                                    notchHeight = 60.dp.toPx(),
                                    shoulderRadius = 20.dp.toPx(),
                                    filletRadius = 24.dp.toPx(),
                                )
                                onDrawBehind {
                                    drawPath(path = notchedPath, color = KenjiColors.SurfaceElevated)
                                    drawPath(path = notchedPath, brush = rimBrush, style = stroke)
                                }
                            } else {
                                val innerSize = Size((size.width - strokePx).coerceAtLeast(0f), size.height + r)
                                val outerSize = Size(size.width, size.height + r)
                                val outerCr = CornerRadius(r, r)
                                val innerCr = CornerRadius((r - half).coerceAtLeast(0f), (r - half).coerceAtLeast(0f))
                                val topLeft = Offset(half, half)
                                onDrawBehind {
                                    drawRoundRect(
                                        color = KenjiColors.SurfaceElevated,
                                        size = outerSize,
                                        cornerRadius = outerCr,
                                    )
                                    drawRoundRect(
                                        brush = rimBrush,
                                        topLeft = topLeft,
                                        size = innerSize,
                                        cornerRadius = innerCr,
                                        style = stroke,
                                    )
                                }
                            }
                        }
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) {}
                        .navigationBarsPadding()
                        .imePadding(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Spacer(modifier = Modifier.height(10.dp))
                    Box(
                        modifier = Modifier
                            .width(36.dp)
                            .height(4.dp)
                            .background(KenjiColors.HairlineTop, CircleShape),
                    )
                    Spacer(modifier = Modifier.height(8.dp))
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .animateContentSize(animationSpec = KenjiMotion.SmoothSizeSpring),
                    ) {
                        content()
                    }
                }

                if (topRightAction != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(top = 6.dp, end = 10.dp),
                        content = topRightAction,
                    )
                }
            }
        }
    }
}

// -----------------------------------------------------------------------------
// Backward-compatible v1 components (kept during screen overhaul)
// -----------------------------------------------------------------------------

enum class LiquidButtonStyle {
    PRIMARY,
    SECONDARY,
    DANGER,
}

@Composable
fun LiquidCard(
    modifier: Modifier = Modifier,
    cornerRadius: Dp = 22.dp,
    isHighlighted: Boolean = false,
    isAlert: Boolean = false,
    onClick: (() -> Unit)? = null,
    enabled: Boolean = true,
    contentPadding: PaddingValues = PaddingValues(16.dp),
    content: @Composable ColumnScope.() -> Unit,
) {
    val pressMod = if (onClick != null) {
        Modifier.liquidPress(enabled = enabled, onClick = onClick)
    } else {
        Modifier
    }
    Column(
        modifier = modifier
            .then(pressMod)
            .opaqueGlassCard(cornerRadius = cornerRadius, isDanger = isAlert)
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
    cornerRadius: Dp = 26.dp,
    minHeight: Dp = 48.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
    content: @Composable RowScope.() -> Unit,
) {
    val bgColor = when {
        !enabled -> KenjiColors.SurfaceCard
        style == LiquidButtonStyle.PRIMARY -> KenjiColors.Primary
        style == LiquidButtonStyle.DANGER -> KenjiColors.DangerSurface
        else -> KenjiColors.SurfaceElevated
    }
    val contentColor = when {
        !enabled -> KenjiColors.Muted
        style == LiquidButtonStyle.PRIMARY -> KenjiColors.OnPrimary
        style == LiquidButtonStyle.DANGER -> KenjiColors.Danger
        else -> KenjiColors.Primary
    }
    Box(
        modifier = modifier
            .heightIn(min = minHeight)
            .liquidPress(enabled = enabled, onClick = onClick)
            .background(bgColor, RoundedCornerShape(cornerRadius))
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
    minHeight: Dp = 40.dp,
    cornerRadius: Dp = 12.dp,
    contentPadding: PaddingValues = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
    content: @Composable RowScope.() -> Unit,
) {
    val bgColor = when {
        selected && isAlert -> KenjiColors.Danger
        selected -> KenjiColors.Primary
        else -> KenjiColors.SurfaceInset
    }
    val contentColor = when {
        selected -> KenjiColors.OnPrimary
        isEmphasized -> KenjiColors.Primary
        else -> KenjiColors.Secondary
    }
    Box(
        modifier = modifier
            .heightIn(min = minHeight)
            .liquidPress(onClick = onClick)
            .background(bgColor, RoundedCornerShape(cornerRadius))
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
