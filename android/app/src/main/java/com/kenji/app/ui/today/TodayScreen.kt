package com.kenji.app.ui.today

import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.core.withInfiniteAnimationFrameMillis
import androidx.compose.animation.expandHorizontally
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkHorizontally
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.combinedClickable
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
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
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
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
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.zIndex
import com.composables.icons.lucide.CalendarClock
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.ChevronLeft
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.CircleAlert
import com.composables.icons.lucide.Clock
import com.composables.icons.lucide.Flame
import com.composables.icons.lucide.GripVertical
import com.composables.icons.lucide.History
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Play
import com.composables.icons.lucide.Plus
import com.composables.icons.lucide.Shield
import com.composables.icons.lucide.Square
import com.composables.icons.lucide.Trash2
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
import com.kenji.app.ui.liquidPress
import com.kenji.app.ui.opaqueGlassCard
import com.kenji.app.ui.viewmodel.ActiveDeadlineBanner
import com.kenji.app.ui.viewmodel.TodayUiState
import com.kenji.domain.engine.IstWindow
import com.kenji.domain.engine.StreakDayState
import com.kenji.domain.engine.StreakEvaluation
import com.kenji.domain.engine.StreakStatus
import com.kenji.domain.engine.TodayScheduleBlock
import com.kenji.domain.engine.TodaySchedulePlanner
import com.kenji.domain.model.AnkiBrakeState
import com.kenji.domain.model.ChapterId
import com.kenji.domain.model.DayMode
import com.kenji.domain.model.DeadlineSeverity
import com.kenji.domain.model.IstDate
import com.kenji.domain.model.LogSource
import com.kenji.domain.model.Pillar
import com.kenji.domain.model.SessionKind
import com.kenji.domain.model.SubjectId
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.serialization.json.Json
import java.time.Instant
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
    LANGUAGE("Language", Pillar.LANGUAGE, SessionKind.IMMERSION, 30 * 60),
    STUDY("Study", Pillar.CBSE, SessionKind.SOLVE_PEN, 60 * 60),
    OTHERS("Others", Pillar.OTHER, SessionKind.OTHER, 30 * 60),
}

private fun modeHelperCaption(mode: DayMode): String = when (mode) {
    DayMode.NORMAL -> "Standard daily targets"
    DayMode.CRUNCH -> "Tight day — essentials only"
    DayMode.FLOOR -> "2-minute minimum to keep streak"
    DayMode.REST -> "Recovery day — streak protected"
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

private val SCHEDULE_TARGET_PRESETS = listOf(10, 15, 30, 45, 60, 80)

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
    var showScheduleSheet by remember { mutableStateOf(false) }
    var showTimelineSheet by remember { mutableStateOf(false) }
    var activeDeadlineSheet by remember { mutableStateOf<ActiveDeadlineBanner?>(null) }
    var activeAlertSheet by remember { mutableStateOf<TodayAlert?>(null) }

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
                    onOpenDeadlineSheet = { activeDeadlineSheet = it },
                    onOpenAlertSheet = { activeAlertSheet = it },
                    onConfirmBlock = { block ->
                        if (block.defaultKind == SessionKind.ANKI) {
                            showAnkiSheet = true
                        } else if (!block.isCompleted) {
                            onConfirmBlock(block, DayMode.NORMAL, null, LogSource.LOG_NOW, 0)
                        }
                    },
                    onQuickConfirmAtStart = { block ->
                        val custom = IstDate.epochMsAtIstCustomTime(state.todayIst, block.startTimeIst)
                        if (custom != null) {
                            onConfirmBlock(block, DayMode.NORMAL, custom.first, LogSource.CUSTOM_TIME, custom.second)
                        } else {
                            onConfirmBlock(block, DayMode.NORMAL, null, LogSource.LOG_NOW, 0)
                        }
                    },
                    onLogDeficitSolve = {
                        val deficitMin = ((state.totalSolveDeficitSec + 59) / 60).coerceAtLeast(15)
                        val sub = state.penOverScreenSummaries.firstOrNull { it.hasDeficit }?.subjectId
                            ?: SubjectId("041")
                        onQuickLog(
                            Pillar.CBSE,
                            sub,
                            null,
                            SessionKind.SOLVE_PEN,
                            deficitMin,
                            true,
                            DayMode.NORMAL,
                            null,
                            "",
                            null,
                            null,
                            LogSource.LOG_NOW,
                            0,
                        )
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
        ) {
            StreakSheetContent(
                todayIst = state.todayIst,
                evaluation = state.streakEvaluation,
                onDismiss = { showStreakSheet = false },
            )
        }

        KenjiSheetOverlay(
            visible = showScheduleSheet,
            onDismiss = { showScheduleSheet = false },
        ) {
            ScheduleEditorSheetContent(
                blocks = state.scheduleBlocks,
                onSaveBlock = onSaveScheduleBlock,
                onToggleBlock = onToggleScheduleBlock,
                onReorderBlocks = onReorderScheduleBlocks,
                onDeleteBlock = onDeleteScheduleBlock,
                onDismiss = { showScheduleSheet = false },
            )
        }

        KenjiSheetOverlay(
            visible = showQuickLogSheet,
            onDismiss = { showQuickLogSheet = false },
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
            )
        }

        KenjiSheetOverlay(
            visible = showBacklogSheet,
            onDismiss = { showBacklogSheet = false },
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
        ) {
            TodayLoggedTimelineSheetContent(
                sessions = state.sessions,
                ankiSnapshots = state.ankiSnapshots,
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

        KenjiSheetOverlay(
            visible = activeAlertSheet != null,
            onDismiss = { activeAlertSheet = null },
        ) {
            activeAlertSheet?.let { alert ->
                AlertDetailSheetContent(
                    alert = alert,
                    onAction = {
                        activeAlertSheet = null
                        when (alert) {
                            is TodayAlert.Deadline -> activeDeadlineSheet = alert.banner
                            is TodayAlert.AnkiBrake,
                            is TodayAlert.Comeback -> showAnkiSheet = true
                            is TodayAlert.SolveDeficit -> {
                                val deficitMin = ((state.totalSolveDeficitSec + 59) / 60).coerceAtLeast(15)
                                val sub = state.penOverScreenSummaries.firstOrNull { it.hasDeficit }?.subjectId
                                    ?: SubjectId("041")
                                onQuickLog(
                                    Pillar.CBSE,
                                    sub,
                                    null,
                                    SessionKind.SOLVE_PEN,
                                    deficitMin,
                                    true,
                                    DayMode.NORMAL,
                                    null,
                                    "",
                                    null,
                                    null,
                                    LogSource.LOG_NOW,
                                    0,
                                )
                            }
                        }
                    },
                    onDismiss = { activeAlertSheet = null },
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
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                modifier = Modifier
                    .width(136.dp)
                    .height(34.dp)
                    .clip(CircleShape)
                    .background(KenjiColors.SurfaceCard),
            )
            Box(
                modifier = Modifier
                    .width(140.dp)
                    .height(28.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(KenjiColors.SurfaceCard),
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(KenjiColors.SurfaceCard),
            )
            Box(
                modifier = Modifier
                    .width(112.dp)
                    .height(48.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(KenjiColors.SurfaceCard),
            )
        }

        Spacer(modifier = Modifier.height(10.dp))

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(220.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(KenjiColors.SurfaceCard),
        )

        Spacer(modifier = Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(90.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(KenjiColors.SurfaceCard),
            )
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(90.dp)
                    .clip(RoundedCornerShape(18.dp))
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
    onOpenDeadlineSheet: (ActiveDeadlineBanner) -> Unit,
    onOpenAlertSheet: (TodayAlert) -> Unit,
    onConfirmBlock: (TodayScheduleBlock) -> Unit,
    onQuickConfirmAtStart: (TodayScheduleBlock) -> Unit,
    onLogDeficitSolve: () -> Unit,
    onStopAndSaveTimer: () -> Unit,
    onJumpToErrors: () -> Unit,
    onJumpToStudy: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(
                start = 16.dp,
                end = 16.dp,
                top = contentPadding.calculateTopPadding() + 8.dp,
                bottom = contentPadding.calculateBottomPadding(),
            ),
    ) {
        // Slot 1: Symmetrical Top Bar — Streak Pill Left (matching right height), Underlined Date + Greeting Right
        val allBlocksDone = state.schedulePlan.primaryFocus.isCompleted &&
            state.adaptiveBacklog.remainingWaitingBlocks.isEmpty()
        val greeting = if (allBlocksDone) {
            "Done for today"
        } else {
            when (state.schedulePlan.window) {
                IstWindow.MORNING -> "Good morning"
                IstWindow.MIDDAY -> "Good afternoon"
                IstWindow.EVENING -> "Good evening"
                IstWindow.NIGHT -> "Night"
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            StreakPill(
                evaluation = state.streakEvaluation,
                onClick = onOpenStreakSheet,
                modifier = Modifier.fillMaxHeight(),
            )

            Column(
                modifier = Modifier.width(IntrinsicSize.Max),
                horizontalAlignment = Alignment.End,
            ) {
                Text(
                    text = KenjiFormatters.formatHeaderDate(state.todayIst),
                    style = MaterialTheme.typography.titleLarge.copy(
                        color = KenjiColors.Primary,
                        fontSize = 20.sp,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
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
                    text = greeting,
                    fontFamily = KenjiSerif,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Normal,
                    color = if (allBlocksDone) KenjiColors.Sage else KenjiColors.Secondary,
                    maxLines = 1,
                )
            }
        }

        Spacer(modifier = Modifier.height(12.dp))

        // Slot 2: Prominent Log + Timer + Conditional Rightmost ! Alert Pill
        val topAlert = resolveTopAlert(state)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(KenjiColors.Sage)
                    .liquidPress(onClick = onOpenQuickLog)
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = Lucide.Plus,
                    contentDescription = null,
                    tint = KenjiColors.OnPrimary,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Log Session",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = KenjiColors.OnPrimary,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    maxLines = 1,
                )
            }

            Row(
                modifier = Modifier
                    .width(104.dp)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(KenjiColors.SurfaceElevated)
                    .border(1.dp, KenjiColors.HairlineTop, RoundedCornerShape(24.dp))
                    .liquidPress(onClick = onOpenTimerSheet)
                    .padding(horizontal = 12.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = Lucide.Clock,
                    contentDescription = null,
                    tint = if (state.timerRunning) KenjiColors.Sage else KenjiColors.Primary,
                    modifier = Modifier.size(15.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (state.timerRunning) "Running" else "Timer",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = if (state.timerRunning) KenjiColors.Sage else KenjiColors.Primary,
                        fontWeight = FontWeight.Medium,
                    ),
                    maxLines = 1,
                )
            }

            if (topAlert != null) {
                val isSageAlert = topAlert is TodayAlert.Comeback
                val alertBg = if (isSageAlert) KenjiColors.SageSurface else KenjiColors.TerracottaSurface
                val alertRim = if (isSageAlert) KenjiColors.SageRim else KenjiColors.TerracottaRim
                val alertTint = if (isSageAlert) KenjiColors.Sage else KenjiColors.Terracotta
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(RoundedCornerShape(24.dp))
                        .background(alertBg)
                        .border(1.dp, alertRim, RoundedCornerShape(24.dp))
                        .liquidPress(onClick = { onOpenAlertSheet(topAlert) }),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = Lucide.CircleAlert,
                        contentDescription = "Alert",
                        tint = alertTint,
                        modifier = Modifier.size(18.dp),
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Slot 4: Time-Aware Hero Card
        TimeAwareHeroCard(
            state = state,
            onOpenAnkiSheet = onOpenAnkiSheet,
            onOpenTimerSheet = onOpenTimerSheet,
            onOpenScheduleSheet = onOpenScheduleSheet,
            onConfirmBlock = onConfirmBlock,
            onStopAndSaveTimer = onStopAndSaveTimer,
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Slot 5: Secondary Anchor Row (90.dp)
        SecondaryAnchorRow(
            state = state,
            onTapOtherPillar = {
                val heroIsCbse = state.schedulePlan.primaryFocus.pillar == Pillar.CBSE
                if (heroIsCbse) {
                    onOpenAnkiSheet()
                } else {
                    onJumpToStudy()
                }
            },
            onTapErrors = onJumpToErrors,
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Slot 6: Side-by-side Logged Today (Left) + Waiting (Right)
        val totalLoggedMin = (state.sessions.sumOf { it.durationSec } + state.ankiTotalDurationSec) / 60
        TodayFooterCardsRow(
            state = state,
            totalLoggedMin = totalLoggedMin,
            onOpenTimelineSheet = onOpenTimelineSheet,
            onOpenBacklogSheet = onOpenBacklogSheet,
        )
    }
}

@Composable
private fun StreakPill(
    evaluation: StreakEvaluation,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val bgColor: Color
    val borderColor: Color
    val contentColor: Color
    val icon = if (evaluation.status == StreakStatus.PROTECTED) Lucide.Shield else Lucide.Flame

    when (evaluation.status) {
        StreakStatus.UNLIT -> {
            bgColor = KenjiColors.SurfaceInset
            borderColor = KenjiColors.HairlineSubtle
            contentColor = KenjiColors.Secondary
        }
        StreakStatus.LIT -> {
            bgColor = KenjiColors.SageSurface
            borderColor = KenjiColors.SageRim
            contentColor = KenjiColors.Sage
        }
        StreakStatus.PROTECTED -> {
            bgColor = KenjiColors.SurfaceElevated
            borderColor = KenjiColors.HairlineTop
            contentColor = KenjiColors.Primary
        }
        StreakStatus.FROZEN -> {
            bgColor = KenjiColors.FrozenSurface
            borderColor = KenjiColors.FrozenRim
            contentColor = KenjiColors.Frozen
        }
        StreakStatus.AT_RISK -> {
            bgColor = KenjiColors.TerracottaSurface
            borderColor = KenjiColors.TerracottaRim
            contentColor = KenjiColors.Terracotta
        }
    }

    Box(
        modifier = modifier
            .heightIn(min = 48.dp)
            .liquidPress(onClick = onClick),
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(
            modifier = Modifier
                .fillMaxHeight()
                .clip(RoundedCornerShape(10.dp))
                .background(bgColor)
                .border(1.dp, borderColor, RoundedCornerShape(10.dp))
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Icon(
                imageVector = icon,
                contentDescription = "Streak",
                tint = contentColor,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = "${evaluation.streakDays}d",
                style = KenjiTabularCounter.copy(color = contentColor),
            )
            if (evaluation.last7Days.isNotEmpty()) {
                Spacer(modifier = Modifier.width(2.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    evaluation.last7Days.forEach { dot ->
                        Box(
                            modifier = Modifier
                                .size(5.dp)
                                .clip(CircleShape)
                                .then(
                                    when (dot.state) {
                                        StreakDayState.ACTIVE -> Modifier.background(KenjiColors.Sage)
                                        StreakDayState.FROZEN -> Modifier.background(KenjiColors.Frozen)
                                        StreakDayState.MISSED,
                                        StreakDayState.UPCOMING -> Modifier.border(1.dp, KenjiColors.HairlineTop, CircleShape)
                                    },
                                ),
                        )
                    }
                }
            }
        }
    }
}

private sealed interface TodayAlert {
    data class Deadline(val banner: ActiveDeadlineBanner) : TodayAlert
    data class AnkiBrake(val todaySec: Int) : TodayAlert
    data class Comeback(val remainingDays: Int) : TodayAlert
    data class SolveDeficit(val deficitSec: Int) : TodayAlert
}

private fun resolveTopAlert(state: TodayUiState): TodayAlert? {
    state.activeDeadlines
        .filter { !it.isAcknowledged }
        .sortedBy { it.daysRemaining }
        .firstOrNull { it.severity == DeadlineSeverity.RED_ALERT || it.severity == DeadlineSeverity.FINAL_CHECK }
        ?.let { return TodayAlert.Deadline(it) }

    state.activeDeadlines.firstOrNull { !it.isAcknowledged }?.let {
        return TodayAlert.Deadline(it)
    }

    if (state.brakeState == AnkiBrakeState.NEW_CARDS_LOCKED) {
        return TodayAlert.AnkiBrake(state.ankiTotalDurationSec)
    }

    if (state.comebackRemainingDays > 0) {
        return TodayAlert.Comeback(state.comebackRemainingDays)
    }

    if (state.totalSolveDeficitSec > 0) {
        return TodayAlert.SolveDeficit(state.totalSolveDeficitSec)
    }

    return null
}

@Composable
private fun AlertDetailSheetContent(
    alert: TodayAlert,
    onAction: () -> Unit,
    onDismiss: () -> Unit,
) {
    val isSageAlert = alert is TodayAlert.Comeback
    val accent = if (isSageAlert) KenjiColors.Sage else KenjiColors.Terracotta
    val title: String
    val body: String
    val actionLabel: String

    when (alert) {
        is TodayAlert.Deadline -> {
            val dLabel = if (alert.banner.daysRemaining >= 0) {
                "D-${alert.banner.daysRemaining}"
            } else {
                "D+${-alert.banner.daysRemaining}"
            }
            title = "$dLabel · ${alert.banner.entity.title}"
            body = "Verify and acknowledge your checklist items before the deadline."
            actionLabel = "Open Checklist"
        }
        is TodayAlert.AnkiBrake -> {
            title = "Anki >22m Guardrail"
            body = "Today's Anki time crossed 22m. New cards are paused — focus on due reviews only."
            actionLabel = "Open Anki"
        }
        is TodayAlert.Comeback -> {
            title = "Comeback · ${alert.remainingDays}d"
            body = "Ease back in with due reviews only for the next ${alert.remainingDays} days."
            actionLabel = "Open Anki"
        }
        is TodayAlert.SolveDeficit -> {
            val m = ((alert.deficitSec + 59) / 60).coerceAtLeast(15)
            title = "Pen > Screen Deficit"
            body = "${KenjiFormatters.formatDurationShort(alert.deficitSec)} of pen-on-paper solving is needed to keep the 2:1 ratio."
            actionLabel = "Log ${m}m Solve"
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Lucide.CircleAlert,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(18.dp),
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleLarge.copy(color = KenjiColors.Primary),
            )
        }
        Text(
            text = body,
            style = MaterialTheme.typography.bodyMedium.copy(color = KenjiColors.Secondary),
        )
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
                text = actionLabel,
                onClick = onAction,
                containerColor = accent,
                contentColor = KenjiColors.OnPrimary,
                modifier = Modifier.weight(1f),
            )
        }
    }
}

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
    val timeSuffix = if (block.startTimeIst.isNotBlank()) " (${block.startTimeIst})" else ""
    val targetSec = block.targetSec.coerceAtLeast(1)
    val progress = if (block.isCompleted) 1f else (block.loggedSec.toFloat() / targetSec.toFloat()).coerceIn(0f, 1f)
    val targetMin = (block.targetSec / 60).coerceAtLeast(1)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .opaqueGlassCard(cornerRadius = 22.dp)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                if (block.isCompleted) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .background(KenjiColors.Sage, CircleShape),
                    )
                }
                Text(
                    text = "NOW · $windowLabel$timeSuffix",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = if (block.isCompleted) KenjiColors.Sage else KenjiColors.Muted,
                    ),
                )
            }
            Row(
                modifier = Modifier
                    .heightIn(min = 44.dp)
                    .clip(CircleShape)
                    .background(KenjiColors.SurfaceElevated)
                    .border(1.dp, KenjiColors.HairlineTop, CircleShape)
                    .liquidPress(onClick = onOpenScheduleSheet)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Icon(
                    imageVector = Lucide.CalendarClock,
                    contentDescription = "Schedule",
                    tint = KenjiColors.Secondary,
                    modifier = Modifier.size(13.dp),
                )
                Text(
                    text = "Schedule",
                    style = MaterialTheme.typography.labelMedium.copy(color = KenjiColors.Primary),
                )
            }
        }

        Text(
            text = block.title,
            style = MaterialTheme.typography.titleLarge.copy(color = KenjiColors.Primary),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        val metricText = if (block.defaultKind == SessionKind.ANKI) {
            val due = state.ankiLiveSummary.totalDueCount
            val langLabel = if (state.languagePhase.name.startsWith("JP")) "Kaishi 1.5k" else "Korean"
            if (block.isCompleted) {
                "${KenjiFormatters.formatDurationShort(block.loggedSec.coerceAtLeast(block.targetSec))} logged"
            } else {
                "$due due · $langLabel"
            }
        } else {
            "${KenjiFormatters.formatDurationShort(block.loggedSec)} / ${KenjiFormatters.formatDurationShort(targetSec)}"
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            Text(
                text = metricText,
                style = MaterialTheme.typography.displaySmall.copy(color = KenjiColors.Primary),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            if (block.pillar == Pillar.CBSE && state.totalSolveDeficitSec > 0) {
                Text(
                    text = "2:1 Pen deficit",
                    style = MaterialTheme.typography.labelMedium.copy(color = KenjiColors.Terracotta),
                )
            } else if (block.defaultKind == SessionKind.ANKI && state.forceZeroNewCards) {
                Text(
                    text = "0 New Cards",
                    style = MaterialTheme.typography.labelMedium.copy(color = KenjiColors.Terracotta),
                )
            } else if (block.defaultKind == SessionKind.ANKI && state.ankiTotalDurationSec > 0) {
                val ankiMin = state.ankiTotalDurationSec / 60
                Text(
                    text = "${ankiMin}m / 22m",
                    style = KenjiTabularCounter.copy(
                        color = if (ankiMin >= 20) KenjiColors.Terracotta else KenjiColors.Secondary,
                    ),
                )
            }
        }

        HeroProgressBar(progress = progress)

        // Inline 2:1 Pen > Screen Balance Bar on CBSE Hero
        if (block.pillar == Pillar.CBSE && (state.solveSec > 0 || state.videoSec > 0)) {
            val requiredSolve = state.videoSec * 2
            val totalRatioBase = (state.solveSec + requiredSolve).coerceAtLeast(1)
            val solveFraction = (state.solveSec.toFloat() / totalRatioBase.toFloat()).coerceIn(0f, 1f)
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = "Pen ${state.solveSec / 60}m vs 2×Vid ${requiredSolve / 60}m",
                        style = MaterialTheme.typography.labelSmall.copy(color = KenjiColors.Muted),
                    )
                    Text(
                        text = if (state.totalSolveDeficitSec > 0) "Need ${state.totalSolveDeficitSec / 60}m pen" else "2:1 OK",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (state.totalSolveDeficitSec > 0) KenjiColors.Terracotta else KenjiColors.Sage,
                        ),
                    )
                }
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(4.dp)
                        .clip(CircleShape)
                        .background(if (state.totalSolveDeficitSec > 0) KenjiColors.TerracottaSurface else KenjiColors.HairlineSubtle),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(solveFraction)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(KenjiColors.Sage),
                    )
                }
            }
        }

        if (state.timerRunning && state.timerStartedAtMs != null) {
            ActiveTimerChip(
                startedAtMs = state.timerStartedAtMs,
                kind = state.timerKind,
                subjectId = state.timerSubjectId,
                onOpenTimerSheet = onOpenTimerSheet,
                onStopAndSave = onStopAndSaveTimer,
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (block.defaultKind == SessionKind.ANKI) {
                LiquidButton(
                    onClick = {
                        val launchIntent: Intent? = context.packageManager
                            .getLaunchIntentForPackage(AnkiContentProviderReader.ANKI_PACKAGE)
                        if (launchIntent != null) {
                            context.startActivity(launchIntent)
                        } else {
                            onOpenAnkiSheet()
                        }
                    },
                    style = LiquidButtonStyle.SECONDARY,
                    minHeight = 48.dp,
                    modifier = Modifier.weight(1f),
                ) {
                    Text("Open Anki")
                }
            } else {
                LiquidButton(
                    onClick = onOpenTimerSheet,
                    style = LiquidButtonStyle.SECONDARY,
                    minHeight = 48.dp,
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Lucide.Play, contentDescription = null, modifier = Modifier.size(14.dp))
                    Text("Start Timer")
                }
            }

            val canTapConfirm = !block.isCompleted || block.defaultKind == SessionKind.ANKI
            Row(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(if (block.isCompleted) KenjiColors.SageSurface else KenjiColors.Sage)
                    .then(
                        if (block.isCompleted) {
                            Modifier.border(1.dp, KenjiColors.SageRim, RoundedCornerShape(24.dp))
                        } else {
                            Modifier
                        },
                    )
                    .liquidPress(enabled = canTapConfirm) { onConfirmBlock(block) }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = Lucide.Check,
                    contentDescription = null,
                    tint = if (block.isCompleted) KenjiColors.Sage else KenjiColors.OnPrimary,
                    modifier = Modifier.size(15.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (block.isCompleted) "Confirmed" else "Confirm ${targetMin}m",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = if (block.isCompleted) KenjiColors.Sage else KenjiColors.OnPrimary,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    maxLines = 1,
                )
            }
        }
    }
}

@Composable
private fun HeroProgressBar(progress: Float) {
    val animProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = KenjiMotion.SmoothSpring,
        label = "hero_progress",
    )
    val trackColor = KenjiColors.SurfaceInset
    val fillColor = KenjiColors.Sage
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(6.dp)
            .drawWithCache {
                val cr = CornerRadius(size.height / 2f, size.height / 2f)
                onDrawBehind {
                    drawRoundRect(color = trackColor, cornerRadius = cr)
                    val w = (size.width * animProgress).coerceIn(0f, size.width)
                    if (w > 0f) {
                        drawRoundRect(
                            color = fillColor,
                            size = Size(w, size.height),
                            cornerRadius = cr,
                        )
                    }
                }
            },
    )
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
private fun SecondaryAnchorRow(
    state: TodayUiState,
    onTapOtherPillar: () -> Unit,
    onTapErrors: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val heroIsCbse = state.schedulePlan.primaryFocus.pillar == Pillar.CBSE

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .height(90.dp)
                .opaqueGlassCard(cornerRadius = 18.dp)
                .liquidPress(onClick = onTapOtherPillar)
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            if (heroIsCbse) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "ANKI & LANG",
                        style = MaterialTheme.typography.labelSmall.copy(color = KenjiColors.Muted),
                        maxLines = 1,
                    )
                    if (state.ankiTotalDurationSec > 0) {
                        val ankiMin = state.ankiTotalDurationSec / 60
                        Text(
                            text = "${ankiMin}/22m",
                            style = KenjiTabularCounter.copy(
                                fontSize = 11.sp,
                                color = if (ankiMin >= 20) KenjiColors.Terracotta else KenjiColors.Secondary,
                            ),
                        )
                    }
                }
                val due = state.ankiLiveSummary.totalDueCount
                val logged = KenjiFormatters.formatDurationShort(state.langLoggedSec)
                Text(
                    text = if (due > 0) "$due due" else logged,
                    style = KenjiTabular.copy(
                        fontSize = 18.sp,
                        lineHeight = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = KenjiColors.Primary,
                    ),
                    maxLines = 1,
                )
                Text(
                    text = "$logged / ${KenjiFormatters.formatDurationShort(state.targets.languageTargetSec)}",
                    style = KenjiTabularCounter.copy(
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Medium,
                        color = KenjiColors.Secondary,
                    ),
                    maxLines = 1,
                )
            } else {
                Text(
                    text = "CBSE",
                    style = MaterialTheme.typography.labelSmall.copy(color = KenjiColors.Muted),
                    maxLines = 1,
                )
                Text(
                    text = "${KenjiFormatters.formatDurationShort(state.cbseLoggedSec)} / ${KenjiFormatters.formatDurationShort(state.targets.cbseTargetSec)}",
                    style = KenjiTabular.copy(
                        fontSize = 18.sp,
                        lineHeight = 22.sp,
                        fontWeight = FontWeight.Bold,
                        color = KenjiColors.Primary,
                    ),
                    maxLines = 1,
                )
                val nextLabel = state.nextAttackChapter?.let {
                    "${KenjiFormatters.shortSubjectName(it.subjectId)} · ${it.title}"
                } ?: "Math · Next block"
                Text(
                    text = nextLabel,
                    style = MaterialTheme.typography.labelMedium.copy(color = KenjiColors.Secondary),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .height(90.dp)
                .opaqueGlassCard(cornerRadius = 18.dp)
                .liquidPress(onClick = onTapErrors)
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "ERRORS",
                    style = MaterialTheme.typography.labelSmall.copy(color = KenjiColors.Muted),
                )
                if (state.errorsDueCount > 0) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .background(KenjiColors.Terracotta, CircleShape),
                    )
                }
            }
            Text(
                text = if (state.errorsDueCount > 0) "${state.errorsDueCount} due" else "Clear",
                style = KenjiTabular.copy(
                    fontSize = 18.sp,
                    lineHeight = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (state.errorsDueCount > 0) KenjiColors.Primary else KenjiColors.Secondary,
                ),
                maxLines = 1,
            )
            Text(
                text = if (state.errorsDueCount > 0) "Tap to re-solve" else "All caught up",
                style = MaterialTheme.typography.labelMedium.copy(color = KenjiColors.Secondary),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun TodayFooterCardsRow(
    state: TodayUiState,
    totalLoggedMin: Int,
    onOpenTimelineSheet: () -> Unit,
    onOpenBacklogSheet: () -> Unit,
) {
    val waitingBlocks = state.adaptiveBacklog.remainingWaitingBlocks
    val waitingCount = waitingBlocks.size
    val netMin = state.adaptiveBacklog.netBacklogSec / 60
    val creditedMin = state.adaptiveBacklog.totalCreditedSec / 60

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Left: Logged today
        Row(
            modifier = Modifier
                .weight(1f)
                .height(56.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(KenjiColors.SurfaceInset)
                .border(1.dp, KenjiColors.HairlineSubtle, RoundedCornerShape(14.dp))
                .liquidPress(onClick = onOpenTimelineSheet)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = "Logged today",
                    style = MaterialTheme.typography.labelSmall.copy(color = KenjiColors.Muted),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${totalLoggedMin}m",
                    style = KenjiTabularCounter.copy(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = KenjiColors.Primary,
                    ),
                    maxLines = 1,
                )
            }
            Icon(
                imageVector = Lucide.History,
                contentDescription = "Logged today",
                tint = KenjiColors.Secondary,
                modifier = Modifier.size(15.dp),
            )
        }

        // Right: Waiting
        val waitingTitle = when {
            waitingCount > 0 -> "Waiting ($waitingCount)"
            creditedMin > 0 -> "Waiting cleared"
            else -> "Waiting"
        }
        val waitingSubtitle = when {
            waitingCount > 0 && creditedMin > 0 -> "Net ${netMin}m · −${creditedMin}m"
            waitingCount > 0 -> "Net ${netMin}m"
            creditedMin > 0 -> "−${creditedMin}m credited"
            else -> "All clear"
        }
        val waitingSubtitleColor = when {
            waitingCount == 0 && creditedMin > 0 -> KenjiColors.Sage
            waitingCount > 0 -> KenjiColors.Primary
            else -> KenjiColors.Secondary
        }

        Row(
            modifier = Modifier
                .weight(1f)
                .height(56.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(KenjiColors.SurfaceInset)
                .border(1.dp, KenjiColors.HairlineSubtle, RoundedCornerShape(14.dp))
                .liquidPress(onClick = onOpenBacklogSheet)
                .padding(horizontal = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = waitingTitle,
                    style = MaterialTheme.typography.labelSmall.copy(color = KenjiColors.Muted),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = waitingSubtitle,
                    style = KenjiTabularCounter.copy(
                        fontSize = 14.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = waitingSubtitleColor,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = Lucide.ChevronRight,
                contentDescription = "Open waiting",
                tint = KenjiColors.Secondary,
                modifier = Modifier.size(15.dp),
            )
        }
    }
}

@Composable
private fun StreakSheetContent(
    todayIst: IstDate,
    evaluation: StreakEvaluation,
    onDismiss: () -> Unit,
) {
    var weekOffset by remember { mutableIntStateOf(0) }
    val weekDots = remember(todayIst, weekOffset, evaluation.dayStatesByIso) {
        TodaySchedulePlanner.weekDots(todayIst, weekOffset, evaluation.dayStatesByIso)
    }
    val rangeFormatter = remember { DateTimeFormatter.ofPattern("MMM d", Locale.ENGLISH) }
    val weekLabel = remember(weekOffset, weekDots) {
        when (weekOffset) {
            0 -> "This Week"
            1 -> "Next Week"
            else -> {
                val start = weekDots.first().date.toLocalDate().format(rangeFormatter)
                val end = weekDots.last().date.toLocalDate().format(rangeFormatter)
                "$start – $end"
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = KenjiMotion.expressiveSpring)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Text(
            text = "Consistency",
            style = MaterialTheme.typography.titleLarge.copy(color = KenjiColors.Primary),
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(KenjiColors.SageSurface)
                    .border(1.dp, KenjiColors.SageRim, RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "CURRENT",
                    style = MaterialTheme.typography.labelSmall.copy(color = KenjiColors.Sage),
                )
                Text(
                    text = "${evaluation.streakDays}d",
                    style = MaterialTheme.typography.displaySmall.copy(color = KenjiColors.Primary),
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(KenjiColors.SurfaceInset)
                    .border(1.dp, KenjiColors.HairlineSubtle, RoundedCornerShape(16.dp))
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "LONGEST",
                    style = MaterialTheme.typography.labelSmall.copy(color = KenjiColors.Muted),
                )
                Text(
                    text = "${evaluation.longestStreakDays}d",
                    style = MaterialTheme.typography.displaySmall.copy(color = KenjiColors.Primary),
                )
            }
        }

        KenjiInsetGroup(cornerRadius = 16.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                IconButton(
                    onClick = { if (weekOffset > -4) weekOffset -= 1 },
                    enabled = weekOffset > -4,
                    modifier = Modifier.size(44.dp),
                ) {
                    Icon(
                        Lucide.ChevronLeft,
                        contentDescription = "Previous week",
                        tint = if (weekOffset > -4) KenjiColors.Primary else KenjiColors.Muted,
                        modifier = Modifier.size(16.dp),
                    )
                }
                Text(
                    text = weekLabel,
                    style = MaterialTheme.typography.labelMedium.copy(color = KenjiColors.Secondary),
                )
                IconButton(
                    onClick = { if (weekOffset < 1) weekOffset += 1 },
                    enabled = weekOffset < 1,
                    modifier = Modifier.size(44.dp),
                ) {
                    Icon(
                        Lucide.ChevronRight,
                        contentDescription = "Next week",
                        tint = if (weekOffset < 1) KenjiColors.Primary else KenjiColors.Muted,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            KenjiHairlineDivider()

            AnimatedContent(
                targetState = weekOffset,
                transitionSpec = {
                    val forward = targetState > initialState
                    val sign = if (forward) 1 else -1
                    val slideSpec = spring<IntOffset>(dampingRatio = 0.88f, stiffness = 224f)
                    (slideInHorizontally(slideSpec) { sign * (it / 4) } + fadeIn(tween(140)))
                        .togetherWith(slideOutHorizontally(slideSpec) { -sign * (it / 4) } + fadeOut(tween(120)))
                },
                label = "streak_week_slide",
            ) { _ ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    weekDots.forEach { dot ->
                        val local = dot.date.toLocalDate()
                        val initial = local.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.ENGLISH)
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = initial,
                                style = MaterialTheme.typography.labelSmall.copy(color = KenjiColors.Muted),
                            )
                            Box(
                                modifier = Modifier
                                    .size(16.dp)
                                    .clip(CircleShape)
                                    .then(
                                        when (dot.state) {
                                            StreakDayState.ACTIVE -> Modifier
                                                .background(KenjiColors.Sage)
                                            StreakDayState.FROZEN -> Modifier
                                                .background(KenjiColors.FrozenSurface)
                                                .border(1.5.dp, KenjiColors.Frozen, CircleShape)
                                            StreakDayState.MISSED -> Modifier
                                                .background(KenjiColors.SurfaceCard)
                                                .border(1.dp, KenjiColors.HairlineTop, CircleShape)
                                            StreakDayState.UPCOMING -> Modifier
                                                .alpha(0.4f)
                                                .background(KenjiColors.SurfaceCard)
                                                .border(1.dp, KenjiColors.HairlineSubtle, CircleShape)
                                        },
                                    ),
                            )
                            Text(
                                text = local.dayOfMonth.toString(),
                                style = KenjiTabularCounter.copy(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = if (dot.state == StreakDayState.UPCOMING) KenjiColors.Muted else KenjiColors.Secondary,
                                ),
                            )
                        }
                    }
                }
            }
        }

        KenjiCapsuleButton(
            text = "Close",
            onClick = onDismiss,
            isPrimary = false,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(6.dp))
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

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ScheduleEditorSheetContent(
    blocks: List<ScheduleBlockEntity>,
    onSaveBlock: (String?, IstWindow, String, String, Pillar, SessionKind, Int, String) -> Unit,
    onToggleBlock: (String, Boolean) -> Unit,
    onReorderBlocks: (List<ScheduleBlockEntity>) -> Unit,
    onDeleteBlock: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    var editingId by remember { mutableStateOf<String?>(null) }
    var showForm by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var startTimeIst by remember { mutableStateOf("11:00") }
    var targetMinText by remember { mutableStateOf("30") }
    var pillar by remember { mutableStateOf(Pillar.CBSE) }
    var defaultKind by remember { mutableStateOf(SessionKind.SOLVE_PEN) }
    var daysMask by remember { mutableStateOf("ALL") }
    var showCatMenu by remember { mutableStateOf(false) }
    var showRepeatMenu by remember { mutableStateOf(false) }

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
    val targetMin = targetMinText.toIntOrNull() ?: 0

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 320.dp, max = 460.dp)
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Daily Schedule",
            style = MaterialTheme.typography.titleLarge.copy(color = KenjiColors.Primary),
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )

        Crossfade(
            targetState = showForm,
            animationSpec = tween(durationMillis = 180),
            label = "schedule_editor_crossfade",
        ) { isForm ->
            if (isForm) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    KenjiTonalField(
                        value = title,
                        onValueChange = { title = it },
                        label = "Block Title",
                        placeholder = "e.g. Evening Physics Drill",
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        KenjiTonalField(
                            value = startTimeIst,
                            onValueChange = { startTimeIst = it.take(5) },
                            label = "Start Time",
                            placeholder = "07:00",
                            modifier = Modifier.weight(1f),
                        )
                        KenjiTonalField(
                            value = targetMinText,
                            onValueChange = { v -> targetMinText = v.filter(Char::isDigit).take(3) },
                            label = "Minutes",
                            placeholder = "30",
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                            modifier = Modifier.weight(1f),
                        )
                    }
                    if (!timeValid) {
                        Text(
                            text = "Enter valid time (HH:mm)",
                            style = MaterialTheme.typography.labelSmall.copy(color = KenjiColors.Terracotta),
                        )
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        KenjiDropdown(
                            expanded = showCatMenu,
                            onExpandedChange = {
                                showCatMenu = it
                                if (it) showRepeatMenu = false
                            },
                            options = listOf(Pillar.CBSE, Pillar.LANGUAGE, Pillar.OTHER),
                            selected = pillar,
                            label = {
                                when (it) {
                                    Pillar.CBSE -> "Study"
                                    Pillar.LANGUAGE -> "Language"
                                    else -> "Others"
                                }
                            },
                            onSelect = { next ->
                                pillar = next
                                defaultKind = when (next) {
                                    Pillar.CBSE -> SessionKind.SOLVE_PEN
                                    Pillar.LANGUAGE -> SessionKind.IMMERSION
                                    else -> SessionKind.OTHER
                                }
                            },
                            modifier = Modifier.weight(1f),
                        )
                        KenjiDropdown(
                            expanded = showRepeatMenu,
                            onExpandedChange = {
                                showRepeatMenu = it
                                if (it) showCatMenu = false
                            },
                            options = listOf("ALL", "WEEKDAY", "WEEKEND"),
                            selected = daysMask,
                            label = {
                                when (it) {
                                    "WEEKDAY" -> "Weekdays"
                                    "WEEKEND" -> "Weekends"
                                    else -> "Every day"
                                }
                            },
                            onSelect = { daysMask = it },
                            modifier = Modifier.weight(1f),
                        )
                    }

                    val currentEditId = editingId
                    if (currentEditId != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .background(KenjiColors.TerracottaSurface)
                                .border(1.dp, KenjiColors.TerracottaRim, RoundedCornerShape(24.dp))
                                .liquidPress {
                                    onDeleteBlock(currentEditId)
                                    showForm = false
                                }
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            Icon(
                                Lucide.Trash2,
                                contentDescription = "Delete",
                                tint = KenjiColors.Terracotta,
                                modifier = Modifier.size(15.dp),
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Delete Block",
                                style = MaterialTheme.typography.labelMedium.copy(color = KenjiColors.Terracotta),
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        KenjiCapsuleButton(
                            text = "Cancel",
                            onClick = { showForm = false },
                            isPrimary = false,
                            modifier = Modifier.weight(1f),
                        )
                        KenjiCapsuleButton(
                            text = if (editingId == null) "Add Block" else "Save Block",
                            onClick = {
                                val parsed = IstDate.parseStrictIstTime(startTimeIst) ?: return@KenjiCapsuleButton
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
                                showForm = false
                            },
                            enabled = title.isNotBlank() && targetMin > 0 && timeValid,
                            containerColor = KenjiColors.Sage,
                            contentColor = KenjiColors.OnPrimary,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    KenjiInsetGroup(cornerRadius = 16.dp) {
                        if (localBlocks.isEmpty()) {
                            Text(
                                text = "No schedule blocks yet. Tap + Add Block to create one.",
                                style = MaterialTheme.typography.bodyMedium.copy(color = KenjiColors.Secondary),
                                textAlign = TextAlign.Center,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 20.dp),
                            )
                        }
                        localBlocks.forEachIndexed { idx, b ->
                            key(b.id) {
                                val isDragged = b.id == draggedId
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .zIndex(if (isDragged) 2f else 0f)
                                        .graphicsLayer {
                                            translationY = if (isDragged) dragOffsetY else 0f
                                            val s = if (isDragged) 1.02f else 1f
                                            scaleX = s
                                            scaleY = s
                                        }
                                        .onSizeChanged { if (it.height > 0) rowHeightPx = it.height }
                                        .combinedClickable(
                                            onClick = {
                                                editingId = b.id
                                                title = b.title
                                                startTimeIst = b.startTimeIst
                                                targetMinText = b.targetMin.toString()
                                                pillar = runCatching { Pillar.valueOf(b.pillar) }.getOrDefault(Pillar.CBSE)
                                                defaultKind = runCatching { SessionKind.valueOf(b.defaultKind) }.getOrDefault(SessionKind.SOLVE_PEN)
                                                daysMask = b.daysMask
                                                showForm = true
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
                                                showForm = true
                                            },
                                        )
                                        .padding(horizontal = 10.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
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
                                    Spacer(modifier = Modifier.width(8.dp))
                                    KenjiSwitch(
                                        checked = b.isEnabled,
                                        onCheckedChange = { onToggleBlock(b.id, it) },
                                    )
                                }
                                if (idx < localBlocks.lastIndex) {
                                    KenjiHairlineDivider()
                                }
                            }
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
                            text = "+ Add Block",
                            onClick = {
                                editingId = null
                                title = ""
                                startTimeIst = "14:00"
                                targetMinText = "30"
                                pillar = Pillar.CBSE
                                defaultKind = SessionKind.SOLVE_PEN
                                daysMask = "ALL"
                                showForm = true
                            },
                            containerColor = KenjiColors.SageSurface,
                            contentColor = KenjiColors.Sage,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
    }
}

@Composable
private fun MorphingNoteAndTimeRow(
    noteText: String,
    onNoteChange: (String) -> Unit,
    logSource: LogSource,
    customTimeIst: String,
    onCustomTimeChange: (String) -> Unit,
    showNoteField: Boolean = true,
) {
    val showTime = logSource == LogSource.CUSTOM_TIME
    val isInvalid = showTime && !IstDate.isValidHhMm(customTimeIst)

    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(68.dp),
            horizontalArrangement = Arrangement.spacedBy(if (showTime && showNoteField) 10.dp else 0.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (showNoteField) {
                KenjiTonalField(
                    value = noteText,
                    onValueChange = onNoteChange,
                    label = "Note (Optional)",
                    placeholder = "Chapter, topic, or context...",
                    modifier = Modifier.weight(1f),
                )
            }
            AnimatedVisibility(
                visible = showTime,
                enter = fadeIn(tween(150)) + expandHorizontally(
                    animationSpec = spring(dampingRatio = 0.88f, stiffness = 224f),
                ),
                exit = fadeOut(tween(120)) + shrinkHorizontally(
                    animationSpec = spring(dampingRatio = 0.88f, stiffness = 224f),
                ),
            ) {
                KenjiTonalField(
                    value = customTimeIst,
                    onValueChange = { onCustomTimeChange(it.take(5)) },
                    label = "Time",
                    placeholder = "07:00",
                    modifier = if (showNoteField) Modifier.width(112.dp) else Modifier.fillMaxWidth(),
                )
            }
        }
        Box(modifier = Modifier.height(16.dp)) {
            Text(
                text = "Invalid HH:mm",
                style = MaterialTheme.typography.labelSmall.copy(color = KenjiColors.Terracotta),
                modifier = Modifier.alpha(if (isInvalid) 1f else 0f),
            )
        }
    }
}

@Composable
private fun LogTimingSelector(
    logSource: LogSource,
    onSelectLogSource: (LogSource) -> Unit,
) {
    KenjiSegmentedControl(
        options = listOf(LogSource.LOG_NOW, LogSource.CUSTOM_TIME),
        selected = logSource,
        label = { if (it == LogSource.LOG_NOW) "Log Now" else "Custom Time" },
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

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Text(
            text = "Log Session",
            style = MaterialTheme.typography.titleLarge.copy(color = KenjiColors.Primary),
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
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

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (pillar == Pillar.CBSE) {
                val selectedSubjectOpt = CBSE_SUBJECT_OPTIONS.firstOrNull { it.id == selectedSubject }
                    ?: CBSE_SUBJECT_OPTIONS.first()
                KenjiDropdown(
                    expanded = showSubjectMenu,
                    onExpandedChange = {
                        showSubjectMenu = it
                        if (it) showActivityMenu = false
                    },
                    options = CBSE_SUBJECT_OPTIONS,
                    selected = selectedSubjectOpt,
                    label = { it.label },
                    onSelect = { selectedSubject = it.id },
                    modifier = Modifier.weight(1f),
                )
            }

            KenjiDropdown(
                expanded = showActivityMenu,
                onExpandedChange = {
                    showActivityMenu = it
                    if (it) showSubjectMenu = false
                },
                options = activityOptions,
                selected = currentActivity,
                label = { it.label },
                onSelect = { opt ->
                    when (pillar) {
                        Pillar.CBSE -> selectedCbseKey = opt.key
                        Pillar.LANGUAGE -> selectedLangKey = opt.key
                        else -> selectedOtherKey = opt.key
                    }
                },
                modifier = Modifier.weight(1f),
            )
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
            )
        }

        // Duration Slider (5m..180m in 5m increments)
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "DURATION",
                    style = MaterialTheme.typography.labelSmall.copy(color = KenjiColors.Muted),
                )
                Text(
                    text = "${durationMin}m",
                    style = KenjiTabular.copy(
                        fontSize = 22.sp,
                        lineHeight = 26.sp,
                        fontWeight = FontWeight.Bold,
                        color = KenjiColors.Primary,
                    ),
                )
            }
            Slider(
                value = durationMin.toFloat(),
                onValueChange = { raw ->
                    durationMin = ((raw / 5f).roundToInt() * 5).coerceIn(5, 180)
                },
                valueRange = 5f..180f,
                steps = 34,
                colors = SliderDefaults.colors(
                    thumbColor = KenjiColors.Sage,
                    activeTrackColor = KenjiColors.Sage,
                    inactiveTrackColor = KenjiColors.SurfaceInset,
                    activeTickColor = Color.Transparent,
                    inactiveTickColor = Color.Transparent,
                ),
            )
        }

        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            KenjiSegmentedControl(
                options = MODE_TAG_OPTIONS,
                selected = selectedModeTag,
                label = { it.name.lowercase().replaceFirstChar { c -> c.uppercase() } },
                onSelect = { selectedModeTag = it },
                accentColor = { if (it == DayMode.CRUNCH) KenjiColors.Terracotta else KenjiColors.Primary },
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                text = modeHelperCaption(selectedModeTag),
                style = MaterialTheme.typography.labelSmall.copy(color = KenjiColors.Secondary),
            )
        }

        LogTimingSelector(
            logSource = logSource,
            onSelectLogSource = { logSource = it },
        )

        MorphingNoteAndTimeRow(
            noteText = noteText,
            onNoteChange = { noteText = it },
            logSource = logSource,
            customTimeIst = customTimeIst,
            onCustomTimeChange = { customTimeIst = it },
        )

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
                text = "Save ${durationMin}m",
                onClick = {
                    val resolvedKind = currentActivity.kind
                    val resolvedCustom = when {
                        resolvedKind == SessionKind.CUSTOM -> customLabel.trim().ifBlank { null }
                        pillar == Pillar.OTHER -> currentActivity.label
                        else -> null
                    }
                    if (logSource == LogSource.CUSTOM_TIME) {
                        val (overrideMs, oddVariance) = IstDate.epochMsAtIstCustomTime(state.todayIst, customTimeIst)
                            ?: return@KenjiCapsuleButton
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
                enabled = canSave,
                containerColor = KenjiColors.Sage,
                contentColor = KenjiColors.OnPrimary,
                modifier = Modifier.weight(1f),
            )
        }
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

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = KenjiMotion.expressiveSpring)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = "Confirm Anki",
                style = MaterialTheme.typography.titleLarge.copy(color = KenjiColors.Primary),
                textAlign = TextAlign.Center,
            )
            val dueSubtitle = if (state.ankiLiveSummary.totalDueCount > 0) {
                "${state.ankiLiveSummary.totalDueCount} due · ${state.ankiLiveSummary.totalNewCount} new"
            } else {
                "0 due · Done"
            }
            Text(
                text = dueSubtitle,
                style = KenjiTabularCounter.copy(
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = KenjiColors.Secondary,
                ),
                textAlign = TextAlign.Center,
            )
        }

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
                text = "Confirm",
                onClick = {
                    onSave(
                        selectedRawDeck,
                        durationMin.toIntOrNull() ?: 0,
                        newCards.toIntOrNull() ?: 0,
                        reviews.toIntOrNull() ?: 0,
                    )
                },
                enabled = canConfirmAnki,
                containerColor = KenjiColors.Sage,
                contentColor = KenjiColors.OnPrimary,
                modifier = Modifier.weight(1f),
            )
        }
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
    val creditedMin = adaptiveBacklog.totalCreditedSec / 60

    var selectedModeTag by remember { mutableStateOf(DayMode.NORMAL) }
    var logSource by remember { mutableStateOf(LogSource.LOG_NOW) }
    val pagerState = rememberPagerState(pageCount = { waitingBlocks.size.coerceAtLeast(1) })
    val scope = androidx.compose.runtime.rememberCoroutineScope()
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
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Waiting",
                style = MaterialTheme.typography.titleLarge.copy(color = KenjiColors.Primary),
            )
            if (waitingBlocks.isNotEmpty()) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    IconButton(
                        onClick = {
                            if (pagerState.currentPage > 0) {
                                scope.launch { pagerState.animateScrollToPage(pagerState.currentPage - 1) }
                            }
                        },
                        enabled = pagerState.currentPage > 0,
                        modifier = Modifier.size(44.dp),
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
                    )
                    IconButton(
                        onClick = {
                            if (pagerState.currentPage < waitingBlocks.lastIndex) {
                                scope.launch { pagerState.animateScrollToPage(pagerState.currentPage + 1) }
                            }
                        },
                        enabled = pagerState.currentPage < waitingBlocks.lastIndex,
                        modifier = Modifier.size(44.dp),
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

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(KenjiColors.SurfaceInset)
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Net Backlog: ${netMin}m",
                style = KenjiTabularCounter.copy(color = KenjiColors.Primary),
            )
            if (creditedMin > 0) {
                Text(
                    text = "−${creditedMin}m credited",
                    style = MaterialTheme.typography.labelSmall.copy(color = KenjiColors.Sage),
                    maxLines = 1,
                )
            }
        }

        if (waitingBlocks.isEmpty()) {
            Text(
                text = "All earlier blocks are handled.",
                style = MaterialTheme.typography.bodyMedium.copy(color = KenjiColors.Secondary),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            HorizontalPager(
                state = pagerState,
                modifier = Modifier.fillMaxWidth(),
            ) { pageIdx ->
                val block = waitingBlocks.getOrNull(pageIdx) ?: return@HorizontalPager
                val remainingMin = ((block.targetSec - block.loggedSec).coerceAtLeast(60) / 60).coerceAtLeast(1)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(KenjiColors.SurfaceInset)
                        .border(1.dp, KenjiColors.HairlineSubtle, RoundedCornerShape(16.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = if (block.startTimeIst.isNotBlank()) "${block.startTimeIst} · ${block.title}" else block.title,
                        style = MaterialTheme.typography.titleMedium.copy(color = KenjiColors.Primary),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${remainingMin}m remaining",
                        style = KenjiTabularCounter.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Normal,
                            color = KenjiColors.Secondary,
                        ),
                    )
                }
            }

            LogTimingSelector(
                logSource = logSource,
                onSelectLogSource = { logSource = it },
            )

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(88.dp),
                contentAlignment = Alignment.Center,
            ) {
                Crossfade(
                    targetState = logSource,
                    animationSpec = tween(durationMillis = 160),
                    label = "waiting_time_crossfade",
                ) { source ->
                    if (source == LogSource.CUSTOM_TIME) {
                        MorphingNoteAndTimeRow(
                            noteText = "",
                            onNoteChange = {},
                            logSource = LogSource.CUSTOM_TIME,
                            customTimeIst = customTimeIst,
                            onCustomTimeChange = { customTimeIst = it },
                            showNoteField = false,
                        )
                    } else {
                        Text(
                            text = "Logs at the current time",
                            style = MaterialTheme.typography.bodySmall.copy(color = KenjiColors.Muted),
                            textAlign = TextAlign.Center,
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                KenjiSegmentedControl(
                    options = MODE_TAG_OPTIONS,
                    selected = selectedModeTag,
                    label = { it.name.lowercase().replaceFirstChar { c -> c.uppercase() } },
                    onSelect = { selectedModeTag = it },
                    accentColor = { if (it == DayMode.CRUNCH) KenjiColors.Terracotta else KenjiColors.Primary },
                    modifier = Modifier.fillMaxWidth(),
                )
                Text(
                    text = modeHelperCaption(selectedModeTag),
                    style = MaterialTheme.typography.labelSmall.copy(color = KenjiColors.Secondary),
                )
            }

            val activeBlock = currentBlock
            val activeRemainingMin = if (activeBlock != null) {
                ((activeBlock.targetSec - activeBlock.loggedSec).coerceAtLeast(60) / 60).coerceAtLeast(1)
            } else {
                0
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
                    text = "Log ${activeRemainingMin}m",
                    onClick = {
                        val b = activeBlock ?: return@KenjiCapsuleButton
                        if (logSource == LogSource.CUSTOM_TIME) {
                            val (overrideMs, oddVariance) = IstDate.epochMsAtIstCustomTime(todayIst, customTimeIst)
                                ?: return@KenjiCapsuleButton
                            onLogBlock(b, selectedModeTag, overrideMs, LogSource.CUSTOM_TIME, oddVariance)
                        } else {
                            onLogBlock(b, selectedModeTag, null, LogSource.LOG_NOW, 0)
                        }
                    },
                    enabled = activeBlock != null && rowTimeValid,
                    containerColor = KenjiColors.Sage,
                    contentColor = KenjiColors.OnPrimary,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        if (waitingBlocks.isEmpty()) {
            KenjiCapsuleButton(
                text = "Close",
                onClick = onDismiss,
                isPrimary = false,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
    }
}

@Composable
private fun TodayLoggedTimelineSheetContent(
    sessions: List<StudySessionEntity>,
    ankiSnapshots: List<com.kenji.app.data.local.entity.AnkiDailySnapshotEntity>,
    onDeleteSession: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    val timeFormatter = remember { DateTimeFormatter.ofPattern("HH:mm", Locale.ENGLISH) }
    val sorted = remember(sessions) {
        sessions.filter { it.deletedAtMs == null }.sortedByDescending { it.loggedAtMs }
    }
    val activeAnkiSnapshots = remember(ankiSnapshots) {
        ankiSnapshots.filter { it.durationSec > 0 || it.reviewCount > 0 || it.newCount > 0 }
    }
    val hasAny = sorted.isNotEmpty() || activeAnkiSnapshots.isNotEmpty()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Logged Today",
            style = MaterialTheme.typography.titleLarge.copy(color = KenjiColors.Primary),
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )

        if (!hasAny) {
            Text(
                text = "No sessions logged yet today.",
                style = MaterialTheme.typography.bodyMedium.copy(color = KenjiColors.Secondary),
                textAlign = TextAlign.Center,
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
            KenjiInsetGroup(cornerRadius = 16.dp) {
                activeAnkiSnapshots.forEachIndexed { idx, snap ->
                    val displayDeck = AnkiDeckMapper.toDisplayName(snap.deckName)
                    val ankiMin = (snap.durationSec / 60).coerceAtLeast(if (snap.reviewCount > 0) 1 else 0)
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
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
                    if (idx < activeAnkiSnapshots.lastIndex || sorted.isNotEmpty()) KenjiHairlineDivider()
                }
                sorted.forEachIndexed { idx, s ->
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
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 52.dp)
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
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
                            modifier = Modifier.size(44.dp),
                        ) {
                            Icon(
                                imageVector = Lucide.Trash2,
                                contentDescription = "Delete",
                                tint = KenjiColors.Terracotta,
                                modifier = Modifier.size(15.dp),
                            )
                        }
                    }
                    if (idx < sorted.lastIndex) KenjiHairlineDivider()
                }
            }
        }

        KenjiCapsuleButton(
            text = "Close",
            onClick = onDismiss,
            isPrimary = false,
            modifier = Modifier.fillMaxWidth(),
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

    Text(
        text = KenjiFormatters.formatChronometer(elapsedSec),
        style = KenjiTabular.copy(
            fontSize = 28.sp,
            lineHeight = 32.sp,
            color = KenjiColors.Primary,
            fontWeight = FontWeight.Bold,
        ),
    )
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

    val haloTransition = rememberInfiniteTransition(label = "timer_halo")
    val haloAlpha by haloTransition.animateFloat(
        initialValue = 0.06f,
        targetValue = 0.18f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse,
        ),
        label = "timer_halo_alpha",
    )

    val arcColor = KenjiColors.Sage
    val trackColor = KenjiColors.SurfaceInset
    val majorTickColor = KenjiColors.HairlineTop
    val minorTickColor = KenjiColors.Muted

    Box(
        modifier = Modifier
            .size(192.dp)
            .drawWithCache {
                val strokeWidth = 6.dp.toPx()
                val inset = strokeWidth / 2f + 12.dp.toPx()
                val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                val arcTopLeft = Offset(inset, inset)
                val trackStroke = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                val arcStroke = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                val haloStroke = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
                val tickStrokeWidth = 1.5.dp.toPx()
                val center = Offset(size.width / 2f, size.height / 2f)
                val outerR = size.minDimension / 2f - 3.dp.toPx()
                val majorInnerR = outerR - 8.dp.toPx()
                val minorInnerR = outerR - 5.dp.toPx()

                val ticks = List(12) { idx ->
                    val angleRad = Math.toRadians((idx * 30 - 90).toDouble())
                    val cosA = cos(angleRad).toFloat()
                    val sinA = sin(angleRad).toFloat()
                    val isMajor = idx % 3 == 0
                    val innerR = if (isMajor) majorInnerR else minorInnerR
                    Triple(
                        Offset(center.x + innerR * cosA, center.y + innerR * sinA),
                        Offset(center.x + outerR * cosA, center.y + outerR * sinA),
                        isMajor,
                    )
                }

                onDrawBehind {
                    if (startedAtMs != null) {
                        drawArc(
                            color = arcColor.copy(alpha = haloAlpha),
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
                    ticks.forEach { (start, end, isMajor) ->
                        drawLine(
                            color = if (isMajor) majorTickColor else minorTickColor,
                            start = start,
                            end = end,
                            strokeWidth = tickStrokeWidth,
                            cap = StrokeCap.Round,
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
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        TimerDialReadout(startedAtMs = startedAtMs)
    }
}

@Composable
private fun TimerSheetContent(
    state: TodayUiState,
    initialPillarHint: String? = null,
    onStart: (SessionKind, String?, String?, String, String) -> Unit,
    onFinishAndSave: () -> Unit,
    onDiscard: () -> Unit,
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
            .animateContentSize(animationSpec = KenjiMotion.expressiveSpring)
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "Study Timer",
            style = MaterialTheme.typography.titleLarge.copy(color = KenjiColors.Primary),
        )

        StudyTimerDial(
            startedAtMs = state.timerStartedAtMs,
            cycleSec = selectedTab.cycleSec,
        )

        if (!state.timerRunning) {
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
                label = "Focus Note",
                placeholder = "What are you focusing on?",
            )

            KenjiCapsuleButton(
                text = "Start Timer",
                onClick = {
                    val subjectId = if (selectedTab == TimerTab.STUDY) {
                        state.nextAttackChapter?.subjectId ?: "041"
                    } else {
                        null
                    }
                    val label = "${selectedTab.label} ${selectedTab.kind.name}"
                    onStart(selectedTab.kind, subjectId, null, label, focusNote)
                },
                containerColor = KenjiColors.Sage,
                contentColor = KenjiColors.OnPrimary,
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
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
            ) {
                KenjiCapsuleButton(
                    text = "Discard",
                    onClick = onDiscard,
                    isPrimary = false,
                    modifier = Modifier.weight(1f),
                )
                KenjiCapsuleButton(
                    text = "Stop & Log",
                    onClick = onFinishAndSave,
                    containerColor = KenjiColors.Sage,
                    contentColor = KenjiColors.OnPrimary,
                    modifier = Modifier.weight(1f),
                )
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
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
