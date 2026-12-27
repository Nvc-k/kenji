package com.kenji.app.ui.study

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.ChevronDown
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Plus
import com.composables.icons.lucide.RefreshCw
import com.composables.icons.lucide.Trash2
import com.kenji.app.data.local.entity.CbseChapterEntity
import com.kenji.app.data.local.entity.CbseSubjectEntity
import com.kenji.app.data.local.entity.MockExamEntity
import com.kenji.app.ui.KenjiCapsuleButton
import com.kenji.app.ui.KenjiColors
import com.kenji.app.ui.KenjiFormatters
import com.kenji.app.ui.KenjiHairlineDivider
import com.kenji.app.ui.KenjiMotion
import com.kenji.app.ui.KenjiSegmentedControl
import com.kenji.app.ui.KenjiSerif
import com.kenji.app.ui.KenjiSheetOverlay
import com.kenji.app.ui.KenjiTabular
import com.kenji.app.ui.KenjiTabularCounter
import com.kenji.app.ui.KenjiTonalField
import com.kenji.app.ui.KenjiTypographyMono
import com.kenji.app.ui.LiquidButton
import com.kenji.app.ui.LiquidButtonStyle
import com.kenji.app.ui.LiquidChip
import com.kenji.app.ui.ScheduleEarButtonShape
import com.kenji.app.ui.liquidPress
import com.kenji.app.ui.opaqueGlassCard
import com.kenji.app.ui.opaqueGlassNotchedCard
import com.kenji.app.ui.viewmodel.ChapterProgressUi
import com.kenji.app.ui.viewmodel.StudySegment
import com.kenji.app.ui.viewmodel.StudyUiState
import com.kenji.domain.model.AnkiBrakeState
import com.kenji.domain.model.ChapterPhaseGroup
import com.kenji.domain.model.ChapterStatus
import com.kenji.domain.model.LanguagePhase
import com.kenji.domain.model.ScheduleTier
import com.kenji.domain.model.SessionKind
import java.util.Locale
import kotlin.math.roundToInt

@Composable
fun StudyScreen(
    state: StudyUiState,
    onSelectSegment: (StudySegment) -> Unit,
    onSelectSubject: (String) -> Unit,
    onUpdateChapterStatus: (String, ChapterStatus) -> Unit,
    onAddChapter: (String, String, ChapterPhaseGroup, Int) -> Unit,
    onLogChapterSession: (String, String, SessionKind, Int) -> Unit,
    onVerifyPracticalCarry: (String, Boolean) -> Unit,
    onLogMockExam: (String, Int, Double, Double, String) -> Unit,
    onSoftDeleteMock: (String) -> Unit,
    onSwitchLanguagePhase: (LanguagePhase) -> Unit,
    onLogManualAnki: (String, Int, Int, Int) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier,
    onToggleChapterTopic: (String, String) -> Unit = { _, _ -> },
    onLogChapterRevision: (String) -> Unit = {},
) {
    var selectedChapter by remember { mutableStateOf<CbseChapterEntity?>(null) }
    var expandedChapterIds by remember { mutableStateOf(setOf<String>()) }
    var showAddChapterSheet by remember { mutableStateOf(false) }
    var showLogMockSheet by remember { mutableStateOf(false) }
    var showPhaseGraduateSheet by remember { mutableStateOf<LanguagePhase?>(null) }

    val selectedSubject = remember(state.subjects, state.selectedSubjectId) {
        state.subjects.firstOrNull { it.id == state.selectedSubjectId } ?: state.subjects.firstOrNull()
    }
    val latestMockForSelected = remember(state.mocks, state.selectedSubjectId) {
        state.mocks.firstOrNull { it.subjectId == state.selectedSubjectId }
    }
    val chapterCountsBySubject = remember(state.allChapters, state.chapterProgressMap) {
        state.allChapters.groupBy { it.subjectId }.mapValues { (_, list) ->
            val done = list.count { ch ->
                val prog = state.chapterProgressMap[ch.id]
                ch.status == ChapterStatus.PRACTICED.name ||
                    (prog != null && prog.totalCount > 0 && prog.completedCount >= prog.totalCount)
            }
            done to list.size
        }
    }

    val phaseAChapters = remember(state.chaptersForSelectedSubject) {
        state.chaptersForSelectedSubject.filter { it.phaseGroup == ChapterPhaseGroup.PHASE_A_NON_CALC.name }
    }
    val phaseBChapters = remember(state.chaptersForSelectedSubject) {
        state.chaptersForSelectedSubject.filter { it.phaseGroup == ChapterPhaseGroup.PHASE_B_CALC.name }
    }
    val standardChapters = remember(state.chaptersForSelectedSubject) {
        state.chaptersForSelectedSubject.filter {
            it.phaseGroup != ChapterPhaseGroup.PHASE_A_NON_CALC.name &&
                it.phaseGroup != ChapterPhaseGroup.PHASE_B_CALC.name
        }
    }
    val hasPhaseSplit = phaseAChapters.isNotEmpty() || phaseBChapters.isNotEmpty()

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = contentPadding.calculateTopPadding() + 4.dp,
                bottom = contentPadding.calculateBottomPadding() + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            item(key = "study_header", contentType = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    OverallMasteryRingBadge(
                        progress = state.overallMasteryProgress,
                    )
                    Column(
                        modifier = Modifier.width(IntrinsicSize.Max),
                        horizontalAlignment = Alignment.End,
                    ) {
                        Text(
                            text = "Study",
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
                            text = if (state.selectedSegment == StudySegment.CBSE) {
                                "CBSE 2028 · 70%+ Target"
                            } else {
                                "Language · 600h B1"
                            },
                            fontFamily = KenjiSerif,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Normal,
                            color = KenjiColors.Secondary,
                            maxLines = 1,
                        )
                    }
                }
            }

            item(key = "study_segment", contentType = "segmented") {
                KenjiSegmentedControl(
                    options = StudySegment.entries,
                    selected = state.selectedSegment,
                    label = { if (it == StudySegment.CBSE) "CBSE" else "Language" },
                    onSelect = onSelectSegment,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            if (state.selectedSegment == StudySegment.CBSE) {
                if (selectedSubject != null) {
                    item(key = "selected_subject_hero", contentType = "subject_hero") {
                        SelectedSubjectHeroCard(
                            subject = selectedSubject,
                            masteryProgress = state.selectedSubjectMasteryProgress,
                            latestMock = latestMockForSelected,
                            onLogMock = { showLogMockSheet = true },
                            onAddChapter = { showAddChapterSheet = true },
                            onToggleVerify = {
                                onVerifyPracticalCarry(
                                    selectedSubject.id,
                                    !selectedSubject.practicalCarryVerified,
                                )
                            },
                        )
                    }
                }

                item(key = "subjects_strip", contentType = "subjects_strip") {
                    LazyRow(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        items(
                            items = state.subjects,
                            key = { it.id },
                            contentType = { "subject_pill" },
                        ) { subject ->
                            val counts = chapterCountsBySubject[subject.id] ?: (0 to 0)
                            SubjectStripCard(
                                subject = subject,
                                isSelected = subject.id == state.selectedSubjectId,
                                doneChapters = counts.first,
                                totalChapters = counts.second,
                                onSelect = { onSelectSubject(subject.id) },
                            )
                        }
                    }
                }

                item(key = "chapters_header", contentType = "section_header") {
                    val totalTopics = state.chaptersForSelectedSubject.sumOf {
                        state.chapterProgressMap[it.id]?.totalCount ?: 0
                    }
                    val completedTopics = state.chaptersForSelectedSubject.sumOf {
                        state.chapterProgressMap[it.id]?.completedCount ?: 0
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp, start = 4.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "ATTACK ORDER · ${KenjiFormatters.shortSubjectName(state.selectedSubjectId).uppercase(Locale.ENGLISH)}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = KenjiColors.Muted,
                                letterSpacing = 0.9.sp,
                            ),
                        )
                        Text(
                            text = "$completedTopics/$totalTopics topics",
                            style = KenjiTabularCounter.copy(
                                fontSize = 12.sp,
                                color = KenjiColors.Sage,
                                fontWeight = FontWeight.SemiBold,
                            ),
                        )
                    }
                }

                if (state.chaptersForSelectedSubject.isEmpty()) {
                    item(key = "empty_chapters", contentType = "empty") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .opaqueGlassCard(cornerRadius = 18.dp)
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "No chapters added for ${KenjiFormatters.shortSubjectName(state.selectedSubjectId)} yet.",
                                style = MaterialTheme.typography.bodyMedium.copy(color = KenjiColors.Secondary),
                            )
                        }
                    }
                } else if (hasPhaseSplit) {
                    if (phaseAChapters.isNotEmpty()) {
                        item(key = "phase_a_header", contentType = "phase_header") {
                            PhaseGroupHeader(
                                title = "Phase A · Non-Calculus (45m)",
                                accentColor = KenjiColors.Sage,
                            )
                        }
                        items(
                            items = phaseAChapters,
                            key = { it.id },
                            contentType = { "cbse_chapter" },
                        ) { chapter ->
                            ChapterChecklistCard(
                                chapter = chapter,
                                progress = state.chapterProgressMap[chapter.id],
                                isExpanded = chapter.id in expandedChapterIds,
                                onToggleExpand = {
                                    expandedChapterIds = if (chapter.id in expandedChapterIds) {
                                        expandedChapterIds - chapter.id
                                    } else {
                                        expandedChapterIds + chapter.id
                                    }
                                },
                                onToggleTopic = { topic -> onToggleChapterTopic(chapter.id, topic) },
                                onQuickRevision = { onLogChapterRevision(chapter.id) },
                                onQuickSolve = {
                                    onLogChapterSession(chapter.subjectId, chapter.id, SessionKind.SOLVE, 30)
                                },
                                onOpenActions = { selectedChapter = chapter },
                            )
                        }
                    }
                    if (phaseBChapters.isNotEmpty()) {
                        item(key = "phase_b_header", contentType = "phase_header") {
                            PhaseGroupHeader(
                                title = "Phase B · Calculus (35m)",
                                accentColor = KenjiColors.Terracotta,
                            )
                        }
                        items(
                            items = phaseBChapters,
                            key = { it.id },
                            contentType = { "cbse_chapter" },
                        ) { chapter ->
                            ChapterChecklistCard(
                                chapter = chapter,
                                progress = state.chapterProgressMap[chapter.id],
                                isExpanded = chapter.id in expandedChapterIds,
                                onToggleExpand = {
                                    expandedChapterIds = if (chapter.id in expandedChapterIds) {
                                        expandedChapterIds - chapter.id
                                    } else {
                                        expandedChapterIds + chapter.id
                                    }
                                },
                                onToggleTopic = { topic -> onToggleChapterTopic(chapter.id, topic) },
                                onQuickRevision = { onLogChapterRevision(chapter.id) },
                                onQuickSolve = {
                                    onLogChapterSession(chapter.subjectId, chapter.id, SessionKind.SOLVE, 30)
                                },
                                onOpenActions = { selectedChapter = chapter },
                            )
                        }
                    }
                    if (standardChapters.isNotEmpty()) {
                        items(
                            items = standardChapters,
                            key = { it.id },
                            contentType = { "cbse_chapter" },
                        ) { chapter ->
                            ChapterChecklistCard(
                                chapter = chapter,
                                progress = state.chapterProgressMap[chapter.id],
                                isExpanded = chapter.id in expandedChapterIds,
                                onToggleExpand = {
                                    expandedChapterIds = if (chapter.id in expandedChapterIds) {
                                        expandedChapterIds - chapter.id
                                    } else {
                                        expandedChapterIds + chapter.id
                                    }
                                },
                                onToggleTopic = { topic -> onToggleChapterTopic(chapter.id, topic) },
                                onQuickRevision = { onLogChapterRevision(chapter.id) },
                                onQuickSolve = {
                                    onLogChapterSession(chapter.subjectId, chapter.id, SessionKind.SOLVE, 30)
                                },
                                onOpenActions = { selectedChapter = chapter },
                            )
                        }
                    }
                } else {
                    items(
                        items = state.chaptersForSelectedSubject,
                        key = { it.id },
                        contentType = { "cbse_chapter" },
                    ) { chapter ->
                        ChapterChecklistCard(
                            chapter = chapter,
                            progress = state.chapterProgressMap[chapter.id],
                            isExpanded = chapter.id in expandedChapterIds,
                            onToggleExpand = {
                                expandedChapterIds = if (chapter.id in expandedChapterIds) {
                                    expandedChapterIds - chapter.id
                                } else {
                                    expandedChapterIds + chapter.id
                                }
                            },
                            onToggleTopic = { topic -> onToggleChapterTopic(chapter.id, topic) },
                            onQuickRevision = { onLogChapterRevision(chapter.id) },
                            onQuickSolve = {
                                onLogChapterSession(chapter.subjectId, chapter.id, SessionKind.SOLVE, 30)
                            },
                            onOpenActions = { selectedChapter = chapter },
                        )
                    }
                }

                item(key = "mocks_header", contentType = "section_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp, start = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "3-HOUR TIMED MOCKS",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = KenjiColors.Muted,
                                letterSpacing = 0.9.sp,
                            ),
                        )
                        LiquidChip(
                            selected = true,
                            onClick = { showLogMockSheet = true },
                            minHeight = 36.dp,
                        ) {
                            Icon(Lucide.Plus, contentDescription = null, modifier = Modifier.size(14.dp))
                            Text("Log Mock")
                        }
                    }
                }

                if (state.mocks.isEmpty()) {
                    item(key = "empty_mocks", contentType = "empty") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .opaqueGlassCard(cornerRadius = 18.dp)
                                .padding(16.dp),
                        ) {
                            Text(
                                text = "No 3-hour mocks logged yet.",
                                style = MaterialTheme.typography.bodyMedium.copy(color = KenjiColors.Secondary),
                            )
                        }
                    }
                } else {
                    items(
                        items = state.mocks,
                        key = { it.id },
                        contentType = { "mock_row" },
                    ) { mock ->
                        MockExamRowCard(
                            mock = mock,
                            onDelete = { onSoftDeleteMock(mock.id) },
                        )
                    }
                }
            } else {
                item(key = "lang_phase_card", contentType = "lang_phase") {
                    LanguagePhaseHeroCard(
                        state = state,
                        onRequestGraduate = { next -> showPhaseGraduateSheet = next },
                    )
                }

                item(key = "lang_anki_guardrail", contentType = "lang_guardrail") {
                    LanguageGuardrailCard(state = state)
                }

                item(key = "lang_tier_blueprint", contentType = "lang_tier") {
                    TierScheduleBlueprintCard(tier = state.activeTier)
                }
            }
        }

        KenjiSheetOverlay(
            visible = selectedChapter != null,
            onDismiss = { selectedChapter = null },
        ) {
            selectedChapter?.let { ch ->
                ChapterActionSheetContent(
                    chapter = ch,
                    onLogSession = { kind, mins ->
                        onLogChapterSession(ch.subjectId, ch.id, kind, mins)
                        selectedChapter = null
                    },
                    onUpdateStatus = { status ->
                        onUpdateChapterStatus(ch.id, status)
                        selectedChapter = null
                    },
                    onDismiss = { selectedChapter = null },
                )
            }
        }

        KenjiSheetOverlay(
            visible = showAddChapterSheet,
            onDismiss = { showAddChapterSheet = false },
        ) {
            AddChapterSheetContent(
                subjectId = state.selectedSubjectId,
                onSave = { title, group, weight ->
                    onAddChapter(state.selectedSubjectId, title, group, weight)
                    showAddChapterSheet = false
                },
                onDismiss = { showAddChapterSheet = false },
            )
        }

        KenjiSheetOverlay(
            visible = showLogMockSheet,
            onDismiss = { showLogMockSheet = false },
        ) {
            LogMockSheetContent(
                subjects = state.subjects,
                defaultSubjectId = state.selectedSubjectId,
                onSave = { subId, mins, score, maxScore, ref ->
                    onLogMockExam(subId, mins, score, maxScore, ref)
                    showLogMockSheet = false
                },
                onDismiss = { showLogMockSheet = false },
            )
        }

        KenjiSheetOverlay(
            visible = showPhaseGraduateSheet != null,
            onDismiss = { showPhaseGraduateSheet = null },
        ) {
            showPhaseGraduateSheet?.let { nextPhase ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "Graduate to ${nextPhase.name}?",
                        fontFamily = KenjiSerif,
                        fontSize = 26.sp,
                        lineHeight = 30.sp,
                        color = KenjiColors.Primary,
                    )
                    Text(
                        text = "Language phases advance forward only (KO_P1 -> KO_P2 -> JP_P3). Cumulative hours remain preserved.",
                        style = MaterialTheme.typography.bodyMedium.copy(color = KenjiColors.Secondary),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        KenjiCapsuleButton(
                            text = "Cancel",
                            onClick = { showPhaseGraduateSheet = null },
                            isPrimary = false,
                            modifier = Modifier.weight(1f),
                        )
                        KenjiCapsuleButton(
                            text = "Confirm",
                            onClick = {
                                onSwitchLanguagePhase(nextPhase)
                                showPhaseGraduateSheet = null
                            },
                            modifier = Modifier.weight(1f),
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                }
            }
        }
    }
}

@Composable
private fun OverallMasteryRingBadge(
    progress: Float,
    modifier: Modifier = Modifier,
) {
    val animProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = KenjiMotion.SmoothSpring,
        label = "overall_mastery_progress",
    )
    val pct = (progress.coerceIn(0f, 1f) * 100f).roundToInt()
    val trackColor = KenjiColors.HairlineSubtle
    val fillColor = KenjiColors.Sage

    Box(
        modifier = modifier
            .size(56.dp)
            .clip(CircleShape)
            .drawWithCache {
                val segments = 10
                val gapDeg = 9f
                val sweepPerSeg = (360f - segments * gapDeg) / segments
                val strokePx = 4.dp.toPx()
                val pad = strokePx / 2f + 1.dp.toPx()
                val arcSize = Size(size.width - pad * 2f, size.height - pad * 2f)
                val arcTopLeft = Offset(pad, pad)
                val stroke = Stroke(width = strokePx, cap = StrokeCap.Round)

                onDrawBehind {
                    val exactFilled = animProgress * segments
                    val filledCount = exactFilled.toInt()
                    val partial = (exactFilled - filledCount).coerceIn(0f, 1f)
                    for (i in 0 until segments) {
                        val startAngle = -90f + gapDeg / 2f + i * (sweepPerSeg + gapDeg)
                        val color = when {
                            i < filledCount -> fillColor
                            i == filledCount -> lerp(trackColor, fillColor, partial)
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
                text = "$pct%",
                style = KenjiTabularCounter.copy(
                    fontSize = 13.sp,
                    lineHeight = 15.sp,
                    color = KenjiColors.Primary,
                ),
                maxLines = 1,
            )
            Text(
                text = "ALL",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 8.sp,
                    lineHeight = 9.sp,
                    color = KenjiColors.Muted,
                    letterSpacing = 0.6.sp,
                ),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun StudyMasteryRing(
    progress: Float,
    centerTitle: String,
    centerSubtitle: String,
    modifier: Modifier = Modifier,
    size: Dp = 96.dp,
    titleFontSize: TextUnit = 20.sp,
) {
    val animProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = KenjiMotion.SmoothSpring,
        label = "study_mastery_ring",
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
private fun SelectedSubjectHeroCard(
    subject: CbseSubjectEntity,
    masteryProgress: Float,
    latestMock: MockExamEntity?,
    onLogMock: () -> Unit,
    onAddChapter: () -> Unit,
    onToggleVerify: () -> Unit,
) {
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
    val ctaShape = remember { RoundedCornerShape(20.dp) }
    val animatedPercent by animateIntAsState(
        targetValue = (masteryProgress.coerceIn(0f, 1f) * 100f).roundToInt(),
        animationSpec = tween(durationMillis = 320, easing = FastOutSlowInEasing),
        label = "subject_mastery_pct",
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
                        .background(KenjiColors.Sage, CircleShape),
                )
                Text(
                    text = "CBSE · CODE ${subject.id}",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = KenjiColors.Secondary,
                        letterSpacing = 0.9.sp,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            AnimatedContent(
                targetState = subject.id,
                transitionSpec = {
                    (
                        fadeIn(tween(220)) +
                            slideInVertically(tween(240, easing = FastOutSlowInEasing)) { it / 10 }
                        ) togetherWith (
                        fadeOut(tween(140)) +
                            slideOutVertically(tween(140)) { -it / 10 }
                        )
                },
                label = "subject_hero_content",
            ) { _ ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = KenjiFormatters.shortSubjectName(subject.id),
                            fontFamily = KenjiSerif,
                            fontSize = 28.sp,
                            lineHeight = 32.sp,
                            letterSpacing = (-0.4).sp,
                            fontWeight = FontWeight.Medium,
                            color = KenjiColors.Primary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Text(
                                text = "${subject.targetTheoryMin}-${subject.targetTheoryMax}",
                                style = KenjiTabular.copy(
                                    fontSize = 32.sp,
                                    lineHeight = 36.sp,
                                    letterSpacing = (-0.8).sp,
                                    fontWeight = FontWeight.Bold,
                                    color = KenjiColors.Primary,
                                ),
                                maxLines = 1,
                            )
                            Text(
                                text = "/ ${subject.theoryMax} theory",
                                style = KenjiTabular.copy(
                                    fontSize = 14.sp,
                                    lineHeight = 18.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = KenjiColors.Secondary,
                                ),
                                modifier = Modifier.padding(bottom = 4.dp),
                                maxLines = 1,
                            )
                        }
                        Spacer(modifier = Modifier.height(4.dp))
                        val detailLine = if (latestMock != null) {
                            "Prac ${subject.practicalBanked}/${subject.practicalMax} · Mock ${latestMock.score.toInt()}/${latestMock.maxScore.toInt()}"
                        } else {
                            "Prac ${subject.practicalBanked}/${subject.practicalMax} · Base ${subject.baselineMay2026}"
                        }
                        Text(
                            text = detailLine,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 13.sp,
                                color = KenjiColors.Secondary,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }

                    Box(
                        modifier = Modifier.padding(start = 12.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        StudyMasteryRing(
                            progress = masteryProgress,
                            centerTitle = "$animatedPercent%",
                            centerSubtitle = "mastery",
                            size = 96.dp,
                            titleFontSize = 20.sp,
                        )
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier
                        .weight(1f)
                        .heightIn(min = 48.dp)
                        .clip(ctaShape)
                        .background(KenjiColors.SurfaceElevated)
                        .border(1.dp, KenjiColors.HairlineTop, ctaShape)
                        .liquidPress(onClick = onAddChapter)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                ) {
                    Icon(
                        imageVector = Lucide.Plus,
                        contentDescription = null,
                        tint = KenjiColors.Primary,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = "Chapter",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = KenjiColors.Primary,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        maxLines = 1,
                    )
                }

                val verified = subject.practicalCarryVerified
                val verifyBg by animateColorAsState(
                    targetValue = if (verified) KenjiColors.SageSurface else KenjiColors.Sage,
                    animationSpec = tween(durationMillis = 220),
                    label = "verify_carry_bg",
                )
                val verifyFg by animateColorAsState(
                    targetValue = if (verified) KenjiColors.Sage else KenjiColors.OnPrimary,
                    animationSpec = tween(durationMillis = 220),
                    label = "verify_carry_fg",
                )

                Row(
                    modifier = Modifier
                        .weight(1.35f)
                        .heightIn(min = 48.dp)
                        .clip(ctaShape)
                        .drawBehind { drawRect(verifyBg) }
                        .then(
                            if (verified) {
                                Modifier.border(1.dp, KenjiColors.SageRim, ctaShape)
                            } else {
                                Modifier
                            },
                        )
                        .liquidPress(onClick = onToggleVerify)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                ) {
                    Icon(
                        imageVector = Lucide.Check,
                        contentDescription = null,
                        tint = verifyFg,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = if (verified) "Carry Verified" else "Verify Carry",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = verifyFg,
                            fontWeight = FontWeight.SemiBold,
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }
        }

        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .size(width = 131.dp, height = 49.dp)
                .clip(scheduleButtonShape)
                .background(scheduleButtonBrush)
                .border(0.75.dp, KenjiColors.HairlineTop, scheduleButtonShape)
                .liquidPress(onClick = onLogMock)
                .padding(start = 10.dp, bottom = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
        ) {
            Icon(
                imageVector = Lucide.Plus,
                contentDescription = "Log Mock",
                tint = KenjiColors.Primary,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text = "Log Mock",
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
private fun SubjectStripCard(
    subject: CbseSubjectEntity,
    isSelected: Boolean,
    doneChapters: Int,
    totalChapters: Int,
    onSelect: () -> Unit,
) {
    val cardShape = remember {
        RoundedCornerShape(topStart = 14.dp, topEnd = 24.dp, bottomEnd = 14.dp, bottomStart = 20.dp)
    }
    val bgColor by animateColorAsState(
        targetValue = if (isSelected) KenjiColors.SageSurface else KenjiColors.SurfaceCard,
        animationSpec = tween(200, easing = FastOutSlowInEasing),
        label = "subject_strip_bg_${subject.id}",
    )
    val borderColor by animateColorAsState(
        targetValue = if (isSelected) KenjiColors.SageRim else KenjiColors.HairlineSubtle,
        animationSpec = tween(200, easing = FastOutSlowInEasing),
        label = "subject_strip_rim_${subject.id}",
    )

    Column(
        modifier = Modifier
            .width(106.dp)
            .clip(cardShape)
            .drawBehind { drawRect(bgColor) }
            .border(1.dp, borderColor, cardShape)
            .liquidPress(onClick = onSelect)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = KenjiFormatters.shortSubjectName(subject.id),
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = if (isSelected) KenjiColors.Sage else KenjiColors.Primary,
                    fontWeight = FontWeight.SemiBold,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = subject.id,
                style = KenjiTypographyMono.copy(
                    fontSize = 10.sp,
                    color = KenjiColors.Muted,
                ),
                maxLines = 1,
            )
        }
        Text(
            text = "$doneChapters/$totalChapters ch",
            style = KenjiTabularCounter.copy(
                fontSize = 12.sp,
                color = if (isSelected) KenjiColors.Primary else KenjiColors.Secondary,
            ),
            maxLines = 1,
        )
    }
}

@Composable
private fun PhaseGroupHeader(
    title: String,
    accentColor: Color,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 4.dp, start = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .background(accentColor, CircleShape),
        )
        Text(
            text = title.uppercase(Locale.ENGLISH),
            style = MaterialTheme.typography.labelSmall.copy(
                color = KenjiColors.Secondary,
                letterSpacing = 0.8.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            maxLines = 1,
        )
    }
}

@Composable
private fun ChapterChecklistCard(
    chapter: CbseChapterEntity,
    progress: ChapterProgressUi?,
    isExpanded: Boolean,
    onToggleExpand: () -> Unit,
    onToggleTopic: (String) -> Unit,
    onQuickRevision: () -> Unit,
    onQuickSolve: () -> Unit,
    onOpenActions: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val isDeleted = chapter.status == ChapterStatus.DELETED_2028.name
    val isPracticed = chapter.status == ChapterStatus.PRACTICED.name
    val completedTopics = progress?.completedCount ?: 0
    val totalTopics = progress?.totalCount ?: 0
    val revisionCount = progress?.revisionCount ?: 0
    val chevronRotation by animateFloatAsState(
        targetValue = if (isExpanded) 180f else 0f,
        animationSpec = tween(durationMillis = 200, easing = FastOutSlowInEasing),
        label = "chapter_chevron_${chapter.id}",
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .opaqueGlassCard(cornerRadius = 18.dp),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 58.dp)
                .clickable(onClick = onToggleExpand)
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(28.dp)
                    .clip(CircleShape)
                    .background(
                        when {
                            isPracticed -> KenjiColors.SageSurface
                            isDeleted -> KenjiColors.TerracottaSurface
                            else -> KenjiColors.SurfaceInset
                        },
                    )
                    .border(
                        1.dp,
                        when {
                            isPracticed -> KenjiColors.SageRim
                            isDeleted -> KenjiColors.TerracottaRim
                            else -> KenjiColors.HairlineSubtle
                        },
                        CircleShape,
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "${chapter.attackOrder}",
                    style = KenjiTabularCounter.copy(
                        fontSize = 11.sp,
                        color = when {
                            isPracticed -> KenjiColors.Sage
                            isDeleted -> KenjiColors.Terracotta
                            else -> KenjiColors.Secondary
                        },
                        fontWeight = FontWeight.Bold,
                    ),
                )
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = chapter.title,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = if (isDeleted) KenjiColors.Muted else KenjiColors.Primary,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${chapter.unitWeight}m unit · $completedTopics/$totalTopics topics",
                    style = KenjiTabularCounter.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Normal,
                        color = KenjiColors.Secondary,
                    ),
                    maxLines = 1,
                )
            }

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (revisionCount > 0) KenjiColors.SageSurface else KenjiColors.SurfaceInset)
                    .border(
                        1.dp,
                        if (revisionCount > 0) KenjiColors.SageRim else KenjiColors.HairlineSubtle,
                        RoundedCornerShape(10.dp),
                    )
                    .liquidPress {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onQuickRevision()
                    }
                    .padding(horizontal = 9.dp, vertical = 5.dp),
            ) {
                Text(
                    text = "Rev $revisionCount",
                    style = KenjiTabularCounter.copy(
                        fontSize = 11.sp,
                        color = if (revisionCount > 0) KenjiColors.Sage else KenjiColors.Secondary,
                    ),
                )
            }

            Icon(
                imageVector = Lucide.ChevronDown,
                contentDescription = if (isExpanded) "Collapse" else "Expand",
                tint = KenjiColors.Secondary,
                modifier = Modifier
                    .size(16.dp)
                    .graphicsLayer { rotationZ = chevronRotation },
            )
        }

        AnimatedVisibility(
            visible = isExpanded,
            enter = fadeIn(tween(180)) + expandVertically(animationSpec = KenjiMotion.SmoothSizeSpring),
            exit = fadeOut(tween(140)) + shrinkVertically(animationSpec = KenjiMotion.SmoothSizeSpring),
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 14.dp, end = 14.dp, bottom = 12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                KenjiHairlineDivider()
                Spacer(modifier = Modifier.height(2.dp))

                val topics = progress?.topics.orEmpty()
                topics.forEach { topic ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 40.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleTopic(topic.title)
                            }
                            .padding(horizontal = 6.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(20.dp)
                                .clip(CircleShape)
                                .background(if (topic.isCompleted) KenjiColors.Sage else KenjiColors.SurfaceInset)
                                .border(
                                    1.dp,
                                    if (topic.isCompleted) KenjiColors.Sage else KenjiColors.HairlineTop,
                                    CircleShape,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (topic.isCompleted) {
                                Icon(
                                    imageVector = Lucide.Check,
                                    contentDescription = "Done",
                                    tint = KenjiColors.OnPrimary,
                                    modifier = Modifier.size(12.dp),
                                )
                            }
                        }
                        Text(
                            text = topic.title,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 13.sp,
                                color = if (topic.isCompleted) KenjiColors.Secondary else KenjiColors.Primary,
                                textDecoration = if (topic.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
                            ),
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(KenjiColors.SageSurface)
                            .border(1.dp, KenjiColors.SageRim, RoundedCornerShape(12.dp))
                            .liquidPress {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onQuickRevision()
                            },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp, Alignment.CenterHorizontally),
                    ) {
                        Icon(
                            imageVector = Lucide.RefreshCw,
                            contentDescription = null,
                            tint = KenjiColors.Sage,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = "+1 Rev",
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = KenjiColors.Sage,
                                fontWeight = FontWeight.SemiBold,
                            ),
                            maxLines = 1,
                        )
                    }

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(KenjiColors.SurfaceInset)
                            .border(1.dp, KenjiColors.HairlineSubtle, RoundedCornerShape(12.dp))
                            .liquidPress(onClick = onQuickSolve),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = "+30m Solve",
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = KenjiColors.Primary,
                                fontWeight = FontWeight.Medium,
                            ),
                            maxLines = 1,
                        )
                    }

                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .height(36.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(KenjiColors.SurfaceElevated)
                            .border(1.dp, KenjiColors.HairlineTop, RoundedCornerShape(12.dp))
                            .liquidPress(onClick = onOpenActions),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                    ) {
                        Text(
                            text = "Status",
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = KenjiColors.Secondary,
                                fontWeight = FontWeight.Medium,
                            ),
                            maxLines = 1,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun MockExamRowCard(
    mock: MockExamEntity,
    onDelete: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .opaqueGlassCard(cornerRadius = 18.dp)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            Text(
                text = "${KenjiFormatters.shortSubjectName(mock.subjectId)} · ${mock.paperRef.ifBlank { "3h Mock" }}",
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = KenjiColors.Primary,
                    fontWeight = FontWeight.SemiBold,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "${mock.date} · ${KenjiFormatters.formatDurationShort(mock.durationSec)}",
                style = KenjiTypographyMono.copy(color = KenjiColors.Secondary),
                maxLines = 1,
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = "${mock.score.toInt()}/${mock.maxScore.toInt()}",
                style = KenjiTabular.copy(
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = KenjiColors.Sage,
                ),
            )
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .liquidPress(onClick = onDelete),
                contentAlignment = Alignment.Center,
            ) {
                Icon(
                    imageVector = Lucide.Trash2,
                    contentDescription = "Delete mock",
                    tint = KenjiColors.Terracotta,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
private fun LanguagePhaseHeroCard(
    state: StudyUiState,
    onRequestGraduate: (LanguagePhase) -> Unit,
) {
    val activePhase = state.langConfig?.activePhase
        ?.let { runCatching { LanguagePhase.valueOf(it) }.getOrNull() }
        ?: LanguagePhase.KO_P1
    val koSec = state.langConfig?.totalKoBaseSec ?: 0L
    val jpSec = state.langConfig?.totalJpBaseSec ?: 0L
    val koHours = KenjiFormatters.formatHoursDecimal(koSec)
    val jpHours = KenjiFormatters.formatHoursDecimal(jpSec)
    val b1Progress = (koSec.toFloat() / (600f * 3600f)).coerceIn(0f, 1f)
    val b1Pct = (b1Progress * 100f).roundToInt()

    val nextPhase = when (activePhase) {
        LanguagePhase.KO_P1 -> LanguagePhase.KO_P2
        LanguagePhase.KO_P2 -> LanguagePhase.JP_P3
        LanguagePhase.JP_P3 -> null
    }

    val graduateShape = remember {
        ScheduleEarButtonShape(
            earWidth = 10.dp,
            earHeight = 10.dp,
            topRightRadius = 28.dp,
            bottomLeftRadius = 13.dp,
            earTipRadius = 2.dp,
        )
    }
    val graduateBrush = remember {
        Brush.verticalGradient(listOf(KenjiColors.SurfaceCardTop, KenjiColors.SurfaceCard))
    }

    Box(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (nextPhase != null) {
                        Modifier.opaqueGlassNotchedCard(
                            topLeftRadius = 28.dp,
                            bottomRadius = 28.dp,
                            notchWidth = 128.dp,
                            notchHeight = 46.dp,
                            shoulderRadius = 18.dp,
                            filletRadius = 20.dp,
                        )
                    } else {
                        Modifier.opaqueGlassCard(cornerRadius = 28.dp)
                    },
                )
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (nextPhase != null) Modifier.padding(end = 134.dp, top = 2.dp) else Modifier),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(7.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(KenjiColors.Sage, CircleShape),
                )
                Text(
                    text = "ACTIVE LANGUAGE PHASE",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = KenjiColors.Secondary,
                        letterSpacing = 0.9.sp,
                    ),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = when (activePhase) {
                            LanguagePhase.KO_P1 -> "KO Phase 1"
                            LanguagePhase.KO_P2 -> "KO Phase 2"
                            LanguagePhase.JP_P3 -> "JP Phase 3"
                        },
                        fontFamily = KenjiSerif,
                        fontSize = 28.sp,
                        lineHeight = 32.sp,
                        color = KenjiColors.Primary,
                    )
                    Text(
                        text = when (activePhase) {
                            LanguagePhase.KO_P1 -> "Input Only · No Output"
                            LanguagePhase.KO_P2 -> "Immersion + Output"
                            LanguagePhase.JP_P3 -> "Japanese Track"
                        },
                        style = MaterialTheme.typography.bodyMedium.copy(color = KenjiColors.Secondary),
                    )
                    Text(
                        text = "KO $koHours / 600h B1 · JP $jpHours",
                        style = KenjiTabularCounter.copy(
                            fontSize = 13.sp,
                            color = KenjiColors.Primary,
                        ),
                    )
                }
                Box(modifier = Modifier.padding(start = 12.dp)) {
                    StudyMasteryRing(
                        progress = b1Progress,
                        centerTitle = "$b1Pct%",
                        centerSubtitle = "of 600h",
                        size = 92.dp,
                        titleFontSize = 18.sp,
                    )
                }
            }
        }

        if (nextPhase != null) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(width = 131.dp, height = 49.dp)
                    .clip(graduateShape)
                    .background(graduateBrush)
                    .border(0.75.dp, KenjiColors.HairlineTop, graduateShape)
                    .liquidPress { onRequestGraduate(nextPhase) }
                    .padding(start = 10.dp, bottom = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = "→ ${nextPhase.name}",
                    style = MaterialTheme.typography.labelMedium.copy(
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
private fun LanguageGuardrailCard(state: StudyUiState) {
    val brake = state.langConfig?.brakeState ?: AnkiBrakeState.NORMAL_CARDS.name
    val comeback = state.langConfig?.comebackRemainingDays ?: 0
    val isDanger = brake == AnkiBrakeState.NEW_CARDS_LOCKED.name || comeback > 0

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .opaqueGlassCard(cornerRadius = 22.dp, isDanger = isDanger)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = "ANKI GUARDRAIL",
            style = MaterialTheme.typography.labelSmall.copy(
                color = if (isDanger) KenjiColors.Terracotta else KenjiColors.Muted,
                letterSpacing = 0.8.sp,
            ),
        )
        Text(
            text = "State: $brake · Comeback: ${comeback}d",
            style = KenjiTypographyMono.copy(
                color = if (isDanger) KenjiColors.Terracotta else KenjiColors.Primary,
            ),
        )
        Text(
            text = "Threshold: >22m locks new cards until a Normal/Crunch day logs <15m.",
            style = MaterialTheme.typography.bodyMedium.copy(color = KenjiColors.Secondary),
        )
    }
}

@Composable
private fun TierScheduleBlueprintCard(tier: ScheduleTier) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .opaqueGlassCard(cornerRadius = 22.dp)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = "SCHEDULE TIER BLUEPRINT",
            style = MaterialTheme.typography.labelSmall.copy(
                color = KenjiColors.Muted,
                letterSpacing = 0.8.sp,
            ),
        )
        Text(
            text = if (tier == ScheduleTier.TIER_2_PRE_JOB) {
                "Tier 2 (Pre-Job) · ~16.5h/wk Language + 80m/day CBSE"
            } else {
                "Tier 1 (Job + CBSE) · ~13.9h/wk Language + 50m/day CBSE"
            },
            style = MaterialTheme.typography.bodyMedium.copy(
                color = KenjiColors.Primary,
                fontWeight = FontWeight.Medium,
            ),
        )
        Text(
            text = "Phase 1 Rule: Input only · No speaking sentences.",
            style = MaterialTheme.typography.labelMedium.copy(color = KenjiColors.Secondary),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChapterActionSheetContent(
    chapter: CbseChapterEntity,
    onLogSession: (SessionKind, Int) -> Unit,
    onUpdateStatus: (ChapterStatus) -> Unit,
    onDismiss: () -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "#${chapter.attackOrder} ${chapter.title}",
            fontFamily = KenjiSerif,
            fontSize = 24.sp,
            lineHeight = 28.sp,
            color = KenjiColors.Primary,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            LiquidButton(
                onClick = { onLogSession(SessionKind.SOLVE, 30) },
                style = LiquidButtonStyle.PRIMARY,
                modifier = Modifier.weight(1f),
            ) {
                Text("+30m Solve")
            }
            LiquidButton(
                onClick = { onLogSession(SessionKind.VIDEO, 20) },
                style = LiquidButtonStyle.SECONDARY,
                modifier = Modifier.weight(1f),
            ) {
                Text("+20m Video")
            }
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            listOf(
                ChapterStatus.NOT_STARTED,
                ChapterStatus.IN_PROGRESS,
                ChapterStatus.PRACTICED,
                ChapterStatus.DELETED_2028,
            ).forEach { st ->
                LiquidChip(
                    selected = chapter.status == st.name,
                    isAlert = st == ChapterStatus.DELETED_2028,
                    onClick = { onUpdateStatus(st) },
                    minHeight = 42.dp,
                ) {
                    Text(st.name.replace('_', ' '))
                }
            }
        }
        Text(
            text = "Flagging DELETED_2028 preserves historical logs and archives pending errors to ARCHIVED_DELETED_SYLLABUS.",
            style = MaterialTheme.typography.labelSmall.copy(color = KenjiColors.Muted),
        )
        KenjiCapsuleButton(
            text = "Close",
            onClick = onDismiss,
            isPrimary = false,
            modifier = Modifier.fillMaxWidth(),
        )
        Spacer(modifier = Modifier.height(6.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddChapterSheetContent(
    subjectId: String,
    onSave: (String, ChapterPhaseGroup, Int) -> Unit,
    onDismiss: () -> Unit,
) {
    var title by remember { mutableStateOf("") }
    var group by remember { mutableStateOf(ChapterPhaseGroup.PHASE_A_NON_CALC) }
    var weight by remember { mutableStateOf("8") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Add Chapter (${KenjiFormatters.shortSubjectName(subjectId)})",
            fontFamily = KenjiSerif,
            fontSize = 24.sp,
            lineHeight = 28.sp,
            color = KenjiColors.Primary,
        )
        KenjiTonalField(
            value = title,
            onValueChange = { title = it },
            label = "Chapter Title",
            placeholder = "e.g. Matrices & Determinants",
            openInPopup = true,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ChapterPhaseGroup.entries.forEach { pg ->
                LiquidChip(
                    selected = group == pg,
                    onClick = { group = pg },
                    minHeight = 40.dp,
                ) {
                    Text(pg.name.replace('_', ' '))
                }
            }
        }
        KenjiTonalField(
            value = weight,
            onValueChange = { weight = it.filter(Char::isDigit) },
            label = "Unit Weight (Marks)",
            isMono = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            KenjiCapsuleButton(
                text = "Cancel",
                onClick = onDismiss,
                isPrimary = false,
                modifier = Modifier.weight(1f),
            )
            KenjiCapsuleButton(
                text = "Add",
                onClick = { onSave(title, group, weight.toIntOrNull() ?: 5) },
                enabled = title.isNotBlank(),
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LogMockSheetContent(
    subjects: List<CbseSubjectEntity>,
    defaultSubjectId: String,
    onSave: (String, Int, Double, Double, String) -> Unit,
    onDismiss: () -> Unit,
) {
    var subjectId by remember { mutableStateOf(defaultSubjectId) }
    var scoreText by remember { mutableStateOf("") }
    var maxScoreText by remember {
        mutableStateOf(subjects.firstOrNull { it.id == defaultSubjectId }?.theoryMax?.toString() ?: "80")
    }
    var durationMin by remember { mutableStateOf("180") }
    var paperRef by remember { mutableStateOf("") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Log 3-Hour Mock Exam",
            fontFamily = KenjiSerif,
            fontSize = 24.sp,
            lineHeight = 28.sp,
            color = KenjiColors.Primary,
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            subjects.forEach { sub ->
                LiquidChip(
                    selected = subjectId == sub.id,
                    onClick = {
                        subjectId = sub.id
                        maxScoreText = sub.theoryMax.toString()
                    },
                    minHeight = 40.dp,
                ) {
                    Text(KenjiFormatters.shortSubjectName(sub.id))
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            KenjiTonalField(
                value = scoreText,
                onValueChange = { scoreText = it },
                label = "Score",
                placeholder = "42",
                isMono = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f),
            )
            KenjiTonalField(
                value = maxScoreText,
                onValueChange = { maxScoreText = it },
                label = "Max Score",
                isMono = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f),
            )
        }
        KenjiTonalField(
            value = durationMin,
            onValueChange = { durationMin = it.filter(Char::isDigit) },
            label = "Duration (Minutes)",
            isMono = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
        )
        KenjiTonalField(
            value = paperRef,
            onValueChange = { paperRef = it },
            label = "Paper Reference",
            placeholder = "e.g. CBSE SQP 2027",
            openInPopup = true,
        )
        val score = scoreText.toDoubleOrNull()
        val maxScore = maxScoreText.toDoubleOrNull()
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            KenjiCapsuleButton(
                text = "Cancel",
                onClick = onDismiss,
                isPrimary = false,
                modifier = Modifier.weight(1f),
            )
            KenjiCapsuleButton(
                text = "Save Mock",
                onClick = {
                    if (score != null && maxScore != null && maxScore > 0.0) {
                        onSave(subjectId, durationMin.toIntOrNull() ?: 180, score, maxScore, paperRef)
                    }
                },
                enabled = score != null && maxScore != null && maxScore > 0.0,
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
    }
}
