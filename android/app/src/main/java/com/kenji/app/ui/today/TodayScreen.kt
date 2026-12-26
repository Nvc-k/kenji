package com.kenji.app.ui.today

import android.content.Intent
import androidx.compose.animation.Crossfade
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
import com.kenji.app.data.anki.AnkiContentProviderReader
import com.kenji.app.data.anki.AnkiDeckMapper
import com.kenji.app.data.anki.AnkiDeckStatus
import com.kenji.app.data.anki.AnkiReadResult
import com.kenji.app.data.anki.AnkiUnavailableReason
import com.kenji.app.ui.KenjiCapsuleButton
import com.kenji.app.ui.KenjiColors
import com.kenji.app.ui.KenjiFormatters
import com.kenji.app.ui.KenjiHairlineDivider
import com.kenji.app.ui.KenjiInsetGroup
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
import com.kenji.domain.engine.TodayBlockKind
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

// Hoisted static option lists for QuickLogSheet so chip grids never re-allocate on recomposition.
private data class SubjectChipOption(val id: String, val label: String)
private data class ActivityChipOption(val key: String, val label: String, val defaultKind: SessionKind)
private data class ModeChipOption(val label: String, val kind: SessionKind)

private val CBSE_SUBJECT_OPTIONS = listOf(
    SubjectChipOption("041", "Math"),
    SubjectChipOption("043", "Chem"),
    SubjectChipOption("042", "Phys"),
    SubjectChipOption("083", "CS"),
    SubjectChipOption("301", "Eng"),
    SubjectChipOption("049", "Paint"),
)

private val LANG_ACTIVITY_OPTIONS = listOf(
    ActivityChipOption("anki", "Anki", SessionKind.ANKI),
    ActivityChipOption("walks", "Walks Audio", SessionKind.IMMERSION),
    ActivityChipOption("immersion", "Immersion", SessionKind.IMMERSION),
    ActivityChipOption("output", "Speaking/Read", SessionKind.OUTPUT),
)

private val CBSE_MODE_OPTIONS = listOf(
    ModeChipOption("Solve (Pen)", SessionKind.SOLVE),
    ModeChipOption("Video", SessionKind.VIDEO),
    ModeChipOption("3h Mock", SessionKind.MOCK),
)

private val LANG_MODE_OPTIONS = listOf(
    ModeChipOption("Active", SessionKind.IMMERSION),
    ModeChipOption("Passive", SessionKind.IMMERSION),
    ModeChipOption("Review", SessionKind.ANKI),
)

private val DURATION_PRESETS = listOf(15, 30, 45, 60)

@Composable
fun TodayScreen(
    state: TodayUiState,
    onSetDayMode: (DayMode) -> Unit,
    onQuickLog: (Pillar, SubjectId?, ChapterId?, SessionKind, Int) -> Unit,
    onLogThirtyMinSolve: () -> Unit,
    onStartTimer: (SessionKind, String?, String?, String) -> Unit,
    onStopAndSaveTimer: () -> Unit,
    onDiscardTimer: () -> Unit,
    onToggleLangBlock: (String, Int) -> Unit,
    onLogManualAnki: (String, Int, Int, Int) -> Unit,
    onAcknowledgeDeadline: (String) -> Unit,
    onSoftDeleteSession: (String) -> Unit,
    onRefreshAnki: () -> Unit,
    onDismissBacklogBlock: (String) -> Unit = {},
    onLogBacklogBlock: (TodayScheduleBlock) -> Unit = {},
    onRequestAnkiPermission: () -> Unit = {},
    onJumpToErrors: () -> Unit,
    onJumpToStudy: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
) {
    var showQuickLogSheet by remember { mutableStateOf(false) }
    var showAnkiSheet by remember { mutableStateOf(false) }
    var showTimerSheet by remember { mutableStateOf(false) }
    var showBacklogSheet by remember { mutableStateOf(false) }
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
                    onSetDayMode = onSetDayMode,
                    onOpenQuickLog = { showQuickLogSheet = true },
                    onOpenAnkiSheet = { showAnkiSheet = true },
                    onOpenTimerSheet = { showTimerSheet = true },
                    onOpenBacklogSheet = { showBacklogSheet = true },
                    onOpenDeadlineSheet = { activeDeadlineSheet = it },
                    onPlusThirtySolve = onLogThirtyMinSolve,
                    onPlusTwentyImmersion = {
                        onQuickLog(Pillar.LANGUAGE, null, null, SessionKind.IMMERSION, 20)
                    },
                    onLogDeficitSolve = {
                        val deficitMin = ((state.totalSolveDeficitSec + 59) / 60).coerceAtLeast(15)
                        val sub = state.penOverScreenSummaries.firstOrNull { it.hasDeficit }?.subjectId
                            ?: SubjectId("041")
                        onQuickLog(Pillar.CBSE, sub, null, SessionKind.SOLVE, deficitMin)
                    },
                    onLogFloorTwoMin = {
                        onLogManualAnki(
                            AnkiDeckMapper.defaultDeckNameForPhase(state.languagePhase),
                            2,
                            0,
                            1,
                        )
                    },
                    onLogCommuteAudio = {
                        onQuickLog(Pillar.LANGUAGE, null, null, SessionKind.IMMERSION, 20)
                    },
                    onStopAndSaveTimer = onStopAndSaveTimer,
                    onJumpToErrors = onJumpToErrors,
                    onJumpToStudy = onJumpToStudy,
                )
            }
        }

        KenjiSheetOverlay(
            visible = showQuickLogSheet,
            onDismiss = { showQuickLogSheet = false },
        ) {
            QuickLogSheetContent(
                state = state,
                onSave = { pillar, subjectId, chapterId, kind, mins ->
                    onQuickLog(pillar, subjectId, chapterId, kind, mins)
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
                onStart = { kind, subId, chapId, label ->
                    onStartTimer(kind, subId, chapId, label)
                },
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
                onLogNow = { block ->
                    onLogBacklogBlock(block)
                    if (state.schedulePlan.waitingBlocks.size <= 1) {
                        showBacklogSheet = false
                    }
                },
                onSkipToday = { block ->
                    onDismissBacklogBlock(block.kind.key)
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
        // Slot 1: Top Bar (52.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .width(124.dp)
                        .height(28.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(KenjiColors.SurfaceCard),
                )
                Box(
                    modifier = Modifier
                        .width(56.dp)
                        .height(32.dp)
                        .clip(CircleShape)
                        .background(KenjiColors.SurfaceCard),
                )
            }
            Box(
                modifier = Modifier
                    .width(88.dp)
                    .height(48.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(KenjiColors.SurfaceCard),
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Slot 2: Mode Strip (56.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(KenjiColors.SurfaceCard),
        )
        Spacer(modifier = Modifier.height(4.dp))
        Box(
            modifier = Modifier
                .width(210.dp)
                .height(14.dp)
                .clip(RoundedCornerShape(6.dp))
                .background(KenjiColors.SurfaceCard),
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Slot 4: Hero Card (224.dp)
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(224.dp)
                .clip(RoundedCornerShape(22.dp))
                .background(KenjiColors.SurfaceCard),
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Slot 5: Secondary Anchor Row (90.dp)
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

        Spacer(modifier = Modifier.height(8.dp))

        // Slot 6: Backlog & Quick-Tap Strip (48.dp)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(KenjiColors.SurfaceCard),
            )
            Box(
                modifier = Modifier
                    .width(96.dp)
                    .height(48.dp)
                    .clip(RoundedCornerShape(24.dp))
                    .background(KenjiColors.SurfaceCard),
            )
        }
    }
}

@Composable
private fun LoadedTodayContent(
    state: TodayUiState,
    contentPadding: PaddingValues,
    onSetDayMode: (DayMode) -> Unit,
    onOpenQuickLog: () -> Unit,
    onOpenAnkiSheet: () -> Unit,
    onOpenTimerSheet: () -> Unit,
    onOpenBacklogSheet: () -> Unit,
    onOpenDeadlineSheet: (ActiveDeadlineBanner) -> Unit,
    onPlusThirtySolve: () -> Unit,
    onPlusTwentyImmersion: () -> Unit,
    onLogDeficitSolve: () -> Unit,
    onLogFloorTwoMin: () -> Unit,
    onLogCommuteAudio: () -> Unit,
    onStopAndSaveTimer: () -> Unit,
    onJumpToErrors: () -> Unit,
    onJumpToStudy: () -> Unit,
) {
    var showStreakHint by remember { mutableStateOf(false) }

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
        // Slot 1: Top Bar (52.dp)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 52.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = KenjiFormatters.formatHeaderDate(state.todayIst),
                    style = MaterialTheme.typography.headlineMedium.copy(color = KenjiColors.Primary),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                StreakPill(
                    evaluation = state.streakEvaluation,
                    onClick = { showStreakHint = !showStreakHint },
                )
            }

            LiquidButton(
                onClick = onOpenQuickLog,
                style = LiquidButtonStyle.PRIMARY,
                minHeight = 48.dp,
                cornerRadius = 24.dp,
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
            ) {
                Icon(
                    imageVector = Lucide.Plus,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Text("Log")
            }
        }

        if (showStreakHint) {
            Text(
                text = state.streakEvaluation.microCopy,
                style = MaterialTheme.typography.labelMedium.copy(
                    color = if (state.streakEvaluation.status == StreakStatus.AT_RISK) {
                        KenjiColors.Amber
                    } else {
                        KenjiColors.Secondary
                    },
                ),
                modifier = Modifier.padding(top = 2.dp, bottom = 2.dp),
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        // Slot 2: Mode Strip + 1-line micro-hint (56.dp)
        KenjiSegmentedControl(
            options = DayMode.entries,
            selected = state.dayMode,
            label = { mode ->
                when (mode) {
                    DayMode.NORMAL -> "Normal"
                    DayMode.CRUNCH -> "Crunch"
                    DayMode.FLOOR -> "Floor"
                    DayMode.REST -> "Rest"
                }
            },
            onSelect = onSetDayMode,
            accentColor = { mode ->
                when (mode) {
                    DayMode.CRUNCH -> KenjiColors.Danger
                    DayMode.FLOOR -> KenjiColors.Amber
                    else -> KenjiColors.Primary
                }
            },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(4.dp))
        Text(
            text = state.schedulePlan.modeMicroHint,
            style = MaterialTheme.typography.labelMedium.copy(
                color = KenjiColors.Secondary,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Slot 3: Conditional Alert Strip (0.dp or 44.dp, max 1 compact pill)
        val topAlert = resolveTopAlert(state)
        if (topAlert != null && state.dayMode != DayMode.REST) {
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
            Spacer(modifier = Modifier.height(8.dp))
        }

        // Slot 4: Time-Aware Hero Card
        TimeAwareHeroCard(
            state = state,
            onOpenAnkiSheet = onOpenAnkiSheet,
            onOpenTimerSheet = onOpenTimerSheet,
            onPlusThirtySolve = onPlusThirtySolve,
            onPlusTwentyImmersion = onPlusTwentyImmersion,
            onLogFloorTwoMin = onLogFloorTwoMin,
            onSwitchToFloor = { onSetDayMode(DayMode.FLOOR) },
            onLogCommuteAudio = onLogCommuteAudio,
            onStopAndSaveTimer = onStopAndSaveTimer,
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Slot 5: Secondary Anchor Row (90.dp)
        val secondaryAlpha = if (state.dayMode == DayMode.FLOOR) 0.55f else 1f
        SecondaryAnchorRow(
            state = state,
            modifier = Modifier.graphicsLayer { alpha = secondaryAlpha },
            onTapOtherPillar = {
                val heroIsCbse = state.dayMode == DayMode.CRUNCH ||
                    state.schedulePlan.primaryFocus.kind == TodayBlockKind.MIDDAY_CBSE
                if (heroIsCbse) {
                    onOpenAnkiSheet()
                } else {
                    onJumpToStudy()
                }
            },
            onTapErrors = onJumpToErrors,
        )

        Spacer(modifier = Modifier.height(8.dp))

        // Slot 6: Backlog & Quick-Tap Strip (48.dp)
        BacklogAndTimerStrip(
            waitingCount = state.schedulePlan.waitingBlocks.size,
            timerRunning = state.timerRunning,
            onOpenBacklog = onOpenBacklogSheet,
            onOpenTimer = onOpenTimerSheet,
        )
    }
}

@Composable
private fun StreakPill(
    evaluation: StreakEvaluation,
    onClick: () -> Unit,
) {
    val bgColor: Color
    val borderColor: Color?
    val contentColor: Color
    val icon = when (evaluation.status) {
        StreakStatus.PROTECTED -> Lucide.Shield
        else -> Lucide.Flame
    }

    when (evaluation.status) {
        StreakStatus.UNLIT -> {
            bgColor = KenjiColors.SurfaceInset
            borderColor = KenjiColors.HairlineSubtle
            contentColor = KenjiColors.Secondary
        }
        StreakStatus.LIT -> {
            bgColor = KenjiColors.Primary
            borderColor = null
            contentColor = KenjiColors.OnPrimary
        }
        StreakStatus.PROTECTED -> {
            bgColor = KenjiColors.SurfaceElevated
            borderColor = KenjiColors.HairlineTop
            contentColor = KenjiColors.Primary
        }
        StreakStatus.AT_RISK -> {
            bgColor = KenjiColors.AmberSurface
            borderColor = KenjiColors.AmberRim
            contentColor = KenjiColors.Amber
        }
    }

    Box(
        modifier = Modifier
            .heightIn(min = 48.dp)
            .liquidPress(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            modifier = Modifier
                .height(32.dp)
                .clip(CircleShape)
                .background(bgColor)
                .then(
                    if (borderColor != null) {
                        Modifier.border(0.75.dp, borderColor, CircleShape)
                    } else {
                        Modifier
                    },
                )
                .padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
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
    val isDanger = alert is TodayAlert.Deadline || alert is TodayAlert.AnkiBrake
    val accent = if (isDanger) KenjiColors.Danger else KenjiColors.Amber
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
            .opaqueGlassCard(cornerRadius = 14.dp, isDanger = isDanger)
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
    onPlusThirtySolve: () -> Unit,
    onPlusTwentyImmersion: () -> Unit,
    onLogFloorTwoMin: () -> Unit,
    onSwitchToFloor: () -> Unit,
    onLogCommuteAudio: () -> Unit,
    onStopAndSaveTimer: () -> Unit,
) {
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .opaqueGlassCard(cornerRadius = 22.dp)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        when (state.dayMode) {
            DayMode.REST -> {
                Text(
                    text = "REST DAY",
                    style = MaterialTheme.typography.labelSmall.copy(color = KenjiColors.Muted),
                )
                Text(
                    text = "Rest Day Active",
                    style = MaterialTheme.typography.titleLarge.copy(color = KenjiColors.Primary),
                )
                Text(
                    text = "Streak and Comeback protected.",
                    style = MaterialTheme.typography.bodyMedium.copy(color = KenjiColors.Secondary),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                LiquidButton(
                    onClick = onLogCommuteAudio,
                    style = LiquidButtonStyle.SECONDARY,
                    minHeight = 48.dp,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Log Commute Audio (20m)")
                }
            }

            DayMode.FLOOR -> {
                val floorMet = state.ankiTotalReviews > 0 || state.ankiTotalDurationSec >= 120
                Text(
                    text = "FLOOR MODE",
                    style = MaterialTheme.typography.labelSmall.copy(color = KenjiColors.Amber),
                )
                Text(
                    text = "2-Minute Anki Floor",
                    style = MaterialTheme.typography.titleLarge.copy(color = KenjiColors.Primary),
                )
                Text(
                    text = if (floorMet) "Floor locked for today." else "1 card or 2m protects your chain.",
                    style = MaterialTheme.typography.bodyMedium.copy(color = KenjiColors.Secondary),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    LiquidButton(
                        onClick = onLogFloorTwoMin,
                        style = LiquidButtonStyle.PRIMARY,
                        minHeight = 48.dp,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(if (floorMet) "Floor Met" else "Lock 2-Min Floor")
                    }
                    LiquidButton(
                        onClick = onOpenAnkiSheet,
                        style = LiquidButtonStyle.SECONDARY,
                        minHeight = 48.dp,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text("Open Anki")
                    }
                }
            }

            DayMode.CRUNCH, DayMode.NORMAL -> {
                val block = state.schedulePlan.primaryFocus
                val windowLabel = state.schedulePlan.window.label
                when (block.kind) {
                    TodayBlockKind.MORNING_ANKI,
                    TodayBlockKind.NIGHT_ANKI_WRAP -> {
                        val isNight = block.kind == TodayBlockKind.NIGHT_ANKI_WRAP
                        val dueCount = state.ankiLiveSummary.totalDueCount
                        val langLabel = if (state.languagePhase.name.startsWith("JP")) "Kaishi 1.5k" else "Korean"
                        val allDone = isNight && dueCount == 0 && state.ankiTotalDurationSec > 0

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "NOW · $windowLabel",
                                style = MaterialTheme.typography.labelSmall.copy(color = KenjiColors.Muted),
                            )
                            if (state.forceZeroNewCards) {
                                Text(
                                    text = "0 New Cards",
                                    style = MaterialTheme.typography.labelMedium.copy(color = KenjiColors.Danger),
                                )
                            }
                        }

                        Text(
                            text = if (allDone) "Day Ready to Close" else block.title,
                            style = MaterialTheme.typography.titleLarge.copy(color = KenjiColors.Primary),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )

                        Text(
                            text = if (allDone) {
                                "${KenjiFormatters.formatDurationShort(state.ankiTotalDurationSec)} logged"
                            } else {
                                "$dueCount due · $langLabel"
                            },
                            style = MaterialTheme.typography.displaySmall.copy(color = KenjiColors.Primary),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )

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
                            if (isNight && dueCount == 0) {
                                LiquidButton(
                                    onClick = onOpenAnkiSheet,
                                    style = LiquidButtonStyle.PRIMARY,
                                    minHeight = 48.dp,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text("Confirm Anki")
                                }
                                LiquidButton(
                                    onClick = onSwitchToFloor,
                                    style = LiquidButtonStyle.SECONDARY,
                                    minHeight = 48.dp,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text("Switch to Floor")
                                }
                            } else {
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
                                LiquidButton(
                                    onClick = onOpenAnkiSheet,
                                    style = LiquidButtonStyle.PRIMARY,
                                    minHeight = 48.dp,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text("Confirm")
                                }
                            }
                        }
                    }

                    TodayBlockKind.EVENING_IMMERSION -> {
                        val targetSec = block.targetSec.coerceAtLeast(1)
                        val progress = (block.loggedSec.toFloat() / targetSec.toFloat()).coerceIn(0f, 1f)

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "NOW · $windowLabel",
                                style = MaterialTheme.typography.labelSmall.copy(color = KenjiColors.Muted),
                            )
                            Text(
                                text = "${KenjiFormatters.formatDurationShort(block.loggedSec)} / ${KenjiFormatters.formatDurationShort(targetSec)}",
                                style = KenjiTabularCounter.copy(color = KenjiColors.Secondary),
                            )
                        }

                        Text(
                            text = block.title,
                            style = MaterialTheme.typography.titleLarge.copy(color = KenjiColors.Primary),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )

                        val remainingMin = ((targetSec - block.loggedSec).coerceAtLeast(0)) / 60
                        Text(
                            text = if (remainingMin > 0) "${remainingMin}m left today" else "Target complete",
                            style = MaterialTheme.typography.displaySmall.copy(color = KenjiColors.Primary),
                            maxLines = 1,
                        )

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
                            LiquidButton(
                                onClick = onOpenTimerSheet,
                                style = LiquidButtonStyle.SECONDARY,
                                minHeight = 48.dp,
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Lucide.Play, contentDescription = null, modifier = Modifier.size(14.dp))
                                Text("Start Timer")
                            }
                            LiquidButton(
                                onClick = onPlusTwentyImmersion,
                                style = LiquidButtonStyle.PRIMARY,
                                minHeight = 48.dp,
                                modifier = Modifier.weight(1f),
                            ) {
                                Text("+20m Input")
                            }
                        }
                    }

                    TodayBlockKind.MIDDAY_CBSE,
                    TodayBlockKind.FLOOR_ANKI,
                    TodayBlockKind.REST_DAY -> {
                        val targetSec = state.targets.cbseTargetSec.coerceAtLeast(1)
                        val progress = (state.cbseLoggedSec.toFloat() / targetSec.toFloat()).coerceIn(0f, 1f)
                        val chapterHeading = state.nextAttackChapter?.let {
                            "${KenjiFormatters.shortSubjectName(it.subjectId)} · ${it.title}"
                        } ?: block.title

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = if (state.dayMode == DayMode.CRUNCH) "NOW · CRUNCH CBSE" else "NOW · $windowLabel",
                                style = MaterialTheme.typography.labelSmall.copy(color = KenjiColors.Muted),
                            )
                            val ratioText = if (state.videoSec > 0) {
                                val solveMin = state.solveSec / 60
                                val vidMin = state.videoSec / 60
                                "Pen $solveMin:$vidMin Vid"
                            } else {
                                "Pen > Screen"
                            }
                            Text(
                                text = ratioText,
                                style = KenjiTabularCounter.copy(
                                    color = if (state.totalSolveDeficitSec > 0) KenjiColors.Amber else KenjiColors.Secondary,
                                ),
                            )
                        }

                        Text(
                            text = chapterHeading,
                            style = MaterialTheme.typography.titleLarge.copy(color = KenjiColors.Primary),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )

                        Text(
                            text = "${KenjiFormatters.formatDurationShort(state.cbseLoggedSec)} / ${KenjiFormatters.formatDurationShort(targetSec)}",
                            style = MaterialTheme.typography.displaySmall.copy(color = KenjiColors.Primary),
                            maxLines = 1,
                        )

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
                            LiquidButton(
                                onClick = onOpenTimerSheet,
                                style = LiquidButtonStyle.SECONDARY,
                                minHeight = 48.dp,
                                modifier = Modifier.weight(1f),
                            ) {
                                Icon(Lucide.Play, contentDescription = null, modifier = Modifier.size(14.dp))
                                Text("Start Timer")
                            }
                            LiquidButton(
                                onClick = onPlusThirtySolve,
                                style = LiquidButtonStyle.PRIMARY,
                                minHeight = 48.dp,
                                modifier = Modifier.weight(1f),
                            ) {
                                Text("+30m Solve")
                            }
                        }
                    }
                }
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
                .background(KenjiColors.Primary),
        )
    }
}

/**
 * Isolated 1-second timer leaf so the rest of TodayScreen never recomposes per second.
 */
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
                    .background(KenjiColors.Amber, CircleShape),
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
                .background(KenjiColors.Primary)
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
    val heroIsCbse = state.dayMode == DayMode.CRUNCH ||
        state.schedulePlan.primaryFocus.kind == TodayBlockKind.MIDDAY_CBSE

    Row(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        // Left: Other Pillar Summary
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

        // Right: Errors Due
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
                            .background(KenjiColors.Danger, CircleShape),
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
private fun BacklogAndTimerStrip(
    waitingCount: Int,
    timerRunning: Boolean,
    onOpenBacklog: () -> Unit,
    onOpenTimer: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        if (waitingCount > 0) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(KenjiColors.SurfaceElevated)
                    .liquidPress(onClick = onOpenBacklog)
                    .padding(horizontal = 14.dp),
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
                    .weight(1f)
                    .height(48.dp)
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Text(
                    text = "All caught up",
                    style = MaterialTheme.typography.bodyMedium.copy(color = KenjiColors.Muted),
                    maxLines = 1,
                )
            }
        }

        LiquidButton(
            onClick = onOpenTimer,
            style = LiquidButtonStyle.SECONDARY,
            minHeight = 48.dp,
            cornerRadius = 24.dp,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
        ) {
            Icon(
                imageVector = Lucide.Clock,
                contentDescription = null,
                modifier = Modifier.size(15.dp),
            )
            Text(if (timerRunning) "Running" else "Timer")
        }
    }
}

@Composable
private fun QuickLogSheetContent(
    state: TodayUiState,
    onSave: (Pillar, SubjectId?, ChapterId?, SessionKind, Int) -> Unit,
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
    val defaultActivity = remember(window) {
        when (window) {
            IstWindow.MORNING, IstWindow.NIGHT -> "anki"
            IstWindow.EVENING, IstWindow.MIDDAY -> "immersion"
        }
    }
    val defaultDuration = remember(window) {
        when (window) {
            IstWindow.MORNING, IstWindow.NIGHT -> 15
            IstWindow.MIDDAY, IstWindow.EVENING -> 30
        }
    }

    var pillar by remember { mutableStateOf(defaultPillar) }
    var selectedSubject by remember { mutableStateOf(defaultSubject) }
    var selectedActivity by remember { mutableStateOf(defaultActivity) }
    var selectedCbseKind by remember { mutableStateOf(SessionKind.SOLVE) }
    var selectedLangModeIdx by remember { mutableIntStateOf(if (defaultActivity == "anki") 2 else 0) }
    var selectedMin by remember { mutableIntStateOf(defaultDuration) }
    var showCustomField by remember { mutableStateOf(false) }
    var customMinText by remember { mutableStateOf("") }

    val windowTitle = when (window) {
        IstWindow.MORNING -> "Morning"
        IstWindow.MIDDAY -> "Midday"
        IstWindow.EVENING -> "Evening"
        IstWindow.NIGHT -> "Night"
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
                text = "Quick Log",
                style = MaterialTheme.typography.titleLarge.copy(color = KenjiColors.Primary),
                textAlign = TextAlign.Center,
            )
            Text(
                text = "Pre-filled for $windowTitle",
                style = MaterialTheme.typography.labelMedium.copy(color = KenjiColors.Secondary),
                textAlign = TextAlign.Center,
            )
        }

        KenjiSegmentedControl(
            options = listOf(Pillar.CBSE, Pillar.LANGUAGE),
            selected = pillar,
            label = { if (it == Pillar.CBSE) "CBSE" else "Language" },
            onSelect = { pillar = it },
            modifier = Modifier.fillMaxWidth(),
        )

        if (pillar == Pillar.CBSE) {
            // Symmetrical 2x3 Subject Grid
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
                                minHeight = 48.dp,
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(item.label)
                            }
                        }
                    }
                }
            }

            // 3-up CBSE Mode Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                CBSE_MODE_OPTIONS.forEach { modeOpt ->
                    LiquidChip(
                        selected = selectedCbseKind == modeOpt.kind,
                        onClick = { selectedCbseKind = modeOpt.kind },
                        minHeight = 44.dp,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(modeOpt.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }

            if (selectedCbseKind == SessionKind.VIDEO) {
                Text(
                    text = "Requires 2:1 Pen solving after",
                    style = MaterialTheme.typography.labelMedium.copy(color = KenjiColors.Amber),
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        } else {
            // Symmetrical 2x2 Language Activity Grid
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LANG_ACTIVITY_OPTIONS.chunked(2).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        rowItems.forEach { item ->
                            LiquidChip(
                                selected = selectedActivity == item.key,
                                onClick = { selectedActivity = item.key },
                                minHeight = 48.dp,
                                modifier = Modifier.weight(1f),
                            ) {
                                Text(item.label, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }

            // 3-up Language Mode Row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                LANG_MODE_OPTIONS.forEachIndexed { idx, modeOpt ->
                    LiquidChip(
                        selected = selectedLangModeIdx == idx,
                        onClick = { selectedLangModeIdx = idx },
                        minHeight = 44.dp,
                        modifier = Modifier.weight(1f),
                    ) {
                        Text(modeOpt.label, maxLines = 1)
                    }
                }
            }
        }

        // Symmetrical Duration Row (4 equal chips + compact Custom)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            DURATION_PRESETS.forEach { mins ->
                LiquidChip(
                    selected = !showCustomField && selectedMin == mins,
                    onClick = {
                        selectedMin = mins
                        showCustomField = false
                        customMinText = ""
                    },
                    minHeight = 44.dp,
                    modifier = Modifier.weight(1f),
                ) {
                    Text("${mins}m", style = KenjiTabularCounter)
                }
            }
            LiquidChip(
                selected = showCustomField,
                onClick = { showCustomField = !showCustomField },
                minHeight = 44.dp,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp),
            ) {
                Text("Custom")
            }
        }

        if (showCustomField) {
            KenjiTonalField(
                value = customMinText,
                onValueChange = { customMinText = it.filter(Char::isDigit) },
                label = "Custom Minutes",
                placeholder = "e.g. 90",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
        }

        val finalMinutes = if (showCustomField) {
            customMinText.toIntOrNull() ?: 0
        } else {
            selectedMin
        }

        val ctaLabel = if (pillar == Pillar.CBSE) {
            val subLabel = CBSE_SUBJECT_OPTIONS.firstOrNull { it.id == selectedSubject }?.label ?: "CBSE"
            val kindLabel = when (selectedCbseKind) {
                SessionKind.SOLVE -> "Solve"
                SessionKind.VIDEO -> "Video"
                SessionKind.MOCK -> "Mock"
                else -> "Study"
            }
            "Save ${finalMinutes}m $subLabel $kindLabel"
        } else {
            val actLabel = LANG_ACTIVITY_OPTIONS.firstOrNull { it.key == selectedActivity }?.label ?: "Language"
            "Save ${finalMinutes}m $actLabel"
        }

        KenjiCapsuleButton(
            text = ctaLabel,
            onClick = {
                val resolvedKind = if (pillar == Pillar.CBSE) {
                    selectedCbseKind
                } else {
                    when (selectedActivity) {
                        "anki" -> SessionKind.ANKI
                        "output" -> SessionKind.OUTPUT
                        else -> LANG_MODE_OPTIONS.getOrNull(selectedLangModeIdx)?.kind ?: SessionKind.IMMERSION
                    }
                }
                onSave(
                    pillar,
                    if (pillar == Pillar.CBSE) SubjectId(selectedSubject) else null,
                    null,
                    resolvedKind,
                    finalMinutes,
                )
            },
            enabled = finalMinutes > 0,
            modifier = Modifier.fillMaxWidth(),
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

    var selectedRawDeck by remember(deckOptions) {
        mutableStateOf(
            state.ankiSnapshots.firstOrNull()?.deckName
                ?: deckOptions.first().rawDeckName,
        )
    }
    val isZeroDuePreComplete = state.ankiLiveSummary.totalDueCount == 0 && state.ankiTotalDurationSec == 0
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

        // Clean Deck Selector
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

        // Symmetrical 2x2 Metric Grid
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
                        style = MaterialTheme.typography.labelSmall.copy(color = KenjiColors.Danger),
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

        if (isZeroDuePreComplete) {
            LiquidButton(
                onClick = {
                    onSave(
                        selectedRawDeck,
                        12,
                        0,
                        reviews.toIntOrNull()?.coerceAtLeast(1) ?: 1,
                    )
                },
                style = LiquidButtonStyle.SECONDARY,
                minHeight = 46.dp,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Confirm 12m")
            }
        }

        KenjiCapsuleButton(
            text = "Confirm Anki",
            onClick = {
                onSave(
                    selectedRawDeck,
                    durationMin.toIntOrNull() ?: 0,
                    newCards.toIntOrNull() ?: 0,
                    reviews.toIntOrNull() ?: 0,
                )
            },
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(6.dp))
    }
}

@Composable
private fun BacklogMakeupSheetContent(
    waitingBlocks: List<TodayScheduleBlock>,
    onLogNow: (TodayScheduleBlock) -> Unit,
    onSkipToday: (TodayScheduleBlock) -> Unit,
    onDismiss: () -> Unit,
) {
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
                                minHeight = 40.dp,
                            ) {
                                Text("Skip Today")
                            }
                            LiquidChip(
                                selected = true,
                                onClick = { onLogNow(block) },
                                minHeight = 40.dp,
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
                CBSE_MODE_OPTIONS.forEach { modeOpt ->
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
                    text = "Requires 2:1 Pen solving after",
                    style = MaterialTheme.typography.labelMedium.copy(color = KenjiColors.Amber),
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
                            .background(if (isChecked) KenjiColors.Primary else KenjiColors.SurfaceInset),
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
