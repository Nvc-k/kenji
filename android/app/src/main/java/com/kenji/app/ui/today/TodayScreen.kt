package com.kenji.app.ui.today

import android.content.Intent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.ArrowDown
import com.composables.icons.lucide.ArrowUp
import com.composables.icons.lucide.CalendarClock
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.CircleAlert
import com.composables.icons.lucide.Clock
import com.composables.icons.lucide.Flame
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
import com.kenji.app.ui.KenjiColors
import com.kenji.app.ui.KenjiFormatters
import com.kenji.app.ui.KenjiHairlineDivider
import com.kenji.app.ui.KenjiInsetGroup
import com.kenji.app.ui.KenjiMotion
import com.kenji.app.ui.KenjiSegmentedControl
import com.kenji.app.ui.KenjiSheetOverlay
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
import com.kenji.domain.engine.StreakEvaluation
import com.kenji.domain.engine.StreakStatus
import com.kenji.domain.engine.TodayScheduleBlock
import com.kenji.domain.model.AnkiBrakeState
import com.kenji.domain.model.ChapterId
import com.kenji.domain.model.DayMode
import com.kenji.domain.model.DeadlineSeverity
import com.kenji.domain.model.Pillar
import com.kenji.domain.model.SessionKind
import com.kenji.domain.model.SubjectId
import kotlinx.coroutines.delay
import kotlinx.serialization.json.Json
import java.time.format.TextStyle
import java.util.Locale

private data class SubjectChipOption(val id: String, val label: String)
private data class KindChipOption(val label: String, val kind: SessionKind)
private data class OtherPresetOption(val key: String, val label: String, val kind: SessionKind)
private data class ModeTagOption(val label: String, val mode: DayMode)

private val CBSE_SUBJECT_OPTIONS = listOf(
    SubjectChipOption("041", "Math"),
    SubjectChipOption("043", "Chem"),
    SubjectChipOption("042", "Phys"),
    SubjectChipOption("083", "CS"),
    SubjectChipOption("301", "Eng"),
    SubjectChipOption("049", "Paint"),
)

private val CBSE_MODE_OPTIONS = listOf(
    KindChipOption("Solve (Pen)", SessionKind.SOLVE_PEN),
    KindChipOption("Solve (No Pen)", SessionKind.SOLVE_NO_PEN),
    KindChipOption("Video", SessionKind.VIDEO),
    KindChipOption("Mock Exam", SessionKind.MOCK),
    KindChipOption("Review", SessionKind.REVIEW),
    KindChipOption("NCERT / Formula", SessionKind.CONCEPT),
    KindChipOption("Custom", SessionKind.CUSTOM),
)

private val LANG_ACTIVITY_OPTIONS = listOf(
    KindChipOption("Anki", SessionKind.ANKI),
    KindChipOption("Immersion", SessionKind.IMMERSION),
    KindChipOption("Reading", SessionKind.READING),
    KindChipOption("Output", SessionKind.OUTPUT),
    KindChipOption("Custom", SessionKind.CUSTOM),
)

private val OTHER_PRESET_OPTIONS = listOf(
    OtherPresetOption("reading", "Reading", SessionKind.READING),
    OtherPresetOption("tooling", "Tooling / Setup", SessionKind.OTHER),
    OtherPresetOption("exercise", "Exercise", SessionKind.OTHER),
    OtherPresetOption("planning", "Planning", SessionKind.OTHER),
    OtherPresetOption("custom", "Custom", SessionKind.CUSTOM),
)

private val MODE_TAG_OPTIONS = listOf(
    ModeTagOption("Normal", DayMode.NORMAL),
    ModeTagOption("Crunch", DayMode.CRUNCH),
    ModeTagOption("Floor", DayMode.FLOOR),
    ModeTagOption("Rest", DayMode.REST),
)

private val DURATION_PRESETS = listOf(15, 30, 45, 60)
private val SCHEDULE_TARGET_PRESETS = listOf(10, 15, 30, 45, 60, 80)

@Composable
fun TodayScreen(
    state: TodayUiState,
    onQuickLog: (Pillar, SubjectId?, ChapterId?, SessionKind, Int, Boolean, DayMode, String?, String, String?) -> Unit,
    onConfirmBlock: (TodayScheduleBlock, DayMode) -> Unit,
    onStartTimer: (SessionKind, String?, String?, String) -> Unit,
    onStopAndSaveTimer: () -> Unit,
    onDiscardTimer: () -> Unit,
    onLogManualAnki: (String, Int, Int, Int) -> Unit,
    onAcknowledgeDeadline: (String) -> Unit,
    onSaveScheduleBlock: (String?, IstWindow, String, String, Pillar, SessionKind, Int, String) -> Unit,
    onToggleScheduleBlock: (String, Boolean) -> Unit,
    onMoveScheduleBlock: (String, Boolean) -> Unit,
    onDeleteScheduleBlock: (String) -> Unit,
    onDismissBacklogBlock: (String) -> Unit = {},
    onLogBacklogBlock: (TodayScheduleBlock, DayMode) -> Unit = { _, _ -> },
    onRequestAnkiPermission: () -> Unit = {},
    onJumpToErrors: () -> Unit,
    onJumpToStudy: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    var showQuickLogSheet by remember { mutableStateOf(false) }
    var linkedQuickLogBlock by remember { mutableStateOf<TodayScheduleBlock?>(null) }
    var showAnkiSheet by remember { mutableStateOf(false) }
    var showTimerSheet by remember { mutableStateOf(false) }
    var showBacklogSheet by remember { mutableStateOf(false) }
    var showStreakSheet by remember { mutableStateOf(false) }
    var showScheduleSheet by remember { mutableStateOf(false) }
    var activeDeadlineSheet by remember { mutableStateOf<ActiveDeadlineBanner?>(null) }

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
                    onOpenQuickLog = {
                        linkedQuickLogBlock = null
                        showQuickLogSheet = true
                    },
                    onOpenAnkiSheet = { showAnkiSheet = true },
                    onOpenTimerSheet = { showTimerSheet = true },
                    onOpenScheduleSheet = { showScheduleSheet = true },
                    onOpenBacklogSheet = { showBacklogSheet = true },
                    onOpenDeadlineSheet = { activeDeadlineSheet = it },
                    onConfirmBlock = { block ->
                        if (block.defaultKind == SessionKind.ANKI) {
                            showAnkiSheet = true
                        } else {
                            onConfirmBlock(block, DayMode.NORMAL)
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
                onMoveBlock = onMoveScheduleBlock,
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
                linkedBlock = linkedQuickLogBlock,
                onSave = { pillar, subjectId, chapterId, kind, mins, modeTag, customLabel, note, blockId ->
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
                        blockId,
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
            onDismiss = { showTimerSheet = false },
        ) {
            TimerSheetContent(
                state = state,
                onStart = onStartTimer,
                onFinishAndSave = {
                    onStopAndSaveTimer()
                    showTimerSheet = false
                },
                onDiscard = {
                    onDiscardTimer()
                    showTimerSheet = false
                },
            )
        }

        KenjiSheetOverlay(
            visible = showBacklogSheet,
            onDismiss = { showBacklogSheet = false },
        ) {
            BacklogMakeupSheetContent(
                waitingBlocks = state.schedulePlan.waitingBlocks,
                onLogNow = { block, modeTag ->
                    onLogBacklogBlock(block, modeTag)
                    if (state.schedulePlan.waitingBlocks.size <= 1) {
                        showBacklogSheet = false
                    }
                },
                onSkipToday = { block ->
                    onDismissBacklogBlock(block.id.ifBlank { block.kind.key })
                    if (state.schedulePlan.waitingBlocks.size <= 1) {
                        showBacklogSheet = false
                    }
                },
                onDismiss = { showBacklogSheet = false },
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
    onOpenDeadlineSheet: (ActiveDeadlineBanner) -> Unit,
    onConfirmBlock: (TodayScheduleBlock) -> Unit,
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
        // Slot 1: Symmetrical Top Bar — Streak Pill Left, Underlined Date Right
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            StreakPill(
                evaluation = state.streakEvaluation,
                onClick = onOpenStreakSheet,
            )

            Column(horizontalAlignment = Alignment.End) {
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
                        .width(126.dp)
                        .height(1.dp)
                        .background(KenjiColors.HairlineTop),
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Slot 2: Prominent Log + Timer Action Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(KenjiColors.SageSurface)
                    .border(1.dp, KenjiColors.SageRim, RoundedCornerShape(24.dp))
                    .liquidPress(onClick = onOpenQuickLog)
                    .padding(horizontal = 18.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = Lucide.Plus,
                    contentDescription = null,
                    tint = KenjiColors.Sage,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Log Session",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = KenjiColors.Sage,
                        fontWeight = FontWeight.SemiBold,
                    ),
                )
            }

            Row(
                modifier = Modifier
                    .width(112.dp)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(KenjiColors.SurfaceElevated)
                    .border(1.dp, KenjiColors.HairlineTop, RoundedCornerShape(24.dp))
                    .liquidPress(onClick = onOpenTimerSheet)
                    .padding(horizontal = 14.dp, vertical = 12.dp),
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
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Slot 3: Conditional Alert Strip
        val topAlert = resolveTopAlert(state)
        if (topAlert != null) {
            CompactAlertStrip(
                alert = topAlert,
                onClick = {
                    when (topAlert) {
                        is TodayAlert.Deadline -> onOpenDeadlineSheet(topAlert.banner)
                        is TodayAlert.AnkiBrake,
                        is TodayAlert.Comeback -> onOpenAnkiSheet()
                        is TodayAlert.SolveDeficit -> onLogDeficitSolve()
                    }
                },
            )
            Spacer(modifier = Modifier.height(10.dp))
        }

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

        // Slot 6: Backlog Strip
        BacklogStrip(
            waitingCount = state.schedulePlan.waitingBlocks.size,
            onOpenBacklog = onOpenBacklogSheet,
        )
    }
}

@Composable
private fun StreakPill(
    evaluation: StreakEvaluation,
    onClick: () -> Unit,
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
        StreakStatus.AT_RISK -> {
            bgColor = KenjiColors.TerracottaSurface
            borderColor = KenjiColors.TerracottaRim
            contentColor = KenjiColors.Terracotta
        }
    }

    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .liquidPress(onClick = onClick),
        contentAlignment = Alignment.CenterStart,
    ) {
        Row(
            modifier = Modifier
                .height(34.dp)
                .clip(CircleShape)
                .background(bgColor)
                .border(1.dp, borderColor, CircleShape)
                .padding(horizontal = 10.dp),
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
                                    if (dot.isActive) {
                                        Modifier.background(KenjiColors.Sage)
                                    } else {
                                        Modifier.border(1.dp, KenjiColors.HairlineTop, CircleShape)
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
private fun CompactAlertStrip(
    alert: TodayAlert,
    onClick: () -> Unit,
) {
    val accent = KenjiColors.Terracotta
    val label = when (alert) {
        is TodayAlert.Deadline -> {
            val dLabel = if (alert.banner.daysRemaining >= 0) {
                "D-${alert.banner.daysRemaining}"
            } else {
                "D+${-alert.banner.daysRemaining}"
            }
            "$dLabel · ${alert.banner.entity.title}"
        }
        is TodayAlert.AnkiBrake -> "Anki >22m brake · 0 new cards"
        is TodayAlert.Comeback -> "Comeback · ${alert.remainingDays}d due reviews only"
        is TodayAlert.SolveDeficit -> "Pen > Screen · ${KenjiFormatters.formatDurationShort(alert.deficitSec)} solve needed"
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(44.dp)
            .opaqueGlassCard(cornerRadius = 14.dp, isDanger = true)
            .liquidPress(onClick = onClick)
            .padding(horizontal = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Icon(
                imageVector = Lucide.CircleAlert,
                contentDescription = null,
                tint = accent,
                modifier = Modifier.size(15.dp),
            )
            Text(
                text = label,
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = accent,
                    fontWeight = FontWeight.Medium,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Icon(
            imageVector = Lucide.ChevronRight,
            contentDescription = null,
            tint = accent,
            modifier = Modifier.size(16.dp),
        )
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
            Text(
                text = "NOW · $windowLabel$timeSuffix",
                style = MaterialTheme.typography.labelSmall.copy(color = KenjiColors.Muted),
            )
            Row(
                modifier = Modifier
                    .heightIn(min = 36.dp)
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
            }
        }

        HeroProgressBar(progress = progress)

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

            Row(
                modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(KenjiColors.SageSurface)
                    .border(1.dp, KenjiColors.SageRim, RoundedCornerShape(24.dp))
                    .liquidPress { onConfirmBlock(block) }
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(
                    imageVector = Lucide.Check,
                    contentDescription = null,
                    tint = KenjiColors.Sage,
                    modifier = Modifier.size(15.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = if (block.isCompleted) "Confirmed" else "Confirm ${targetMin}m",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = KenjiColors.Sage,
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
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(6.dp)
            .clip(CircleShape)
            .background(KenjiColors.SurfaceInset),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(progress)
                .height(6.dp)
                .clip(CircleShape)
                .background(KenjiColors.Sage),
        )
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
                Text(
                    text = "ANKI & LANG",
                    style = MaterialTheme.typography.labelSmall.copy(color = KenjiColors.Muted),
                    maxLines = 1,
                )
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
private fun BacklogStrip(
    waitingCount: Int,
    onOpenBacklog: () -> Unit,
) {
    if (waitingCount > 0) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(KenjiColors.SurfaceElevated)
                .border(1.dp, KenjiColors.HairlineTop, RoundedCornerShape(14.dp))
                .liquidPress(onClick = onOpenBacklog)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "Earlier today waiting ($waitingCount)",
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = KenjiColors.Primary,
                    fontWeight = FontWeight.Medium,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Icon(
                imageVector = Lucide.ChevronRight,
                contentDescription = "Open backlog",
                tint = KenjiColors.Secondary,
                modifier = Modifier.size(16.dp),
            )
        }
    } else {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp)
                .padding(horizontal = 4.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Text(
                text = "All caught up",
                style = MaterialTheme.typography.labelMedium.copy(color = KenjiColors.Muted),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun StreakSheetContent(
    evaluation: StreakEvaluation,
    onDismiss: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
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
                    .background(KenjiColors.SurfaceInset)
                    .padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = "CURRENT",
                    style = MaterialTheme.typography.labelSmall.copy(color = KenjiColors.Muted),
                )
                Text(
                    text = "${evaluation.streakDays}d",
                    style = MaterialTheme.typography.displaySmall.copy(color = KenjiColors.Sage),
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(16.dp))
                    .background(KenjiColors.SurfaceInset)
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

        if (evaluation.last7Days.isNotEmpty()) {
            KenjiInsetGroup(cornerRadius = 16.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    evaluation.last7Days.forEach { dot ->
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
                                        when {
                                            dot.isRest -> Modifier.background(KenjiColors.SurfaceElevated)
                                                .border(1.5.dp, KenjiColors.Sage, CircleShape)
                                            dot.isActive -> Modifier.background(KenjiColors.Sage)
                                            else -> Modifier.border(1.dp, KenjiColors.HairlineTop, CircleShape)
                                        },
                                    ),
                            )
                            Text(
                                text = local.dayOfMonth.toString(),
                                style = KenjiTabularCounter.copy(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = KenjiColors.Secondary,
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

@Composable
private fun ScheduleEditorSheetContent(
    blocks: List<ScheduleBlockEntity>,
    onSaveBlock: (String?, IstWindow, String, String, Pillar, SessionKind, Int, String) -> Unit,
    onToggleBlock: (String, Boolean) -> Unit,
    onMoveBlock: (String, Boolean) -> Unit,
    onDeleteBlock: (String) -> Unit,
    onDismiss: () -> Unit,
) {
    var editingId by remember { mutableStateOf<String?>(null) }
    var showForm by remember { mutableStateOf(false) }
    var title by remember { mutableStateOf("") }
    var window by remember { mutableStateOf(IstWindow.MIDDAY) }
    var startTimeIst by remember { mutableStateOf("11:00") }
    var targetMin by remember { mutableIntStateOf(30) }
    var pillar by remember { mutableStateOf(Pillar.CBSE) }
    var defaultKind by remember { mutableStateOf(SessionKind.SOLVE_PEN) }
    var daysMask by remember { mutableStateOf("ALL") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = KenjiMotion.expressiveSpring)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Daily Schedule (IST)",
            style = MaterialTheme.typography.titleLarge.copy(color = KenjiColors.Primary),
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )

        if (showForm) {
            KenjiTonalField(
                value = title,
                onValueChange = { title = it },
                label = "Block Title",
                placeholder = "e.g. Evening Physics Drill",
            )
            KenjiSegmentedControl(
                options = IstWindow.entries,
                selected = window,
                label = { it.label.take(3) },
                onSelect = { window = it },
                modifier = Modifier.fillMaxWidth(),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                KenjiTonalField(
                    value = startTimeIst,
                    onValueChange = { startTimeIst = it.take(5) },
                    label = "Start (HH:mm)",
                    placeholder = "11:00",
                    modifier = Modifier.weight(1f),
                )
                KenjiTonalField(
                    value = targetMin.toString(),
                    onValueChange = { v -> targetMin = v.filter(Char::isDigit).toIntOrNull() ?: 0 },
                    label = "Target Min",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    modifier = Modifier.weight(1f),
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                SCHEDULE_TARGET_PRESETS.forEach { preset ->
                    LiquidChip(
                        selected = targetMin == preset,
                        onClick = { targetMin = preset },
                        minHeight = 40.dp,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("${preset}m", style = KenjiTabularCounter)
                    }
                }
            }
            KenjiSegmentedControl(
                options = listOf(Pillar.CBSE, Pillar.LANGUAGE, Pillar.OTHER),
                selected = pillar,
                label = { it.name.lowercase().replaceFirstChar { c -> c.uppercase() } },
                onSelect = { next ->
                    pillar = next
                    defaultKind = when (next) {
                        Pillar.CBSE -> SessionKind.SOLVE_PEN
                        Pillar.LANGUAGE -> SessionKind.IMMERSION
                        else -> SessionKind.OTHER
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            )
            KenjiSegmentedControl(
                options = listOf("ALL", "WEEKDAY", "WEEKEND"),
                selected = daysMask,
                label = { it.lowercase().replaceFirstChar { c -> c.uppercase() } },
                onSelect = { daysMask = it },
                modifier = Modifier.fillMaxWidth(),
            )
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
                        onSaveBlock(editingId, window, startTimeIst, title, pillar, defaultKind, targetMin, daysMask)
                        showForm = false
                    },
                    enabled = title.isNotBlank() && targetMin > 0,
                    modifier = Modifier.weight(1f),
                )
            }
        } else {
            KenjiInsetGroup(cornerRadius = 16.dp) {
                blocks.forEachIndexed { idx, b ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                editingId = b.id
                                title = b.title
                                window = runCatching { IstWindow.valueOf(b.window) }.getOrDefault(IstWindow.MIDDAY)
                                startTimeIst = b.startTimeIst
                                targetMin = b.targetMin
                                pillar = runCatching { Pillar.valueOf(b.pillar) }.getOrDefault(Pillar.CBSE)
                                defaultKind = runCatching { SessionKind.valueOf(b.defaultKind) }.getOrDefault(SessionKind.SOLVE_PEN)
                                daysMask = b.daysMask
                                showForm = true
                            }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = "${b.startTimeIst} · ${b.title}",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = if (b.isEnabled) KenjiColors.Primary else KenjiColors.Muted,
                                    fontWeight = FontWeight.Medium,
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${b.targetMin}m · ${b.pillar} · ${b.daysMask}",
                                style = KenjiTabularCounter.copy(
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = KenjiColors.Secondary,
                                ),
                            )
                        }
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .liquidPress(enabled = idx > 0) { onMoveBlock(b.id, true) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Lucide.ArrowUp,
                                    contentDescription = "Move Up",
                                    tint = if (idx > 0) KenjiColors.Secondary else KenjiColors.Muted,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .liquidPress(enabled = idx < blocks.lastIndex) { onMoveBlock(b.id, false) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Lucide.ArrowDown,
                                    contentDescription = "Move Down",
                                    tint = if (idx < blocks.lastIndex) KenjiColors.Secondary else KenjiColors.Muted,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .height(32.dp)
                                    .clip(CircleShape)
                                    .background(if (b.isEnabled) KenjiColors.SageSurface else KenjiColors.SurfaceInset)
                                    .border(
                                        1.dp,
                                        if (b.isEnabled) KenjiColors.SageRim else KenjiColors.HairlineSubtle,
                                        CircleShape,
                                    )
                                    .liquidPress { onToggleBlock(b.id, !b.isEnabled) }
                                    .padding(horizontal = 10.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = if (b.isEnabled) "On" else "Off",
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = if (b.isEnabled) KenjiColors.Sage else KenjiColors.Muted,
                                    ),
                                )
                            }
                            Box(
                                modifier = Modifier
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .liquidPress { onDeleteBlock(b.id) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    Lucide.Trash2,
                                    contentDescription = "Delete",
                                    tint = KenjiColors.Terracotta,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }
                    }
                    if (idx < blocks.lastIndex) {
                        KenjiHairlineDivider()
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
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .height(52.dp)
                        .clip(RoundedCornerShape(26.dp))
                        .background(KenjiColors.SageSurface)
                        .border(1.dp, KenjiColors.SageRim, RoundedCornerShape(26.dp))
                        .liquidPress {
                            editingId = null
                            title = ""
                            window = IstWindow.MIDDAY
                            startTimeIst = "14:00"
                            targetMin = 30
                            pillar = Pillar.CBSE
                            defaultKind = SessionKind.SOLVE_PEN
                            daysMask = "ALL"
                            showForm = true
                        },
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                ) {
                    Icon(Lucide.Plus, contentDescription = null, tint = KenjiColors.Sage, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = "Add Block",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = KenjiColors.Sage,
                            fontWeight = FontWeight.SemiBold,
                        ),
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
    }
}

@Composable
private fun QuickLogSheetContent(
    state: TodayUiState,
    linkedBlock: TodayScheduleBlock?,
    onSave: (Pillar, SubjectId?, ChapterId?, SessionKind, Int, DayMode, String?, String, String?) -> Unit,
    onDismiss: () -> Unit,
) {
    val window = state.schedulePlan.window
    val defaultPillar = remember(window, linkedBlock) {
        linkedBlock?.pillar ?: when (window) {
            IstWindow.MIDDAY -> Pillar.CBSE
            IstWindow.MORNING, IstWindow.EVENING, IstWindow.NIGHT -> Pillar.LANGUAGE
        }
    }
    val defaultSubject = remember(state.nextAttackChapter) {
        state.nextAttackChapter?.subjectId ?: "041"
    }

    var pillar by remember { mutableStateOf(defaultPillar) }
    var selectedSubject by remember { mutableStateOf(defaultSubject) }
    var selectedCbseKind by remember { mutableStateOf(SessionKind.SOLVE_PEN) }
    var selectedLangKind by remember {
        mutableStateOf(
            if (window == IstWindow.MORNING || window == IstWindow.NIGHT) SessionKind.ANKI else SessionKind.IMMERSION,
        )
    }
    var selectedOtherPreset by remember { mutableStateOf(OTHER_PRESET_OPTIONS.first()) }
    var customLabel by remember { mutableStateOf("") }
    var selectedModeTag by remember { mutableStateOf(DayMode.NORMAL) }
    var selectedMin by remember {
        mutableIntStateOf(
            linkedBlock?.let { (it.targetSec / 60).coerceAtLeast(15) }
                ?: if (window == IstWindow.MORNING || window == IstWindow.NIGHT) 15 else 30,
        )
    }
    var showCustomMin by remember { mutableStateOf(false) }
    var customMinText by remember { mutableStateOf("") }
    var noteText by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = KenjiMotion.expressiveSpring)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = "Log Session",
                style = MaterialTheme.typography.titleLarge.copy(color = KenjiColors.Primary),
                textAlign = TextAlign.Center,
            )
            if (linkedBlock != null) {
                Text(
                    text = "Linked: ${linkedBlock.title}",
                    style = MaterialTheme.typography.labelMedium.copy(color = KenjiColors.Sage),
                    textAlign = TextAlign.Center,
                )
            }
        }

        KenjiSegmentedControl(
            options = listOf(Pillar.CBSE, Pillar.LANGUAGE, Pillar.OTHER),
            selected = pillar,
            label = {
                when (it) {
                    Pillar.CBSE -> "CBSE"
                    Pillar.LANGUAGE -> "Language"
                    else -> "Other"
                }
            },
            onSelect = { pillar = it },
            modifier = Modifier.fillMaxWidth(),
        )

        when (pillar) {
            Pillar.CBSE -> {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CBSE_SUBJECT_OPTIONS.chunked(3).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            rowItems.forEach { item ->
                                LiquidChip(
                                    selected = selectedSubject == item.id,
                                    onClick = { selectedSubject = item.id },
                                    minHeight = 44.dp,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(item.label)
                                }
                            }
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CBSE_MODE_OPTIONS.chunked(3).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            rowItems.forEach { modeOpt ->
                                LiquidChip(
                                    selected = selectedCbseKind == modeOpt.kind,
                                    onClick = { selectedCbseKind = modeOpt.kind },
                                    minHeight = 44.dp,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(modeOpt.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            repeat(3 - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }

                if (selectedCbseKind == SessionKind.VIDEO) {
                    Text(
                        text = "2:1 Pen solving required",
                        style = MaterialTheme.typography.labelMedium.copy(color = KenjiColors.Terracotta),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth(),
                    )
                }
                if (selectedCbseKind == SessionKind.CUSTOM) {
                    KenjiTonalField(
                        value = customLabel,
                        onValueChange = { customLabel = it },
                        label = "Custom Activity",
                        placeholder = "e.g. Sample Paper Check",
                    )
                }
            }

            Pillar.LANGUAGE -> {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    LANG_ACTIVITY_OPTIONS.chunked(3).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            rowItems.forEach { item ->
                                LiquidChip(
                                    selected = selectedLangKind == item.kind,
                                    onClick = { selectedLangKind = item.kind },
                                    minHeight = 44.dp,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(item.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            repeat(3 - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
                if (selectedLangKind == SessionKind.CUSTOM) {
                    KenjiTonalField(
                        value = customLabel,
                        onValueChange = { customLabel = it },
                        label = "Custom Activity",
                        placeholder = "e.g. Shadowing",
                    )
                }
            }

            else -> {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OTHER_PRESET_OPTIONS.chunked(3).forEach { rowItems ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            rowItems.forEach { item ->
                                LiquidChip(
                                    selected = selectedOtherPreset.key == item.key,
                                    onClick = {
                                        selectedOtherPreset = item
                                        if (item.key != "custom") {
                                            customLabel = item.label
                                        }
                                    },
                                    minHeight = 44.dp,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(item.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                }
                            }
                            repeat(3 - rowItems.size) {
                                Spacer(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
                if (selectedOtherPreset.key == "custom") {
                    KenjiTonalField(
                        value = customLabel,
                        onValueChange = { customLabel = it },
                        label = "Custom Label",
                        placeholder = "e.g. System Maintenance",
                    )
                }
            }
        }

        // Mode Tag Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MODE_TAG_OPTIONS.forEach { opt ->
                LiquidChip(
                    selected = selectedModeTag == opt.mode,
                    onClick = { selectedModeTag = opt.mode },
                    minHeight = 44.dp,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(
                        text = opt.label,
                        color = if (selectedModeTag == opt.mode && opt.mode == DayMode.CRUNCH) {
                            KenjiColors.Terracotta
                        } else {
                            Color.Unspecified
                        },
                        maxLines = 1,
                    )
                }
            }
        }

        // Duration Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DURATION_PRESETS.forEach { mins ->
                LiquidChip(
                    selected = !showCustomMin && selectedMin == mins,
                    onClick = {
                        selectedMin = mins
                        showCustomMin = false
                        customMinText = ""
                    },
                    minHeight = 44.dp,
                    modifier = Modifier.weight(1f),
                ) {
                    Text("${mins}m", style = KenjiTabularCounter)
                }
            }
            LiquidChip(
                selected = showCustomMin,
                onClick = { showCustomMin = !showCustomMin },
                minHeight = 44.dp,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
            ) {
                Text("Custom")
            }
        }

        if (showCustomMin) {
            KenjiTonalField(
                value = customMinText,
                onValueChange = { customMinText = it.filter(Char::isDigit) },
                label = "Custom Minutes",
                placeholder = "e.g. 90",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
        }

        KenjiTonalField(
            value = noteText,
            onValueChange = { noteText = it },
            label = "Note (Optional)",
            placeholder = "Chapter, topic, or context...",
        )

        val finalMinutes = if (showCustomMin) {
            customMinText.toIntOrNull() ?: 0
        } else {
            selectedMin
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
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(if (finalMinutes > 0) KenjiColors.Sage else KenjiColors.SurfaceCard)
                    .liquidPress(enabled = finalMinutes > 0) {
                        val resolvedKind = when (pillar) {
                            Pillar.CBSE -> selectedCbseKind
                            Pillar.LANGUAGE -> selectedLangKind
                            else -> selectedOtherPreset.kind
                        }
                        val resolvedCustom = when {
                            resolvedKind == SessionKind.CUSTOM -> customLabel.trim().ifBlank { null }
                            pillar == Pillar.OTHER -> selectedOtherPreset.label
                            else -> null
                        }
                        onSave(
                            pillar,
                            if (pillar == Pillar.CBSE) SubjectId(selectedSubject) else null,
                            null,
                            resolvedKind,
                            finalMinutes,
                            selectedModeTag,
                            resolvedCustom,
                            noteText,
                            linkedBlock?.id?.ifBlank { null },
                        )
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = "Save ${finalMinutes}m",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = if (finalMinutes > 0) KenjiColors.OnPrimary else KenjiColors.Muted,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    maxLines = 1,
                )
            }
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

    var selectedRawDeck by remember(deckOptions) {
        mutableStateOf(
            state.ankiSnapshots.firstOrNull()?.deckName
                ?: deckOptions.first().rawDeckName,
        )
    }
    var durationMin by remember {
        mutableStateOf(
            (state.ankiTotalDurationSec / 60).takeIf { it > 0 }?.toString() ?: "12",
        )
    }
    var reviews by remember { mutableStateOf(state.ankiTotalReviews.toString()) }
    var newCards by remember { mutableStateOf(state.ankiTotalNewCards.toString()) }
    var lapses by remember {
        mutableStateOf(state.ankiSnapshots.sumOf { it.lapsesCount }.toString())
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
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
                        minHeight = 36.dp,
                    ) {
                        Text("Grant Permission")
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            deckOptions.take(3).forEach { deck ->
                val chipLabel = if (deck.dueCount > 0) {
                    "${deck.displayName} (${deck.dueCount})"
                } else {
                    deck.displayName
                }
                LiquidChip(
                    selected = selectedRawDeck == deck.rawDeckName,
                    onClick = { selectedRawDeck = deck.rawDeckName },
                    minHeight = 44.dp,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(chipLabel, maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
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
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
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
            KenjiTonalField(
                value = lapses,
                onValueChange = { lapses = it.filter(Char::isDigit) },
                label = "Lapses",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f),
            )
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
                text = "Confirm",
                onClick = {
                    onSave(
                        selectedRawDeck,
                        durationMin.toIntOrNull() ?: 0,
                        newCards.toIntOrNull() ?: 0,
                        reviews.toIntOrNull() ?: 0,
                    )
                },
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
    }
}

@Composable
private fun BacklogMakeupSheetContent(
    waitingBlocks: List<TodayScheduleBlock>,
    onLogNow: (TodayScheduleBlock, DayMode) -> Unit,
    onSkipToday: (TodayScheduleBlock) -> Unit,
    onDismiss: () -> Unit,
) {
    var selectedModeTag by remember { mutableStateOf(DayMode.NORMAL) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Earlier Today",
            style = MaterialTheme.typography.titleLarge.copy(color = KenjiColors.Primary),
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MODE_TAG_OPTIONS.forEach { opt ->
                LiquidChip(
                    selected = selectedModeTag == opt.mode,
                    onClick = { selectedModeTag = opt.mode },
                    minHeight = 40.dp,
                    modifier = Modifier.weight(1f),
                ) {
                    Text(opt.label, maxLines = 1)
                }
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
            KenjiInsetGroup(cornerRadius = 16.dp) {
                waitingBlocks.forEachIndexed { idx, block ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Column(
                            modifier = Modifier.weight(1f),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = block.title,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = KenjiColors.Primary,
                                    fontWeight = FontWeight.Medium,
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                            Text(
                                text = "${(block.targetSec / 60).coerceAtLeast(1)}m target",
                                style = KenjiTabularCounter.copy(
                                    fontSize = 12.sp,
                                    fontWeight = FontWeight.Normal,
                                    color = KenjiColors.Secondary,
                                ),
                            )
                        }
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            LiquidChip(
                                selected = false,
                                onClick = { onSkipToday(block) },
                                minHeight = 44.dp,
                            ) {
                                Text("Skip Today")
                            }
                            LiquidChip(
                                selected = true,
                                onClick = { onLogNow(block, selectedModeTag) },
                                minHeight = 44.dp,
                            ) {
                                Text("Log Now")
                            }
                        }
                    }
                    if (idx < waitingBlocks.lastIndex) {
                        KenjiHairlineDivider()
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

@Composable
private fun TimerSheetContent(
    state: TodayUiState,
    onStart: (SessionKind, String?, String?, String) -> Unit,
    onFinishAndSave: () -> Unit,
    onDiscard: () -> Unit,
) {
    var selectedKind by remember { mutableStateOf(state.timerKind) }
    var selectedSubject by remember { mutableStateOf(state.timerSubjectId ?: "041") }

    val startedAtMs = state.timerStartedAtMs
    var liveElapsedSec by remember(startedAtMs) {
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
                liveElapsedSec = ((System.currentTimeMillis() - startedAtMs) / 1000L).toInt().coerceAtLeast(0)
                delay(1000L)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = "Study Timer",
            style = MaterialTheme.typography.titleLarge.copy(color = KenjiColors.Primary),
        )
        Text(
            text = KenjiFormatters.formatChronometer(liveElapsedSec),
            style = KenjiTabular.copy(
                fontSize = 36.sp,
                lineHeight = 40.sp,
                color = KenjiColors.Primary,
                fontWeight = FontWeight.Bold,
            ),
        )

        if (!state.timerRunning) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CBSE_MODE_OPTIONS.take(3).forEach { modeOpt ->
                    LiquidChip(
                        selected = selectedKind == modeOpt.kind,
                        onClick = { selectedKind = modeOpt.kind },
                        minHeight = 44.dp,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(modeOpt.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                CBSE_SUBJECT_OPTIONS.chunked(3).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        rowItems.forEach { item ->
                            LiquidChip(
                                selected = selectedSubject == item.id,
                                onClick = { selectedSubject = item.id },
                                minHeight = 44.dp,
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(item.label)
                            }
                        }
                    }
                }
            }
            if (selectedKind == SessionKind.VIDEO) {
                Text(
                    text = "2:1 Pen solving required",
                    style = MaterialTheme.typography.labelMedium.copy(color = KenjiColors.Terracotta),
                )
            }
            KenjiCapsuleButton(
                text = "Start Foreground Timer",
                onClick = {
                    val label = "${KenjiFormatters.shortSubjectName(selectedSubject)} ${selectedKind.name}"
                    onStart(selectedKind, selectedSubject, null, label)
                },
                modifier = Modifier.fillMaxWidth(),
            )
        } else {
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
                    text = "Finish & Log",
                    onClick = onFinishAndSave,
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
