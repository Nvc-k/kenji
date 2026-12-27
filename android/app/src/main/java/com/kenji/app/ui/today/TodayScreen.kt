package com.kenji.app.ui.today

import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.Crossfade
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
import kotlin.math.roundToInt
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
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
import com.composables.icons.lucide.Calendar
import com.composables.icons.lucide.CalendarClock
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.ChevronDown
import com.composables.icons.lucide.ChevronLeft
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Clock
import com.composables.icons.lucide.Flame
import com.composables.icons.lucide.GripVertical
import com.composables.icons.lucide.History
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Minus
import com.composables.icons.lucide.Play
import com.composables.icons.lucide.Plus
import com.composables.icons.lucide.Shield
import com.composables.icons.lucide.Snowflake
import com.composables.icons.lucide.Square
import com.composables.icons.lucide.Trash2
import com.composables.icons.lucide.X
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
    var showScheduleSheet by remember { mutableStateOf(false) }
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
        ) {
            StreakSheetContent(
                todayIst = state.todayIst,
                evaluation = state.streakEvaluation,
                onStartTodayStone = {
                    showStreakSheet = false
                    showTimerSheet = true
                },
                onDismiss = { showStreakSheet = false },
            )
        }

        KenjiSheetOverlay(
            visible = showScheduleSheet,
            onDismiss = { showScheduleSheet = false },
        ) {
            ScheduleEditorSheetContent(
                blocks = state.scheduleBlocks,
                waitingCount = state.adaptiveBacklog.remainingWaitingBlocks.size,
                onOpenWaiting = {
                    showScheduleSheet = false
                    showBacklogSheet = true
                },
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
                onOpenTimer = {
                    showQuickLogSheet = false
                    showTimerSheet = true
                },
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
                onOpenTimeline = {
                    showTimerSheet = false
                    initialTimerPillar = null
                    showTimelineSheet = true
                },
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
        ) {
            BacklogMakeupSheetContent(
                todayIst = state.todayIst,
                adaptiveBacklog = state.adaptiveBacklog,
                onOpenSchedule = {
                    showBacklogSheet = false
                    showScheduleSheet = true
                },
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
            .verticalScroll(rememberScrollState())
            .padding(
                start = 16.dp,
                end = 16.dp,
                top = contentPadding.calculateTopPadding() + 8.dp,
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

        Spacer(modifier = Modifier.height(14.dp))

        // 2. Hero Card (NOW Block) + Schedule Pill
        TimeAwareHeroCard(
            state = state,
            onOpenAnkiSheet = onOpenAnkiSheet,
            onOpenTimerSheet = onOpenTimerSheet,
            onOpenScheduleSheet = onOpenScheduleSheet,
            onConfirmBlock = onConfirmBlock,
            onStopAndSaveTimer = onStopAndSaveTimer,
        )

        Spacer(modifier = Modifier.height(14.dp))

        // 3. THEN + Asymmetric 2-Column Bento Grid
        Text(
            text = "⋮ THEN",
            style = MaterialTheme.typography.labelSmall.copy(
                color = KenjiColors.Muted,
                letterSpacing = 1.sp,
            ),
            modifier = Modifier.padding(start = 4.dp, bottom = 6.dp),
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

        Spacer(modifier = Modifier.height(10.dp))

        // 4. Waiting (N) · Net Xm Bar
        WaitingBacklogBar(
            state = state,
            onOpenBacklogSheet = onOpenBacklogSheet,
        )

        Spacer(modifier = Modifier.height(10.dp))

        // 5. Bottom Action Row (+ Log Session + Timer)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .weight(1.5f)
                    .height(52.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(KenjiColors.SageSurface)
                    .border(1.dp, KenjiColors.SageRim, RoundedCornerShape(26.dp))
                    .liquidPress(onClick = onOpenQuickLog)
                    .padding(horizontal = 18.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = Lucide.Plus,
                    contentDescription = null,
                    tint = KenjiColors.Primary,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Log Session",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 15.sp,
                        color = KenjiColors.Primary,
                        fontWeight = FontWeight.Medium,
                    ),
                    maxLines = 1,
                )
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(KenjiColors.SurfaceCard)
                    .border(1.dp, KenjiColors.HairlineSubtle, RoundedCornerShape(26.dp))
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

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .opaqueGlassCard(cornerRadius = 22.dp)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Top row: ● NOW · 21:30 + Schedule Pill
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(KenjiColors.Sage, CircleShape),
                )
                Text(
                    text = "NOW · $timeLabel",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = KenjiColors.Secondary,
                        letterSpacing = 0.9.sp,
                    ),
                )
            }
            Row(
                modifier = Modifier
                    .heightIn(min = 36.dp)
                    .clip(CircleShape)
                    .background(KenjiColors.SurfaceElevated)
                    .border(1.dp, KenjiColors.HairlineTop, CircleShape)
                    .liquidPress(onClick = onOpenScheduleSheet)
                    .padding(horizontal = 12.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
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
                )
            }
        }

        // Main Hero Split: Left (Title + Huge Stat + Subtitle) | Right (Stacked Cards or Segmented Ring)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = block.title,
                    fontFamily = KenjiSerif,
                    fontSize = 26.sp,
                    lineHeight = 30.sp,
                    fontWeight = FontWeight.Medium,
                    color = KenjiColors.Primary,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )

                Spacer(modifier = Modifier.height(10.dp))

                if (isAnki) {
                    val due = state.ankiLiveSummary.totalDueCount
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "$due",
                            style = KenjiTabular.copy(
                                fontSize = 46.sp,
                                lineHeight = 48.sp,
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
                                color = KenjiColors.Primary,
                            ),
                            modifier = Modifier.padding(bottom = 7.dp),
                            maxLines = 1,
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    val newCards = if (state.forceZeroNewCards) 0 else state.ankiLiveSummary.totalNewCount
                    Text(
                        text = "$langLabel · $newCards new cards",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 13.sp,
                            color = if (state.forceZeroNewCards) KenjiColors.Terracotta else KenjiColors.Secondary,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                } else {
                    val loggedMin = block.loggedSec / 60
                    Row(
                        verticalAlignment = Alignment.Bottom,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "${loggedMin}m",
                            style = KenjiTabular.copy(
                                fontSize = 46.sp,
                                lineHeight = 48.sp,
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
                            modifier = Modifier.padding(bottom = 7.dp),
                            maxLines = 1,
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    val hasDeficit = block.pillar == Pillar.CBSE && state.totalSolveDeficitSec > 0
                    val subtitle = if (hasDeficit) {
                        "Need ${state.totalSolveDeficitSec / 60}m pen · 2:1"
                    } else if (block.pillar == Pillar.CBSE) {
                        "Pen > Screen · 2:1"
                    } else {
                        "Target ${targetMin}m"
                    }
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium.copy(
                            fontSize = 13.sp,
                            color = if (hasDeficit) KenjiColors.Terracotta else KenjiColors.Secondary,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Box(
                modifier = Modifier.padding(start = 12.dp),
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
                        centerTitle = "${(progress * 100).roundToInt()}%",
                        centerSubtitle = "done",
                        size = 100.dp,
                        titleFontSize = 20.sp,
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

        // Bottom CTA row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (isAnki) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(KenjiColors.SurfaceElevated)
                        .border(1.dp, KenjiColors.HairlineTop, RoundedCornerShape(18.dp))
                        .liquidPress {
                            val launchIntent: Intent? = context.packageManager
                                .getLaunchIntentForPackage(AnkiContentProviderReader.ANKI_PACKAGE)
                            if (launchIntent != null) {
                                context.startActivity(launchIntent)
                            } else {
                                onOpenAnkiSheet()
                            }
                        }
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = "Open Anki",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = KenjiColors.Primary,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        maxLines = 1,
                    )
                }
            } else {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(RoundedCornerShape(18.dp))
                        .background(KenjiColors.SurfaceElevated)
                        .border(1.dp, KenjiColors.HairlineTop, RoundedCornerShape(18.dp))
                        .liquidPress(onClick = onOpenTimerSheet)
                        .padding(horizontal = 14.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(
                        imageVector = Lucide.Play,
                        contentDescription = null,
                        tint = KenjiColors.Primary,
                        modifier = Modifier.size(14.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Start Timer",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = KenjiColors.Primary,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        maxLines = 1,
                    )
                }
            }

            val canTapConfirm = !block.isCompleted || isAnki
            Row(
                modifier = Modifier
                    .weight(1.4f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(if (block.isCompleted) KenjiColors.SageSurface else KenjiColors.Sage)
                    .then(
                        if (block.isCompleted) {
                            Modifier.border(1.dp, KenjiColors.SageRim, RoundedCornerShape(22.dp))
                        } else {
                            Modifier
                        },
                    )
                    .liquidPress(enabled = canTapConfirm) { onConfirmBlock(block) }
                    .padding(horizontal = 16.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = Lucide.Check,
                    contentDescription = null,
                    tint = if (block.isCompleted) KenjiColors.Sage else KenjiColors.OnPrimary,
                    modifier = Modifier.size(16.dp),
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
private fun StackedAnkiCardsGraphic(
    glyph: String,
    isCompleted: Boolean,
    modifier: Modifier = Modifier,
) {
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
                .clip(RoundedCornerShape(14.dp))
                .background(KenjiColors.SurfaceInset)
                .border(1.dp, KenjiColors.HairlineSubtle, RoundedCornerShape(14.dp)),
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
                .clip(RoundedCornerShape(14.dp))
                .background(KenjiColors.SurfaceElevated)
                .border(1.dp, KenjiColors.HairlineTop, RoundedCornerShape(14.dp)),
        )
        // Front Sage card
        Box(
            modifier = Modifier
                .size(width = 76.dp, height = 96.dp)
                .graphicsLayer {
                    translationX = 8.dp.toPx()
                    rotationZ = 4f
                }
                .clip(RoundedCornerShape(16.dp))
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
                    for (i in 0 until segments) {
                        val startAngle = -90f + gapDeg / 2f + i * (sweepPerSeg + gapDeg)
                        val color = if (i < filledCount) fillColor else trackColor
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
                .opaqueGlassCard(cornerRadius = 22.dp)
                .liquidPress(onClick = onTapOtherPillar)
                .padding(14.dp),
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
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center,
            ) {
                SegmentedProgressRing(
                    progress = oppositeProgress,
                    centerTitle = "${oppositeLoggedMin}m",
                    centerSubtitle = "of $oppositeTargetText",
                    size = 98.dp,
                    titleFontSize = 20.sp,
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
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f)
                    .heightIn(min = 86.dp)
                    .clip(RoundedCornerShape(22.dp))
                    .background(errorsBg)
                    .border(1.dp, errorsRim, RoundedCornerShape(22.dp))
                    .liquidPress(onClick = onJumpToErrors)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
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
                    .heightIn(min = 86.dp)
                    .opaqueGlassCard(cornerRadius = 22.dp)
                    .liquidPress(onClick = onOpenTimelineSheet)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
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
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = 12.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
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
private fun TodaySheetTopHeader(
    title: String,
    kicker: String? = null,
    kickerColor: Color = KenjiColors.Terracotta,
    actionIcon: ImageVector? = null,
    actionContentDescription: String? = null,
    onActionClick: (() -> Unit)? = null,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(
            modifier = Modifier.weight(1f),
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
        }
        if (actionIcon != null && onActionClick != null) {
            Spacer(modifier = Modifier.width(12.dp))
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .clip(CircleShape)
                    .background(KenjiColors.SurfaceElevated)
                    .border(1.dp, KenjiColors.HairlineTop, CircleShape)
                    .liquidPress(onClick = onActionClick),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = actionIcon,
                    contentDescription = actionContentDescription,
                    tint = KenjiColors.Primary,
                    modifier = Modifier.size(20.dp),
                )
            }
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
) {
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

        val bg = if (ctaEnabled) KenjiColors.Sage else KenjiColors.SurfaceCard
        val fg = if (ctaEnabled) KenjiColors.OnPrimary else KenjiColors.Muted
        Row(
            modifier = Modifier
                .weight(1f)
                .height(52.dp)
                .clip(RoundedCornerShape(26.dp))
                .background(bg)
                .liquidPress(enabled = ctaEnabled, onClick = onCtaClick)
                .padding(horizontal = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
        ) {
            if (ctaIcon != null) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(KenjiColors.OnPrimary.copy(alpha = if (ctaEnabled) 0.16f else 0.08f)),
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        imageVector = ctaIcon,
                        contentDescription = null,
                        tint = fg,
                        modifier = Modifier.size(12.dp),
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
            }
            Text(
                text = ctaText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = fg,
                    fontWeight = FontWeight.SemiBold,
                ),
            )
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

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(KenjiColors.SurfaceInset)
            .border(
                1.dp,
                if (isValid) KenjiColors.HairlineSubtle else KenjiColors.TerracottaRim,
                RoundedCornerShape(22.dp),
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
) {
    val haptics = LocalHapticFeedback.current
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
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
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(46.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(bgColor)
                        .border(if (isSelected) 1.5.dp else 1.dp, borderColor, RoundedCornerShape(14.dp))
                        .liquidPress {
                            if (!isSelected) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelect(mode)
                            }
                        },
                    contentAlignment = Alignment.Center,
                ) {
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
    onStartTodayStone: () -> Unit,
    onDismiss: () -> Unit,
) {
    var weekOffset by remember { mutableIntStateOf(0) }
    val weekDots = remember(todayIst, weekOffset, evaluation.dayStatesByIso) {
        TodaySchedulePlanner.weekDots(todayIst, weekOffset, evaluation.dayStatesByIso)
    }
    val rangeFormatter = remember { DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH) }
    val weekTitle = when (weekOffset) {
        0 -> "This week"
        1 -> "Next week"
        else -> "Week"
    }
    val weekRange = remember(weekDots) {
        if (weekDots.isEmpty()) "" else {
            val start = weekDots.first().date.toLocalDate().dayOfMonth
            val end = weekDots.last().date.toLocalDate().format(rangeFormatter)
            "$start to $end"
        }
    }
    val isCurrentZero = evaluation.streakDays == 0
    val todayDotState = evaluation.dayStatesByIso[todayIst.iso]
    val todayDone = todayDotState == StreakDayState.ACTIVE || todayDotState == StreakDayState.FROZEN

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        TodaySheetTopHeader(
            title = "Consistency",
            actionIcon = Lucide.Calendar,
            actionContentDescription = "Reset to this week",
            onActionClick = { weekOffset = 0 },
        )

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(IntrinsicSize.Min),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            val currentBg = if (isCurrentZero) KenjiColors.TerracottaSurface else KenjiColors.SageSurface
            val currentRim = if (isCurrentZero) KenjiColors.TerracottaRim else KenjiColors.SageRim
            val currentAccent = if (isCurrentZero) KenjiColors.Terracotta else KenjiColors.Sage
            val leftShape = RoundedCornerShape(
                topStart = 32.dp,
                topEnd = 22.dp,
                bottomStart = 28.dp,
                bottomEnd = 16.dp,
            )
            Column(
                modifier = Modifier
                    .weight(1.25f)
                    .fillMaxHeight()
                    .clip(leftShape)
                    .background(currentBg)
                    .border(1.dp, currentRim, leftShape)
                    .padding(horizontal = 20.dp, vertical = 16.dp),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "${evaluation.streakDays}d",
                    style = KenjiTabular.copy(
                        fontSize = 48.sp,
                        lineHeight = 52.sp,
                        fontWeight = FontWeight.Bold,
                        color = currentAccent,
                    ),
                    maxLines = 1,
                )
                Text(
                    text = "Current streak",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = currentAccent,
                        fontWeight = FontWeight.Medium,
                    ),
                )
            }

            val rightShape = RoundedCornerShape(
                topStart = 20.dp,
                topEnd = 32.dp,
                bottomStart = 18.dp,
                bottomEnd = 26.dp,
            )
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(rightShape)
                    .background(KenjiColors.SurfaceInset)
                    .border(1.dp, KenjiColors.HairlineSubtle, rightShape)
                    .padding(horizontal = 18.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.Center,
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    text = "${evaluation.longestStreakDays}d",
                    style = KenjiTabular.copy(
                        fontSize = 30.sp,
                        lineHeight = 34.sp,
                        fontWeight = FontWeight.Bold,
                        color = KenjiColors.Primary,
                    ),
                    maxLines = 1,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Longest",
                    style = MaterialTheme.typography.labelMedium.copy(color = KenjiColors.Secondary),
                )
            }
        }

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
            // Winding stepping-stone 7-day path (Mon -> Sun)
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
            val dotColor = KenjiColors.Sage.copy(alpha = 0.55f)
            BoxWithConstraints(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(276.dp)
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
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 10.dp.toPx()), 0f),
                        )
                        onDrawBehind {
                            drawPath(path = path, color = dotColor, style = stroke)
                        }
                    },
            ) {
                val boxW = maxWidth
                val boxH = maxHeight
                weekDots.take(7).forEachIndexed { idx, dot ->
                    val anchor = stoneAnchors[idx]
                    val local = dot.date.toLocalDate()
                    val isToday = dot.date.iso == todayIst.iso
                    val stoneSize = if (isToday) 80.dp else if (idx % 2 == 0) 64.dp else 56.dp
                    val bg = when (dot.state) {
                        StreakDayState.ACTIVE -> KenjiColors.SageSurface
                        StreakDayState.FROZEN -> KenjiColors.FrozenSurface
                        else -> KenjiColors.SurfaceCard
                    }
                    val borderColor = when {
                        isToday && dot.state == StreakDayState.ACTIVE -> KenjiColors.Sage
                        isToday -> KenjiColors.Terracotta
                        dot.state == StreakDayState.ACTIVE -> KenjiColors.SageRim
                        dot.state == StreakDayState.FROZEN -> KenjiColors.Frozen
                        else -> KenjiColors.HairlineTop
                    }
                    val borderW = if (isToday) 2.dp else 1.dp

                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    x = (boxW.toPx() * anchor.x - stoneSize.toPx() / 2f).roundToInt(),
                                    y = (boxH.toPx() * anchor.y - stoneSize.toPx() / 2f).roundToInt(),
                                )
                            }
                            .size(stoneSize)
                            .clip(CircleShape)
                            .background(bg)
                            .border(borderW, borderColor, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = local.dayOfMonth.toString(),
                                style = KenjiTabular.copy(
                                    fontSize = if (isToday) 21.sp else 17.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (dot.state == StreakDayState.UPCOMING && !isToday) KenjiColors.Secondary else KenjiColors.Primary,
                                ),
                            )
                            Text(
                                text = if (isToday) "Today" else local.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale.ENGLISH),
                                style = MaterialTheme.typography.labelSmall.copy(
                                    fontSize = 11.sp,
                                    letterSpacing = 0.sp,
                                    color = KenjiColors.Secondary,
                                ),
                            )
                        }
                    }
                }

                // Bottom-right week switcher matching mockup
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 8.dp, bottom = 12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Lucide.ChevronLeft,
                            contentDescription = "Previous week",
                            tint = if (weekOffset > -4) KenjiColors.Secondary else KenjiColors.Muted,
                            modifier = Modifier
                                .size(18.dp)
                                .clickable(enabled = weekOffset > -4) { weekOffset -= 1 },
                        )
                        Text(
                            text = weekTitle,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                color = KenjiColors.Primary,
                                fontWeight = FontWeight.Medium,
                            ),
                        )
                        Icon(
                            imageVector = Lucide.ChevronRight,
                            contentDescription = "Next week",
                            tint = if (weekOffset < 1) KenjiColors.Secondary else KenjiColors.Muted,
                            modifier = Modifier
                                .size(18.dp)
                                .clickable(enabled = weekOffset < 1) { weekOffset += 1 },
                        )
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
        }

        // Clean frozen status card (zero subtext)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(18.dp))
                .background(KenjiColors.FrozenSurface)
                .border(1.dp, KenjiColors.FrozenRim, RoundedCornerShape(18.dp))
                .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Icon(
                imageVector = Lucide.Snowflake,
                contentDescription = null,
                tint = KenjiColors.Frozen,
                modifier = Modifier.size(16.dp),
            )
            Text(
                text = "${evaluation.nextFreezeAllowance} freeze days",
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = KenjiColors.Primary,
                    fontWeight = FontWeight.SemiBold,
                ),
            )
        }

        TodaySheetFooter(
            ctaText = if (todayDone) "Done for today" else "Start today's stone",
            onDismiss = onDismiss,
            onCtaClick = if (todayDone) onDismiss else onStartTodayStone,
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

@Composable
private fun DailySchedule24hWheel(
    blocks: List<ScheduleBlockEntity>,
    modifier: Modifier = Modifier,
) {
    val enabledBlocks = remember(blocks) { blocks.filter { it.isEnabled } }
    val trackColor = KenjiColors.SurfaceInset
    val tickColor = KenjiColors.HairlineTop
    val ankiColor = KenjiColors.Terracotta
    val studyColor = KenjiColors.Sage
    val otherColor = KenjiColors.Primary

    Box(
        modifier = modifier.size(116.dp),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .size(88.dp)
                .drawWithCache {
                    val strokePx = 9.dp.toPx()
                    val pad = strokePx / 2f + 2.dp.toPx()
                    val arcSize = Size(size.width - pad * 2f, size.height - pad * 2f)
                    val arcTopLeft = Offset(pad, pad)
                    val stroke = Stroke(width = strokePx, cap = StrokeCap.Round)
                    val center = Offset(size.width / 2f, size.height / 2f)
                    val outerR = size.minDimension / 2f

                    val wedges = enabledBlocks.mapNotNull { b ->
                        val parsed = IstDate.parseStrictIstTime(b.startTimeIst) ?: return@mapNotNull null
                        val startMin = parsed.hour * 60 + parsed.minute
                        val startDeg = -90f + (startMin / 1440f) * 360f
                        val sweepDeg = ((b.targetMin.coerceAtLeast(10) / 1440f) * 360f).coerceAtLeast(6f)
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
                        for (h in 0 until 4) {
                            val angle = Math.toRadians((h * 90 - 90).toDouble())
                            val cosA = cos(angle).toFloat()
                            val sinA = sin(angle).toFloat()
                            drawLine(
                                color = tickColor,
                                start = Offset(center.x + (outerR - 6.dp.toPx()) * cosA, center.y + (outerR - 6.dp.toPx()) * sinA),
                                end = Offset(center.x + outerR * cosA, center.y + outerR * sinA),
                                strokeWidth = 1.5.dp.toPx(),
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
            text = "0",
            style = KenjiTabularCounter.copy(fontSize = 10.sp, color = KenjiColors.Muted),
            modifier = Modifier.align(Alignment.TopCenter),
        )
        Text(
            text = "6",
            style = KenjiTabularCounter.copy(fontSize = 10.sp, color = KenjiColors.Muted),
            modifier = Modifier.align(Alignment.CenterEnd),
        )
        Text(
            text = "12",
            style = KenjiTabularCounter.copy(fontSize = 10.sp, color = KenjiColors.Muted),
            modifier = Modifier.align(Alignment.BottomCenter),
        )
        Text(
            text = "18",
            style = KenjiTabularCounter.copy(fontSize = 10.sp, color = KenjiColors.Muted),
            modifier = Modifier.align(Alignment.CenterStart),
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ScheduleEditorSheetContent(
    blocks: List<ScheduleBlockEntity>,
    waitingCount: Int,
    onOpenWaiting: () -> Unit,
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
            .heightIn(min = 320.dp, max = 560.dp)
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        TodaySheetTopHeader(
            title = if (!showForm) "Daily schedule" else if (editingId == null) "Add block" else "Edit block",
            actionIcon = if (showForm) Lucide.X else Lucide.Plus,
            actionContentDescription = if (showForm) "Back to schedule" else "Add block",
            onActionClick = {
                if (showForm) {
                    showForm = false
                } else {
                    editingId = null
                    title = ""
                    startTimeIst = "14:00"
                    targetMinText = "30"
                    pillar = Pillar.CBSE
                    defaultKind = SessionKind.SOLVE_PEN
                    daysMask = "ALL"
                    showForm = true
                }
            },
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

                    TodaySheetFooter(
                        ctaText = if (editingId == null) "Add Block" else "Save Block",
                        onDismiss = { showForm = false },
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
                            showForm = false
                        },
                        ctaEnabled = title.isNotBlank() && targetMin > 0 && timeValid,
                    )
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Text(
                                text = "${localBlocks.size} blocks",
                                style = MaterialTheme.typography.bodyMedium.copy(color = KenjiColors.Secondary),
                            )
                            if (waitingCount > 0) {
                                Row(
                                    modifier = Modifier
                                        .clip(CircleShape)
                                        .background(KenjiColors.TerracottaSurface)
                                        .border(1.dp, KenjiColors.TerracottaRim, CircleShape)
                                        .liquidPress(onClick = onOpenWaiting)
                                        .padding(horizontal = 12.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                                ) {
                                    Text(
                                        text = "Waiting ($waitingCount)",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            color = KenjiColors.Terracotta,
                                            fontWeight = FontWeight.SemiBold,
                                        ),
                                    )
                                    Icon(
                                        imageVector = Lucide.ChevronRight,
                                        contentDescription = null,
                                        tint = KenjiColors.Terracotta,
                                        modifier = Modifier.size(14.dp),
                                    )
                                }
                            }
                        }

                        DailySchedule24hWheel(blocks = localBlocks)
                    }

                    KenjiInsetGroup(cornerRadius = 20.dp) {
                        if (localBlocks.isEmpty()) {
                            Text(
                                text = "No schedule blocks yet. Tap + to create one.",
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
                                val accentColor = when {
                                    b.defaultKind == SessionKind.ANKI.name -> KenjiColors.Terracotta
                                    b.pillar == Pillar.OTHER.name -> KenjiColors.Primary
                                    else -> KenjiColors.Sage
                                }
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
                                        .padding(horizontal = 10.dp, vertical = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(36.dp)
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
                                            modifier = Modifier.size(15.dp),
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

                    TodaySheetFooter(
                        ctaText = "Done",
                        onDismiss = onDismiss,
                        onCtaClick = onDismiss,
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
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
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    var triggerWidthPx by remember { mutableIntStateOf(0) }
    var triggerHeightPx by remember { mutableIntStateOf(0) }
    val gapPx = with(density) { 6.dp.roundToPx() }
    val dropdownWidthDp = with(density) { triggerWidthPx.coerceAtLeast(180).toDp() }

    Box(modifier = modifier) {
        Row(
            modifier = Modifier
                .onSizeChanged {
                    triggerWidthPx = it.width
                    triggerHeightPx = it.height
                }
                .clip(RoundedCornerShape(22.dp))
                .background(containerColor)
                .then(
                    if (borderColor != Color.Transparent) {
                        Modifier.border(1.dp, borderColor, RoundedCornerShape(22.dp))
                    } else {
                        Modifier
                    },
                )
                .liquidPress { onExpandedChange(!expanded) }
                .padding(horizontal = 18.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(1.dp)) {
                if (!kicker.isNullOrBlank()) {
                    Text(
                        text = kicker,
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 10.sp,
                            letterSpacing = 0.6.sp,
                            color = contentColor.copy(alpha = 0.72f),
                        ),
                        maxLines = 1,
                    )
                }
                Text(
                    text = label(selected),
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = contentColor,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Icon(
                imageVector = Lucide.ChevronDown,
                contentDescription = null,
                tint = contentColor,
                modifier = Modifier.size(16.dp),
            )
        }

        if (expanded) {
            Popup(
                alignment = Alignment.TopStart,
                offset = IntOffset(0, triggerHeightPx + gapPx),
                properties = PopupProperties(focusable = true),
                onDismissRequest = { onExpandedChange(false) },
            ) {
                Column(
                    modifier = Modifier
                        .width(dropdownWidthDp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(KenjiColors.SurfaceElevated)
                        .border(1.dp, KenjiColors.HairlineTop, RoundedCornerShape(16.dp)),
                ) {
                    options.forEachIndexed { idx, opt ->
                        val isSelected = opt == selected
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 44.dp)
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
                                    modifier = Modifier.size(14.dp),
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

@Composable
private fun StudyDurationTileGrid(
    durationMin: Int,
    onSelectMinutes: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val selectedTiles = (durationMin / 5).coerceIn(1, 24)
    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        for (row in 0 until 3) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                for (col in 0 until 8) {
                    val idx = row * 8 + col
                    val isActive = idx < selectedTiles
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(26.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isActive) KenjiColors.Sage else KenjiColors.SurfaceInset)
                            .border(
                                1.dp,
                                if (isActive) KenjiColors.Sage else KenjiColors.HairlineSubtle,
                                RoundedCornerShape(8.dp),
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
    onOpenTimer: () -> Unit,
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

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TodaySheetTopHeader(
            title = "Log session",
            actionIcon = Lucide.Clock,
            actionContentDescription = "Open Timer",
            onActionClick = onOpenTimer,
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

        when (pillar) {
            Pillar.CBSE -> {
                val selectedSubjectOpt = CBSE_SUBJECT_OPTIONS.firstOrNull { it.id == selectedSubject }
                    ?: CBSE_SUBJECT_OPTIONS.first()
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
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
                        kicker = "SUBJECT ${selectedSubjectOpt.id}",
                        containerColor = KenjiColors.Sage,
                        contentColor = KenjiColors.OnPrimary,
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
                            kicker = "METHOD",
                            containerColor = KenjiColors.TerracottaSurface,
                            contentColor = KenjiColors.Primary,
                            borderColor = KenjiColors.TerracottaRim,
                        )
                    }
                }
            }

            Pillar.LANGUAGE -> {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(136.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    StackedAnkiCardsGraphic(
                        glyph = if (isJp) "あ" else "한",
                        isCompleted = false,
                    )
                    Box(
                        modifier = Modifier
                            .align(Alignment.BottomEnd)
                            .padding(end = 12.dp, bottom = 4.dp),
                    ) {
                        PillPopupDropdown(
                            expanded = showActivityMenu,
                            onExpandedChange = { showActivityMenu = it },
                            options = activityOptions,
                            selected = currentActivity,
                            label = { it.label },
                            onSelect = { selectedLangKey = it.key },
                            containerColor = KenjiColors.SurfaceElevated,
                            contentColor = KenjiColors.Primary,
                            borderColor = KenjiColors.HairlineTop,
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
                    fontSize = 34.sp,
                    lineHeight = 36.sp,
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

        TodayDayModeRow(
            selected = selectedModeTag,
            onSelect = { selectedModeTag = it },
        )

        LogTimingSelector(
            logSource = logSource,
            onSelectLogSource = { logSource = it },
        )

        AnimatedVisibility(
            visible = logSource == LogSource.CUSTOM_TIME,
            enter = fadeIn(tween(150)) + expandVertically(animationSpec = KenjiMotion.SmoothSizeSpring),
            exit = fadeOut(tween(120)) + shrinkVertically(animationSpec = KenjiMotion.SmoothSizeSpring),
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
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        TodaySheetTopHeader(
            title = "Confirm Anki",
            kicker = dueKicker,
            kickerColor = if (state.ankiLiveSummary.totalDueCount > 0) KenjiColors.Terracotta else KenjiColors.Sage,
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
    onOpenSchedule: () -> Unit,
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
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        TodaySheetTopHeader(
            title = "Waiting",
            kicker = if (waitingBlocks.isEmpty()) "ALL CAUGHT UP" else "NET BACKLOG · ${netMin}M",
            kickerColor = if (waitingBlocks.isEmpty()) KenjiColors.Sage else KenjiColors.Terracotta,
            actionIcon = Lucide.Calendar,
            actionContentDescription = "Open Daily Schedule",
            onActionClick = onOpenSchedule,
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

            // Organic Waiting Card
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
                val cardShape = RoundedCornerShape(
                    topStart = 28.dp,
                    topEnd = 28.dp,
                    bottomStart = 32.dp,
                    bottomEnd = 22.dp,
                )
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(cardShape)
                        .background(KenjiColors.SurfaceCard)
                        .border(1.dp, KenjiColors.HairlineTop, cardShape)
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

            LogTimingSelector(
                logSource = logSource,
                onSelectLogSource = { logSource = it },
            )

            AnimatedVisibility(
                visible = logSource == LogSource.CUSTOM_TIME,
                enter = fadeIn(tween(150)) + expandVertically(animationSpec = KenjiMotion.SmoothSizeSpring),
                exit = fadeOut(tween(120)) + shrinkVertically(animationSpec = KenjiMotion.SmoothSizeSpring),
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

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        TodaySheetTopHeader(
            title = "Logged today",
            kicker = "${totalLoggedMin}M LOGGED",
            kickerColor = KenjiColors.Sage,
            actionIcon = Lucide.Plus,
            actionContentDescription = "Log session",
            onActionClick = onOpenQuickLog,
        )

        KenjiSegmentedControl(
            options = TimelineFilterTab.entries,
            selected = selectedFilter,
            label = { it.label },
            onSelect = { selectedFilter = it },
            modifier = Modifier.fillMaxWidth(),
        )

        AnimatedContent(
            targetState = selectedFilter,
            transitionSpec = { fadeIn(tween(150)).togetherWith(fadeOut(tween(120))) },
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
                Text(
                    text = "No sessions logged in ${filter.label.lowercase(Locale.ENGLISH)}.",
                    style = MaterialTheme.typography.bodyMedium.copy(color = KenjiColors.Secondary),
                    textAlign = TextAlign.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 20.dp),
                )
            } else {
                KenjiInsetGroup(cornerRadius = 18.dp) {
                    filteredAnki.forEachIndexed { idx, snap ->
                        val displayDeck = AnkiDeckMapper.toDisplayName(snap.deckName)
                        val ankiMin = (snap.durationSec / 60).coerceAtLeast(if (snap.reviewCount > 0) 1 else 0)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 56.dp)
                                .padding(horizontal = 14.dp, vertical = 10.dp),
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
                        if (idx < filteredAnki.lastIndex || filteredSessions.isNotEmpty()) KenjiHairlineDivider()
                    }
                    filteredSessions.forEachIndexed { idx, s ->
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
                                .heightIn(min = 56.dp)
                                .padding(horizontal = 14.dp, vertical = 10.dp),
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
                        if (idx < filteredSessions.lastIndex) KenjiHairlineDivider()
                    }
                }
            }
        }

        TodaySheetFooter(
            ctaText = "Done",
            onDismiss = onDismiss,
            onCtaClick = onDismiss,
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
                color = KenjiColors.Primary,
                fontWeight = FontWeight.Bold,
            ),
        )
        Text(
            text = "HR · MIN · SEC",
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 10.sp,
                letterSpacing = 1.6.sp,
                color = KenjiColors.Muted,
            ),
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
    val minorTickColor = KenjiColors.Muted.copy(alpha = 0.55f)

    Box(
        modifier = Modifier
            .size(224.dp)
            .drawWithCache {
                val strokeWidth = 5.dp.toPx()
                val inset = strokeWidth / 2f + 18.dp.toPx()
                val arcSize = Size(size.width - inset * 2f, size.height - inset * 2f)
                val arcTopLeft = Offset(inset, inset)
                val arcRadius = arcSize.minDimension / 2f
                val trackStroke = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                val arcStroke = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                val haloStroke = Stroke(width = 12.dp.toPx(), cap = StrokeCap.Round)
                val majorTickStroke = 1.6.dp.toPx()
                val minorTickStroke = 1.dp.toPx()
                val center = Offset(size.width / 2f, size.height / 2f)
                val outerR = size.minDimension / 2f - 2.dp.toPx()
                val majorInnerR = outerR - 9.dp.toPx()
                val minorInnerR = outerR - 5.dp.toPx()
                val dotRadius = 5.dp.toPx()

                val ticks = List(60) { idx ->
                    val angleRad = Math.toRadians((idx * 6 - 90).toDouble())
                    val cosA = cos(angleRad).toFloat()
                    val sinA = sin(angleRad).toFloat()
                    val isMajor = idx % 5 == 0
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
                    for (i in ticks.indices) {
                        val (start, end, isMajor) = ticks[i]
                        drawLine(
                            color = if (isMajor) majorTickColor else minorTickColor,
                            start = start,
                            end = end,
                            strokeWidth = if (isMajor) majorTickStroke else minorTickStroke,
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
private fun TimerSheetContent(
    state: TodayUiState,
    initialPillarHint: String? = null,
    onOpenTimeline: () -> Unit,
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
    val quickPresets = remember { listOf("Anki Wrap", "CBSE Core") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .imePadding()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        TodaySheetTopHeader(
            title = "Study Timer",
            kicker = if (state.timerRunning) "SESSION ACTIVE" else "READY WHEN YOU ARE",
            kickerColor = if (state.timerRunning) KenjiColors.Sage else KenjiColors.Muted,
            actionIcon = Lucide.History,
            actionContentDescription = "Logged today",
            onActionClick = onOpenTimeline,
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

            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                KenjiTonalField(
                    value = focusNote,
                    onValueChange = { focusNote = it },
                    label = "FOCUS NOTE",
                    placeholder = "What are you focusing on?",
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    quickPresets.forEach { preset ->
                        val isPicked = focusNote == preset
                        Box(
                            modifier = Modifier
                                .clip(CircleShape)
                                .background(if (isPicked) KenjiColors.SageSurface else KenjiColors.SurfaceInset)
                                .border(
                                    1.dp,
                                    if (isPicked) KenjiColors.SageRim else KenjiColors.HairlineSubtle,
                                    CircleShape,
                                )
                                .clickable { focusNote = preset }
                                .padding(horizontal = 12.dp, vertical = 7.dp),
                        ) {
                            Text(
                                text = preset,
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = if (isPicked) KenjiColors.Sage else KenjiColors.Secondary,
                                ),
                            )
                        }
                    }
                }
            }

            TodaySheetFooter(
                ctaText = "Start Timer",
                ctaIcon = Lucide.Play,
                onDismiss = onDismiss,
                onCtaClick = {
                    val subjectId = if (selectedTab == TimerTab.STUDY) {
                        state.nextAttackChapter?.subjectId ?: "041"
                    } else {
                        null
                    }
                    val label = "${selectedTab.label} ${selectedTab.kind.name}"
                    onStart(selectedTab.kind, subjectId, null, label, focusNote)
                },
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
            TodaySheetFooter(
                ctaText = "Stop & Log",
                ctaIcon = Lucide.Square,
                secondaryText = "Discard",
                onSecondaryClick = onDiscard,
                onDismiss = onDismiss,
                onCtaClick = onFinishAndSave,
            )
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
