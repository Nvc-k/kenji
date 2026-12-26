package com.kenji.app.ui.today

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.CircleAlert
import com.composables.icons.lucide.Clock
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Play
import com.composables.icons.lucide.Plus
import com.composables.icons.lucide.Square
import com.composables.icons.lucide.Trash2
import com.kenji.app.data.anki.AnkiReadResult
import com.kenji.app.data.local.entity.StudySessionEntity
import com.kenji.app.ui.KenjiCapsuleButton
import com.kenji.app.ui.KenjiColors
import com.kenji.app.ui.KenjiFormatters
import com.kenji.app.ui.KenjiHairlineDivider
import com.kenji.app.ui.KenjiInsetGroup
import com.kenji.app.ui.KenjiSegmentedControl
import com.kenji.app.ui.KenjiSheetOverlay
import com.kenji.app.ui.KenjiTonalField
import com.kenji.app.ui.KenjiTypographyMono
import com.kenji.app.ui.LiquidButton
import com.kenji.app.ui.LiquidButtonStyle
import com.kenji.app.ui.LiquidChip
import com.kenji.app.ui.liquidPress
import com.kenji.app.ui.opaqueGlassCard
import com.kenji.app.ui.viewmodel.ActiveDeadlineBanner
import com.kenji.app.ui.viewmodel.TodayUiState
import com.kenji.domain.model.ChapterId
import com.kenji.domain.model.DayMode
import com.kenji.domain.model.DeadlineSeverity
import com.kenji.domain.model.Pillar
import com.kenji.domain.model.ScheduleTier
import com.kenji.domain.model.SessionKind
import com.kenji.domain.model.StudyPhase
import com.kenji.domain.model.SubjectId
import kotlinx.serialization.json.Json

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
    onJumpToErrors: () -> Unit,
    onJumpToStudy: () -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    var showQuickLogSheet by remember { mutableStateOf(false) }
    var showAnkiSheet by remember { mutableStateOf(false) }
    var showTimerSheet by remember { mutableStateOf(false) }
    var activeDeadlineSheet by remember { mutableStateOf<ActiveDeadlineBanner?>(null) }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = contentPadding.calculateTopPadding() + 12.dp,
                bottom = contentPadding.calculateBottomPadding() + 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "today_header", contentType = "header") {
                TodayHeaderRow(
                    state = state,
                    onJumpToStudy = onJumpToStudy,
                    onOpenQuickLog = { showQuickLogSheet = true }
                )
            }

            item(key = "day_mode_switcher", contentType = "segmented") {
                KenjiSegmentedControl(
                    options = DayMode.entries,
                    selected = state.dayMode,
                    label = { it.name },
                    onSelect = onSetDayMode,
                    accentColor = { mode ->
                        if (mode == DayMode.CRUNCH) KenjiColors.Danger else KenjiColors.Primary
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }

            // Escalation & Guardrail Stack (Max 2 visible)
            val guardrails = buildList {
                state.activeDeadlines.firstOrNull { !it.isAcknowledged }?.let { d ->
                    add(GuardrailItem.Deadline(d))
                }
                if (state.brakeState.name == "NEW_CARDS_LOCKED") {
                    add(GuardrailItem.AnkiBrake(state.ankiTotalDurationSec))
                }
                if (state.comebackRemainingDays > 0) {
                    add(GuardrailItem.Comeback(state.comebackRemainingDays))
                }
            }.take(2)

            items(
                items = guardrails,
                key = { item ->
                    when (item) {
                        is GuardrailItem.Deadline -> "deadline_${item.banner.entity.id}"
                        is GuardrailItem.AnkiBrake -> "anki_brake"
                        is GuardrailItem.Comeback -> "comeback_rule"
                    }
                },
                contentType = { "guardrail" }
            ) { item ->
                when (item) {
                    is GuardrailItem.Deadline -> DeadlineBannerCard(
                        banner = item.banner,
                        onOpenChecklist = { activeDeadlineSheet = item.banner }
                    )
                    is GuardrailItem.AnkiBrake -> GuardrailCard(
                        title = "Anki >22m Brake Active",
                        subtitle = "Set New Cards = 0 until a Normal/Crunch day logs <15m (${KenjiFormatters.formatDurationShort(item.todaySec)} today)."
                    )
                    is GuardrailItem.Comeback -> GuardrailCard(
                        title = "Comeback Rule (Recovery: ${item.remainingDays}d left)",
                        subtitle = "Due reviews only, 0 new cards for 2 active Anki days."
                    )
                }
            }

            if (state.timerRunning) {
                item(key = "active_timer_card", contentType = "timer_banner") {
                    ActiveTimerCard(
                        elapsedSec = state.timerElapsedSec,
                        kind = state.timerKind,
                        subjectId = state.timerSubjectId,
                        onOpenTimerSheet = { showTimerSheet = true },
                        onStopAndSave = onStopAndSaveTimer
                    )
                }
            }

            if (state.dayMode == DayMode.FLOOR) {
                item(key = "floor_mode_card", contentType = "floor_card") {
                    FloorModeCard(
                        ankiReviews = state.ankiTotalReviews,
                        ankiDurationSec = state.ankiTotalDurationSec,
                        onOpenAnki = { showAnkiSheet = true },
                        onLogTwoMin = {
                            onLogManualAnki("Korean::어휘::500 Words", 2, 0, 1)
                        }
                    )
                }
            } else if (state.dayMode == DayMode.REST) {
                item(key = "rest_mode_card", contentType = "rest_card") {
                    RestModeCard()
                }
            } else {
                item(key = "cbse_priority_card", contentType = "cbse_card") {
                    CbsePriorityCard(
                        state = state,
                        onStartTimer = { showTimerSheet = true },
                        onPlusThirtySolve = onLogThirtyMinSolve,
                        onLogDeficitSolve = {
                            val deficitMin = ((state.totalSolveDeficitSec + 59) / 60).coerceAtLeast(15)
                            val sub = state.penOverScreenSummaries.firstOrNull { it.hasDeficit }?.subjectId
                                ?: SubjectId("041")
                            onQuickLog(Pillar.CBSE, sub, null, SessionKind.SOLVE, deficitMin)
                        }
                    )
                }
            }

            if (state.dayMode != DayMode.FLOOR) {
                item(key = "language_anki_card", contentType = "language_card") {
                    LanguageAnkiCard(
                        state = state,
                        onOpenAnkiSheet = { showAnkiSheet = true },
                        onRefreshAnki = onRefreshAnki,
                        onToggleBlock = onToggleLangBlock
                    )
                }
            }

            if (state.errorsDueCount > 0) {
                item(key = "errors_due_strip", contentType = "errors_strip") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .opaqueGlassCard(cornerRadius = 18.dp, isDanger = false)
                            .liquidPress(onClick = onJumpToErrors)
                            .padding(horizontal = 16.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(8.dp)
                                    .background(KenjiColors.Danger, CircleShape)
                            )
                            Text(
                                text = "${state.errorsDueCount} error${if (state.errorsDueCount == 1) "" else "s"} due for blind re-solve",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = KenjiColors.Primary,
                                    fontWeight = FontWeight.Medium
                                )
                            )
                        }
                        Icon(
                            imageVector = Lucide.ChevronRight,
                            contentDescription = "Open Errors",
                            tint = KenjiColors.Secondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }

            if (state.sessions.isNotEmpty()) {
                item(key = "sessions_header", contentType = "section_header") {
                    Text(
                        text = "TODAY'S SESSIONS",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = KenjiColors.Muted,
                            letterSpacing = 0.6.sp
                        ),
                        modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                    )
                }

                items(
                    items = state.sessions,
                    key = { it.id },
                    contentType = { "session_row" }
                ) { session ->
                    SessionRowCard(
                        session = session,
                        onDelete = { onSoftDeleteSession(session.id) }
                    )
                }
            }
        }

        KenjiSheetOverlay(
            visible = showQuickLogSheet,
            onDismiss = { showQuickLogSheet = false }
        ) {
            QuickLogSheetContent(
                state = state,
                onSave = { pillar, subjectId, chapterId, kind, mins ->
                    onQuickLog(pillar, subjectId, chapterId, kind, mins)
                    showQuickLogSheet = false
                },
                onDismiss = { showQuickLogSheet = false }
            )
        }

        KenjiSheetOverlay(
            visible = showAnkiSheet,
            onDismiss = { showAnkiSheet = false }
        ) {
            AnkiConfirmSheetContent(
                state = state,
                onSave = { deck, mins, newCards, reviews ->
                    onLogManualAnki(deck, mins, newCards, reviews)
                    showAnkiSheet = false
                },
                onDismiss = { showAnkiSheet = false }
            )
        }

        KenjiSheetOverlay(
            visible = showTimerSheet,
            onDismiss = { showTimerSheet = false }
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
                }
            )
        }

        KenjiSheetOverlay(
            visible = activeDeadlineSheet != null,
            onDismiss = { activeDeadlineSheet = null }
        ) {
            activeDeadlineSheet?.let { banner ->
                DeadlineChecklistSheetContent(
                    banner = banner,
                    onAcknowledge = {
                        onAcknowledgeDeadline(banner.entity.id)
                        activeDeadlineSheet = null
                    },
                    onDismiss = { activeDeadlineSheet = null }
                )
            }
        }
    }
}

private sealed interface GuardrailItem {
    data class Deadline(val banner: ActiveDeadlineBanner) : GuardrailItem
    data class AnkiBrake(val todaySec: Int) : GuardrailItem
    data class Comeback(val remainingDays: Int) : GuardrailItem
}

@Composable
private fun TodayHeaderRow(
    state: TodayUiState,
    onJumpToStudy: () -> Unit,
    onOpenQuickLog: () -> Unit
) {
    val tierTag = if (state.activeTier == ScheduleTier.TIER_2_PRE_JOB) "T2" else "T1"
    val phaseTag = when (state.studyPhase) {
        StudyPhase.BASE_MATH_A -> "Math A"
        StudyPhase.BASE_MATH_B -> "Math B"
        StudyPhase.BRANCH_A_JULY_SPRINT -> "Jul 27"
        StudyPhase.CBSE_PASSED_5_OF_6 -> "5/6"
        StudyPhase.BRANCH_B_2028_FLOOR -> "2028 Floor"
        StudyPhase.BRANCH_B_SEP_OCT -> "Sep-Oct"
        StudyPhase.BRANCH_B_NOV_DEC -> "Nov-Dec"
        StudyPhase.BRANCH_B_JAN_2028 -> "Jan 28"
        StudyPhase.BRANCH_B_EXAMS_FEB_MAR_2028 -> "Exams"
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(
                text = KenjiFormatters.formatHeaderDate(state.todayIst),
                style = MaterialTheme.typography.titleLarge.copy(color = KenjiColors.Primary)
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(KenjiColors.SurfaceInset)
                    .liquidPress(onClick = onJumpToStudy)
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                Text(
                    text = "$tierTag · $phaseTag",
                    style = KenjiTypographyMono.copy(color = KenjiColors.Secondary)
                )
            }
        }

        LiquidButton(
            onClick = onOpenQuickLog,
            style = LiquidButtonStyle.PRIMARY,
            minHeight = 48.dp,
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
        ) {
            Icon(
                imageVector = Lucide.Plus,
                contentDescription = null,
                modifier = Modifier.size(16.dp)
            )
            Text("Quick Log")
        }
    }
}

@Composable
private fun DeadlineBannerCard(
    banner: ActiveDeadlineBanner,
    onOpenChecklist: () -> Unit
) {
    val isDanger = banner.severity == DeadlineSeverity.RED_ALERT || banner.severity == DeadlineSeverity.FINAL_CHECK
    val dLabel = if (banner.daysRemaining >= 0) "D-${banner.daysRemaining}" else "D+${-banner.daysRemaining}"
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .opaqueGlassCard(cornerRadius = 20.dp, isDanger = isDanger)
            .liquidPress(onClick = onOpenChecklist)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Lucide.CircleAlert,
                    contentDescription = null,
                    tint = if (isDanger) KenjiColors.Danger else KenjiColors.Primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = banner.severity.name.replace('_', ' '),
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = if (isDanger) KenjiColors.Danger else KenjiColors.Primary,
                        fontWeight = FontWeight.SemiBold
                    )
                )
            }
            Text(
                text = dLabel,
                style = KenjiTypographyMono.copy(
                    color = if (isDanger) KenjiColors.Danger else KenjiColors.Primary,
                    fontWeight = FontWeight.Medium
                )
            )
        }
        Text(
            text = banner.entity.title,
            style = MaterialTheme.typography.bodyMedium.copy(color = KenjiColors.Primary),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )
        Text(
            text = "Tap to verify mandatory checklist",
            style = MaterialTheme.typography.labelMedium.copy(color = KenjiColors.Secondary)
        )
    }
}

@Composable
private fun GuardrailCard(
    title: String,
    subtitle: String
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .opaqueGlassCard(cornerRadius = 20.dp, isDanger = true)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = Lucide.CircleAlert,
                contentDescription = null,
                tint = KenjiColors.Danger,
                modifier = Modifier.size(16.dp)
            )
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium.copy(color = KenjiColors.Danger)
            )
        }
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium.copy(color = KenjiColors.Secondary)
        )
    }
}

@Composable
private fun ActiveTimerCard(
    elapsedSec: Int,
    kind: SessionKind,
    subjectId: String?,
    onOpenTimerSheet: () -> Unit,
    onStopAndSave: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .opaqueGlassCard(cornerRadius = 20.dp)
            .liquidPress(onClick = onOpenTimerSheet)
            .padding(16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "ACTIVE TIMER · ${KenjiFormatters.shortSubjectName(subjectId)} ${kind.name}",
                style = MaterialTheme.typography.labelSmall.copy(
                    color = KenjiColors.Secondary,
                    letterSpacing = 0.6.sp
                )
            )
            Text(
                text = KenjiFormatters.formatChronometer(elapsedSec),
                style = KenjiTypographyMono.copy(
                    fontSize = 24.sp,
                    lineHeight = 28.sp,
                    color = KenjiColors.Primary,
                    fontWeight = FontWeight.Medium
                )
            )
        }
        LiquidButton(
            onClick = onStopAndSave,
            style = LiquidButtonStyle.PRIMARY,
            minHeight = 48.dp
        ) {
            Icon(Lucide.Square, contentDescription = null, modifier = Modifier.size(14.dp))
            Text("Finish")
        }
    }
}

@Composable
private fun FloorModeCard(
    ankiReviews: Int,
    ankiDurationSec: Int,
    onOpenAnki: () -> Unit,
    onLogTwoMin: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .opaqueGlassCard(cornerRadius = 22.dp)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "2-Minute Floor",
            style = MaterialTheme.typography.titleMedium.copy(color = KenjiColors.Primary)
        )
        Text(
            text = "Open AnkiDroid (>=1 card) or log 2m to protect the chain. No guilt, no red badges.",
            style = MaterialTheme.typography.bodyMedium.copy(color = KenjiColors.Secondary)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            LiquidButton(
                onClick = onLogTwoMin,
                style = LiquidButtonStyle.PRIMARY,
                modifier = Modifier.weight(1f)
            ) {
                Text(if (ankiReviews > 0 || ankiDurationSec >= 120) "Floor Met" else "Log 2m Floor")
            }
            LiquidButton(
                onClick = onOpenAnki,
                style = LiquidButtonStyle.SECONDARY,
                modifier = Modifier.weight(1f)
            ) {
                Text("Anki Entry")
            }
        }
    }
}

@Composable
private fun RestModeCard() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .opaqueGlassCard(cornerRadius = 22.dp)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Text(
            text = "Rest Day — Protected",
            style = MaterialTheme.typography.titleMedium.copy(color = KenjiColors.Primary)
        )
        Text(
            text = "Excluded from Comeback Rule missed-day count. Optional commute audio below.",
            style = MaterialTheme.typography.bodyMedium.copy(color = KenjiColors.Secondary)
        )
    }
}

@Composable
private fun CbsePriorityCard(
    state: TodayUiState,
    onStartTimer: () -> Unit,
    onPlusThirtySolve: () -> Unit,
    onLogDeficitSolve: () -> Unit
) {
    val targetSec = state.targets.cbseTargetSec.coerceAtLeast(1)
    val progress = (state.cbseLoggedSec.toFloat() / targetSec.toFloat()).coerceIn(0f, 1f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .opaqueGlassCard(cornerRadius = 22.dp)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "CBSE PRIORITY",
                style = MaterialTheme.typography.labelSmall.copy(
                    color = KenjiColors.Muted,
                    letterSpacing = 0.6.sp
                )
            )
            Text(
                text = "${KenjiFormatters.formatDurationShort(state.cbseLoggedSec)} / ${KenjiFormatters.formatDurationShort(state.targets.cbseTargetSec)}",
                style = KenjiTypographyMono.copy(color = KenjiColors.Primary)
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
                .background(KenjiColors.SurfaceInset)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(progress)
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(KenjiColors.Primary)
            )
        }

        val chapterText = state.nextAttackChapter?.let {
            "${KenjiFormatters.shortSubjectName(it.subjectId)} · #${it.attackOrder} ${it.title}"
        } ?: "Math (041) · Active Solve Block"

        Text(
            text = chapterText,
            style = MaterialTheme.typography.titleMedium.copy(color = KenjiColors.Primary),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis
        )

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            LiquidButton(
                onClick = onStartTimer,
                style = LiquidButtonStyle.SECONDARY,
                modifier = Modifier.weight(1f)
            ) {
                Icon(Lucide.Play, contentDescription = null, modifier = Modifier.size(14.dp))
                Text("Start Timer")
            }
            LiquidButton(
                onClick = onPlusThirtySolve,
                style = LiquidButtonStyle.PRIMARY,
                modifier = Modifier.weight(1f)
            ) {
                Text("+30m Solve")
            }
        }

        if (state.totalSolveDeficitSec > 0) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .opaqueGlassCard(cornerRadius = 14.dp, isDanger = true)
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Solve deficit: ${KenjiFormatters.formatDurationShort(state.totalSolveDeficitSec)} needed",
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = KenjiColors.Danger,
                            fontWeight = FontWeight.SemiBold
                        )
                    )
                    Text(
                        text = "Pen > Screen 2:1 rule",
                        style = MaterialTheme.typography.labelSmall.copy(color = KenjiColors.Secondary)
                    )
                }
                LiquidChip(
                    selected = true,
                    isAlert = true,
                    onClick = onLogDeficitSolve,
                    minHeight = 40.dp
                ) {
                    Text("Log Solve")
                }
            }
        }
    }
}

@Composable
private fun LanguageAnkiCard(
    state: TodayUiState,
    onOpenAnkiSheet: () -> Unit,
    onRefreshAnki: () -> Unit,
    onToggleBlock: (String, Int) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .opaqueGlassCard(cornerRadius = 22.dp)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "LANGUAGE & ANKI",
                style = MaterialTheme.typography.labelSmall.copy(
                    color = KenjiColors.Muted,
                    letterSpacing = 0.6.sp
                )
            )
            Text(
                text = "${KenjiFormatters.formatDurationShort(state.langLoggedSec)} / ${KenjiFormatters.formatDurationShort(state.targets.languageTargetSec)}",
                style = KenjiTypographyMono.copy(color = KenjiColors.Primary)
            )
        }

        // AnkiDroid status row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .background(KenjiColors.SurfaceInset)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp)
            ) {
                val ankiSummary = if (state.ankiTotalDurationSec > 0 || state.ankiTotalReviews > 0) {
                    "${KenjiFormatters.formatDurationShort(state.ankiTotalDurationSec)} · ${state.ankiTotalReviews} rev · ${state.ankiTotalNewCards} new"
                } else {
                    when (val res = state.ankiReadResult) {
                        is AnkiReadResult.Unavailable -> "AnkiDroid: ${res.reason.name.lowercase().replace('_', ' ')}"
                        else -> "Tap Confirm / Edit to log Anki"
                    }
                }
                Text(
                    text = "AnkiDroid",
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = KenjiColors.Primary,
                        fontWeight = FontWeight.SemiBold
                    )
                )
                Text(
                    text = ankiSummary,
                    style = KenjiTypographyMono.copy(color = KenjiColors.Secondary)
                )
            }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                LiquidChip(
                    selected = false,
                    onClick = onRefreshAnki,
                    minHeight = 44.dp
                ) {
                    Text("Sync")
                }
                LiquidChip(
                    selected = true,
                    onClick = onOpenAnkiSheet,
                    minHeight = 44.dp
                ) {
                    Text("Confirm")
                }
            }
        }

        if (state.tierBlockTemplates.isNotEmpty()) {
            KenjiInsetGroup(cornerRadius = 16.dp) {
                state.tierBlockTemplates.forEachIndexed { idx, block ->
                    val completion = state.langBlocks.firstOrNull { it.blockKey == block.key }
                    val completed = completion?.completed == true
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp)
                            .clickable { onToggleBlock(block.key, block.defaultMinutes) }
                            .padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(20.dp)
                                    .clip(CircleShape)
                                    .background(if (completed) KenjiColors.Primary else KenjiColors.SurfaceInset),
                                contentAlignment = Alignment.Center
                            ) {
                                if (completed) {
                                    Icon(
                                        imageVector = Lucide.Check,
                                        contentDescription = "Completed",
                                        tint = KenjiColors.OnPrimary,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                            }
                            Text(
                                text = block.label,
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = if (completed) KenjiColors.Secondary else KenjiColors.Primary
                                )
                            )
                        }
                        Text(
                            text = "${block.defaultMinutes}m",
                            style = KenjiTypographyMono.copy(color = KenjiColors.Secondary)
                        )
                    }
                    if (idx < state.tierBlockTemplates.lastIndex) {
                        KenjiHairlineDivider()
                    }
                }
            }
        }
    }
}

@Composable
private fun SessionRowCard(
    session: StudySessionEntity,
    onDelete: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .opaqueGlassCard(cornerRadius = 16.dp)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            val subjectPart = session.subjectId?.let { " · ${KenjiFormatters.shortSubjectName(it)}" }.orEmpty()
            Text(
                text = "${session.pillar}$subjectPart · ${session.mode}",
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = KenjiColors.Primary,
                    fontWeight = FontWeight.Medium
                )
            )
            Text(
                text = KenjiFormatters.formatDurationShort(session.durationSec),
                style = KenjiTypographyMono.copy(color = KenjiColors.Secondary)
            )
        }
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .liquidPress(onClick = onDelete),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Lucide.Trash2,
                contentDescription = "Undo session",
                tint = KenjiColors.Muted,
                modifier = Modifier.size(16.dp)
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun QuickLogSheetContent(
    state: TodayUiState,
    onSave: (Pillar, SubjectId?, ChapterId?, SessionKind, Int) -> Unit,
    onDismiss: () -> Unit
) {
    var pillar by remember { mutableStateOf(Pillar.CBSE) }
    var selectedSubject by remember { mutableStateOf("041") }
    var selectedKind by remember { mutableStateOf(SessionKind.SOLVE) }
    var selectedMin by remember { mutableIntStateOf(30) }
    var customMinText by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Text(
            text = "Quick Log Session",
            style = MaterialTheme.typography.titleLarge.copy(color = KenjiColors.Primary)
        )

        KenjiSegmentedControl(
            options = listOf(Pillar.CBSE, Pillar.LANGUAGE),
            selected = pillar,
            label = { it.name },
            onSelect = {
                pillar = it
                selectedKind = if (it == Pillar.CBSE) SessionKind.SOLVE else SessionKind.IMMERSION
            },
            modifier = Modifier.fillMaxWidth()
        )

        if (pillar == Pillar.CBSE) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                state.subjects.forEach { sub ->
                    LiquidChip(
                        selected = selectedSubject == sub.id,
                        onClick = { selectedSubject = sub.id },
                        minHeight = 42.dp
                    ) {
                        Text(KenjiFormatters.shortSubjectName(sub.id))
                    }
                }
            }
        }

        val kinds = if (pillar == Pillar.CBSE) {
            listOf(SessionKind.SOLVE, SessionKind.VIDEO, SessionKind.MOCK)
        } else {
            listOf(SessionKind.IMMERSION, SessionKind.ANKI, SessionKind.OUTPUT)
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            kinds.forEach { kind ->
                LiquidChip(
                    selected = selectedKind == kind,
                    onClick = { selectedKind = kind },
                    minHeight = 42.dp
                ) {
                    Text(kind.name)
                }
            }
        }

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(15, 25, 40, 60, 90).forEach { mins ->
                LiquidChip(
                    selected = customMinText.isBlank() && selectedMin == mins,
                    onClick = {
                        selectedMin = mins
                        customMinText = ""
                    },
                    minHeight = 42.dp
                ) {
                    Text("${mins}m")
                }
            }
        }

        KenjiTonalField(
            value = customMinText,
            onValueChange = { customMinText = it.filter { ch -> ch.isDigit() } },
            label = "Custom Minutes (Optional)",
            placeholder = "e.g. 45",
            isMono = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )

        val finalMinutes = customMinText.toIntOrNull() ?: selectedMin
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            KenjiCapsuleButton(
                text = "Cancel",
                onClick = onDismiss,
                isPrimary = false,
                modifier = Modifier.weight(1f)
            )
            KenjiCapsuleButton(
                text = "Save ${finalMinutes}m",
                onClick = {
                    onSave(
                        pillar,
                        if (pillar == Pillar.CBSE) SubjectId(selectedSubject) else null,
                        null,
                        selectedKind,
                        finalMinutes
                    )
                },
                enabled = finalMinutes > 0,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AnkiConfirmSheetContent(
    state: TodayUiState,
    onSave: (String, Int, Int, Int) -> Unit,
    onDismiss: () -> Unit
) {
    val defaultDeck = state.ankiSnapshots.firstOrNull()?.deckName ?: "Korean::어휘::500 Words"
    var deckName by remember { mutableStateOf(defaultDeck) }
    var durationMin by remember {
        mutableStateOf((state.ankiTotalDurationSec / 60).takeIf { it > 0 }?.toString() ?: "12")
    }
    var newCards by remember { mutableStateOf(state.ankiTotalNewCards.toString()) }
    var reviews by remember { mutableStateOf(state.ankiTotalReviews.toString()) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Confirm / Manual Anki",
            style = MaterialTheme.typography.titleLarge.copy(color = KenjiColors.Primary)
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf("Korean::어휘::500 Words", "Kaishi 1.5k").forEach { deck ->
                LiquidChip(
                    selected = deckName == deck,
                    onClick = { deckName = deck },
                    minHeight = 40.dp
                ) {
                    Text(deck)
                }
            }
        }
        KenjiTonalField(
            value = durationMin,
            onValueChange = { durationMin = it.filter(Char::isDigit) },
            label = "Duration (Minutes)",
            isMono = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            KenjiTonalField(
                value = reviews,
                onValueChange = { reviews = it.filter(Char::isDigit) },
                label = "Reviews",
                isMono = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
            KenjiTonalField(
                value = newCards,
                onValueChange = { newCards = it.filter(Char::isDigit) },
                label = "New Cards",
                isMono = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f)
            )
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            KenjiCapsuleButton(
                text = "Cancel",
                onClick = onDismiss,
                isPrimary = false,
                modifier = Modifier.weight(1f)
            )
            KenjiCapsuleButton(
                text = "Save Anki",
                onClick = {
                    onSave(
                        deckName,
                        durationMin.toIntOrNull() ?: 0,
                        newCards.toIntOrNull() ?: 0,
                        reviews.toIntOrNull() ?: 0
                    )
                },
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun TimerSheetContent(
    state: TodayUiState,
    onStart: (SessionKind, String?, String?, String) -> Unit,
    onFinishAndSave: () -> Unit,
    onDiscard: () -> Unit
) {
    var selectedKind by remember { mutableStateOf(state.timerKind) }
    var selectedSubject by remember { mutableStateOf(state.timerSubjectId ?: "041") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "Pen > Screen Timer",
            style = MaterialTheme.typography.titleLarge.copy(color = KenjiColors.Primary)
        )
        Text(
            text = KenjiFormatters.formatChronometer(state.timerElapsedSec),
            style = KenjiTypographyMono.copy(
                fontSize = 36.sp,
                lineHeight = 40.sp,
                color = KenjiColors.Primary,
                fontWeight = FontWeight.Medium
            )
        )

        if (!state.timerRunning) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(SessionKind.SOLVE, SessionKind.VIDEO, SessionKind.MOCK).forEach { kind ->
                    LiquidChip(
                        selected = selectedKind == kind,
                        onClick = { selectedKind = kind },
                        minHeight = 42.dp
                    ) {
                        Text(kind.name)
                    }
                }
            }
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                state.subjects.forEach { sub ->
                    LiquidChip(
                        selected = selectedSubject == sub.id,
                        onClick = { selectedSubject = sub.id },
                        minHeight = 42.dp
                    ) {
                        Text(KenjiFormatters.shortSubjectName(sub.id))
                    }
                }
            }
            if (selectedKind == SessionKind.VIDEO) {
                Text(
                    text = "2:1 Rule: Every 20m video requires 40m active solving.",
                    style = MaterialTheme.typography.labelMedium.copy(color = KenjiColors.Danger)
                )
            }
            KenjiCapsuleButton(
                text = "Start Foreground Timer",
                onClick = {
                    val label = "${KenjiFormatters.shortSubjectName(selectedSubject)} ${selectedKind.name}"
                    onStart(selectedKind, selectedSubject, null, label)
                },
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            Text(
                text = "Attributed to start IST date: ${state.timerStartDateIst ?: state.todayIst.iso}",
                style = KenjiTypographyMono.copy(color = KenjiColors.Secondary)
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                KenjiCapsuleButton(
                    text = "Discard",
                    onClick = onDiscard,
                    isPrimary = false,
                    modifier = Modifier.weight(1f)
                )
                KenjiCapsuleButton(
                    text = "Finish & Log",
                    onClick = onFinishAndSave,
                    modifier = Modifier.weight(1f)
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
    onDismiss: () -> Unit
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
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = banner.entity.title,
            style = MaterialTheme.typography.titleMedium.copy(color = KenjiColors.Primary)
        )
        Text(
            text = "Target: ${banner.entity.targetDateIst}",
            style = KenjiTypographyMono.copy(color = KenjiColors.Secondary)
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
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(20.dp)
                            .clip(CircleShape)
                            .background(if (isChecked) KenjiColors.Primary else KenjiColors.SurfaceInset),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isChecked) {
                            Icon(Lucide.Check, contentDescription = null, tint = KenjiColors.OnPrimary, modifier = Modifier.size(12.dp))
                        }
                    }
                    Text(
                        text = text,
                        style = MaterialTheme.typography.bodyMedium.copy(color = KenjiColors.Primary)
                    )
                }
                if (idx < items.lastIndex) KenjiHairlineDivider()
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            KenjiCapsuleButton(
                text = "Close",
                onClick = onDismiss,
                isPrimary = false,
                modifier = Modifier.weight(1f)
            )
            KenjiCapsuleButton(
                text = "Verify & Dismiss",
                onClick = onAcknowledge,
                enabled = checked.all { it },
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
    }
}
