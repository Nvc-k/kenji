package com.kenji.app.ui.today

import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import kotlin.math.roundToInt
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.zIndex
import com.composables.icons.lucide.Calendar
import com.composables.icons.lucide.CalendarClock
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.ChevronDown
import com.composables.icons.lucide.ChevronLeft
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Circle
import com.composables.icons.lucide.Clock
import com.composables.icons.lucide.Flame
import com.composables.icons.lucide.GripVertical
import com.composables.icons.lucide.History
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Minus
import com.composables.icons.lucide.Moon
import com.composables.icons.lucide.Play
import com.composables.icons.lucide.Plus
import com.composables.icons.lucide.Shield
import com.composables.icons.lucide.Square
import com.composables.icons.lucide.Trash2
import com.composables.icons.lucide.X
import com.composables.icons.lucide.Zap
import com.kenji.app.data.anki.AnkiContentProviderReader
import com.kenji.app.data.anki.AnkiDeckMapper
import com.kenji.app.data.anki.AnkiDeckStatus
import com.kenji.app.data.anki.AnkiReadResult
import com.kenji.app.data.anki.AnkiUnavailableReason
import com.kenji.app.data.local.entity.ScheduleBlockEntity
import com.kenji.app.ui.KenjiCapsuleButton
import com.kenji.app.data.local.entity.StudySessionEntity
import com.kenji.app.ui.KenjiColors
import com.kenji.app.ui.KenjiDropdown
import com.kenji.app.ui.KenjiFormatters
import com.kenji.app.ui.KenjiHairlineDivider
import com.kenji.app.ui.KenjiInsetGroup
import com.kenji.app.ui.KenjiMotion
import com.kenji.app.ui.KenjiSegmentedControl
import com.kenji.app.ui.KenjiSerif
import com.kenji.app.ui.KenjiSheetOverlay
import com.kenji.app.ui.KenjiSwitch
import com.kenji.domain.engine.AdaptiveBacklogSummary
import com.kenji.app.ui.KenjiTabular
import com.kenji.app.ui.KenjiTabularCounter
import com.kenji.app.ui.KenjiTonalField
import com.kenji.app.ui.LiquidButton
import com.kenji.app.ui.LiquidButtonStyle
import com.kenji.app.ui.LiquidChip
import com.kenji.app.ui.ScheduleEarButtonShape
import com.kenji.app.ui.liquidPress
import com.kenji.app.ui.opaqueGlassAsymmetricCard
import com.kenji.app.ui.opaqueGlassCard
import com.kenji.app.ui.opaqueGlassNotchedCard
import com.kenji.app.ui.viewmodel.ActiveDeadlineBanner
import com.kenji.app.ui.viewmodel.TodayUiState
import com.kenji.domain.engine.IstWindow
import com.kenji.domain.engine.StreakDayDot
import com.kenji.domain.engine.StreakDayState
import com.kenji.domain.engine.StreakEvaluation
import com.kenji.domain.engine.StreakStatus
import com.kenji.domain.engine.TodayScheduleBlock
import com.kenji.domain.engine.TodaySchedulePlanner
import com.kenji.domain.model.ChapterId
import com.kenji.domain.model.DayMode
import com.kenji.domain.model.IstDate
import com.kenji.domain.model.LogSource
import com.kenji.domain.model.Pillar
import com.kenji.domain.model.SessionKind
import com.kenji.domain.model.SubjectId
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import java.time.Instant
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

private data class SubjectChipOption(val id: String, val label: String)
private data class PickerOption(
    val key: String,
    val label: String,
    val kind: SessionKind,
    val isWarning: Boolean = false,
)
private enum class TimerTab(val label: String, val pillar: Pillar, val kind: SessionKind, val cycleSec: Int) {
    STUDY("Study", Pillar.CBSE, SessionKind.SOLVE_PEN, 60 * 60),
    LANGUAGE("Language", Pillar.LANGUAGE, SessionKind.IMMERSION, 30 * 60),
    OTHERS("Others", Pillar.OTHER, SessionKind.OTHER, 30 * 60),
}

private val CBSE_SUBJECT_OPTIONS = listOf(
    SubjectChipOption("041", "Math (041)"),
    SubjectChipOption("043", "Chem (043)"),
    SubjectChipOption("042", "Phys (042)"),
    SubjectChipOption("083", "CS (083)"),
    SubjectChipOption("301", "Eng (301)"),
    SubjectChipOption("049", "Paint (049)"),
)

private val CBSE_ACTIVITY_OPTIONS = listOf(
    PickerOption("solve_pen", "Solve (Pen)", SessionKind.SOLVE_PEN),
    PickerOption("solve_no_pen", "Solve (No Pen)", SessionKind.SOLVE_NO_PEN),
    PickerOption("video", "Video", SessionKind.VIDEO, isWarning = true),
    PickerOption("mock", "Mock Exam", SessionKind.MOCK),
    PickerOption("review", "Review", SessionKind.REVIEW),
    PickerOption("concept", "NCERT / Formula", SessionKind.CONCEPT),
    PickerOption("custom", "Custom", SessionKind.CUSTOM),
)

private val LANG_ACTIVITY_OPTIONS = listOf(
    PickerOption("anki", "Anki", SessionKind.ANKI),
    PickerOption("immersion", "Immersion", SessionKind.IMMERSION),
    PickerOption("reading", "Reading", SessionKind.READING),
    PickerOption("output", "Output", SessionKind.OUTPUT),
    PickerOption("custom", "Custom", SessionKind.CUSTOM),
)

private val OTHER_ACTIVITY_OPTIONS = listOf(
    PickerOption("reading", "Reading", SessionKind.READING),
    PickerOption("tooling", "Tooling / Setup", SessionKind.OTHER),
    PickerOption("exercise", "Exercise", SessionKind.OTHER),
    PickerOption("planning", "Planning", SessionKind.OTHER),
    PickerOption("custom", "Custom", SessionKind.CUSTOM),
)

private val MODE_TAG_OPTIONS = listOf(
    DayMode.NORMAL,
    DayMode.CRUNCH,
    DayMode.FLOOR,
    DayMode.REST,
)

@Composable
fun TodayScreen(
    state: TodayUiState,
    onQuickLog: (Pillar, SubjectId?, ChapterId?, SessionKind, Int, Boolean, DayMode, String?, String, String?, Long?, LogSource, Int) -> Unit,
    onConfirmBlock: (TodayScheduleBlock, DayMode, Long?, LogSource, Int) -> Unit,
    onStartTimer: (SessionKind, String?, String?, String, String) -> Unit,
    onStopAndSaveTimer: () -> Unit,
    onDiscardTimer: () -> Unit,
    onLogManualAnki: (String, Int, Int, Int) -> Unit,
    onAcknowledgeDeadline: (String) -> Unit,
    onSaveScheduleBlock: (String?, IstWindow, String, String, Pillar, SessionKind, Int, String) -> Unit,
    onToggleScheduleBlock: (String, Boolean) -> Unit,
    onReorderScheduleBlocks: (List<ScheduleBlockEntity>) -> Unit,
    onDeleteScheduleBlock: (String) -> Unit,
    onSoftDeleteSession: (String) -> Unit = {},
    pendingOpenTimerPillar: String? = null,
    onConsumeOpenTimer: () -> Unit = {},
    onRequestAnkiPermission: () -> Unit = {},
    onJumpToErrors: () -> Unit,
    onJumpToStudy: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    var showQuickLogSheet by remember { mutableStateOf(false) }
    var showAnkiSheet by remember { mutableStateOf(false) }
    var showTimerSheet by remember { mutableStateOf(false) }
    var initialTimerPillar by remember { mutableStateOf<String?>(null) }
    var showBacklogSheet by remember { mutableStateOf(false) }
    var showStreakSheet by remember { mutableStateOf(false) }
    var streakWeekOffset by remember { mutableIntStateOf(0) }
    var showScheduleSheet by remember { mutableStateOf(false) }
    var showScheduleForm by remember { mutableStateOf(false) }
    var scheduleNewBlockTrigger by remember { mutableIntStateOf(0) }
    var showTimelineSheet by remember { mutableStateOf(false) }
    var activeDeadlineSheet by remember { mutableStateOf<ActiveDeadlineBanner?>(null) }

    LaunchedEffect(pendingOpenTimerPillar) {
        if (pendingOpenTimerPillar != null) {
            initialTimerPillar = pendingOpenTimerPillar
            showTimerSheet = true
            onConsumeOpenTimer()
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Crossfade(
            targetState = state.isLoading,
            animationSpec = tween(durationMillis = 140),
            label = "today_load_crossfade",
        ) { loading ->
            if (loading) {
                SkeletonToday(contentPadding = contentPadding)
            } else {
                LoadedTodayContent(
                    state = state,
                    contentPadding = contentPadding,
                    onOpenStreakSheet = { showStreakSheet = true },
                    onOpenQuickLog = { showQuickLogSheet = true },
                    onOpenAnkiSheet = { showAnkiSheet = true },
                    onOpenTimerSheet = { showTimerSheet = true },
                    onOpenScheduleSheet = { showScheduleSheet = true },
                    onOpenBacklogSheet = { showBacklogSheet = true },
                    onOpenTimelineSheet = { showTimelineSheet = true },
                    onConfirmBlock = { block ->
                        if (block.defaultKind == SessionKind.ANKI) {
                            showAnkiSheet = true
                        } else if (!block.isCompleted) {
                            onConfirmBlock(block, DayMode.NORMAL, null, LogSource.LOG_NOW, 0)
                        }
                    },
                    onStopAndSaveTimer = onStopAndSaveTimer,
                    onJumpToErrors = onJumpToErrors,
                    onJumpToStudy = onJumpToStudy,
                )
            }
        }

        KenjiSheetOverlay(
            visible = showStreakSheet,
            onDismiss = { showStreakSheet = false },
            topRightAction = {
                SheetNotchActionButton(
                    icon = Lucide.Calendar,
                    contentDescription = "Reset to this week",
                    onClick = { streakWeekOffset = 0 },
                )
            },
        ) {
            StreakSheetContent(
                todayIst = state.todayIst,
                evaluation = state.streakEvaluation,
                weekOffset = streakWeekOffset,
                onWeekOffsetChange = { streakWeekOffset = it },
                onStartTodayStone = {
                    showStreakSheet = false
                    showTimerSheet = true
                },
                onDismiss = { showStreakSheet = false },
            )
        }

        KenjiSheetOverlay(
            visible = showScheduleSheet,
            onDismiss = {
                showScheduleSheet = false
                showScheduleForm = false
            },
            topRightAction = {
                SheetNotchActionButton(
                    icon = if (showScheduleForm) Lucide.Calendar else Lucide.Plus,
                    contentDescription = if (showScheduleForm) "Back to schedule" else "Add block",
                    onClick = {
                        if (showScheduleForm) {
                            showScheduleForm = false
                        } else {
                            scheduleNewBlockTrigger += 1
                        }
                    },
                )
            },
        ) {
            ScheduleEditorSheetContent(
                blocks = state.scheduleBlocks,
                waitingCount = state.adaptiveBacklog.remainingWaitingBlocks.size,
                showForm = showScheduleForm,
                onShowFormChange = { showScheduleForm = it },
                newBlockTrigger = scheduleNewBlockTrigger,
                onOpenWaiting = {
                    showScheduleSheet = false
                    showScheduleForm = false
                    showBacklogSheet = true
                },
                onSaveBlock = onSaveScheduleBlock,
                onToggleBlock = onToggleScheduleBlock,
                onReorderBlocks = onReorderScheduleBlocks,
                onDeleteBlock = onDeleteScheduleBlock,
                onDismiss = {
                    showScheduleSheet = false
                    showScheduleForm = false
                },
            )
        }

        KenjiSheetOverlay(
            visible = showQuickLogSheet,
            onDismiss = { showQuickLogSheet = false },
            topRightAction = {
                SheetNotchActionButton(
                    icon = Lucide.Clock,
                    contentDescription = "Open Timer",
                    onClick = {
                        showQuickLogSheet = false
                        showTimerSheet = true
                    },
                )
            },
        ) {
            QuickLogSheetContent(
                state = state,
                onSave = { pillar, subjectId, chapterId, kind, mins, modeTag, customLabel, note, loggedAtMsOverride, logSource, varianceMin ->
                    onQuickLog(
                        pillar,
                        subjectId,
                        chapterId,
                        kind,
                        mins,
                        kind.isPenVerified(),
                        modeTag,
                        customLabel,
                        note,
                        null,
                        loggedAtMsOverride,
                        logSource,
                        varianceMin,
                    )
                    showQuickLogSheet = false
                },
                onDismiss = { showQuickLogSheet = false },
            )
        }

        KenjiSheetOverlay(
            visible = showAnkiSheet,
            onDismiss = { showAnkiSheet = false },
        ) {
            AnkiConfirmSheetContent(
                state = state,
                onSave = { deck, mins, newCards, reviews ->
                    onLogManualAnki(deck, mins, newCards, reviews)
                    showAnkiSheet = false
                },
                onRequestPermission = onRequestAnkiPermission,
                onDismiss = { showAnkiSheet = false },
            )
        }

        KenjiSheetOverlay(
            visible = showTimerSheet,
            onDismiss = {
                showTimerSheet = false
                initialTimerPillar = null
            },
            topRightAction = {
                SheetNotchActionButton(
                    icon = Lucide.History,
                    contentDescription = "Logged today",
                    onClick = {
                        showTimerSheet = false
                        initialTimerPillar = null
                        showTimelineSheet = true
                    },
                )
            },
        ) {
            TimerSheetContent(
                state = state,
                initialPillarHint = initialTimerPillar,
                onStart = onStartTimer,
                onFinishAndSave = {
                    onStopAndSaveTimer()
                    showTimerSheet = false
                    initialTimerPillar = null
                },
                onDiscard = {
                    onDiscardTimer()
                    showTimerSheet = false
                    initialTimerPillar = null
                },
                onDismiss = {
                    showTimerSheet = false
                    initialTimerPillar = null
                },
            )
        }

        KenjiSheetOverlay(
            visible = showBacklogSheet,
            onDismiss = { showBacklogSheet = false },
            topRightAction = {
                SheetNotchActionButton(
                    icon = Lucide.Calendar,
                    contentDescription = "Open Daily Schedule",
                    onClick = {
                        showBacklogSheet = false
                        showScheduleSheet = true
                    },
                )
            },
        ) {
            BacklogMakeupSheetContent(
                todayIst = state.todayIst,
                adaptiveBacklog = state.adaptiveBacklog,
                onLogBlock = { block, modeTag, overrideMs, logSource, varianceMin ->
                    onConfirmBlock(block, modeTag, overrideMs, logSource, varianceMin)
                    if (state.adaptiveBacklog.remainingWaitingBlocks.size <= 1) {
                        showBacklogSheet = false
                    }
                },
                onDismiss = { showBacklogSheet = false },
            )
        }

        KenjiSheetOverlay(
            visible = showTimelineSheet,
            onDismiss = { showTimelineSheet = false },
            topRightAction = {
                SheetNotchActionButton(
                    icon = Lucide.Clock,
                    contentDescription = "Log session",
                    onClick = {
                        showTimelineSheet = false
                        showQuickLogSheet = true
                    },
                )
            },
        ) {
            TodayLoggedTimelineSheetContent(
                todayIst = state.todayIst,
                sessions = state.sessions,
                ankiSnapshots = state.ankiSnapshots,
                onOpenQuickLog = {
                    showTimelineSheet = false
                    showQuickLogSheet = true
                },
                onDeleteSession = onSoftDeleteSession,
                onDismiss = { showTimelineSheet = false },
            )
        }

        KenjiSheetOverlay(
            visible = activeDeadlineSheet != null,
            onDismiss = { activeDeadlineSheet = null },
        ) {
            activeDeadlineSheet?.let { banner ->
                DeadlineChecklistSheetContent(
                    banner = banner,
                    onAcknowledge = {
                        onAcknowledgeDeadline(banner.entity.id)
                        activeDeadlineSheet = null
                    },
                    onDismiss = { activeDeadlineSheet = null },
                )
            }
        }
    }
}

@Composable
fun SkeletonToday(
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    val infiniteTransition = rememberInfiniteTransition(label = "today_skeleton_pulse")
    val pulseAlpha by infiniteTransition.animateFloat(
        initialValue = 0.45f,
        targetValue = 0.75f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 900, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "today_skeleton_alpha",
    )

    Column(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer { alpha = pulseAlpha }
            .padding(
                start = 16.dp,
                end = 16.dp,
                top = contentPadding.calculateTopPadding() + 8.dp,
                bottom = contentPadding.calculateBottomPadding(),
            ),
    ) {
        // Header: 56.dp circular streak ring left + date/subtitle right
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(KenjiColors.SurfaceCard),
            )
            Column(
                horizontalAlignment = Alignment.End,
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .width(104.dp)
                        .height(26.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(KenjiColors.SurfaceCard),
                )
                Box(
                    modifier = Modifier
                        .width(88.dp)
                        .height(14.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(KenjiColors.SurfaceCard),
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Hero Card
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(236.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(KenjiColors.SurfaceCard),
        )

        Spacer(modifier = Modifier.height(14.dp))

        // THEN label
        Box(
            modifier = Modifier
                .width(52.dp)
                .height(12.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(KenjiColors.SurfaceCard),
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Asymmetric 2-column Bento grid
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(186.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(22.dp))
                    .background(KenjiColors.SurfaceCard),
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(22.dp))
                        .background(KenjiColors.SurfaceCard),
                )
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(RoundedCornerShape(22.dp))
                        .background(KenjiColors.SurfaceCard),
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Waiting bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(72.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(KenjiColors.SurfaceCard),
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Bottom Action Row (+ Log Session + Timer)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .weight(1.5f)
                    .height(52.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(KenjiColors.SurfaceCard),
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(KenjiColors.SurfaceCard),
            )
        }
    }
}

@Composable
private fun LoadedTodayContent(
    state: TodayUiState,
    contentPadding: PaddingValues,
    onOpenStreakSheet: () -> Unit,
    onOpenQuickLog: () -> Unit,
    onOpenAnkiSheet: () -> Unit,
    onOpenTimerSheet: () -> Unit,
    onOpenScheduleSheet: () -> Unit,
    onOpenBacklogSheet: () -> Unit,
    onOpenTimelineSheet: () -> Unit,
    onConfirmBlock: (TodayScheduleBlock) -> Unit,
    onStopAndSaveTimer: () -> Unit,
    onJumpToErrors: () -> Unit,
    onJumpToStudy: () -> Unit,
) {
    val dayOfWeek = remember(state.todayIst.iso) {
        runCatching {
            LocalDate.parse(state.todayIst.iso).dayOfWeek
                .getDisplayName(TextStyle.FULL, Locale.ENGLISH)
        }.getOrDefault("")
    }
    val windowText = state.schedulePlan.window.label
        .lowercase()
        .replaceFirstChar { it.uppercase() }
    val dateSubtitle = if (dayOfWeek.isNotEmpty()) "$dayOfWeek · $windowText" else windowText
    val totalLoggedMin = (state.sessions.sumOf { it.durationSec } + state.ankiTotalDurationSec) / 60

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(
                start = 16.dp,
                end = 16.dp,
                top = contentPadding.calculateTopPadding() + 4.dp,
                bottom = contentPadding.calculateBottomPadding(),
            ),
    ) {
        // 1. Top Header Row: 56.dp 7-segment Streak Ring (Left) + DD · MMM / Day · Window (Right)
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            StreakRingBadge(
                evaluation = state.streakEvaluation,
                onClick = onOpenStreakSheet,
            )

            Column(
                modifier = Modifier.width(IntrinsicSize.Max),
                horizontalAlignment = Alignment.End,
            ) {
                Text(
                    text = KenjiFormatters.formatDayMonth(state.todayIst),
                    fontFamily = KenjiSerif,
                    fontSize = 28.sp,
                    lineHeight = 32.sp,
                    fontWeight = FontWeight.Medium,
                    color = KenjiColors.Primary,
                    maxLines = 1,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(KenjiColors.HairlineTop),
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = dateSubtitle,
                    fontFamily = KenjiSerif,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Normal,
                    color = KenjiColors.Secondary,
                    maxLines = 1,
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 2. Hero Card (NOW Block) + Schedule Pill
        TimeAwareHeroCard(
            state = state,
            onOpenAnkiSheet = onOpenAnkiSheet,
            onOpenTimerSheet = onOpenTimerSheet,
            onOpenScheduleSheet = onOpenScheduleSheet,
            onConfirmBlock = onConfirmBlock,
            onStopAndSaveTimer = onStopAndSaveTimer,
        )

        Spacer(modifier = Modifier.height(10.dp))

        // 3. THEN + Asymmetric 2-Column Bento Grid
        Text(
            text = "⋮ THEN",
            style = MaterialTheme.typography.labelSmall.copy(
                color = KenjiColors.Muted,
                letterSpacing = 1.sp,
            ),
            modifier = Modifier.padding(start = 4.dp, bottom = 4.dp),
        )

        BentoThenGrid(
            state = state,
            totalLoggedMin = totalLoggedMin,
            onTapOtherPillar = {
                val heroIsCbse = state.schedulePlan.primaryFocus.pillar == Pillar.CBSE
                if (heroIsCbse) {
                    onOpenAnkiSheet()
                } else {
                    onJumpToStudy()
                }
            },
            onJumpToErrors = onJumpToErrors,
            onOpenTimelineSheet = onOpenTimelineSheet,
        )

        Spacer(modifier = Modifier.height(8.dp))

        // 4. Waiting (N) · Net Xm Bar
        WaitingBacklogBar(
            state = state,
            onOpenBacklogSheet = onOpenBacklogSheet,
        )

        Spacer(modifier = Modifier.height(8.dp))
        Spacer(modifier = Modifier.weight(1f))

        // 5. Bottom Action Row (+ Log Session + Timer)
        val buttonShape = remember { RoundedCornerShape(18.dp) }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .weight(1.5f)
                    .height(50.dp)
                    .clip(buttonShape)
                    .background(KenjiColors.Sage)
                    .liquidPress(onClick = onOpenQuickLog)
                    .padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = Lucide.Plus,
                    contentDescription = null,
                    tint = KenjiColors.OnPrimary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Log Session",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 15.sp,
                        color = KenjiColors.OnPrimary,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    maxLines = 1,
                )
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .clip(buttonShape)
                    .background(KenjiColors.SurfaceCard)
                    .border(1.dp, KenjiColors.HairlineSubtle, buttonShape)
                    .liquidPress(onClick = onOpenTimerSheet)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = Lucide.Clock,
                    contentDescription = null,
                    tint = if (state.timerRunning) KenjiColors.Sage else KenjiColors.Primary,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = if (state.timerRunning) "Running" else "Timer",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 15.sp,
                        color = if (state.timerRunning) KenjiColors.Sage else KenjiColors.Primary,
                        fontWeight = FontWeight.Medium,
                    ),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun StreakRingBadge(
    evaluation: StreakEvaluation,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val icon = if (evaluation.status == StreakStatus.PROTECTED) Lucide.Shield else Lucide.Flame
    val iconTint = when (evaluation.status) {
        StreakStatus.LIT -> KenjiColors.Sage
        StreakStatus.FROZEN -> KenjiColors.Frozen
        StreakStatus.PROTECTED -> KenjiColors.Primary
        StreakStatus.AT_RISK,
        StreakStatus.UNLIT -> KenjiColors.Terracotta
    }
    val segmentColors = remember(evaluation.last7Days, evaluation.status) {
        val days = evaluation.last7Days
        List(7) { index ->
            val day = days.getOrNull(index)
            when (day?.state) {
                StreakDayState.ACTIVE -> KenjiColors.Sage
                StreakDayState.FROZEN -> KenjiColors.Frozen
                StreakDayState.MISSED,
                StreakDayState.UPCOMING,
                null -> if (index == 0 && evaluation.streakDays == 0 && evaluation.status == StreakStatus.UNLIT) {
                    KenjiColors.Terracotta
                } else {
                    KenjiColors.HairlineSubtle
                }
            }
        }
    }

    Box(
        modifier = modifier
            .size(56.dp)
            .clip(CircleShape)
            .liquidPress(onClick = onClick)
            .drawWithCache {
                val strokePx = 4.dp.toPx()
                val pad = strokePx / 2f + 1.dp.toPx()
                val arcSize = Size(size.width - pad * 2f, size.height - pad * 2f)
                val arcTopLeft = Offset(pad, pad)
                val stroke = Stroke(width = strokePx, cap = StrokeCap.Round)
                val gapDeg = 12f
                val sweepPerSeg = (360f - 7f * gapDeg) / 7f

                onDrawBehind {
                    for (i in 0 until 7) {
                        val startAngle = -90f + gapDeg / 2f + i * (sweepPerSeg + gapDeg)
                        drawArc(
                            color = segmentColors[i],
                            startAngle = startAngle,
                            sweepAngle = sweepPerSeg,
                            useCenter = false,
                            topLeft = arcTopLeft,
                            size = arcSize,
                            style = stroke,
                        )
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Icon(
                imageVector = icon,
                contentDescription = "Streak",
                tint = iconTint,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = "${evaluation.streakDays}d",
                style = KenjiTabularCounter.copy(
                    fontSize = 13.sp,
                    lineHeight = 15.sp,
                    color = KenjiColors.Primary,
                ),
                maxLines = 1,
            )
        }
    }
}

private fun cleanHeroBlockTitle(title: String): String =
    title
        .replace(" (Pen > Screen)", "")
        .replace("(Pen > Screen)", "")
        .trim()

@Composable
private fun TimeAwareHeroCard(
    state: TodayUiState,
    onOpenAnkiSheet: () -> Unit,
    onOpenTimerSheet: () -> Unit,
    onOpenScheduleSheet: () -> Unit,
    onConfirmBlock: (TodayScheduleBlock) -> Unit,
    onStopAndSaveTimer: () -> Unit,
) {
    val context = LocalContext.current
    val block = state.schedulePlan.primaryFocus
    val windowLabel = state.schedulePlan.window.label
    val timeLabel = if (block.startTimeIst.isNotBlank()) block.startTimeIst else windowLabel
    val targetSec = block.targetSec.coerceAtLeast(1)
    val progress = if (block.isCompleted) 1f else (block.loggedSec.toFloat() / targetSec.toFloat()).coerceIn(0f, 1f)
    val targetMin = (block.targetSec / 60).coerceAtLeast(1)
    val isAnki = block.defaultKind == SessionKind.ANKI
    val isJp = state.languagePhase.name.startsWith("JP")
    val langLabel = if (isJp) "Kaishi 1.5k" else "Korean"
    val scheduleButtonShape = remember {
        ScheduleEarButtonShape(
            earWidth = 10.dp,
            earHeight = 10.dp,
            topRightRadius = 28.dp,
            bottomLeftRadius = 13.dp,
            earTipRadius = 2.dp,
        )
    }
    val scheduleButtonBrush = remember {
        Brush.verticalGradient(listOf(KenjiColors.SurfaceCardTop, KenjiColors.SurfaceCard))
    }

    val animatedPercent by animateIntAsState(
        targetValue = (progress * 100).roundToInt().coerceIn(0, 100),
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "hero_ring_percent",
    )

    Box(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .opaqueGlassNotchedCard(
                    topLeftRadius = 28.dp,
                    bottomRadius = 28.dp,
                    notchWidth = 128.dp,
                    notchHeight = 46.dp,
                    shoulderRadius = 18.dp,
                    filletRadius = 20.dp,
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Top row: ● NOW · 11:00 (clear of top-right notched schedule button + ear)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(end = 134.dp, top = 2.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(
                            color = KenjiColors.Sage,
                            shape = CircleShape,
                        ),
                )
                Text(
                    text = if (block.isCompleted) "DONE · $timeLabel" else "NOW · $timeLabel",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = if (block.isCompleted) KenjiColors.Sage else KenjiColors.Secondary,
                        letterSpacing = 0.9.sp,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            // Main Hero Split with smooth block transition
            AnimatedContent(
                targetState = block.id.ifEmpty { block.kind.key },
                transitionSpec = {
                    (
                        fadeIn(tween(220)) +
                            slideInVertically(tween(240, easing = FastOutSlowInEasing)) { it / 10 }
                        ) togetherWith (
                        fadeOut(tween(140)) +
                            slideOutVertically(tween(140)) { -it / 10 }
                        )
                },
                label = "hero_block_content",
            ) { _ ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(
                            text = cleanHeroBlockTitle(block.title),
                            fontFamily = KenjiSerif,
                            fontSize = 28.sp,
                            lineHeight = 32.sp,
                            letterSpacing = (-0.4).sp,
                            fontWeight = FontWeight.Medium,
                            color = KenjiColors.Primary,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                        )

                        Spacer(modifier = Modifier.height(10.dp))

                        if (isAnki) {
                            val due = state.ankiLiveSummary.totalDueCount
                            val animatedDue by animateIntAsState(
                                targetValue = due,
                                animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
                                label = "hero_anki_due",
                            )
                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = "$animatedDue",
                                    style = KenjiTabular.copy(
                                        fontSize = 44.sp,
                                        lineHeight = 46.sp,
                                        letterSpacing = (-1.2).sp,
                                        fontWeight = FontWeight.Bold,
                                        color = KenjiColors.Primary,
                                    ),
                                    maxLines = 1,
                                )
                                Text(
                                    text = "due",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontSize = 16.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = KenjiColors.Secondary,
                                    ),
                                    modifier = Modifier.padding(bottom = 6.dp),
                                    maxLines = 1,
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            val newCards = if (state.forceZeroNewCards) 0 else state.ankiLiveSummary.totalNewCount
                            val ankiSubtitle = if (due == 0 && block.isCompleted) {
                                "All caught up"
                            } else {
                                "$langLabel · $newCards new"
                            }
                            Text(
                                text = ankiSubtitle,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = 13.sp,
                                    lineHeight = 18.sp,
                                    color = when {
                                        state.forceZeroNewCards -> KenjiColors.Terracotta
                                        due == 0 && block.isCompleted -> KenjiColors.Sage
                                        else -> KenjiColors.Secondary
                                    },
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        } else {
                            val loggedMin = block.loggedSec / 60
                            val animatedLoggedMin by animateIntAsState(
                                targetValue = loggedMin,
                                animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
                                label = "hero_logged_min",
                            )
                            Row(
                                verticalAlignment = Alignment.Bottom,
                                horizontalArrangement = Arrangement.spacedBy(6.dp),
                            ) {
                                Text(
                                    text = "${animatedLoggedMin}m",
                                    style = KenjiTabular.copy(
                                        fontSize = 44.sp,
                                        lineHeight = 46.sp,
                                        letterSpacing = (-1.2).sp,
                                        fontWeight = FontWeight.Bold,
                                        color = KenjiColors.Primary,
                                    ),
                                    maxLines = 1,
                                )
                                Text(
                                    text = "/ ${targetMin}m",
                                    style = KenjiTabular.copy(
                                        fontSize = 16.sp,
                                        lineHeight = 20.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = KenjiColors.Secondary,
                                    ),
                                    modifier = Modifier.padding(bottom = 6.dp),
                                    maxLines = 1,
                                )
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            val hasDeficit = block.pillar == Pillar.CBSE && state.totalSolveDeficitSec > 0
                            val subtitle = when {
                                hasDeficit -> "${state.totalSolveDeficitSec / 60}m written practice owed"
                                block.isCompleted -> "Completed for today"
                                block.pillar == Pillar.CBSE -> "Written practice"
                                else -> "Goal: ${targetMin}m"
                            }
                            Text(
                                text = subtitle,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = 13.sp,
                                    lineHeight = 18.sp,
                                    color = when {
                                        hasDeficit -> KenjiColors.Terracotta
                                        block.isCompleted -> KenjiColors.Sage
                                        else -> KenjiColors.Secondary
                                    },
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Box(
                        modifier = Modifier.padding(start = 14.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isAnki) {
                            StackedAnkiCardsGraphic(
                                glyph = if (isJp) "あ" else "한",
                                isCompleted = block.isCompleted || state.ankiLiveSummary.totalDueCount == 0,
                            )
                        } else {
                            SegmentedProgressRing(
                                progress = progress,
                                centerTitle = "$animatedPercent%",
                                centerSubtitle = "done",
                                size = 100.dp,
                                titleFontSize = 20.sp,
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = state.timerRunning && state.timerStartedAtMs != null,
                enter = expandVertically(KenjiMotion.SmoothSizeSpring) + fadeIn(tween(200)),
                exit = shrinkVertically(KenjiMotion.SmoothSizeSpring) + fadeOut(tween(150)),
            ) {
                state.timerStartedAtMs?.let { startedAt ->
                    ActiveTimerChip(
                        startedAtMs = startedAt,
                        kind = state.timerKind,
                        subjectId = state.timerSubjectId,
                        onOpenTimerSheet = onOpenTimerSheet,
                        onStopAndSave = onStopAndSaveTimer,
                    )
                }
            }

            // Bottom CTA row — matched 20.dp corners, optical centering, and 8.dp icon-to-text gap
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                val ctaShape = RoundedCornerShape(20.dp)
                val primaryLeftLabel = if (isAnki) "Open Anki" else "Start Timer"
                val onPrimaryLeftClick: () -> Unit = if (isAnki) {
                    {
                        val launchIntent: Intent? = context.packageManager
                            .getLaunchIntentForPackage(AnkiContentProviderReader.ANKI_PACKAGE)
                        if (launchIntent != null) {
                            runCatching { context.startActivity(launchIntent) }
                                .onFailure { onOpenAnkiSheet() }
                        } else {
                            onOpenAnkiSheet()
                        }
                    }
                } else {
                    onOpenTimerSheet
                }
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(ctaShape)
                        .background(KenjiColors.SurfaceElevated)
                        .border(1.dp, KenjiColors.HairlineTop, ctaShape)
                        .liquidPress(onClick = onPrimaryLeftClick)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                ) {
                    Icon(
                        imageVector = Lucide.Play,
                        contentDescription = null,
                        tint = KenjiColors.Primary,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = primaryLeftLabel,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = KenjiColors.Primary,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                val canTapConfirm = !block.isCompleted || isAnki
                val confirmBg by animateColorAsState(
                    targetValue = if (block.isCompleted) KenjiColors.SageSurface else KenjiColors.Sage,
                    animationSpec = tween(durationMillis = 220),
                    label = "confirm_cta_bg",
                )
                val confirmFg by animateColorAsState(
                    targetValue = if (block.isCompleted) KenjiColors.Sage else KenjiColors.OnPrimary,
                    animationSpec = tween(durationMillis = 220),
                    label = "confirm_cta_fg",
                )

                Row(
                    modifier = Modifier
                        .weight(1.35f)
                        .heightIn(min = 48.dp)
                        .clip(ctaShape)
                        .drawBehind { drawRect(confirmBg) }
                        .then(
                            if (block.isCompleted) {
                                Modifier.border(1.dp, KenjiColors.SageRim, ctaShape)
                            } else {
                                Modifier
                            },
                        )
                        .liquidPress(enabled = canTapConfirm) { onConfirmBlock(block) }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    AnimatedContent(
                        targetState = block.isCompleted,
                        transitionSpec = {
                            (
                                fadeIn(tween(180)) +
                                    scaleIn(
                                        initialScale = 0.92f,
                                        animationSpec = spring(dampingRatio = 0.8f, stiffness = 360f),
                                    )
                                ) togetherWith fadeOut(tween(120))
                        },
                        label = "confirm_cta_content",
                    ) { completed ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        ) {
                            Icon(
                                imageVector = Lucide.Check,
                                contentDescription = null,
                                tint = confirmFg,
                                modifier = Modifier.size(15.dp),
                            )
                            Text(
                                text = if (completed) "Confirmed" else "Confirm ${targetMin}m",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = confirmFg,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }
        }

        // Schedule ear-flared button sitting in the concave top-right cutout, matching card surface & outer contour
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(width = 131.dp, height = 49.dp)
                .clip(scheduleButtonShape)
                .background(scheduleButtonBrush)
                .border(0.75.dp, KenjiColors.HairlineTop, scheduleButtonShape)
                .liquidPress(onClick = onOpenScheduleSheet)
                .padding(start = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(7.dp, Alignment.CenterHorizontally),
        ) {
            Icon(
                imageVector = Lucide.CalendarClock,
                contentDescription = "Schedule",
                tint = KenjiColors.Primary,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = "Schedule",
                style = MaterialTheme.typography.labelMedium.copy(
                    color = KenjiColors.Primary,
                    fontWeight = FontWeight.Medium,
                ),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun LanguageActivityGraphic(
    activityKey: String,
    isJp: Boolean,
    modifier: Modifier = Modifier,
) {
    AnimatedContent(
        targetState = activityKey,
        transitionSpec = {
            (fadeIn(tween(220)) + scaleIn(initialScale = 0.82f, animationSpec = KenjiMotion.SmoothSpring))
                .togetherWith(
                    fadeOut(tween(150)) + scaleOut(targetScale = 0.86f, animationSpec = tween(150)),
                )
        },
        contentAlignment = Alignment.Center,
        modifier = modifier,
        label = "lang_activity_morph",
    ) { key ->
        when (key) {
            "anki" -> StackedAnkiCardsGraphic(
                glyph = if (isJp) "あ" else "한",
                isCompleted = false,
                modifier = Modifier.size(104.dp),
            )
            "immersion" -> ImmersionHeadphonesGraphic(modifier = Modifier.size(104.dp))
            "reading" -> ReadingBookGraphic(modifier = Modifier.size(104.dp))
            "output" -> OutputSpeechPenGraphic(modifier = Modifier.size(104.dp))
            else -> CustomSparkGraphic(modifier = Modifier.size(104.dp))
        }
    }
}

@Composable
private fun ImmersionHeadphonesGraphic(modifier: Modifier = Modifier) {
    val bgColor = KenjiColors.SageSurface
    val rimColor = KenjiColors.SageRim
    val accent = KenjiColors.Sage
    val waveColor = KenjiColors.Primary
    val leafShape = remember {
        RoundedCornerShape(topStart = 16.dp, topEnd = 32.dp, bottomEnd = 16.dp, bottomStart = 24.dp)
    }
    Box(
        modifier = modifier
            .clip(leafShape)
            .background(bgColor)
            .border(1.dp, rimColor, leafShape)
            .drawWithCache {
                val cx = size.width * 0.5f
                val cy = size.height * 0.5f
                val arcRadius = size.minDimension * 0.27f
                val bandStroke = Stroke(
                    width = 4.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                )
                val arcTopLeft = Offset(cx - arcRadius, cy - arcRadius * 0.95f)
                val arcSize = Size(arcRadius * 2f, arcRadius * 2f)
                val cupWidth = 9.dp.toPx()
                val cupHeight = 20.dp.toPx()
                val cupRadius = CornerRadius(4.5.dp.toPx(), 4.5.dp.toPx())
                val leftCupTopLeft = Offset(cx - arcRadius - cupWidth * 0.55f, cy - cupHeight * 0.1f)
                val rightCupTopLeft = Offset(cx + arcRadius - cupWidth * 0.45f, cy - cupHeight * 0.1f)
                val barW = 3.dp.toPx()
                val barRadius = CornerRadius(barW * 0.5f, barW * 0.5f)
                val barGap = 5.5.dp.toPx()
                onDrawBehind {
                    drawArc(
                        color = accent,
                        startAngle = 190f,
                        sweepAngle = 160f,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = bandStroke,
                    )
                    drawRoundRect(
                        color = accent,
                        topLeft = leftCupTopLeft,
                        size = Size(cupWidth, cupHeight),
                        cornerRadius = cupRadius,
                    )
                    drawRoundRect(
                        color = accent,
                        topLeft = rightCupTopLeft,
                        size = Size(cupWidth, cupHeight),
                        cornerRadius = cupRadius,
                    )
                    val heights = floatArrayOf(10.dp.toPx(), 18.dp.toPx(), 12.dp.toPx())
                    for (i in -1..1) {
                        val h = heights[i + 1]
                        drawRoundRect(
                            color = waveColor.copy(alpha = if (i == 0) 0.92f else 0.6f),
                            topLeft = Offset(cx + i * barGap - barW * 0.5f, cy + 4.dp.toPx() - h * 0.5f),
                            size = Size(barW, h),
                            cornerRadius = barRadius,
                        )
                    }
                }
            },
    )
}

@Composable
private fun ReadingBookGraphic(modifier: Modifier = Modifier) {
    val bgColor = KenjiColors.SurfaceElevated
    val rimColor = KenjiColors.HairlineTop
    val pageColor = KenjiColors.Primary
    val accent = KenjiColors.Sage
    val leafShape = remember {
        RoundedCornerShape(topStart = 16.dp, topEnd = 32.dp, bottomEnd = 16.dp, bottomStart = 24.dp)
    }
    Box(
        modifier = modifier
            .clip(leafShape)
            .background(bgColor)
            .border(1.dp, rimColor, leafShape)
            .drawWithCache {
                val cx = size.width * 0.5f
                val cy = size.height * 0.52f
                val halfW = size.minDimension * 0.28f
                val pageH = size.minDimension * 0.34f
                val pageStroke = Stroke(
                    width = 2.6.dp.toPx(),
                    cap = StrokeCap.Round,
                    join = StrokeJoin.Round,
                )
                val lineStroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                val bookPath = Path().apply {
                    moveTo(cx, cy - pageH * 0.42f)
                    quadraticTo(cx - halfW * 0.5f, cy - pageH * 0.62f, cx - halfW, cy - pageH * 0.45f)
                    lineTo(cx - halfW, cy + pageH * 0.5f)
                    quadraticTo(cx - halfW * 0.5f, cy + pageH * 0.36f, cx, cy + pageH * 0.55f)
                    quadraticTo(cx + halfW * 0.5f, cy + pageH * 0.36f, cx + halfW, cy + pageH * 0.5f)
                    lineTo(cx + halfW, cy - pageH * 0.45f)
                    quadraticTo(cx + halfW * 0.5f, cy - pageH * 0.62f, cx, cy - pageH * 0.42f)
                }
                val ribbonPath = Path().apply {
                    val rx = cx + halfW * 0.42f
                    val ry = cy - pageH * 0.48f
                    moveTo(rx - 4.dp.toPx(), ry)
                    lineTo(rx + 4.dp.toPx(), ry)
                    lineTo(rx + 4.dp.toPx(), ry + 15.dp.toPx())
                    lineTo(rx, ry + 11.dp.toPx())
                    lineTo(rx - 4.dp.toPx(), ry + 15.dp.toPx())
                    close()
                }
                onDrawBehind {
                    drawPath(path = bookPath, color = pageColor.copy(alpha = 0.9f), style = pageStroke)
                    drawLine(
                        color = pageColor.copy(alpha = 0.5f),
                        start = Offset(cx, cy - pageH * 0.42f),
                        end = Offset(cx, cy + pageH * 0.54f),
                        strokeWidth = 2.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                    for (row in 0..2) {
                        val y = cy - pageH * 0.16f + row * 7.dp.toPx()
                        drawLine(
                            color = accent.copy(alpha = 0.85f),
                            start = Offset(cx - halfW * 0.75f, y),
                            end = Offset(cx - halfW * 0.22f, y - 1.dp.toPx()),
                            strokeWidth = lineStroke.width,
                            cap = StrokeCap.Round,
                        )
                    }
                    drawPath(path = ribbonPath, color = accent)
                }
            },
    )
}

@Composable
private fun OutputSpeechPenGraphic(modifier: Modifier = Modifier) {
    val bgColor = KenjiColors.TerracottaSurface
    val rimColor = KenjiColors.TerracottaRim
    val bubbleColor = KenjiColors.Primary
    val accent = KenjiColors.Terracotta
    val leafShape = remember {
        RoundedCornerShape(topStart = 16.dp, topEnd = 32.dp, bottomEnd = 16.dp, bottomStart = 24.dp)
    }
    Box(
        modifier = modifier
            .clip(leafShape)
            .background(bgColor)
            .border(1.dp, rimColor, leafShape)
            .drawWithCache {
                val cx = size.width * 0.5f
                val cy = size.height * 0.48f
                val bw = size.minDimension * 0.52f
                val bh = size.minDimension * 0.36f
                val stroke = Stroke(width = 2.5.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                val bubblePath = Path().apply {
                    val left = cx - bw * 0.5f
                    val top = cy - bh * 0.5f
                    val right = cx + bw * 0.5f
                    val bottom = cy + bh * 0.5f
                    val r = 10.dp.toPx()
                    moveTo(left + r, top)
                    lineTo(right - r, top)
                    quadraticTo(right, top, right, top + r)
                    lineTo(right, bottom - r)
                    quadraticTo(right, bottom, right - r, bottom)
                    lineTo(left + 14.dp.toPx(), bottom)
                    lineTo(left + 5.dp.toPx(), bottom + 8.dp.toPx())
                    lineTo(left + 7.dp.toPx(), bottom)
                    quadraticTo(left, bottom, left, bottom - r)
                    lineTo(left, top + r)
                    quadraticTo(left, top, left + r, top)
                    close()
                }
                val penPath = Path().apply {
                    moveTo(cx + bw * 0.22f, cy + bh * 0.65f)
                    lineTo(cx + bw * 0.48f, cy + bh * 0.12f)
                    lineTo(cx + bw * 0.56f, cy + bh * 0.20f)
                    lineTo(cx + bw * 0.30f, cy + bh * 0.72f)
                    close()
                }
                onDrawBehind {
                    drawPath(path = bubblePath, color = bubbleColor.copy(alpha = 0.88f), style = stroke)
                    drawLine(
                        color = bubbleColor.copy(alpha = 0.65f),
                        start = Offset(cx - bw * 0.28f, cy - 3.dp.toPx()),
                        end = Offset(cx + bw * 0.22f, cy - 3.dp.toPx()),
                        strokeWidth = 2.2.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                    drawLine(
                        color = accent,
                        start = Offset(cx - bw * 0.28f, cy + 5.dp.toPx()),
                        end = Offset(cx + bw * 0.06f, cy + 5.dp.toPx()),
                        strokeWidth = 2.2.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                    drawPath(path = penPath, color = accent)
                }
            },
    )
}

@Composable
private fun CustomSparkGraphic(modifier: Modifier = Modifier) {
    val bgColor = KenjiColors.SurfaceInset
    val rimColor = KenjiColors.HairlineTop
    val accent = KenjiColors.Sage
    val ringColor = KenjiColors.Secondary
    val leafShape = remember {
        RoundedCornerShape(topStart = 16.dp, topEnd = 32.dp, bottomEnd = 16.dp, bottomStart = 24.dp)
    }
    Box(
        modifier = modifier
            .clip(leafShape)
            .background(bgColor)
            .border(1.dp, rimColor, leafShape)
            .drawWithCache {
                val cx = size.width * 0.5f
                val cy = size.height * 0.5f
                val outerR = size.minDimension * 0.28f
                val innerR = size.minDimension * 0.09f
                val orbitStroke = Stroke(
                    width = 1.6.dp.toPx(),
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(6.dp.toPx(), 5.dp.toPx()), 0f),
                )
                val sparkPath = Path().apply {
                    moveTo(cx, cy - outerR)
                    quadraticTo(cx + innerR * 0.4f, cy - innerR * 0.4f, cx + outerR, cy)
                    quadraticTo(cx + innerR * 0.4f, cy + innerR * 0.4f, cx, cy + outerR)
                    quadraticTo(cx - innerR * 0.4f, cy + innerR * 0.4f, cx - outerR, cy)
                    quadraticTo(cx - innerR * 0.4f, cy - innerR * 0.4f, cx, cy - outerR)
                    close()
                }
                onDrawBehind {
                    drawCircle(
                        color = ringColor.copy(alpha = 0.45f),
                        radius = outerR * 1.15f,
                        center = Offset(cx, cy),
                        style = orbitStroke,
                    )
                    drawPath(path = sparkPath, color = accent)
                    drawCircle(
                        color = KenjiColors.OnPrimary,
                        radius = 3.dp.toPx(),
                        center = Offset(cx, cy),
                    )
                }
            },
    )
}

@Composable
private fun StackedAnkiCardsGraphic(
    glyph: String,
    isCompleted: Boolean,
    modifier: Modifier = Modifier,
) {
    val leafShape = remember {
        RoundedCornerShape(
            topStart = 14.dp,
            topEnd = 30.dp,
            bottomEnd = 14.dp,
            bottomStart = 22.dp,
        )
    }
    Box(
        modifier = modifier.size(width = 116.dp, height = 112.dp),
        contentAlignment = Alignment.Center,
    ) {
        // Back card
        Box(
            modifier = Modifier
                .size(width = 68.dp, height = 88.dp)
                .graphicsLayer {
                    translationX = -22.dp.toPx()
                    translationY = 4.dp.toPx()
                    rotationZ = -12f
                }
                .clip(leafShape)
                .background(KenjiColors.SurfaceInset)
                .border(1.dp, KenjiColors.HairlineSubtle, leafShape),
        )
        // Middle card
        Box(
            modifier = Modifier
                .size(width = 72.dp, height = 92.dp)
                .graphicsLayer {
                    translationX = -9.dp.toPx()
                    translationY = 2.dp.toPx()
                    rotationZ = -5f
                }
                .clip(leafShape)
                .background(KenjiColors.SurfaceElevated)
                .border(1.dp, KenjiColors.HairlineTop, leafShape),
        )
        // Front Sage card
        Box(
            modifier = Modifier
                .size(width = 76.dp, height = 96.dp)
                .graphicsLayer {
                    translationX = 8.dp.toPx()
                    rotationZ = 4f
                }
                .clip(leafShape)
                .background(KenjiColors.Sage),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = glyph,
                fontSize = 36.sp,
                fontWeight = FontWeight.Bold,
                color = KenjiColors.OnPrimary,
            )
        }
        // Top-right check badge
        if (isCompleted) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .graphicsLayer {
                        translationX = 2.dp.toPx()
                        translationY = -2.dp.toPx()
                    }
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(KenjiColors.Primary),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Lucide.Check,
                    contentDescription = "Done",
                    tint = KenjiColors.OnPrimary,
                    modifier = Modifier.size(15.dp),
                )
            }
        }
    }
}

@Composable
private fun SegmentedProgressRing(
    progress: Float,
    centerTitle: String,
    centerSubtitle: String,
    modifier: Modifier = Modifier,
    size: androidx.compose.ui.unit.Dp = 96.dp,
    titleFontSize: androidx.compose.ui.unit.TextUnit = 20.sp,
) {
    val animProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = KenjiMotion.SmoothSpring,
        label = "segmented_ring_progress",
    )
    val trackColor = KenjiColors.SurfaceElevated
    val fillColor = KenjiColors.Sage

    Box(
        modifier = modifier
            .size(size)
            .drawWithCache {
                val segments = 10
                val gapDeg = 8f
                val sweepPerSeg = (360f - segments * gapDeg) / segments
                val strokePx = 7.dp.toPx()
                val pad = strokePx / 2f + 2.dp.toPx()
                val arcSize = Size(this.size.width - pad * 2f, this.size.height - pad * 2f)
                val arcTopLeft = Offset(pad, pad)
                val stroke = Stroke(width = strokePx, cap = StrokeCap.Butt)

                onDrawBehind {
                    val exactFilled = animProgress * segments
                    val filledCount = exactFilled.toInt()
                    val partialFraction = (exactFilled - filledCount).coerceIn(0f, 1f)
                    for (i in 0 until segments) {
                        val startAngle = -90f + gapDeg / 2f + i * (sweepPerSeg + gapDeg)
                        val color = when {
                            i < filledCount -> fillColor
                            i == filledCount -> lerp(trackColor, fillColor, partialFraction)
                            else -> trackColor
                        }
                        drawArc(
                            color = color,
                            startAngle = startAngle,
                            sweepAngle = sweepPerSeg,
                            useCenter = false,
                            topLeft = arcTopLeft,
                            size = arcSize,
                            style = stroke,
                        )
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = centerTitle,
                style = KenjiTabular.copy(
                    fontSize = titleFontSize,
                    lineHeight = titleFontSize * 1.1f,
                    fontWeight = FontWeight.Bold,
                    color = KenjiColors.Primary,
                ),
                maxLines = 1,
            )
            Text(
                text = centerSubtitle,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    color = KenjiColors.Muted,
                    letterSpacing = 0.sp,
                ),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun ActiveTimerChip(
    startedAtMs: Long,
    kind: SessionKind,
    subjectId: String?,
    onOpenTimerSheet: () -> Unit,
    onStopAndSave: () -> Unit,
) {
    var elapsedSec by remember(startedAtMs) {
        mutableIntStateOf(((System.currentTimeMillis() - startedAtMs) / 1000L).toInt().coerceAtLeast(0))
    }

    LaunchedEffect(startedAtMs) {
        while (true) {
            elapsedSec = ((System.currentTimeMillis() - startedAtMs) / 1000L).toInt().coerceAtLeast(0)
            delay(1000L)
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(KenjiColors.SurfaceInset)
            .liquidPress(onClick = onOpenTimerSheet)
            .padding(horizontal = 12.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .background(KenjiColors.Sage, CircleShape),
            )
            Text(
                text = "${KenjiFormatters.shortSubjectName(subjectId)} ${kind.name.lowercase().replaceFirstChar { it.uppercase() }}",
                style = MaterialTheme.typography.labelMedium.copy(color = KenjiColors.Secondary),
            )
            Text(
                text = KenjiFormatters.formatChronometer(elapsedSec),
                style = KenjiTabularCounter.copy(color = KenjiColors.Primary),
            )
        }
        Row(
            modifier = Modifier
                .clip(CircleShape)
                .background(KenjiColors.Sage)
                .liquidPress(onClick = onStopAndSave)
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                imageVector = Lucide.Square,
                contentDescription = "Finish",
                tint = KenjiColors.OnPrimary,
                modifier = Modifier.size(11.dp),
            )
            Text(
                text = "Finish",
                style = MaterialTheme.typography.labelMedium.copy(
                    color = KenjiColors.OnPrimary,
                    fontWeight = FontWeight.SemiBold,
                ),
            )
        }
    }
}

@Composable
private fun BentoThenGrid(
    state: TodayUiState,
    totalLoggedMin: Int,
    onTapOtherPillar: () -> Unit,
    onJumpToErrors: () -> Unit,
    onOpenTimelineSheet: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val heroIsCbse = state.schedulePlan.primaryFocus.pillar == Pillar.CBSE
    val oppositeHeader = if (heroIsCbse) {
        "ANKI · LANG"
    } else {
        val subj = KenjiFormatters.shortSubjectName(state.nextAttackChapter?.subjectId ?: "041")
            .uppercase(Locale.ENGLISH)
        "CBSE · $subj"
    }
    val oppositeLoggedSec = if (heroIsCbse) state.langLoggedSec else state.cbseLoggedSec
    val oppositeTargetSec = if (heroIsCbse) {
        state.targets.languageTargetSec.coerceAtLeast(1)
    } else {
        state.targets.cbseTargetSec.coerceAtLeast(1)
    }
    val oppositeLoggedMin = oppositeLoggedSec / 60
    val oppositeTargetText = KenjiFormatters.formatDurationShort(oppositeTargetSec)
    val oppositeProgress = (oppositeLoggedSec.toFloat() / oppositeTargetSec.toFloat()).coerceIn(0f, 1f)

    val errorsDue = state.errorsDueCount
    val errorsBg = if (errorsDue == 0) KenjiColors.SageSurface else KenjiColors.TerracottaSurface
    val errorsRim = if (errorsDue == 0) KenjiColors.SageRim else KenjiColors.TerracottaRim
    val errorsBadgeBg = if (errorsDue == 0) KenjiColors.Sage else KenjiColors.Terracotta

    val cbseShape = remember {
        RoundedCornerShape(topStart = 14.dp, topEnd = 36.dp, bottomEnd = 14.dp, bottomStart = 24.dp)
    }
    val errorsShape = remember {
        RoundedCornerShape(topStart = 24.dp, topEnd = 36.dp, bottomEnd = 36.dp, bottomStart = 12.dp)
    }
    val loggedShape = remember {
        RoundedCornerShape(topStart = 12.dp, topEnd = 16.dp, bottomEnd = 36.dp, bottomStart = 36.dp)
    }

    Row(
        modifier = modifier
            .fillMaxWidth()
            .height(IntrinsicSize.Min),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        // Left tall card: Opposite Pillar 10-segment ring
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .clip(cbseShape)
                .opaqueGlassAsymmetricCard(
                    topStart = 14.dp,
                    topEnd = 36.dp,
                    bottomEnd = 14.dp,
                    bottomStart = 24.dp,
                )
                .liquidPress(onClick = onTapOtherPillar)
                .padding(12.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = oppositeHeader,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = KenjiColors.Muted,
                    letterSpacing = 0.8.sp,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp),
                contentAlignment = Alignment.Center,
            ) {
                SegmentedProgressRing(
                    progress = oppositeProgress,
                    centerTitle = "${oppositeLoggedMin}m",
                    centerSubtitle = "of $oppositeTargetText",
                    size = 86.dp,
                    titleFontSize = 18.sp,
                )
            }

            Text(
                text = "Next block",
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 13.sp,
                    color = KenjiColors.Sage,
                    fontWeight = FontWeight.Medium,
                ),
                maxLines = 1,
            )
        }

        // Right column: Errors (Top) + Logged today (Bottom)
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight(),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .heightIn(min = 76.dp)
                    .clip(errorsShape)
                    .background(errorsBg)
                    .border(1.dp, errorsRim, errorsShape)
                    .liquidPress(onClick = onJumpToErrors)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(errorsBadgeBg),
                    contentAlignment = Alignment.Center,
                ) {
                    if (errorsDue == 0) {
                        Icon(
                            imageVector = Lucide.Check,
                            contentDescription = "Errors Clear",
                            tint = KenjiColors.OnPrimary,
                            modifier = Modifier.size(20.dp),
                        )
                    } else {
                        Text(
                            text = "$errorsDue",
                            style = KenjiTabularCounter.copy(
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = KenjiColors.OnPrimary,
                            ),
                            maxLines = 1,
                        )
                    }
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "Errors",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 12.sp,
                            color = KenjiColors.Secondary,
                        ),
                        maxLines = 1,
                    )
                    Text(
                        text = if (errorsDue == 0) "Clear" else "$errorsDue due",
                        fontFamily = KenjiSerif,
                        fontSize = 22.sp,
                        lineHeight = 26.sp,
                        fontWeight = FontWeight.Normal,
                        color = KenjiColors.Primary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .heightIn(min = 76.dp)
                    .clip(loggedShape)
                    .opaqueGlassAsymmetricCard(
                        topStart = 12.dp,
                        topEnd = 16.dp,
                        bottomEnd = 36.dp,
                        bottomStart = 36.dp,
                    )
                    .liquidPress(onClick = onOpenTimelineSheet)
                    .padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier.size(36.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Lucide.History,
                        contentDescription = "Logged today",
                        tint = KenjiColors.Secondary,
                        modifier = Modifier.size(22.dp),
                    )
                }
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "Logged today",
                        style = MaterialTheme.typography.labelMedium.copy(
                            fontSize = 12.sp,
                            color = KenjiColors.Secondary,
                        ),
                        maxLines = 1,
                    )
                    Text(
                        text = "${totalLoggedMin}m",
                        style = KenjiTabular.copy(
                            fontSize = 20.sp,
                            lineHeight = 24.sp,
                            fontWeight = FontWeight.Bold,
                            color = KenjiColors.Primary,
                        ),
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun WaitingBacklogBar(
    state: TodayUiState,
    onOpenBacklogSheet: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val waitingCount = state.adaptiveBacklog.remainingWaitingBlocks.size
    val netMin = state.adaptiveBacklog.netBacklogSec / 60
    val creditedMin = state.adaptiveBacklog.totalCreditedSec / 60

    val titleText = when {
        waitingCount > 0 -> "Waiting ($waitingCount) · Net ${netMin}m"
        creditedMin > 0 -> "Waiting · −${creditedMin}m credited"
        else -> "Waiting · All caught up"
    }
    val segmentCount = waitingCount.coerceIn(1, 5)

    Row(
        modifier = modifier
            .fillMaxWidth()
            .opaqueGlassCard(cornerRadius = 22.dp)
            .liquidPress(onClick = onOpenBacklogSheet)
            .padding(horizontal = 16.dp, vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Text(
                text = titleText,
                style = KenjiTabularCounter.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium,
                    color = KenjiColors.Primary,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .clip(CircleShape)
                        .background(if (waitingCount > 0) KenjiColors.Terracotta else KenjiColors.Sage),
                )
                for (i in 0 until segmentCount) {
                    val segColor = when {
                        waitingCount == 0 -> KenjiColors.Sage
                        i == 0 -> KenjiColors.Sage
                        else -> KenjiColors.Sage.copy(alpha = 0.42f)
                    }
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(7.dp)
                            .clip(RoundedCornerShape(4.dp))
                            .background(segColor),
                    )
                }
            }
        }

        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(KenjiColors.SurfaceElevated)
                .border(1.dp, KenjiColors.HairlineTop, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Lucide.ChevronRight,
                contentDescription = "Open waiting",
                tint = KenjiColors.Primary,
                modifier = Modifier.size(18.dp),
            )
        }
    }
}

@Composable
private fun SheetNotchActionButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .size(48.dp)
            .clip(CircleShape)
            .background(KenjiColors.SurfaceElevated)
            .border(1.dp, KenjiColors.HairlineTop, CircleShape)
            .liquidPress(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = KenjiColors.Primary,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun TodaySheetTopHeader(
    title: String,
    kicker: String? = null,
    kickerColor: Color = KenjiColors.Terracotta,
    subtitle: String? = null,
    hasNotchAction: Boolean = true,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (hasNotchAction) Modifier.padding(end = 64.dp) else Modifier),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        if (!kicker.isNullOrBlank()) {
            Text(
                text = kicker.uppercase(Locale.ENGLISH),
                style = MaterialTheme.typography.labelSmall.copy(
                    color = kickerColor,
                    letterSpacing = 1.2.sp,
                    fontWeight = FontWeight.SemiBold,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Text(
            text = title,
            fontFamily = KenjiSerif,
            fontSize = 30.sp,
            lineHeight = 34.sp,
            fontWeight = FontWeight.Medium,
            color = KenjiColors.Primary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
        if (!subtitle.isNullOrBlank()) {
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 13.sp,
                    color = KenjiColors.Secondary,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun TodaySheetFooter(
    ctaText: String,
    onDismiss: () -> Unit,
    onCtaClick: () -> Unit,
    ctaEnabled: Boolean = true,
    ctaIcon: ImageVector? = null,
    secondaryText: String? = null,
    onSecondaryClick: (() -> Unit)? = null,
    dashedWhenDisabled: Boolean = false,
    disabledHint: String? = null,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (!ctaEnabled && !disabledHint.isNullOrBlank()) {
            Text(
                text = disabledHint,
                style = MaterialTheme.typography.labelSmall.copy(
                    color = KenjiColors.Terracotta,
                    fontWeight = FontWeight.Medium,
                    letterSpacing = 0.2.sp,
                ),
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 58.dp),
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(KenjiColors.SurfaceInset)
                    .border(1.dp, KenjiColors.HairlineTop, CircleShape)
                    .liquidPress(onClick = onDismiss),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Lucide.X,
                    contentDescription = "Close",
                    tint = KenjiColors.Primary,
                    modifier = Modifier.size(18.dp),
                )
            }

            if (secondaryText != null && onSecondaryClick != null) {
                Box(
                    modifier = Modifier
                        .height(52.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .background(KenjiColors.SurfaceInset)
                        .border(1.dp, KenjiColors.HairlineTop, RoundedCornerShape(26.dp))
                        .liquidPress(onClick = onSecondaryClick)
                        .padding(horizontal = 18.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = secondaryText,
                        maxLines = 1,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = KenjiColors.Primary,
                            fontWeight = FontWeight.Medium,
                        ),
                    )
                }
            }

            val useDashed = !ctaEnabled && dashedWhenDisabled
            val bg = when {
                useDashed -> Color.Transparent
                ctaEnabled -> KenjiColors.Sage
                else -> KenjiColors.SurfaceCard
            }
            val fg = if (ctaEnabled) KenjiColors.OnPrimary else KenjiColors.Muted
            val dashColor = KenjiColors.Muted.copy(alpha = 0.7f)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(bg)
                    .then(
                        if (useDashed) {
                            Modifier.drawWithCache {
                                val strokePx = 1.2.dp.toPx()
                                val half = strokePx / 2f
                                val r = 26.dp.toPx()
                                val dashStroke = Stroke(
                                    width = strokePx,
                                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()), 0f),
                                )
                                val innerSize = Size((size.width - strokePx).coerceAtLeast(0f), (size.height - strokePx).coerceAtLeast(0f))
                                val cr = CornerRadius((r - half).coerceAtLeast(0f), (r - half).coerceAtLeast(0f))
                                val topLeft = Offset(half, half)
                                onDrawBehind {
                                    drawRoundRect(
                                        color = dashColor,
                                        topLeft = topLeft,
                                        size = innerSize,
                                        cornerRadius = cr,
                                        style = dashStroke,
                                    )
                                }
                            }
                        } else {
                            Modifier
                        },
                    )
                    .liquidPress(enabled = ctaEnabled, onClick = onCtaClick),
                contentAlignment = Alignment.Center,
            ) {
                if (ctaIcon != null) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterStart)
                            .padding(start = 8.dp)
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(if (ctaEnabled) KenjiColors.OnPrimary else KenjiColors.SurfaceInset),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = ctaIcon,
                            contentDescription = null,
                            tint = if (ctaEnabled) KenjiColors.Primary else KenjiColors.Muted,
                            modifier = Modifier.size(14.dp),
                        )
                    }
                }
                Text(
                    text = ctaText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = fg,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    modifier = Modifier.padding(horizontal = if (ctaIcon != null) 48.dp else 18.dp),
                )
            }
        }
    }
}

private fun stepHhMm(current: String, deltaMinutes: Int): String {
    val parsed = IstDate.parseStrictIstTime(current)
    val baseMin = if (parsed != null) parsed.hour * 60 + parsed.minute else 7 * 60
    val total = ((baseMin + deltaMinutes) % (24 * 60) + (24 * 60)) % (24 * 60)
    return "%02d:%02d".format(total / 60, total % 60)
}

@Composable
private fun TodayTimeStepperCard(
    timeIst: String,
    onTimeChange: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    var editing by remember { mutableStateOf(false) }
    val isValid = IstDate.isValidHhMm(timeIst)
    val haptics = LocalHapticFeedback.current

    val stepperShape = remember {
        RoundedCornerShape(topStart = 14.dp, topEnd = 36.dp, bottomEnd = 14.dp, bottomStart = 36.dp)
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(stepperShape)
            .background(KenjiColors.SurfaceInset)
            .border(
                1.dp,
                if (isValid) KenjiColors.HairlineSubtle else KenjiColors.TerracottaRim,
                stepperShape,
            )
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(KenjiColors.SurfaceElevated)
                    .border(1.dp, KenjiColors.HairlineTop, CircleShape)
                    .liquidPress {
                        editing = false
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onTimeChange(stepHhMm(timeIst, -15))
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Lucide.Minus,
                    contentDescription = "Minus 15 minutes",
                    tint = KenjiColors.Primary,
                    modifier = Modifier.size(18.dp),
                )
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .clickable { editing = !editing }
                    .padding(horizontal = 12.dp, vertical = 2.dp),
            ) {
                Text(
                    text = "TIME",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = if (isValid) KenjiColors.Muted else KenjiColors.Terracotta,
                        letterSpacing = 1.sp,
                    ),
                )
                if (editing) {
                    BasicTextField(
                        value = timeIst,
                        onValueChange = { raw ->
                            val cleaned = raw.filter { it.isDigit() || it == ':' }.take(5)
                            onTimeChange(cleaned)
                        },
                        singleLine = true,
                        textStyle = MaterialTheme.typography.headlineMedium.copy(
                            fontFamily = KenjiSerif,
                            fontSize = 32.sp,
                            lineHeight = 36.sp,
                            color = KenjiColors.Primary,
                            textAlign = TextAlign.Center,
                        ),
                        cursorBrush = SolidColor(KenjiColors.Sage),
                        modifier = Modifier.width(104.dp),
                    )
                } else {
                    Text(
                        text = timeIst,
                        fontFamily = KenjiSerif,
                        fontSize = 32.sp,
                        lineHeight = 36.sp,
                        color = KenjiColors.Primary,
                    )
                }
            }

            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(KenjiColors.SurfaceElevated)
                    .border(1.dp, KenjiColors.HairlineTop, CircleShape)
                    .liquidPress {
                        editing = false
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onTimeChange(stepHhMm(timeIst, 15))
                    },
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Lucide.Plus,
                    contentDescription = "Plus 15 minutes",
                    tint = KenjiColors.Primary,
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}

@Composable
private fun TodayDayModeRow(
    selected: DayMode,
    onSelect: (DayMode) -> Unit,
    modifier: Modifier = Modifier,
    tileHeight: androidx.compose.ui.unit.Dp = 56.dp,
) {
    val haptics = LocalHapticFeedback.current
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = "DAY MODE",
            style = MaterialTheme.typography.labelSmall.copy(
                color = KenjiColors.Muted,
                letterSpacing = 1.sp,
            ),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MODE_TAG_OPTIONS.forEach { mode ->
                val isSelected = mode == selected
                val isCrunch = mode == DayMode.CRUNCH
                val bgColor = when {
                    isSelected && isCrunch -> KenjiColors.TerracottaSurface
                    isSelected -> KenjiColors.SageSurface
                    else -> KenjiColors.SurfaceInset
                }
                val borderColor = when {
                    isSelected && isCrunch -> KenjiColors.Terracotta
                    isSelected -> KenjiColors.Sage
                    else -> KenjiColors.HairlineSubtle
                }
                val textColor = when {
                    isSelected && isCrunch -> KenjiColors.Terracotta
                    isSelected -> KenjiColors.Primary
                    else -> KenjiColors.Secondary
                }
                val modeIcon = when (mode) {
                    DayMode.NORMAL -> Lucide.Circle
                    DayMode.CRUNCH -> Lucide.Zap
                    DayMode.FLOOR -> Lucide.Minus
                    DayMode.REST -> Lucide.Moon
                }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .height(tileHeight)
                        .clip(RoundedCornerShape(14.dp))
                        .background(bgColor)
                        .border(if (isSelected) 1.5.dp else 1.dp, borderColor, RoundedCornerShape(14.dp))
                        .liquidPress {
                            if (!isSelected) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelect(mode)
                            }
                        },
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp, Alignment.CenterVertically),
                ) {
                    Icon(
                        imageVector = modeIcon,
                        contentDescription = null,
                        tint = textColor,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = mode.name.lowercase().replaceFirstChar { it.uppercase() },
                        maxLines = 1,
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

@Composable
private fun StreakSheetContent(
    todayIst: IstDate,
    evaluation: StreakEvaluation,
    weekOffset: Int,
    onWeekOffsetChange: (Int) -> Unit,
    onStartTodayStone: () -> Unit,
    onDismiss: () -> Unit,
) {
    val rangeFormatter = remember { DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH) }
    val weekDotsCurrent = remember(todayIst, weekOffset, evaluation.dayStatesByIso) {
        TodaySchedulePlanner.weekDots(todayIst, weekOffset, evaluation.dayStatesByIso)
    }
    val weekTitle = when {
        weekOffset == 0 -> "This week"
        weekOffset == 1 -> "Next week"
        weekOffset == -1 -> "Last week"
        weekOffset < -1 -> "${-weekOffset}w ago"
        else -> "Week +$weekOffset"
    }
    val weekRange = remember(weekDotsCurrent, rangeFormatter) {
        if (weekDotsCurrent.isEmpty()) "" else {
            val start = weekDotsCurrent.first().date.toLocalDate().dayOfMonth
            val end = weekDotsCurrent.last().date.toLocalDate().format(rangeFormatter)
            "$start to $end"
        }
    }
    val isCurrentZero = evaluation.streakDays == 0
    val todayDotState = evaluation.dayStatesByIso[todayIst.iso]
    val todayDone = todayDotState == StreakDayState.ACTIVE || todayDotState == StreakDayState.FROZEN

    val animatedStreak by animateIntAsState(
        targetValue = evaluation.streakDays,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "current_streak_count",
    )
    val animatedLongest by animateIntAsState(
        targetValue = evaluation.longestStreakDays,
        animationSpec = tween(durationMillis = 360, easing = FastOutSlowInEasing),
        label = "longest_streak_count",
    )
    val cardsEnterScale = remember { Animatable(0.97f) }
    LaunchedEffect(Unit) {
        cardsEnterScale.animateTo(1f, KenjiMotion.SmoothSpring)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        TodaySheetTopHeader(
            title = "Consistency",
            subtitle = "Cross the week, one stone a day",
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min)
                .graphicsLayer {
                    val s = cardsEnterScale.value
                    scaleX = s
                    scaleY = s
                },
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val currentBg by animateColorAsState(
                targetValue = if (isCurrentZero) KenjiColors.TerracottaSurface else KenjiColors.SageSurface,
                animationSpec = tween(260, easing = FastOutSlowInEasing),
                label = "streak_current_bg",
            )
            val currentRim by animateColorAsState(
                targetValue = if (isCurrentZero) KenjiColors.TerracottaRim else KenjiColors.SageRim,
                animationSpec = tween(260, easing = FastOutSlowInEasing),
                label = "streak_current_rim",
            )
            val currentAccent by animateColorAsState(
                targetValue = if (isCurrentZero) KenjiColors.Terracotta else KenjiColors.Sage,
                animationSpec = tween(260, easing = FastOutSlowInEasing),
                label = "streak_current_accent",
            )
            val leftShape = RoundedCornerShape(
                topStart = 44.dp,
                topEnd = 18.dp,
                bottomEnd = 22.dp,
                bottomStart = 44.dp,
            )
            Column(
                modifier = Modifier
                    .weight(1.25f)
                    .fillMaxHeight()
                    .clip(leftShape)
                    .drawBehind { drawRect(currentBg) }
                    .border(1.dp, currentRim, leftShape)
                    .padding(horizontal = 18.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "${animatedStreak}d",
                    style = KenjiTabular.copy(
                        fontSize = 46.sp,
                        lineHeight = 50.sp,
                        fontWeight = FontWeight.Bold,
                        color = currentAccent,
                    ),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Current streak",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = currentAccent,
                        fontWeight = FontWeight.Medium,
                    ),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
            }

            val rightShape = RoundedCornerShape(
                topStart = 18.dp,
                topEnd = 44.dp,
                bottomEnd = 44.dp,
                bottomStart = 18.dp,
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(rightShape)
                    .background(KenjiColors.SurfaceInset)
                    .border(1.dp, KenjiColors.HairlineSubtle, rightShape)
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "${animatedLongest}d",
                    style = KenjiTabular.copy(
                        fontSize = 32.sp,
                        lineHeight = 36.sp,
                        fontWeight = FontWeight.Bold,
                        color = KenjiColors.Primary,
                    ),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Longest",
                    style = MaterialTheme.typography.labelMedium.copy(color = KenjiColors.Secondary),
                    textAlign = TextAlign.Center,
                    maxLines = 1,
                )
            }
        }

        val stoneAnchors = remember {
            listOf(
                Offset(0.14f, 0.24f), // Mon
                Offset(0.41f, 0.14f), // Tue
                Offset(0.69f, 0.29f), // Wed
                Offset(0.84f, 0.56f), // Thu
                Offset(0.57f, 0.65f), // Fri
                Offset(0.30f, 0.54f), // Sat
                Offset(0.18f, 0.83f), // Sun
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(276.dp),
        ) {
            AnimatedContent(
                targetState = weekOffset,
                transitionSpec = {
                    val forward = targetState > initialState
                    val sign = if (forward) 1 else -1
                    (
                        slideInHorizontally(tween(280, easing = FastOutSlowInEasing)) { sign * (it / 4) } +
                            fadeIn(tween(240, easing = FastOutSlowInEasing))
                        )
                        .togetherWith(
                            slideOutHorizontally(tween(220, easing = FastOutSlowInEasing)) { -sign * (it / 4) } +
                                fadeOut(tween(180)),
                        )
                },
                label = "streak_week_slide",
            ) { targetOffset ->
                val dotsForWeek = remember(todayIst, targetOffset, evaluation.dayStatesByIso) {
                    TodaySchedulePlanner.weekDots(todayIst, targetOffset, evaluation.dayStatesByIso)
                }

                val stoneScales = remember(targetOffset) { List(7) { Animatable(0.88f) } }
                val stoneAlphas = remember(targetOffset) { List(7) { Animatable(0f) } }
                val pathAlpha = remember(targetOffset) { Animatable(0f) }

                LaunchedEffect(targetOffset) {
                    launch {
                        pathAlpha.animateTo(1f, tween(280, easing = FastOutSlowInEasing))
                    }
                    for (i in 0 until 7) {
                        launch {
                            delay(i * 28L)
                            launch { stoneAlphas[i].animateTo(1f, tween(220, easing = FastOutSlowInEasing)) }
                            stoneScales[i].animateTo(1f, KenjiMotion.SmoothSpring)
                        }
                    }
                }

                val dotColor = KenjiColors.Sage
                Layout(
                    content = {
                        dotsForWeek.take(7).forEachIndexed { idx, dot ->
                            key(dot.date.iso) {
                                val isToday = dot.date.iso == todayIst.iso
                                SteppingStoneNode(
                                    dot = dot,
                                    index = idx,
                                    isToday = isToday,
                                    todayDone = todayDone,
                                    scaleProvider = { stoneScales[idx].value },
                                    alphaProvider = { stoneAlphas[idx].value },
                                    onStartTodayStone = onStartTodayStone,
                                )
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxSize()
                        .drawWithCache {
                            val path = Path().apply {
                                stoneAnchors.forEachIndexed { i, anchor ->
                                    val pt = Offset(size.width * anchor.x, size.height * anchor.y)
                                    if (i == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
                                }
                            }
                            val stroke = Stroke(
                                width = 2.5.dp.toPx(),
                                cap = StrokeCap.Round,
                                pathEffect = PathEffect.dashPathEffect(
                                    floatArrayOf(2.dp.toPx(), 10.dp.toPx()),
                                    0f,
                                ),
                            )
                            onDrawBehind {
                                drawPath(
                                    path = path,
                                    color = dotColor.copy(alpha = 0.55f * pathAlpha.value),
                                    style = stroke,
                                )
                            }
                        },
                ) { measurables, constraints ->
                    val w = constraints.maxWidth.toFloat()
                    val h = constraints.maxHeight.toFloat()
                    val childConstraints = Constraints()
                    val placeables = measurables.map { it.measure(childConstraints) }
                    layout(constraints.maxWidth, constraints.maxHeight) {
                        placeables.forEachIndexed { idx, placeable ->
                            if (idx < stoneAnchors.size) {
                                val anchor = stoneAnchors[idx]
                                val x = (w * anchor.x - placeable.width / 2f).roundToInt()
                                val y = (h * anchor.y - placeable.height / 2f).roundToInt()
                                placeable.placeRelative(x, y)
                            }
                        }
                    }
                }
            }

            // Fixed bottom-right week switcher so tap targets stay steady during slide transitions
            Column(
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 4.dp, bottom = 8.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .liquidPress(enabled = weekOffset > -4) {
                                onWeekOffsetChange(weekOffset - 1)
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Lucide.ChevronLeft,
                            contentDescription = "Previous week",
                            tint = if (weekOffset > -4) KenjiColors.Secondary else KenjiColors.Muted,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                    AnimatedContent(
                        targetState = weekTitle,
                        transitionSpec = {
                            (slideInVertically(tween(180)) { it / 2 } + fadeIn(tween(180)))
                                .togetherWith(slideOutVertically(tween(140)) { -it / 2 } + fadeOut(tween(140)))
                        },
                        label = "streak_week_title",
                    ) { title ->
                        Text(
                            text = title,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = KenjiColors.Primary,
                                fontWeight = FontWeight.Medium,
                            ),
                            maxLines = 1,
                        )
                    }
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .liquidPress(enabled = weekOffset < 1) {
                                onWeekOffsetChange(weekOffset + 1)
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            imageVector = Lucide.ChevronRight,
                            contentDescription = "Next week",
                            tint = if (weekOffset < 1) KenjiColors.Secondary else KenjiColors.Muted,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
                if (weekRange.isNotEmpty()) {
                    Text(
                        text = weekRange,
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = KenjiColors.Muted,
                            letterSpacing = 0.sp,
                        ),
                    )
                }
            }
        }

        TodaySheetFooter(
            ctaText = if (todayDone) "Done for today" else "Start today's stone",
            onDismiss = onDismiss,
            onCtaClick = if (todayDone) onDismiss else onStartTodayStone,
        )
        Spacer(modifier = Modifier.height(6.dp))
    }
}

@Composable
private fun SteppingStoneNode(
    dot: StreakDayDot,
    index: Int,
    isToday: Boolean,
    todayDone: Boolean,
    scaleProvider: () -> Float,
    alphaProvider: () -> Float,
    onStartTodayStone: () -> Unit,
) {
    val local = remember(dot.date.iso) { dot.date.toLocalDate() }
    val stoneSize = if (isToday) 78.dp else if (index % 2 == 0) 64.dp else 56.dp
    val bg by animateColorAsState(
        targetValue = when {
            dot.state == StreakDayState.ACTIVE -> KenjiColors.SageSurface
            dot.state == StreakDayState.FROZEN -> KenjiColors.FrozenSurface
            isToday -> KenjiColors.TerracottaSurface
            else -> KenjiColors.SurfaceCard
        },
        animationSpec = tween(240, easing = FastOutSlowInEasing),
        label = "stone_bg_${dot.date.iso}",
    )
    // Plain red/terracotta circle focus for today; semantic rim for other days
    val borderColor = when {
        isToday -> KenjiColors.Terracotta
        dot.state == StreakDayState.ACTIVE -> KenjiColors.SageRim
        dot.state == StreakDayState.FROZEN -> KenjiColors.Frozen
        else -> KenjiColors.HairlineTop
    }
    val borderW = if (isToday) 2.5.dp else 1.dp
    val pressMod = if (isToday && !todayDone) {
        Modifier.liquidPress(onClick = onStartTodayStone)
    } else {
        Modifier
    }

    Box(
        modifier = Modifier
            .size(stoneSize)
            .graphicsLayer {
                val s = scaleProvider()
                scaleX = s
                scaleY = s
                alpha = alphaProvider()
            }
            .clip(CircleShape)
            .drawBehind { drawRect(bg) }
            .border(borderW, borderColor, CircleShape)
            .then(pressMod),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = local.dayOfMonth.toString(),
                style = KenjiTabular.copy(
                    fontSize = if (isToday) 22.sp else 17.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (dot.state == StreakDayState.UPCOMING && !isToday) KenjiColors.Secondary else KenjiColors.Primary,
                ),
            )
            Text(
                text = if (isToday) "TODAY" else local.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ENGLISH),
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = if (isToday) 10.sp else 11.sp,
                    fontWeight = if (isToday) FontWeight.Bold else FontWeight.Normal,
                    letterSpacing = if (isToday) 0.6.sp else 0.sp,
                    color = if (isToday) borderColor else KenjiColors.Secondary,
                ),
            )
        }
    }
}

private fun interpolateMovedScheduleBlock(
    blocks: List<ScheduleBlockEntity>,
    movedId: String,
): List<ScheduleBlockEntity> {
    val idx = blocks.indexOfFirst { it.id == movedId }
    if (idx < 0) return blocks

    fun toMin(hhmm: String): Int {
        val t = IstDate.parseStrictIstTime(hhmm) ?: return 12 * 60
        return t.hour * 60 + t.minute
    }

    val prevMin = if (idx > 0) toMin(blocks[idx - 1].startTimeIst) else null
    val nextMin = if (idx < blocks.lastIndex) toMin(blocks[idx + 1].startTimeIst) else null
    val rawMin = when {
        prevMin != null && nextMin != null -> (prevMin + nextMin) / 2
        prevMin == null && nextMin != null -> (nextMin - 60).coerceAtLeast(6 * 60)
        prevMin != null && nextMin == null -> (prevMin + 60).coerceAtMost(22 * 60 + 30)
        else -> toMin(blocks[idx].startTimeIst)
    }
    val rounded = ((rawMin + 2) / 5) * 5
    val clamped = rounded.coerceIn(5 * 60, 23 * 60 + 30)
    val newTimeStr = "%02d:%02d".format(clamped / 60, clamped % 60)
    val newWindow = TodaySchedulePlanner.windowFor(java.time.LocalTime.of(clamped / 60, clamped % 60))

    return blocks.mapIndexed { i, item ->
        if (i == idx) {
            item.copy(startTimeIst = newTimeStr, window = newWindow.name)
        } else {
            item
        }
    }
}

@Composable
private fun DailySchedule24hWheel(
    blocks: List<ScheduleBlockEntity>,
    modifier: Modifier = Modifier,
) {
    val enabledBlocks = remember(blocks) { blocks.filter { it.isEnabled } }
    val trackColor = KenjiColors.SurfaceInset
    val majorTickColor = KenjiColors.Secondary.copy(alpha = 0.65f)
    val minorTickColor = KenjiColors.HairlineTop
    val ankiColor = KenjiColors.Terracotta
    val studyColor = KenjiColors.Sage
    val otherColor = KenjiColors.Primary

    Box(
        modifier = modifier.size(164.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(126.dp)
                .drawWithCache {
                    val strokePx = 12.dp.toPx()
                    val pad = strokePx / 2f + 3.dp.toPx()
                    val arcSize = Size(size.width - pad * 2f, size.height - pad * 2f)
                    val arcTopLeft = Offset(pad, pad)
                    val stroke = Stroke(width = strokePx, cap = StrokeCap.Butt)
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val outerR = size.minDimension / 2f

                    val wedges = enabledBlocks.mapNotNull { b ->
                        val parsed = IstDate.parseStrictIstTime(b.startTimeIst) ?: return@mapNotNull null
                        val startMin = parsed.hour * 60 + parsed.minute
                        val startDeg = -90f + (startMin / 1440f) * 360f
                        val sweepDeg = ((b.targetMin.coerceAtLeast(10) / 1440f) * 360f).coerceAtLeast(7f)
                        val color = when {
                            b.defaultKind == SessionKind.ANKI.name -> ankiColor
                            b.pillar == Pillar.OTHER.name -> otherColor
                            else -> studyColor
                        }
                        Triple(startDeg, sweepDeg, color)
                    }

                    onDrawBehind {
                        drawArc(
                            color = trackColor,
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = arcTopLeft,
                            size = arcSize,
                            style = stroke,
                        )
                        for (h in 0 until 8) {
                            val isCardinal = h % 2 == 0
                            val angle = Math.toRadians((h * 45 - 90).toDouble())
                            val cosA = cos(angle).toFloat()
                            val sinA = sin(angle).toFloat()
                            val len = if (isCardinal) 7.dp.toPx() else 4.dp.toPx()
                            drawLine(
                                color = if (isCardinal) majorTickColor else minorTickColor,
                                start = Offset(center.x + (outerR - len) * cosA, center.y + (outerR - len) * sinA),
                                end = Offset(center.x + outerR * cosA, center.y + outerR * sinA),
                                strokeWidth = if (isCardinal) 1.8.dp.toPx() else 1.2.dp.toPx(),
                                cap = StrokeCap.Round,
                            )
                        }
                        for (i in wedges.indices) {
                            val (startDeg, sweepDeg, color) = wedges[i]
                            drawArc(
                                color = color,
                                startAngle = startDeg,
                                sweepAngle = sweepDeg,
                                useCenter = false,
                                topLeft = arcTopLeft,
                                size = arcSize,
                                style = stroke,
                            )
                        }
                    }
                },
        )
        Text(
            text = "00",
            style = KenjiTabularCounter.copy(fontSize = 11.sp, color = KenjiColors.Secondary),
            modifier = Modifier.align(Alignment.TopCenter),
        )
        Text(
            text = "06",
            style = KenjiTabularCounter.copy(fontSize = 11.sp, color = KenjiColors.Secondary),
            modifier = Modifier.align(Alignment.CenterEnd),
        )
        Text(
            text = "12",
            style = KenjiTabularCounter.copy(fontSize = 11.sp, color = KenjiColors.Secondary),
            modifier = Modifier.align(Alignment.BottomCenter),
        )
        Text(
            text = "18",
            style = KenjiTabularCounter.copy(fontSize = 11.sp, color = KenjiColors.Secondary),
            modifier = Modifier.align(Alignment.CenterStart),
        )
    }
}

private enum class BlockTypeOption(val label: String, val pillar: Pillar, val defaultKind: SessionKind) {
    STUDY("Study", Pillar.CBSE, SessionKind.SOLVE_PEN),
    LANGUAGE("Language", Pillar.LANGUAGE, SessionKind.IMMERSION),
    OTHERS("Others", Pillar.OTHER, SessionKind.OTHER),
}

private enum class BlockRepeatOption(val label: String, val mask: String) {
    EVERY_DAY("Every day", "ALL"),
    WEEKDAYS("Weekdays", "WEEKDAY"),
    WEEKENDS("Weekends", "WEEKEND"),
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ScheduleEditorSheetContent(
    blocks: List<ScheduleBlockEntity>,
    waitingCount: Int,
    showForm: Boolean,
    onShowFormChange: (Boolean) -> Unit,
    newBlockTrigger: Int,
    onOpenWaiting: () -> Unit,
    onSaveBlock: (String?, IstWindow, String, String, Pillar, SessionKind, Int, String) -> Unit,
    onToggleBlock: (String, Boolean) -> Unit,
    onReorderBlocks: (List<ScheduleBlockEntity>) -> Unit,
    onDeleteBlock: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    var editingId by remember { mutableStateOf<String?>(null) }
    var title by remember { mutableStateOf("") }
    var startTimeIst by remember { mutableStateOf("14:00") }
    var targetMinText by remember { mutableStateOf("30") }
    var pillar by remember { mutableStateOf(Pillar.CBSE) }
    var defaultKind by remember { mutableStateOf(SessionKind.SOLVE_PEN) }
    var daysMask by remember { mutableStateOf("ALL") }

    LaunchedEffect(newBlockTrigger) {
        if (newBlockTrigger > 0) {
            editingId = null
            title = ""
            startTimeIst = "14:00"
            targetMinText = "30"
            pillar = Pillar.CBSE
            defaultKind = SessionKind.SOLVE_PEN
            daysMask = "ALL"
            onShowFormChange(true)
        }
    }

    var localBlocks by remember { mutableStateOf(blocks) }
    var draggedId by remember { mutableStateOf<String?>(null) }
    var dragStartIndex by remember { mutableIntStateOf(-1) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }
    var rowHeightPx by remember { mutableIntStateOf(160) }

    LaunchedEffect(blocks) {
        if (draggedId == null) {
            localBlocks = blocks
        }
    }

    val currentBlocks by rememberUpdatedState(localBlocks)
    val currentOnReorder by rememberUpdatedState(onReorderBlocks)
    val timeValid = IstDate.isValidHhMm(startTimeIst)
    val targetMin = (targetMinText.toIntOrNull() ?: 30).coerceIn(5, 360)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(572.dp)
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TodaySheetTopHeader(
            title = if (!showForm) "Schedule" else if (editingId == null) "New Block" else "Edit Block",
            kicker = if (showForm) "SCHEDULE" else null,
            kickerColor = KenjiColors.Sage,
        )

        AnimatedContent(
            targetState = showForm,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            transitionSpec = {
                (
                    fadeIn(tween(240, easing = FastOutSlowInEasing)) +
                        slideInVertically(tween(260, easing = FastOutSlowInEasing)) { it / 18 }
                    ) togetherWith (
                    fadeOut(tween(160)) +
                        slideOutVertically(tween(160)) { -it / 18 }
                    )
            },
            label = "schedule_editor_transition",
        ) { isForm ->
            if (isForm) {
                val previewShape = remember {
                    RoundedCornerShape(topStart = 32.dp, topEnd = 14.dp, bottomEnd = 32.dp, bottomStart = 32.dp)
                }
                val domeShape = remember {
                    RoundedCornerShape(topStart = 38.dp, topEnd = 38.dp, bottomEnd = 16.dp, bottomStart = 16.dp)
                }
                val invertedDomeShape = remember {
                    RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomEnd = 38.dp, bottomStart = 38.dp)
                }
                val endTimeIst = stepHhMm(startTimeIst, targetMin)
                val selectedType = when (pillar) {
                    Pillar.LANGUAGE -> BlockTypeOption.LANGUAGE
                    Pillar.OTHER -> BlockTypeOption.OTHERS
                    else -> BlockTypeOption.STUDY
                }
                val selectedRepeat = when (daysMask) {
                    "WEEKDAY" -> BlockRepeatOption.WEEKDAYS
                    "WEEKEND" -> BlockRepeatOption.WEEKENDS
                    else -> BlockRepeatOption.EVERY_DAY
                }
                val previewBg by animateColorAsState(
                    targetValue = when (pillar) {
                        Pillar.CBSE -> KenjiColors.SageSurface
                        Pillar.LANGUAGE -> KenjiColors.TerracottaSurface
                        else -> KenjiColors.SurfaceCard
                    },
                    animationSpec = tween(220),
                    label = "preview_bg",
                )
                val previewRim by animateColorAsState(
                    targetValue = when (pillar) {
                        Pillar.CBSE -> KenjiColors.SageRim
                        Pillar.LANGUAGE -> KenjiColors.TerracottaRim
                        else -> KenjiColors.HairlineTop
                    },
                    animationSpec = tween(220),
                    label = "preview_rim",
                )
                val previewAccent by animateColorAsState(
                    targetValue = when (pillar) {
                        Pillar.CBSE -> KenjiColors.Sage
                        Pillar.LANGUAGE -> KenjiColors.Terracotta
                        else -> KenjiColors.Primary
                    },
                    animationSpec = tween(220),
                    label = "preview_accent",
                )

                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    // Live preview card (compact)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(previewShape)
                            .drawBehind { drawRect(previewBg) }
                            .border(1.dp, previewRim, previewShape)
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(42.dp)
                                .clip(CircleShape)
                                .border(2.5.dp, previewAccent, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "$targetMin",
                                style = KenjiTabular.copy(
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = KenjiColors.Primary,
                                ),
                            )
                        }
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(1.dp),
                        ) {
                            Text(
                                text = "${if (timeValid) startTimeIst else "--:--"} – $endTimeIst · ${selectedType.label}",
                                style = KenjiTabularCounter.copy(
                                    fontSize = 11.sp,
                                    color = KenjiColors.Secondary,
                                    fontWeight = FontWeight.Normal,
                                ),
                                maxLines = 1,
                            )
                            Text(
                                text = title.ifBlank { "Your block title" },
                                fontFamily = KenjiSerif,
                                fontSize = 18.sp,
                                lineHeight = 22.sp,
                                color = if (title.isBlank()) KenjiColors.Secondary else KenjiColors.Primary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    KenjiTonalField(
                        value = title,
                        onValueChange = { title = it },
                        label = "Block Title",
                        placeholder = "e.g. Evening Physics Drill",
                        openInPopup = true,
                    )

                    // Side-by-side compact dome STARTS + inverted-dome MINUTES cards
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Min),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(domeShape)
                                .background(KenjiColors.SurfaceCard)
                                .border(1.dp, KenjiColors.HairlineSubtle, domeShape)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "STARTS",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = KenjiColors.Muted,
                                    letterSpacing = 1.sp,
                                ),
                            )
                            Text(
                                text = startTimeIst,
                                fontFamily = KenjiSerif,
                                fontSize = 26.sp,
                                lineHeight = 30.sp,
                                color = KenjiColors.Primary,
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(width = 44.dp, height = 34.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(KenjiColors.SurfaceElevated)
                                        .border(1.dp, KenjiColors.HairlineTop, RoundedCornerShape(11.dp))
                                        .liquidPress {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            startTimeIst = stepHhMm(startTimeIst, -15)
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Lucide.Minus, contentDescription = "-15m", tint = KenjiColors.Primary, modifier = Modifier.size(15.dp))
                                }
                                Box(
                                    modifier = Modifier
                                        .size(width = 44.dp, height = 34.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(KenjiColors.SurfaceElevated)
                                        .border(1.dp, KenjiColors.HairlineTop, RoundedCornerShape(11.dp))
                                        .liquidPress {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            startTimeIst = stepHhMm(startTimeIst, 15)
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Lucide.Plus, contentDescription = "+15m", tint = KenjiColors.Primary, modifier = Modifier.size(15.dp))
                                }
                            }
                        }

                        Column(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                                .clip(invertedDomeShape)
                                .background(KenjiColors.SurfaceCard)
                                .border(1.dp, KenjiColors.HairlineSubtle, invertedDomeShape)
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "MINUTES",
                                style = MaterialTheme.typography.labelSmall.copy(
                                    color = KenjiColors.Muted,
                                    letterSpacing = 1.sp,
                                ),
                            )
                            Text(
                                text = "$targetMin",
                                style = KenjiTabular.copy(
                                    fontSize = 26.sp,
                                    lineHeight = 30.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = KenjiColors.Primary,
                                ),
                            )
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(width = 44.dp, height = 34.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(KenjiColors.SurfaceElevated)
                                        .border(1.dp, KenjiColors.HairlineTop, RoundedCornerShape(11.dp))
                                        .liquidPress {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            targetMinText = (targetMin - 5).coerceAtLeast(5).toString()
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Lucide.Minus, contentDescription = "-5m", tint = KenjiColors.Primary, modifier = Modifier.size(15.dp))
                                }
                                Box(
                                    modifier = Modifier
                                        .size(width = 44.dp, height = 34.dp)
                                        .clip(RoundedCornerShape(11.dp))
                                        .background(KenjiColors.SurfaceElevated)
                                        .border(1.dp, KenjiColors.HairlineTop, RoundedCornerShape(11.dp))
                                        .liquidPress {
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            targetMinText = (targetMin + 5).coerceAtMost(360).toString()
                                        },
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Icon(Lucide.Plus, contentDescription = "+5m", tint = KenjiColors.Primary, modifier = Modifier.size(15.dp))
                                }
                            }
                        }
                    }

                    // Inline fluid morphing TYPE segmented control
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "TYPE",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = KenjiColors.Muted,
                                letterSpacing = 1.sp,
                            ),
                        )
                        KenjiSegmentedControl(
                            options = BlockTypeOption.entries,
                            selected = selectedType,
                            label = { it.label },
                            onSelect = { opt ->
                                pillar = opt.pillar
                                defaultKind = opt.defaultKind
                            },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    // Inline fluid morphing REPEAT segmented control
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Text(
                            text = "REPEAT",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = KenjiColors.Muted,
                                letterSpacing = 1.sp,
                            ),
                        )
                        KenjiSegmentedControl(
                            options = BlockRepeatOption.entries,
                            selected = selectedRepeat,
                            label = { it.label },
                            onSelect = { opt -> daysMask = opt.mask },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }

                    Spacer(modifier = Modifier.weight(1f))

                    val currentEditId = editingId
                    if (currentEditId != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                                .clip(RoundedCornerShape(21.dp))
                                .background(KenjiColors.TerracottaSurface)
                                .border(1.dp, KenjiColors.TerracottaRim, RoundedCornerShape(21.dp))
                                .liquidPress {
                                    onDeleteBlock(currentEditId)
                                    onShowFormChange(false)
                                }
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                Lucide.Trash2,
                                contentDescription = "Delete",
                                tint = KenjiColors.Terracotta,
                                modifier = Modifier.size(14.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Delete Block",
                                style = MaterialTheme.typography.labelMedium.copy(color = KenjiColors.Terracotta),
                            )
                        }
                    }

                    TodaySheetFooter(
                        ctaText = if (editingId == null) "Add Block" else "Save Block",
                        onDismiss = { onShowFormChange(false) },
                        onCtaClick = {
                            val parsed = IstDate.parseStrictIstTime(startTimeIst) ?: return@TodaySheetFooter
                            val derivedWindow = TodaySchedulePlanner.windowFor(parsed)
                            onSaveBlock(
                                editingId,
                                derivedWindow,
                                startTimeIst.trim(),
                                title,
                                pillar,
                                defaultKind,
                                targetMin,
                                daysMask,
                            )
                            onShowFormChange(false)
                        },
                        ctaEnabled = title.isNotBlank() && targetMin > 0 && timeValid,
                        dashedWhenDisabled = true,
                        disabledHint = if (title.isBlank()) "Add a title to continue" else null,
                    )
                }
            } else {
                val blockRowShape = remember {
                    RoundedCornerShape(
                        topStart = 24.dp,
                        bottomStart = 24.dp,
                        topEnd = 14.dp,
                        bottomEnd = 14.dp,
                    )
                }
                Column(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.Center,
                    ) {
                        DailySchedule24hWheel(blocks = localBlocks)
                    }

                    if (localBlocks.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth(),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "No schedule blocks yet. Tap + to create one.",
                                style = MaterialTheme.typography.bodyMedium.copy(color = KenjiColors.Secondary),
                                textAlign = TextAlign.Center,
                                modifier = Modifier.padding(horizontal = 16.dp),
                            )
                        }
                    } else {
                        LazyColumn(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .clipToBounds(),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            contentPadding = PaddingValues(vertical = 2.dp),
                        ) {
                            items(
                                items = localBlocks,
                                key = { it.id },
                                contentType = { "schedule_block" },
                            ) { b ->
                                val isDragged = b.id == draggedId
                                val accentColor = when {
                                    b.defaultKind == SessionKind.ANKI.name -> KenjiColors.Terracotta
                                    b.pillar == Pillar.OTHER.name -> KenjiColors.Primary
                                    else -> KenjiColors.Sage
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .animateItem()
                                        .heightIn(min = 60.dp)
                                        .zIndex(if (isDragged) 2f else 0f)
                                        .graphicsLayer {
                                            translationY = if (isDragged) dragOffsetY else 0f
                                            val s = if (isDragged) 1.02f else 1f
                                            scaleX = s
                                            scaleY = s
                                        }
                                        .onSizeChanged { if (it.height > 0) rowHeightPx = it.height }
                                        .clip(blockRowShape)
                                        .background(KenjiColors.SurfaceCard)
                                        .border(1.dp, KenjiColors.HairlineSubtle, blockRowShape)
                                        .combinedClickable(
                                            onClick = {
                                                editingId = b.id
                                                title = b.title
                                                startTimeIst = b.startTimeIst
                                                targetMinText = b.targetMin.toString()
                                                pillar = runCatching { Pillar.valueOf(b.pillar) }.getOrDefault(Pillar.CBSE)
                                                defaultKind = runCatching { SessionKind.valueOf(b.defaultKind) }.getOrDefault(SessionKind.SOLVE_PEN)
                                                daysMask = b.daysMask
                                                onShowFormChange(true)
                                            },
                                            onLongClick = {
                                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                                editingId = b.id
                                                title = b.title
                                                startTimeIst = b.startTimeIst
                                                targetMinText = b.targetMin.toString()
                                                pillar = runCatching { Pillar.valueOf(b.pillar) }.getOrDefault(Pillar.CBSE)
                                                defaultKind = runCatching { SessionKind.valueOf(b.defaultKind) }.getOrDefault(SessionKind.SOLVE_PEN)
                                                daysMask = b.daysMask
                                                onShowFormChange(true)
                                            },
                                        )
                                        .padding(horizontal = 10.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .pointerInput(b.id) {
                                                detectVerticalDragGestures(
                                                    onDragStart = {
                                                        draggedId = b.id
                                                        dragStartIndex = currentBlocks.indexOfFirst { it.id == b.id }
                                                        dragOffsetY = 0f
                                                    },
                                                    onVerticalDrag = { change, dragAmount ->
                                                        change.consume()
                                                        val list = currentBlocks.toMutableList()
                                                        var curIdx = list.indexOfFirst { it.id == b.id }
                                                        if (curIdx < 0) return@detectVerticalDragGestures
                                                        dragOffsetY += dragAmount
                                                        val step = rowHeightPx.coerceAtLeast(1)
                                                        while (dragOffsetY > step * 0.55f && curIdx < list.lastIndex) {
                                                            val item = list.removeAt(curIdx)
                                                            list.add(curIdx + 1, item)
                                                            curIdx += 1
                                                            dragOffsetY -= step
                                                        }
                                                        while (dragOffsetY < -step * 0.55f && curIdx > 0) {
                                                            val item = list.removeAt(curIdx)
                                                            list.add(curIdx - 1, item)
                                                            curIdx -= 1
                                                            dragOffsetY += step
                                                        }
                                                        localBlocks = list
                                                    },
                                                    onDragEnd = {
                                                        val finalIdx = currentBlocks.indexOfFirst { it.id == b.id }
                                                        val moved = dragStartIndex >= 0 && finalIdx >= 0 && finalIdx != dragStartIndex
                                                        if (moved) {
                                                            val adapted = interpolateMovedScheduleBlock(currentBlocks, b.id)
                                                            localBlocks = adapted
                                                            currentOnReorder(adapted)
                                                        }
                                                        draggedId = null
                                                        dragStartIndex = -1
                                                        dragOffsetY = 0f
                                                    },
                                                    onDragCancel = {
                                                        localBlocks = blocks
                                                        draggedId = null
                                                        dragStartIndex = -1
                                                        dragOffsetY = 0f
                                                    },
                                                )
                                            },
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            imageVector = Lucide.GripVertical,
                                            contentDescription = "Reorder",
                                            tint = KenjiColors.Muted,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .width(4.dp)
                                            .height(28.dp)
                                            .clip(CircleShape)
                                            .background(if (b.isEnabled) accentColor else KenjiColors.Muted.copy(alpha = 0.4f)),
                                    )
                                    Spacer(modifier = Modifier.width(10.dp))
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        Text(
                                            text = "${b.startTimeIst} · ${b.targetMin}m",
                                            style = KenjiTabularCounter.copy(
                                                fontSize = 12.sp,
                                                fontWeight = FontWeight.Normal,
                                                color = KenjiColors.Secondary,
                                            ),
                                        )
                                        Text(
                                            text = b.title,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                color = if (b.isEnabled) KenjiColors.Primary else KenjiColors.Muted,
                                                fontWeight = FontWeight.Medium,
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                    Spacer(modifier = Modifier.width(12.dp))
                                    KenjiSwitch(
                                        checked = b.isEnabled,
                                        onCheckedChange = { onToggleBlock(b.id, it) },
                                    )
                                }
                            }
                        }
                    }

                    TodaySheetFooter(
                        ctaText = "Add block",
                        ctaIcon = Lucide.Plus,
                        onDismiss = onDismiss,
                        onCtaClick = {
                            editingId = null
                            title = ""
                            startTimeIst = "14:00"
                            targetMinText = "30"
                            pillar = Pillar.CBSE
                            defaultKind = SessionKind.SOLVE_PEN
                            daysMask = "ALL"
                            onShowFormChange(true)
                        },
                    )
                }
            }
        }
    }
}

@Composable
private fun <T> PillPopupDropdown(
    expanded: Boolean,
    onExpandedChange: (Boolean) -> Unit,
    options: List<T>,
    selected: T,
    label: (T) -> String,
    onSelect: (T) -> Unit,
    kicker: String? = null,
    containerColor: Color = KenjiColors.Sage,
    contentColor: Color = KenjiColors.OnPrimary,
    borderColor: Color = Color.Transparent,
    shape: RoundedCornerShape = RoundedCornerShape(22.dp),
    menuContainerColor: Color = when (containerColor) {
        KenjiColors.Sage -> KenjiColors.SageSurface
        KenjiColors.TerracottaSurface -> KenjiColors.TerracottaSurface
        else -> KenjiColors.SurfaceElevated
    },
    menuBorderColor: Color = when {
        borderColor != Color.Transparent -> borderColor
        containerColor == KenjiColors.Sage -> KenjiColors.SageRim
        else -> KenjiColors.HairlineTop
    },
    menuAccentColor: Color = when (containerColor) {
        KenjiColors.TerracottaSurface -> KenjiColors.Terracotta
        else -> KenjiColors.Sage
    },
    menuSelectedBgColor: Color = when (containerColor) {
        KenjiColors.TerracottaSurface -> KenjiColors.Terracotta.copy(alpha = 0.16f)
        else -> KenjiColors.Sage.copy(alpha = 0.16f)
    },
    menuShape: RoundedCornerShape = RoundedCornerShape(18.dp),
    compact: Boolean = false,
    pillModifier: Modifier = Modifier,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    var triggerWidthPx by remember { mutableIntStateOf(0) }
    var triggerHeightPx by remember { mutableIntStateOf(0) }
    val gapPx = with(density) { 6.dp.roundToPx() }
    val minWidthPx = with(density) { 160.dp.roundToPx() }
    val dropdownWidthDp = with(density) { triggerWidthPx.coerceAtLeast(minWidthPx).toDp() }

    val dropdownProgress = remember { Animatable(if (expanded) 1f else 0f) }
    val showPopup by remember {
        derivedStateOf { expanded || dropdownProgress.value > 0.01f }
    }
    LaunchedEffect(expanded) {
        dropdownProgress.animateTo(
            targetValue = if (expanded) 1f else 0f,
            animationSpec = spring(dampingRatio = 0.84f, stiffness = 360f),
        )
    }

    Box(modifier = modifier) {
        Row(
            modifier = pillModifier
                .onSizeChanged {
                    triggerWidthPx = it.width
                    triggerHeightPx = it.height
                }
                .clip(shape)
                .background(containerColor)
                .then(
                    if (borderColor != Color.Transparent) {
                        Modifier.border(1.dp, borderColor, shape)
                    } else {
                        Modifier
                    },
                )
                .liquidPress { onExpandedChange(!expanded) }
                .padding(horizontal = 16.dp, vertical = if (compact) 9.dp else 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier.weight(1f, fill = false),
                verticalArrangement = Arrangement.spacedBy(if (compact) 1.dp else 2.dp),
            ) {
                if (!kicker.isNullOrBlank()) {
                    Text(
                        text = kicker,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            letterSpacing = 0.6.sp,
                            color = contentColor.copy(alpha = 0.72f),
                        ),
                        maxLines = 1,
                    )
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = label(selected),
                        fontFamily = if (!kicker.isNullOrBlank()) KenjiSerif else MaterialTheme.typography.titleMedium.fontFamily,
                        fontSize = when {
                            kicker.isNullOrBlank() -> 15.sp
                            compact -> 20.sp
                            else -> 24.sp
                        },
                        lineHeight = when {
                            kicker.isNullOrBlank() -> 20.sp
                            compact -> 24.sp
                            else -> 28.sp
                        },
                        color = contentColor,
                        fontWeight = FontWeight.SemiBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false),
                    )
                    Icon(
                        imageVector = Lucide.ChevronDown,
                        contentDescription = null,
                        tint = contentColor,
                        modifier = Modifier
                            .size(16.dp)
                            .graphicsLayer {
                                rotationZ = 180f * dropdownProgress.value.coerceIn(0f, 1f)
                            },
                    )
                }
            }
        }

        if (showPopup) {
            Popup(
                alignment = Alignment.TopStart,
                offset = IntOffset(0, triggerHeightPx + gapPx),
                properties = PopupProperties(focusable = true),
                onDismissRequest = { onExpandedChange(false) },
            ) {
                Column(
                    modifier = Modifier
                        .width(dropdownWidthDp)
                        .graphicsLayer {
                            val p = dropdownProgress.value.coerceIn(0f, 1f)
                            transformOrigin = TransformOrigin(0.5f, 0f)
                            scaleY = 0.86f + 0.14f * p
                            scaleX = 0.96f + 0.04f * p
                            alpha = p
                            translationY = (1f - p) * (-6).dp.toPx()
                        }
                        .shadow(10.dp, menuShape)
                        .clip(menuShape)
                        .background(menuContainerColor)
                        .border(1.dp, menuBorderColor, menuShape),
                ) {
                    options.forEachIndexed { idx, opt ->
                        val isSelected = opt == selected
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 42.dp)
                                .background(if (isSelected) menuSelectedBgColor else Color.Transparent)
                                .clickable {
                                    onSelect(opt)
                                    onExpandedChange(false)
                                }
                                .padding(horizontal = 14.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = label(opt),
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = if (isSelected) menuAccentColor else KenjiColors.Primary,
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
                                    tint = menuAccentColor,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }
                        if (idx < options.lastIndex) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(1.dp)
                                    .background(menuBorderColor.copy(alpha = 0.45f)),
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StudyDurationTileGrid(
    durationMin: Int,
    onSelectMinutes: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val selectedTiles = (durationMin / 5).coerceIn(1, 24)
    val tileShape = remember {
        RoundedCornerShape(topStart = 10.dp, topEnd = 4.dp, bottomEnd = 10.dp, bottomStart = 4.dp)
    }
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(5.dp),
    ) {
        for (row in 0 until 3) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                for (col in 0 until 8) {
                    val idx = row * 8 + col
                    val isActive = idx < selectedTiles
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(24.dp)
                            .clip(tileShape)
                            .background(if (isActive) KenjiColors.Sage else KenjiColors.SurfaceInset)
                            .border(
                                1.dp,
                                if (isActive) KenjiColors.Sage else KenjiColors.HairlineSubtle,
                                tileShape,
                            )
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectMinutes((idx + 1) * 5)
                            },
                    )
                }
            }
        }
    }
}

@Composable
private fun LanguageWaveformScrubber(
    durationMin: Int,
    onSelectMinutes: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val barHeights = remember {
        listOf(
            0.35f, 0.55f, 0.85f, 0.45f, 0.72f, 0.95f, 0.60f, 0.40f,
            0.78f, 0.92f, 0.52f, 0.68f, 1.00f, 0.62f, 0.44f, 0.82f,
            0.70f, 0.48f, 0.88f, 0.58f, 0.38f, 0.74f, 0.50f, 0.32f,
        )
    }
    val activeBars = (durationMin / 5).coerceIn(1, 24)
    val activeColor = KenjiColors.Sage
    val inactiveColor = KenjiColors.SurfaceInset
    var lastSentMin by remember { mutableIntStateOf(durationMin) }

    fun updateFromX(x: Float, width: Float) {
        if (width <= 0f) return
        val fraction = (x / width).coerceIn(0f, 1f)
        val step = (fraction * 23f).roundToInt().coerceIn(0, 23) + 1
        val mins = step * 5
        if (mins != lastSentMin) {
            lastSentMin = mins
            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onSelectMinutes(mins)
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .height(64.dp)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    updateFromX(offset.x, size.width.toFloat())
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures { change, _ ->
                    change.consume()
                    updateFromX(change.position.x, size.width.toFloat())
                }
            }
            .drawWithCache {
                val count = barHeights.size
                val gap = 5.dp.toPx()
                val barW = ((size.width - gap * (count - 1)) / count).coerceAtLeast(2f)
                val maxH = size.height
                val cr = CornerRadius(barW / 2f, barW / 2f)
                onDrawBehind {
                    for (i in 0 until count) {
                        val h = (maxH * barHeights[i]).coerceAtLeast(6.dp.toPx())
                        val x = i * (barW + gap)
                        val y = (maxH - h) / 2f
                        drawRoundRect(
                            color = if (i < activeBars) activeColor else inactiveColor,
                            topLeft = Offset(x, y),
                            size = Size(barW, h),
                            cornerRadius = cr,
                        )
                    }
                }
            },
    )
}

@Composable
private fun LogTimingSelector(
    logSource: LogSource,
    onSelectLogSource: (LogSource) -> Unit,
) {
    KenjiSegmentedControl(
        options = listOf(LogSource.LOG_NOW, LogSource.CUSTOM_TIME),
        selected = logSource,
        label = { if (it == LogSource.LOG_NOW) "Log now" else "Custom time" },
        onSelect = onSelectLogSource,
        modifier = Modifier.fillMaxWidth(),
    )
}

@Composable
private fun QuickLogSheetContent(
    state: TodayUiState,
    onSave: (Pillar, SubjectId?, ChapterId?, SessionKind, Int, DayMode, String?, String, Long?, LogSource, Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val window = state.schedulePlan.window
    val defaultPillar = remember(window) {
        when (window) {
            IstWindow.MIDDAY -> Pillar.CBSE
            IstWindow.MORNING, IstWindow.EVENING, IstWindow.NIGHT -> Pillar.LANGUAGE
        }
    }
    val defaultSubject = remember(state.nextAttackChapter) {
        state.nextAttackChapter?.subjectId ?: "041"
    }
    val isJp = state.languagePhase.name.startsWith("JP")

    var pillar by remember { mutableStateOf(defaultPillar) }
    var selectedSubject by remember { mutableStateOf(defaultSubject) }
    var selectedCbseKey by remember { mutableStateOf("solve_pen") }
    var selectedLangKey by remember {
        mutableStateOf(
            if (window == IstWindow.MORNING || window == IstWindow.NIGHT) "anki" else "immersion",
        )
    }
    var selectedOtherKey by remember { mutableStateOf("reading") }
    var showSubjectMenu by remember { mutableStateOf(false) }
    var showActivityMenu by remember { mutableStateOf(false) }
    var customLabel by remember { mutableStateOf("") }
    var selectedModeTag by remember { mutableStateOf(DayMode.NORMAL) }
    var durationMin by remember {
        mutableIntStateOf(if (window == IstWindow.MORNING || window == IstWindow.NIGHT) 15 else 30)
    }
    var logSource by remember { mutableStateOf(LogSource.LOG_NOW) }
    var customTimeIst by remember {
        val h = state.nowIstMinuteOfDay / 60
        val m = state.nowIstMinuteOfDay % 60
        mutableStateOf("%02d:%02d".format(h, m))
    }
    var noteText by remember { mutableStateOf("") }

    val canSave = logSource == LogSource.LOG_NOW || IstDate.isValidHhMm(customTimeIst)

    val activityOptions = when (pillar) {
        Pillar.CBSE -> CBSE_ACTIVITY_OPTIONS
        Pillar.LANGUAGE -> LANG_ACTIVITY_OPTIONS
        else -> OTHER_ACTIVITY_OPTIONS
    }
    val selectedKey = when (pillar) {
        Pillar.CBSE -> selectedCbseKey
        Pillar.LANGUAGE -> selectedLangKey
        else -> selectedOtherKey
    }
    val currentActivity = activityOptions.firstOrNull { it.key == selectedKey } ?: activityOptions.first()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        TodaySheetTopHeader(
            title = "Log session",
            subtitle = when (pillar) {
                Pillar.CBSE -> "Stack up your minutes"
                Pillar.LANGUAGE -> "${currentActivity.label}, ${if (isJp) "Japanese" else "Korean"}"
                else -> "Stack up your minutes"
            },
        )

        KenjiSegmentedControl(
            options = listOf(Pillar.CBSE, Pillar.LANGUAGE, Pillar.OTHER),
            selected = pillar,
            label = {
                when (it) {
                    Pillar.CBSE -> "Study"
                    Pillar.LANGUAGE -> "Language"
                    else -> "Others"
                }
            },
            onSelect = {
                pillar = it
                showSubjectMenu = false
                showActivityMenu = false
            },
            modifier = Modifier.fillMaxWidth(),
        )

        when (pillar) {
            Pillar.CBSE -> {
                val selectedSubjectOpt = CBSE_SUBJECT_OPTIONS.firstOrNull { it.id == selectedSubject }
                    ?: CBSE_SUBJECT_OPTIONS.first()
                val subjectShape = remember {
                    RoundedCornerShape(topStart = 14.dp, topEnd = 40.dp, bottomEnd = 40.dp, bottomStart = 14.dp)
                }
                val methodShape = remember {
                    RoundedCornerShape(topStart = 40.dp, topEnd = 14.dp, bottomEnd = 14.dp, bottomStart = 40.dp)
                }
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    PillPopupDropdown(
                        expanded = showSubjectMenu,
                        onExpandedChange = {
                            showSubjectMenu = it
                            if (it) showActivityMenu = false
                        },
                        options = CBSE_SUBJECT_OPTIONS,
                        selected = selectedSubjectOpt,
                        label = { KenjiFormatters.shortSubjectName(it.id) },
                        onSelect = { selectedSubject = it.id },
                        kicker = "Subject ${selectedSubjectOpt.id}",
                        containerColor = KenjiColors.Sage,
                        contentColor = KenjiColors.OnPrimary,
                        shape = subjectShape,
                        menuContainerColor = KenjiColors.SageSurface,
                        menuBorderColor = KenjiColors.SageRim,
                        menuAccentColor = KenjiColors.Sage,
                        menuShape = RoundedCornerShape(18.dp),
                        compact = true,
                        pillModifier = Modifier.fillMaxWidth(0.88f),
                    )
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                        contentAlignment = Alignment.CenterEnd,
                    ) {
                        PillPopupDropdown(
                            expanded = showActivityMenu,
                            onExpandedChange = {
                                showActivityMenu = it
                                if (it) showSubjectMenu = false
                            },
                            options = activityOptions,
                            selected = currentActivity,
                            label = { it.label },
                            onSelect = { selectedCbseKey = it.key },
                            kicker = "Method",
                            containerColor = KenjiColors.TerracottaSurface,
                            contentColor = KenjiColors.Primary,
                            borderColor = KenjiColors.TerracottaRim,
                            shape = methodShape,
                            menuContainerColor = KenjiColors.TerracottaSurface,
                            menuBorderColor = KenjiColors.TerracottaRim,
                            menuAccentColor = KenjiColors.Terracotta,
                            menuShape = RoundedCornerShape(18.dp),
                            compact = true,
                            pillModifier = Modifier.fillMaxWidth(0.88f),
                        )
                    }
                }
            }

            Pillar.LANGUAGE -> {
                val langSubtitle = when (selectedLangKey) {
                    "anki" -> "SRS cards & recall"
                    "immersion" -> "Active listening"
                    "reading" -> "Native reading"
                    "output" -> "Speaking & writing"
                    else -> "Custom session"
                }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(112.dp),
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    LanguageActivityGraphic(
                        activityKey = selectedLangKey,
                        isJp = isJp,
                        modifier = Modifier.size(104.dp),
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        PillPopupDropdown(
                            expanded = showActivityMenu,
                            onExpandedChange = { showActivityMenu = it },
                            options = activityOptions,
                            selected = currentActivity,
                            label = { it.label },
                            onSelect = { selectedLangKey = it.key },
                            containerColor = KenjiColors.Primary,
                            contentColor = KenjiColors.OnPrimary,
                            shape = RoundedCornerShape(18.dp),
                            menuShape = RoundedCornerShape(18.dp),
                            pillModifier = Modifier.fillMaxWidth(),
                        )
                        Text(
                            text = "${if (isJp) "Japanese" else "Korean"} · $langSubtitle",
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = KenjiColors.Secondary,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 4.dp),
                        )
                    }
                }
            }

            else -> {
                KenjiDropdown(
                    expanded = showActivityMenu,
                    onExpandedChange = { showActivityMenu = it },
                    options = activityOptions,
                    selected = currentActivity,
                    label = { it.label },
                    onSelect = { selectedOtherKey = it.key },
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }

        if (pillar == Pillar.CBSE && currentActivity.isWarning) {
            Text(
                text = "2:1 Pen solving required",
                style = MaterialTheme.typography.labelMedium.copy(color = KenjiColors.Terracotta),
            )
        }

        if (selectedKey == "custom") {
            KenjiTonalField(
                value = customLabel,
                onValueChange = { customLabel = it },
                label = if (pillar == Pillar.CBSE) "Custom Activity" else "Custom Label",
                placeholder = "e.g. Sample Paper Check",
                openInPopup = true,
            )
        }

        // Large duration readout (zero filler subtext)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            Text(
                text = "DURATION",
                style = MaterialTheme.typography.labelSmall.copy(
                    color = KenjiColors.Muted,
                    letterSpacing = 1.sp,
                ),
            )
            Text(
                text = "${durationMin}m",
                style = KenjiTabular.copy(
                    fontSize = 28.sp,
                    lineHeight = 30.sp,
                    fontWeight = FontWeight.Bold,
                    color = KenjiColors.Primary,
                ),
            )
        }

        if (pillar == Pillar.LANGUAGE) {
            LanguageWaveformScrubber(
                durationMin = durationMin,
                onSelectMinutes = { durationMin = it },
            )
        } else {
            StudyDurationTileGrid(
                durationMin = durationMin,
                onSelectMinutes = { durationMin = it },
            )
        }

        // Quick duration preset pills (omitted on Others tab so user picks directly via tiles)
        if (pillar != Pillar.OTHER) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(15, 25, 45, 60, 80).forEach { presetMin ->
                    val isSel = durationMin == presetMin
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSel) KenjiColors.SageSurface else KenjiColors.SurfaceInset)
                            .border(
                                1.dp,
                                if (isSel) KenjiColors.Sage else KenjiColors.HairlineSubtle,
                                RoundedCornerShape(12.dp),
                            )
                            .liquidPress { durationMin = presetMin },
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = "${presetMin}m",
                            style = KenjiTabularCounter.copy(
                                fontSize = 13.sp,
                                color = if (isSel) KenjiColors.Primary else KenjiColors.Secondary,
                                fontWeight = if (isSel) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                        )
                    }
                }
            }
        }

        TodayDayModeRow(
            selected = selectedModeTag,
            onSelect = { selectedModeTag = it },
            tileHeight = 46.dp,
        )

        LogTimingSelector(
            logSource = logSource,
            onSelectLogSource = { logSource = it },
        )

        AnimatedVisibility(
            visible = logSource == LogSource.CUSTOM_TIME,
            enter = fadeIn(tween(180)) + expandVertically(
                animationSpec = KenjiMotion.SmoothSizeSpring,
                expandFrom = Alignment.Bottom,
            ),
            exit = fadeOut(tween(140)) + shrinkVertically(
                animationSpec = KenjiMotion.SmoothSizeSpring,
                shrinkTowards = Alignment.Bottom,
            ),
        ) {
            TodayTimeStepperCard(
                timeIst = customTimeIst,
                onTimeChange = { customTimeIst = it },
            )
        }

        KenjiTonalField(
            value = noteText,
            onValueChange = { noteText = it },
            label = "Note (Optional)",
            placeholder = "Chapter, topic, or context...",
            singleLine = false,
            openInPopup = true,
        )

        TodaySheetFooter(
            ctaText = "Save ${durationMin}m",
            onDismiss = onDismiss,
            onCtaClick = {
                val resolvedKind = currentActivity.kind
                val resolvedCustom = when {
                    resolvedKind == SessionKind.CUSTOM -> customLabel.trim().ifBlank { null }
                    pillar == Pillar.OTHER -> currentActivity.label
                    else -> null
                }
                if (logSource == LogSource.CUSTOM_TIME) {
                    val (overrideMs, oddVariance) = IstDate.epochMsAtIstCustomTime(state.todayIst, customTimeIst)
                        ?: return@TodaySheetFooter
                    onSave(
                        pillar,
                        if (pillar == Pillar.CBSE) SubjectId(selectedSubject) else null,
                        null,
                        resolvedKind,
                        durationMin,
                        selectedModeTag,
                        resolvedCustom,
                        noteText,
                        overrideMs,
                        LogSource.CUSTOM_TIME,
                        oddVariance,
                    )
                } else {
                    onSave(
                        pillar,
                        if (pillar == Pillar.CBSE) SubjectId(selectedSubject) else null,
                        null,
                        resolvedKind,
                        durationMin,
                        selectedModeTag,
                        resolvedCustom,
                        noteText,
                        null,
                        LogSource.LOG_NOW,
                        0,
                    )
                }
            },
            ctaEnabled = canSave,
        )
        Spacer(modifier = Modifier.height(6.dp))
    }
}

@Composable
private fun AnkiConfirmSheetContent(
    state: TodayUiState,
    onSave: (String, Int, Int, Int) -> Unit,
    onRequestPermission: () -> Unit,
    onDismiss: () -> Unit,
) {
    val liveDecks = state.ankiLiveSummary.decks
    val fallbackDeck = AnkiDeckMapper.defaultDeckNameForPhase(state.languagePhase)
    val deckOptions = remember(liveDecks, fallbackDeck) {
        if (liveDecks.isNotEmpty()) {
            liveDecks
        } else {
            listOf(
                AnkiDeckStatus(
                    rawDeckName = fallbackDeck,
                    displayName = AnkiDeckMapper.toDisplayName(fallbackDeck),
                    dueCount = 0,
                    newCount = 0,
                    completedToday = 0,
                ),
            )
        }
    }

    var showDeckMenu by remember { mutableStateOf(false) }
    var selectedRawDeck by remember(deckOptions) {
        mutableStateOf(
            state.ankiSnapshots.firstOrNull()?.deckName
                ?: deckOptions.first().rawDeckName,
        )
    }
    val selectedDeck = deckOptions.firstOrNull { it.rawDeckName == selectedRawDeck } ?: deckOptions.first()
    var durationMin by remember {
        mutableStateOf(
            (state.ankiTotalDurationSec / 60).takeIf { it > 0 }?.toString() ?: "12",
        )
    }
    var reviews by remember { mutableStateOf(state.ankiTotalReviews.toString()) }
    var newCards by remember { mutableStateOf(state.ankiTotalNewCards.toString()) }

    val dueKicker = if (state.ankiLiveSummary.totalDueCount > 0) {
        "${state.ankiLiveSummary.totalDueCount} DUE · ${state.ankiLiveSummary.totalNewCount} NEW"
    } else {
        "0 DUE · DONE"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        TodaySheetTopHeader(
            title = "Confirm Anki",
            kicker = dueKicker,
            kickerColor = if (state.ankiLiveSummary.totalDueCount > 0) KenjiColors.Terracotta else KenjiColors.Sage,
            hasNotchAction = false,
        )

        val readResult = state.ankiReadResult
        if (readResult is AnkiReadResult.Unavailable) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(KenjiColors.SurfaceInset)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = readResult.message,
                    style = MaterialTheme.typography.labelMedium.copy(color = KenjiColors.Secondary),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                if (readResult.reason == AnkiUnavailableReason.PERMISSION_DENIED) {
                    Spacer(modifier = Modifier.width(8.dp))
                    LiquidChip(
                        selected = true,
                        onClick = onRequestPermission,
                        minHeight = 44.dp,
                    ) {
                        Text("Grant")
                    }
                }
            }
        }

        if (deckOptions.size > 1) {
            KenjiDropdown(
                expanded = showDeckMenu,
                onExpandedChange = { showDeckMenu = it },
                options = deckOptions,
                selected = selectedDeck,
                label = { d ->
                    if (d.dueCount > 0) "${d.displayName} (${d.dueCount})" else d.displayName
                },
                onSelect = { selectedRawDeck = it.rawDeckName },
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(KenjiColors.SurfaceInset)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = selectedDeck.displayName,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = KenjiColors.Primary,
                        fontWeight = FontWeight.Medium,
                    ),
                )
                Text(
                    text = "${selectedDeck.dueCount} due",
                    style = KenjiTabularCounter.copy(color = KenjiColors.Secondary),
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            KenjiTonalField(
                value = durationMin,
                onValueChange = { durationMin = it.filter(Char::isDigit) },
                label = "Minutes",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f),
            )
            KenjiTonalField(
                value = reviews,
                onValueChange = { reviews = it.filter(Char::isDigit) },
                label = "Reviews",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f),
            )
        }
        Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            KenjiTonalField(
                value = newCards,
                onValueChange = { newCards = it.filter(Char::isDigit) },
                label = if (state.forceZeroNewCards) "New Cards (0 New)" else "New Cards",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
            if (state.forceZeroNewCards) {
                Text(
                    text = "0 New enforced",
                    style = MaterialTheme.typography.labelSmall.copy(color = KenjiColors.Terracotta),
                )
            }
        }

        val canConfirmAnki = (durationMin.toIntOrNull() ?: 0) > 0 || (reviews.toIntOrNull() ?: 0) > 0
        TodaySheetFooter(
            ctaText = "Confirm",
            onDismiss = onDismiss,
            onCtaClick = {
                onSave(
                    selectedRawDeck,
                    durationMin.toIntOrNull() ?: 0,
                    newCards.toIntOrNull() ?: 0,
                    reviews.toIntOrNull() ?: 0,
                )
            },
            ctaEnabled = canConfirmAnki,
        )
        Spacer(modifier = Modifier.height(6.dp))
    }
}

@Composable
private fun BacklogMakeupSheetContent(
    todayIst: IstDate,
    adaptiveBacklog: AdaptiveBacklogSummary,
    onLogBlock: (TodayScheduleBlock, DayMode, Long?, LogSource, Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val waitingBlocks = adaptiveBacklog.remainingWaitingBlocks
    val netMin = adaptiveBacklog.netBacklogSec / 60

    var selectedModeTag by remember { mutableStateOf(DayMode.NORMAL) }
    var logSource by remember { mutableStateOf(LogSource.LOG_NOW) }
    val pagerState = rememberPagerState(pageCount = { waitingBlocks.size.coerceAtLeast(1) })
    val scope = rememberCoroutineScope()
    LaunchedEffect(waitingBlocks.size) {
        if (waitingBlocks.isNotEmpty() && pagerState.currentPage >= waitingBlocks.size) {
            pagerState.scrollToPage(waitingBlocks.lastIndex)
        }
    }
    val safePage = pagerState.currentPage.coerceIn(0, (waitingBlocks.size - 1).coerceAtLeast(0))
    val currentBlock = waitingBlocks.getOrNull(safePage)
    var customTimeIst by remember(currentBlock?.id) {
        mutableStateOf(currentBlock?.startTimeIst?.ifBlank { "07:00" } ?: "07:00")
    }

    val rowTimeValid = logSource == LogSource.LOG_NOW || IstDate.isValidHhMm(customTimeIst)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        TodaySheetTopHeader(
            title = "Waiting",
            kicker = if (waitingBlocks.isEmpty()) "ALL CAUGHT UP" else "NET BACKLOG · ${netMin}M",
            kickerColor = if (waitingBlocks.isEmpty()) KenjiColors.Sage else KenjiColors.Terracotta,
        )

        if (waitingBlocks.isEmpty()) {
            Text(
                text = "All earlier blocks are handled.",
                style = MaterialTheme.typography.bodyMedium.copy(color = KenjiColors.Secondary),
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 20.dp),
            )
            TodaySheetFooter(
                ctaText = "Done",
                onDismiss = onDismiss,
                onCtaClick = onDismiss,
            )
        } else {
            // Segmented proportional horizontal timeline bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                waitingBlocks.forEachIndexed { idx, block ->
                    val remMin = ((block.targetSec - block.loggedSec).coerceAtLeast(60) / 60).coerceAtLeast(1)
                    val isActive = idx == safePage
                    Column(
                        modifier = Modifier
                            .weight(remMin.toFloat().coerceAtLeast(12f))
                            .clickable {
                                scope.launch { pagerState.animateScrollToPage(idx) }
                            },
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(8.dp)
                                .clip(CircleShape)
                                .background(
                                    if (isActive) KenjiColors.Terracotta else KenjiColors.Sage.copy(alpha = 0.45f),
                                ),
                        )
                        Text(
                            text = "${remMin}m",
                            style = KenjiTabularCounter.copy(
                                fontSize = 11.sp,
                                color = if (isActive) KenjiColors.Primary else KenjiColors.Secondary,
                                fontWeight = if (isActive) FontWeight.SemiBold else FontWeight.Normal,
                            ),
                            maxLines = 1,
                        )
                    }
                }
            }

            // Organic Waiting Card with ghost stack behind it
            val waitingCardShape = remember {
                RoundedCornerShape(
                    topStart = 28.dp,
                    topEnd = 28.dp,
                    bottomEnd = 28.dp,
                    bottomStart = 52.dp,
                )
            }
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = if (waitingBlocks.size > 1) 14.dp else 0.dp),
            ) {
                if (waitingBlocks.size > 1) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .offset { IntOffset(0, -12.dp.roundToPx()) }
                            .fillMaxWidth(0.86f)
                            .height(44.dp)
                            .clip(waitingCardShape)
                            .background(KenjiColors.SurfaceInset)
                            .border(1.dp, KenjiColors.HairlineSubtle, waitingCardShape),
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .offset { IntOffset(0, -6.dp.roundToPx()) }
                            .fillMaxWidth(0.93f)
                            .height(44.dp)
                            .clip(waitingCardShape)
                            .background(KenjiColors.SurfaceCard.copy(alpha = 0.85f))
                            .border(1.dp, KenjiColors.HairlineSubtle, waitingCardShape),
                    )
                }
                HorizontalPager(
                    state = pagerState,
                    modifier = Modifier.fillMaxWidth(),
                ) { pageIdx ->
                    val block = waitingBlocks.getOrNull(pageIdx) ?: return@HorizontalPager
                    val remainingMin = ((block.targetSec - block.loggedSec).coerceAtLeast(60) / 60).coerceAtLeast(1)
                    val progress = if (block.targetSec > 0) {
                        (block.loggedSec.toFloat() / block.targetSec.toFloat()).coerceIn(0.08f, 1f)
                    } else {
                        1f
                    }
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(waitingCardShape)
                            .background(KenjiColors.SurfaceCard)
                            .border(1.dp, KenjiColors.HairlineTop, waitingCardShape)
                            .padding(18.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Text(
                                text = block.startTimeIst.ifBlank { block.window.label },
                                fontFamily = KenjiSerif,
                                fontSize = 36.sp,
                                lineHeight = 40.sp,
                                color = KenjiColors.Primary,
                            )
                            Text(
                                text = block.title,
                                style = MaterialTheme.typography.titleMedium.copy(
                                    color = KenjiColors.Primary,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        val ringColor = KenjiColors.Terracotta
                        val trackColor = KenjiColors.SurfaceElevated
                        Box(
                            modifier = Modifier
                                .size(80.dp)
                                .drawWithCache {
                                    val strokePx = 6.dp.toPx()
                                    val pad = strokePx / 2f + 2.dp.toPx()
                                    val arcSize = Size(size.width - pad * 2f, size.height - pad * 2f)
                                    val arcTopLeft = Offset(pad, pad)
                                    val stroke = Stroke(width = strokePx, cap = StrokeCap.Round)
                                    onDrawBehind {
                                        drawArc(
                                            color = trackColor,
                                            startAngle = 0f,
                                            sweepAngle = 360f,
                                            useCenter = false,
                                            topLeft = arcTopLeft,
                                            size = arcSize,
                                            style = stroke,
                                        )
                                        drawArc(
                                            color = ringColor,
                                            startAngle = -90f,
                                            sweepAngle = 360f * (1f - progress).coerceAtLeast(0.18f),
                                            useCenter = false,
                                            topLeft = arcTopLeft,
                                            size = arcSize,
                                            style = stroke,
                                        )
                                    }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = "$remainingMin",
                                    style = KenjiTabular.copy(
                                        fontSize = 20.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = KenjiColors.Primary,
                                    ),
                                )
                                Text(
                                    text = "min left",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 10.sp,
                                        letterSpacing = 0.sp,
                                        color = KenjiColors.Secondary,
                                    ),
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.End,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(KenjiColors.SurfaceElevated)
                                .border(1.dp, KenjiColors.HairlineTop, RoundedCornerShape(12.dp))
                                .clickable(enabled = pagerState.currentPage > 0) {
                                    scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Lucide.ChevronLeft,
                                contentDescription = "Previous",
                                tint = if (pagerState.currentPage > 0) KenjiColors.Primary else KenjiColors.Muted,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                        Text(
                            text = "${safePage + 1} of ${waitingBlocks.size}",
                            style = KenjiTabularCounter.copy(color = KenjiColors.Secondary),
                            modifier = Modifier.padding(horizontal = 12.dp),
                        )
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(KenjiColors.SurfaceElevated)
                                .border(1.dp, KenjiColors.HairlineTop, RoundedCornerShape(12.dp))
                                .clickable(enabled = pagerState.currentPage < waitingBlocks.lastIndex) {
                                    scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                                },
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                Lucide.ChevronRight,
                                contentDescription = "Next",
                                tint = if (pagerState.currentPage < waitingBlocks.lastIndex) KenjiColors.Primary else KenjiColors.Muted,
                                modifier = Modifier.size(16.dp),
                            )
                        }
                    }
                }
                }
            }

            LogTimingSelector(
                logSource = logSource,
                onSelectLogSource = { logSource = it },
            )

            AnimatedVisibility(
                visible = logSource == LogSource.CUSTOM_TIME,
                enter = fadeIn(tween(180)) + expandVertically(
                    expandFrom = Alignment.Bottom,
                    animationSpec = KenjiMotion.SmoothSizeSpring,
                ),
                exit = fadeOut(tween(140)) + shrinkVertically(
                    shrinkTowards = Alignment.Bottom,
                    animationSpec = KenjiMotion.SmoothSizeSpring,
                ),
            ) {
                TodayTimeStepperCard(
                    timeIst = customTimeIst,
                    onTimeChange = { customTimeIst = it },
                )
            }

            TodayDayModeRow(
                selected = selectedModeTag,
                onSelect = { selectedModeTag = it },
            )

            val activeBlock = currentBlock
            val activeRemainingMin = if (activeBlock != null) {
                ((activeBlock.targetSec - activeBlock.loggedSec).coerceAtLeast(60) / 60).coerceAtLeast(1)
            } else {
                0
            }

            TodaySheetFooter(
                ctaText = "Log ${activeRemainingMin}m",
                onDismiss = onDismiss,
                onCtaClick = {
                    val b = activeBlock ?: return@TodaySheetFooter
                    if (logSource == LogSource.CUSTOM_TIME) {
                        val (overrideMs, oddVariance) = IstDate.epochMsAtIstCustomTime(todayIst, customTimeIst)
                            ?: return@TodaySheetFooter
                        onLogBlock(b, selectedModeTag, overrideMs, LogSource.CUSTOM_TIME, oddVariance)
                    } else {
                        onLogBlock(b, selectedModeTag, null, LogSource.LOG_NOW, 0)
                    }
                },
                ctaEnabled = activeBlock != null && rowTimeValid,
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
    }
}

private enum class TimelineFilterTab(val label: String) {
    ALL("All"),
    STUDY("Study"),
    LANGUAGE("Language"),
    OTHERS("Others"),
}

@Composable
private fun TodayLoggedTimelineSheetContent(
    todayIst: IstDate,
    sessions: List<StudySessionEntity>,
    ankiSnapshots: List<com.kenji.app.data.local.entity.AnkiDailySnapshotEntity>,
    onOpenQuickLog: () -> Unit,
    onDeleteSession: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var selectedFilter by remember { mutableStateOf(TimelineFilterTab.ALL) }
    val timeFormatter = remember { DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH) }
    val sorted = remember(sessions) {
        sessions.filter { it.deletedAtMs == null }.sortedByDescending { it.loggedAtMs }
    }
    val activeAnkiSnapshots = remember(ankiSnapshots) {
        ankiSnapshots.filter { it.durationSec > 0 || it.reviewCount > 0 || it.newCount > 0 }
    }
    val totalLoggedMin = remember(sorted, activeAnkiSnapshots) {
        (sorted.sumOf { it.durationSec } + activeAnkiSnapshots.sumOf { it.durationSec }) / 60
    }
    val totalReviews = remember(activeAnkiSnapshots) {
        activeAnkiSnapshots.sumOf { it.reviewCount }
    }
    val totalNewCards = remember(activeAnkiSnapshots) {
        activeAnkiSnapshots.sumOf { it.newCount }
    }

    val totalTimeShape = remember {
        RoundedCornerShape(topStart = 56.dp, topEnd = 56.dp, bottomEnd = 18.dp, bottomStart = 56.dp)
    }
    val reviewsShape = remember {
        RoundedCornerShape(topStart = 18.dp, topEnd = 38.dp, bottomEnd = 20.dp, bottomStart = 18.dp)
    }
    val newCardsShape = remember {
        RoundedCornerShape(topStart = 18.dp, topEnd = 20.dp, bottomEnd = 38.dp, bottomStart = 18.dp)
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(580.dp)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        TodaySheetTopHeader(
            title = "Logged Today",
            kicker = KenjiFormatters.formatDayMonth(todayIst).uppercase(Locale.ENGLISH),
            kickerColor = KenjiColors.Sage,
        )

        // Hero bento stats: total time + reviews / new cards
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(
                modifier = Modifier
                    .weight(1.15f)
                    .fillMaxHeight()
                    .clip(totalTimeShape)
                    .background(KenjiColors.SageSurface)
                    .border(1.dp, KenjiColors.SageRim, totalTimeShape)
                    .padding(horizontal = 20.dp, vertical = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = "${totalLoggedMin}m",
                    style = KenjiTabular.copy(
                        fontSize = 44.sp,
                        lineHeight = 48.sp,
                        fontWeight = FontWeight.Bold,
                        color = KenjiColors.Primary,
                    ),
                    maxLines = 1,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "total time",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 13.sp,
                        color = KenjiColors.Secondary,
                    ),
                )
            }

            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(reviewsShape)
                        .background(KenjiColors.SurfaceCard)
                        .border(1.dp, KenjiColors.HairlineSubtle, reviewsShape)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = "$totalReviews",
                        style = KenjiTabular.copy(
                            fontSize = 26.sp,
                            lineHeight = 30.sp,
                            fontWeight = FontWeight.Bold,
                            color = KenjiColors.Primary,
                        ),
                        maxLines = 1,
                    )
                    Text(
                        text = "reviews",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 12.sp,
                            letterSpacing = 0.sp,
                            color = KenjiColors.Secondary,
                        ),
                    )
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f)
                        .clip(newCardsShape)
                        .background(KenjiColors.SurfaceCard)
                        .border(1.dp, KenjiColors.HairlineSubtle, newCardsShape)
                        .padding(horizontal = 16.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = "$totalNewCards",
                        style = KenjiTabular.copy(
                            fontSize = 26.sp,
                            lineHeight = 30.sp,
                            fontWeight = FontWeight.Bold,
                            color = KenjiColors.Primary,
                        ),
                        maxLines = 1,
                    )
                    Text(
                        text = "new cards",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 12.sp,
                            letterSpacing = 0.sp,
                            color = KenjiColors.Secondary,
                        ),
                    )
                }
            }
        }

        KenjiSegmentedControl(
            options = TimelineFilterTab.entries,
            selected = selectedFilter,
            label = { it.label },
            onSelect = { selectedFilter = it },
            modifier = Modifier.fillMaxWidth(),
        )

        AnimatedContent(
            targetState = selectedFilter,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            transitionSpec = { fadeIn(tween(180)).togetherWith(fadeOut(tween(140))) },
            label = "timeline_filter_switch",
        ) { filter ->
            val filteredAnki = if (filter == TimelineFilterTab.ALL || filter == TimelineFilterTab.LANGUAGE) {
                activeAnkiSnapshots
            } else {
                emptyList()
            }
            val filteredSessions = when (filter) {
                TimelineFilterTab.ALL -> sorted
                TimelineFilterTab.STUDY -> sorted.filter { it.pillar == Pillar.CBSE.name }
                TimelineFilterTab.LANGUAGE -> sorted.filter { it.pillar == Pillar.LANGUAGE.name }
                TimelineFilterTab.OTHERS -> sorted.filter { it.pillar == Pillar.OTHER.name }
            }
            val hasAny = filteredSessions.isNotEmpty() || filteredAnki.isNotEmpty()

            if (!hasAny) {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center,
                ) {
                    Text(
                        text = "No sessions logged in ${filter.label.lowercase(Locale.ENGLISH)}.",
                        style = MaterialTheme.typography.bodyMedium.copy(color = KenjiColors.Secondary),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(horizontal = 16.dp),
                    )
                }
            } else {
                val deckShapeA = remember {
                    RoundedCornerShape(topStart = 28.dp, topEnd = 16.dp, bottomEnd = 16.dp, bottomStart = 28.dp)
                }
                val deckShapeB = remember {
                    RoundedCornerShape(topStart = 52.dp, topEnd = 52.dp, bottomEnd = 16.dp, bottomStart = 16.dp)
                }
                val deckShapeC = remember {
                    RoundedCornerShape(topStart = 14.dp, topEnd = 24.dp, bottomEnd = 40.dp, bottomStart = 40.dp)
                }
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .clipToBounds(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    contentPadding = PaddingValues(vertical = 2.dp),
                ) {
                    itemsIndexed(
                        items = filteredAnki,
                        key = { idx, snap -> "anki_${idx}_${snap.deckName}" },
                        contentType = { _, _ -> "logged_anki" },
                    ) { idx, snap ->
                        val displayDeck = AnkiDeckMapper.toDisplayName(snap.deckName)
                        val ankiMin = (snap.durationSec / 60).coerceAtLeast(if (snap.reviewCount > 0) 1 else 0)
                        val cardShape = when (idx % 3) {
                            0 -> deckShapeA
                            1 -> deckShapeB
                            else -> deckShapeC
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 60.dp)
                                .clip(cardShape)
                                .background(KenjiColors.SurfaceCard)
                                .border(1.dp, KenjiColors.HairlineSubtle, cardShape)
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(4.dp)
                                    .height(28.dp)
                                    .clip(CircleShape)
                                    .background(KenjiColors.Terracotta),
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = "Anki · $displayDeck",
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            color = KenjiColors.Primary,
                                            fontWeight = FontWeight.Medium,
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "${ankiMin}m",
                                        style = KenjiTabularCounter.copy(color = KenjiColors.Sage),
                                    )
                                }
                                Text(
                                    text = "${snap.reviewCount} reviews · ${snap.newCount} new",
                                    style = MaterialTheme.typography.labelSmall.copy(color = KenjiColors.Secondary),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        }
                    }
                    items(
                        items = filteredSessions,
                        key = { s -> "sess_${s.id}" },
                        contentType = { "logged_session" },
                    ) { s ->
                        val title = when {
                            !s.customLabel.isNullOrBlank() -> s.customLabel
                            s.subjectId != null -> "${KenjiFormatters.shortSubjectName(s.subjectId)} · ${s.mode.lowercase().replaceFirstChar { it.uppercase() }}"
                            else -> "${s.pillar.lowercase().replaceFirstChar { it.uppercase() }} · ${s.mode.lowercase().replaceFirstChar { it.uppercase() }}"
                        }
                        val timeStr = remember(s.loggedAtMs) {
                            if (s.loggedAtMs > 0L) {
                                Instant.ofEpochMilli(s.loggedAtMs).atZone(IstDate.IST_ZONE).format(timeFormatter)
                            } else {
                                "%02d:00".format(s.loggedHourIst)
                            }
                        }
                        val sourceTag = if (s.logSource == LogSource.CUSTOM_TIME.name) "Custom Time" else "Log Now"
                        val modeTag = s.modeTag.lowercase().replaceFirstChar { it.uppercase() }
                        val meta = buildString {
                            append("$timeStr · $sourceTag · $modeTag")
                            if (s.note.isNotBlank()) append(" · ${s.note}")
                        }
                        val pillarAccent = when (s.pillar) {
                            Pillar.CBSE.name -> KenjiColors.Sage
                            Pillar.LANGUAGE.name -> KenjiColors.Terracotta
                            else -> KenjiColors.Primary
                        }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 60.dp)
                                .clip(deckShapeA)
                                .background(KenjiColors.SurfaceCard)
                                .border(1.dp, KenjiColors.HairlineSubtle, deckShapeA)
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Box(
                                modifier = Modifier
                                    .width(4.dp)
                                    .height(28.dp)
                                    .clip(CircleShape)
                                    .background(pillarAccent),
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Text(
                                        text = title,
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            color = KenjiColors.Primary,
                                            fontWeight = FontWeight.Medium,
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text(
                                        text = "${(s.durationSec / 60).coerceAtLeast(1)}m",
                                        style = KenjiTabularCounter.copy(color = KenjiColors.Sage),
                                    )
                                }
                                Text(
                                    text = meta,
                                    style = MaterialTheme.typography.labelSmall.copy(color = KenjiColors.Secondary),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(modifier = Modifier.width(4.dp))
                            IconButton(
                                onClick = { onDeleteSession(s.id) },
                                modifier = Modifier.size(40.dp),
                            ) {
                                Icon(
                                    imageVector = Lucide.Trash2,
                                    contentDescription = "Delete",
                                    tint = KenjiColors.Terracotta,
                                    modifier = Modifier.size(15.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        TodaySheetFooter(
            ctaText = "Log Session",
            ctaIcon = Lucide.Plus,
            onDismiss = onDismiss,
            onCtaClick = onOpenQuickLog,
        )
        Spacer(modifier = Modifier.height(6.dp))
    }
}

@Composable
private fun TimerDialReadout(startedAtMs: Long?) {
    var elapsedSec by remember(startedAtMs) {
        mutableIntStateOf(
            if (startedAtMs != null) {
                ((System.currentTimeMillis() - startedAtMs) / 1000L).toInt().coerceAtLeast(0)
            } else {
                0
            },
        )
    }

    LaunchedEffect(startedAtMs) {
        if (startedAtMs != null) {
            while (true) {
                val nowMs = System.currentTimeMillis()
                val elapsedMs = (nowMs - startedAtMs).coerceAtLeast(0L)
                elapsedSec = (elapsedMs / 1000L).toInt()
                delay(1000L - (elapsedMs % 1000L))
            }
        }
    }

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Text(
            text = KenjiFormatters.formatChronometer(elapsedSec),
            style = KenjiTabular.copy(
                fontSize = 38.sp,
                lineHeight = 42.sp,
                letterSpacing = (-0.6).sp,
                color = KenjiColors.Primary,
                fontWeight = FontWeight.Bold,
            ),
            maxLines = 1,
        )
        Text(
            text = "HR · MIN · SEC",
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                letterSpacing = 1.8.sp,
                color = KenjiColors.Secondary.copy(alpha = 0.75f),
            ),
            maxLines = 1,
        )
    }
}

@Composable
private fun StudyTimerDial(
    startedAtMs: Long?,
    cycleSec: Int,
) {
    var sweepProgress by remember(startedAtMs, cycleSec) {
        mutableFloatStateOf(
            if (startedAtMs != null && cycleSec > 0) {
                (((System.currentTimeMillis() - startedAtMs) / (cycleSec * 1000f)) % 1f).coerceIn(0f, 1f)
            } else {
                0f
            },
        )
    }

    LaunchedEffect(startedAtMs, cycleSec) {
        if (startedAtMs != null && cycleSec > 0) {
            while (true) {
                withInfiniteAnimationFrameMillis {
                    val elapsedMs = (System.currentTimeMillis() - startedAtMs).coerceAtLeast(0L)
                    sweepProgress = ((elapsedMs / (cycleSec * 1000f)) % 1f).coerceIn(0f, 1f)
                }
            }
        }
    }

    val haloAlphaState = if (startedAtMs != null) {
        val haloTransition = rememberInfiniteTransition(label = "timer_halo")
        haloTransition.animateFloat(
            initialValue = 0.05f,
            targetValue = 0.14f,
            animationSpec = infiniteRepeatable(
                animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
            label = "timer_halo_alpha",
        )
    } else {
        null
    }

    val arcColor = KenjiColors.Sage
    val trackColor = Color(0xFF2D2F2B)
    val inactiveTickColor = Color(0xFF6B6D65)

    Box(
        modifier = Modifier
            .size(228.dp)
            .drawWithCache {
                val strokeWidth = 7.dp.toPx()
                val tickOuterR = size.minDimension / 2f - 2.dp.toPx()
                val tickInnerR = tickOuterR - 8.dp.toPx()
                val ringInset = (size.minDimension / 2f - tickInnerR) + 12.dp.toPx() + strokeWidth / 2f
                val arcSize = Size(size.width - ringInset * 2f, size.height - ringInset * 2f)
                val arcTopLeft = Offset(ringInset, ringInset)
                val arcRadius = arcSize.minDimension / 2f
                val trackStroke = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                val arcStroke = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                val haloStroke = Stroke(width = 13.dp.toPx(), cap = StrokeCap.Round)
                val tickStrokeWidth = 1.6.dp.toPx()
                val center = Offset(size.width / 2f, size.height / 2f)
                val dotRadius = 5.5.dp.toPx()

                val tickStarts = FloatArray(60)
                val tickEnds = FloatArray(60)
                val tickStartY = FloatArray(60)
                val tickEndY = FloatArray(60)
                for (idx in 0 until 60) {
                    val angleRad = Math.toRadians((idx * 6 - 90).toDouble())
                    val cosA = cos(angleRad).toFloat()
                    val sinA = sin(angleRad).toFloat()
                    tickStarts[idx] = center.x + tickInnerR * cosA
                    tickStartY[idx] = center.y + tickInnerR * sinA
                    tickEnds[idx] = center.x + tickOuterR * cosA
                    tickEndY[idx] = center.y + tickOuterR * sinA
                }

                onDrawBehind {
                    if (startedAtMs != null) {
                        drawArc(
                            color = arcColor.copy(alpha = haloAlphaState?.value ?: 0f),
                            startAngle = 0f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = arcTopLeft,
                            size = arcSize,
                            style = haloStroke,
                        )
                    }
                    drawArc(
                        color = trackColor,
                        startAngle = 0f,
                        sweepAngle = 360f,
                        useCenter = false,
                        topLeft = arcTopLeft,
                        size = arcSize,
                        style = trackStroke,
                    )
                    val activeTickCount = (sweepProgress * 60f).toInt()
                    for (i in 0 until 60) {
                        drawLine(
                            color = if (startedAtMs != null && i <= activeTickCount) arcColor else inactiveTickColor,
                            start = Offset(tickStarts[i], tickStartY[i]),
                            end = Offset(tickEnds[i], tickEndY[i]),
                            strokeWidth = tickStrokeWidth,
                            cap = StrokeCap.Butt,
                        )
                    }
                    if (sweepProgress > 0f) {
                        drawArc(
                            color = arcColor,
                            startAngle = -90f,
                            sweepAngle = 360f * sweepProgress,
                            useCenter = false,
                            topLeft = arcTopLeft,
                            size = arcSize,
                            style = arcStroke,
                        )
                    }
                    val dotAngleRad = Math.toRadians((-90f + 360f * sweepProgress).toDouble())
                    val dotOffset = Offset(
                        center.x + arcRadius * cos(dotAngleRad).toFloat(),
                        center.y + arcRadius * sin(dotAngleRad).toFloat(),
                    )
                    drawCircle(
                        color = arcColor,
                        radius = dotRadius,
                        center = dotOffset,
                    )
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        TimerDialReadout(startedAtMs = startedAtMs)
    }
}

@Composable
private fun DragToStartTimerTrack(
    onStartTriggered: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val currentOnStart by rememberUpdatedState(onStartTriggered)
    val dragOffsetPx = remember { Animatable(0f) }
    var trackWidthPx by remember { mutableFloatStateOf(0f) }
    val thumbSizeDp = 40.dp
    val trackPaddingDp = 4.dp
    val maxDragPx = remember(trackWidthPx, density) {
        val thumbAndPadPx = with(density) { (thumbSizeDp + trackPaddingDp * 2).toPx() }
        (trackWidthPx - thumbAndPadPx).coerceAtLeast(1f)
    }
    var hapticFired by remember { mutableStateOf(false) }
    var isCompleting by remember { mutableStateOf(false) }

    Box(
        modifier = modifier
            .height(48.dp)
            .clip(CircleShape)
            .background(KenjiColors.Sage)
            .onSizeChanged { trackWidthPx = it.width.toFloat() }
            .pointerInput(maxDragPx) {
                detectHorizontalDragGestures(
                    onDragStart = {
                        if (!isCompleting) {
                            hapticFired = false
                        }
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        if (isCompleting) return@detectHorizontalDragGestures
                        change.consume()
                        val next = (dragOffsetPx.value + dragAmount).coerceIn(0f, maxDragPx)
                        scope.launch { dragOffsetPx.snapTo(next) }
                        if (!hapticFired && next >= maxDragPx * 0.72f) {
                            hapticFired = true
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        }
                    },
                    onDragEnd = {
                        if (isCompleting) return@detectHorizontalDragGestures
                        val reached = dragOffsetPx.value >= maxDragPx * 0.72f
                        scope.launch {
                            if (reached) {
                                isCompleting = true
                                dragOffsetPx.animateTo(
                                    targetValue = maxDragPx,
                                    animationSpec = tween(durationMillis = 120, easing = FastOutSlowInEasing),
                                )
                                currentOnStart()
                                dragOffsetPx.snapTo(0f)
                                isCompleting = false
                            } else {
                                dragOffsetPx.animateTo(
                                    targetValue = 0f,
                                    animationSpec = KenjiMotion.JellySpring,
                                )
                            }
                        }
                    },
                    onDragCancel = {
                        scope.launch {
                            dragOffsetPx.animateTo(
                                targetValue = 0f,
                                animationSpec = KenjiMotion.JellySpring,
                            )
                        }
                    },
                )
            }
            .padding(trackPaddingDp),
        contentAlignment = Alignment.CenterStart,
    ) {
        // Centered label fading out smoothly in Draw phase as the thumb slides right
        Text(
            text = "Start Timer",
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = KenjiColors.OnPrimary,
            ),
            maxLines = 1,
            modifier = Modifier
                .align(Alignment.Center)
                .padding(start = 20.dp)
                .graphicsLayer {
                    val progress = (dragOffsetPx.value / maxDragPx).coerceIn(0f, 1f)
                    alpha = (1f - progress * 1.45f).coerceIn(0f, 1f)
                },
        )

        // Draggable dark circular thumb with Play icon
        Box(
            modifier = Modifier
                .graphicsLayer {
                    translationX = dragOffsetPx.value
                }
                .size(thumbSizeDp)
                .clip(CircleShape)
                .background(KenjiColors.OnPrimary),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Lucide.Play,
                contentDescription = "Drag to start timer",
                tint = KenjiColors.Primary,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
private fun TimerSheetContent(
    state: TodayUiState,
    initialPillarHint: String? = null,
    onStart: (SessionKind, String?, String?, String, String) -> Unit,
    onFinishAndSave: () -> Unit,
    onDiscard: () -> Unit,
    onDismiss: () -> Unit,
) {
    val initialTab = remember(state.timerKind, initialPillarHint) {
        when (initialPillarHint) {
            Pillar.LANGUAGE.name -> TimerTab.LANGUAGE
            Pillar.OTHER.name -> TimerTab.OTHERS
            Pillar.CBSE.name -> TimerTab.STUDY
            else -> when (state.timerKind) {
                SessionKind.ANKI, SessionKind.IMMERSION, SessionKind.READING, SessionKind.OUTPUT -> TimerTab.LANGUAGE
                SessionKind.OTHER -> TimerTab.OTHERS
                else -> TimerTab.STUDY
            }
        }
    }
    var selectedTab by remember(initialTab) { mutableStateOf(initialTab) }
    var focusNote by remember(state.timerRunning, state.timerNote) {
        mutableStateOf(if (state.timerRunning) state.timerNote else "")
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        TodaySheetTopHeader(
            title = "Study Timer",
            kicker = if (state.timerRunning) "SESSION ACTIVE" else "READY WHEN YOU ARE",
            kickerColor = if (state.timerRunning) KenjiColors.Sage else KenjiColors.Muted,
        )

        val dialContainerShape = remember {
            RoundedCornerShape(
                topStart = 128.dp,
                topEnd = 128.dp,
                bottomEnd = 128.dp,
                bottomStart = 24.dp,
            )
        }
        Box(
            modifier = Modifier
                .clip(dialContainerShape)
                .background(Color(0xFF1B1C19))
                .padding(14.dp),
            contentAlignment = Alignment.Center,
        ) {
            StudyTimerDial(
                startedAtMs = state.timerStartedAtMs,
                cycleSec = selectedTab.cycleSec,
            )
        }

        AnimatedContent(
            targetState = state.timerRunning,
            transitionSpec = {
                (
                    fadeIn(tween(200)) +
                        slideInVertically(tween(220, easing = FastOutSlowInEasing)) { it / 12 }
                    ) togetherWith fadeOut(tween(140))
            },
            label = "timer_controls_state",
        ) { isRunning ->
            if (!isRunning) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    KenjiSegmentedControl(
                        options = TimerTab.entries,
                        selected = selectedTab,
                        label = { it.label },
                        onSelect = { selectedTab = it },
                        modifier = Modifier.fillMaxWidth(),
                    )

                    KenjiTonalField(
                        value = focusNote,
                        onValueChange = { focusNote = it },
                        label = "FOCUS NOTE",
                        placeholder = "What are you focusing on?",
                        openInPopup = true,
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(KenjiColors.SurfaceInset)
                                .border(1.dp, KenjiColors.HairlineSubtle, CircleShape)
                                .liquidPress(onClick = onDismiss),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Lucide.X,
                                contentDescription = "Close",
                                tint = KenjiColors.Primary,
                                modifier = Modifier.size(18.dp),
                            )
                        }

                        DragToStartTimerTrack(
                            onStartTriggered = {
                                val subjectId = if (selectedTab == TimerTab.STUDY) {
                                    state.nextAttackChapter?.subjectId ?: "041"
                                } else {
                                    null
                                }
                                val label = "${selectedTab.label} ${selectedTab.kind.name}"
                                onStart(selectedTab.kind, subjectId, null, label, focusNote)
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            } else {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    if (state.timerNote.isNotBlank()) {
                        Text(
                            text = state.timerNote,
                            style = MaterialTheme.typography.bodyMedium.copy(color = KenjiColors.Primary),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                    }
                    Text(
                        text = "Attributed to IST date: ${state.timerStartDateIst ?: state.todayIst.iso}",
                        style = MaterialTheme.typography.labelMedium.copy(color = KenjiColors.Secondary),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(KenjiColors.SurfaceInset)
                                .border(1.dp, KenjiColors.HairlineSubtle, CircleShape)
                                .liquidPress(onClick = onDismiss),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                imageVector = Lucide.X,
                                contentDescription = "Close",
                                tint = KenjiColors.Primary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .height(48.dp)
                                .clip(CircleShape)
                                .background(KenjiColors.SurfaceElevated)
                                .border(1.dp, KenjiColors.HairlineTop, CircleShape)
                                .liquidPress(onClick = onDiscard)
                                .padding(horizontal = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = "Discard",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = KenjiColors.Secondary,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                maxLines = 1,
                            )
                        }
                        Row(
                            modifier = Modifier
                                .weight(1.35f)
                                .height(48.dp)
                                .clip(CircleShape)
                                .background(KenjiColors.Sage)
                                .liquidPress(onClick = onFinishAndSave)
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                        ) {
                            Icon(
                                imageVector = Lucide.Square,
                                contentDescription = null,
                                tint = KenjiColors.OnPrimary,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "Stop & Log",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = KenjiColors.OnPrimary,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                                maxLines = 1,
                            )
                        }
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
    }
}

@Composable
private fun DeadlineChecklistSheetContent(
    banner: ActiveDeadlineBanner,
    onAcknowledge: () -> Unit,
    onDismiss: () -> Unit,
) {
    val items = remember(banner.entity.checklistJson) {
        runCatching { Json.decodeFromString<List<String>>(banner.entity.checklistJson) }
            .getOrDefault(emptyList())
    }
    val checked = remember(banner.entity.id) {
        mutableStateListOf(*Array(items.size) { false })
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = banner.entity.title,
            style = MaterialTheme.typography.titleLarge.copy(color = KenjiColors.Primary),
        )
        Text(
            text = "Target: ${banner.entity.targetDateIst}",
            style = KenjiTabularCounter.copy(
                fontWeight = FontWeight.Normal,
                color = KenjiColors.Secondary,
            ),
        )
        KenjiInsetGroup(cornerRadius = 16.dp) {
            items.forEachIndexed { idx, text ->
                val isChecked = checked.getOrElse(idx) { false }
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp)
                        .clickable { if (idx < checked.size) checked[idx] = !isChecked }
                        .padding(14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(if (isChecked) KenjiColors.Sage else KenjiColors.SurfaceInset),
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isChecked) {
                            Icon(
                                Lucide.Check,
                                contentDescription = null,
                                tint = KenjiColors.OnPrimary,
                                modifier = Modifier.size(12.dp),
                            )
                        }
                    }
                    Text(
                        text = text,
                        style = MaterialTheme.typography.bodyMedium.copy(color = KenjiColors.Primary),
                    )
                }
                if (idx < items.lastIndex) KenjiHairlineDivider()
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            KenjiCapsuleButton(
                text = "Close",
                onClick = onDismiss,
                isPrimary = false,
                modifier = Modifier.weight(1f),
            )
            KenjiCapsuleButton(
                text = "Verify & Dismiss",
                onClick = onAcknowledge,
                enabled = checked.all { it },
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
    }
}
