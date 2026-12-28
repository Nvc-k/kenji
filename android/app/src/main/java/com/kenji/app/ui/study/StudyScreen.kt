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
import androidx.compose.foundation.layout.fillMaxHeight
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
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
import com.composables.icons.lucide.ChevronLeft
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Plus
import com.composables.icons.lucide.RotateCcw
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
import com.kenji.app.ui.LiquidChip
import com.kenji.app.ui.ScheduleEarButtonShape
import com.kenji.app.ui.liquidPress
import com.kenji.app.ui.opaqueGlassAsymmetricCard
import com.kenji.app.ui.opaqueGlassCard
import com.kenji.app.ui.opaqueGlassNotchedCard
import com.kenji.app.ui.viewmodel.ChapterProgressUi
import com.kenji.app.ui.viewmodel.ChapterTopicUi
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
    var selectedChapterId by remember { mutableStateOf<String?>(null) }
    var showAddChapterSheet by remember { mutableStateOf(false) }
    var showLogMockSheet by remember { mutableStateOf(false) }
    var showLogAnkiSheet by remember { mutableStateOf(false) }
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

    val selectedChapter = remember(selectedChapterId, state.chaptersForSelectedSubject) {
        selectedChapterId?.let { id ->
            state.chaptersForSelectedSubject.firstOrNull { it.id == id }
        }
    }

    val koB1Progress = remember(state.langConfig?.totalKoBaseSec) {
        ((state.langConfig?.totalKoBaseSec ?: 0L).toFloat() / (600f * 3600f)).coerceIn(0f, 1f)
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = contentPadding.calculateTopPadding() + 8.dp,
                bottom = contentPadding.calculateBottomPadding() + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "study_header", contentType = "header") {
                val badgeProgress = if (state.selectedSegment == StudySegment.CBSE) {
                    state.overallMasteryProgress
                } else {
                    koB1Progress
                }
                val badgeLabel = if (state.selectedSegment == StudySegment.CBSE) "ALL" else "600H"
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    StudySegmentedBadgeRing(
                        progress = badgeProgress,
                        centerValue = "${(badgeProgress.coerceIn(0f, 1f) * 100f).roundToInt()}%",
                        centerLabel = badgeLabel,
                        fillColor = KenjiColors.Sage,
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
                            text = "70% target",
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
                            text = "Syllabus",
                            fontFamily = KenjiSerif,
                            fontSize = 22.sp,
                            lineHeight = 26.sp,
                            color = KenjiColors.Primary,
                        )
                        Text(
                            text = "$completedTopics/$totalTopics topics",
                            style = KenjiTabularCounter.copy(
                                fontSize = 13.sp,
                                color = KenjiColors.Sage,
                                fontWeight = FontWeight.Medium,
                            ),
                        )
                    }
                }

                if (state.chaptersForSelectedSubject.isEmpty()) {
                    item(key = "empty_chapters", contentType = "empty") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .opaqueGlassCard(cornerRadius = 22.dp)
                                .padding(16.dp),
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
                            PhaseSubHeader(
                                text = "PHASE A · NON-CALCULUS (45M)",
                                dotColor = KenjiColors.Sage,
                            )
                        }
                        items(
                            items = phaseAChapters,
                            key = { it.id },
                            contentType = { "cbse_chapter" },
                        ) { chapter ->
                            ChapterRowCard(
                                chapter = chapter,
                                progress = state.chapterProgressMap[chapter.id],
                                onClick = { selectedChapterId = chapter.id },
                            )
                        }
                    }

                    if (phaseBChapters.isNotEmpty()) {
                        item(key = "phase_b_header", contentType = "phase_header") {
                            PhaseSubHeader(
                                text = "PHASE B · CALCULUS (35M)",
                                dotColor = KenjiColors.Terracotta,
                            )
                        }
                        items(
                            items = phaseBChapters,
                            key = { it.id },
                            contentType = { "cbse_chapter" },
                        ) { chapter ->
                            ChapterRowCard(
                                chapter = chapter,
                                progress = state.chapterProgressMap[chapter.id],
                                onClick = { selectedChapterId = chapter.id },
                            )
                        }
                    }

                    if (standardChapters.isNotEmpty()) {
                        items(
                            items = standardChapters,
                            key = { it.id },
                            contentType = { "cbse_chapter" },
                        ) { chapter ->
                            ChapterRowCard(
                                chapter = chapter,
                                progress = state.chapterProgressMap[chapter.id],
                                onClick = { selectedChapterId = chapter.id },
                            )
                        }
                    }
                } else {
                    items(
                        items = state.chaptersForSelectedSubject,
                        key = { it.id },
                        contentType = { "cbse_chapter" },
                    ) { chapter ->
                        ChapterRowCard(
                            chapter = chapter,
                            progress = state.chapterProgressMap[chapter.id],
                            onClick = { selectedChapterId = chapter.id },
                        )
                    }
                }

                item(key = "mocks_header", contentType = "section_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 6.dp, start = 4.dp, end = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = "3-hour timed mocks",
                            fontFamily = KenjiSerif,
                            fontSize = 22.sp,
                            lineHeight = 26.sp,
                            color = KenjiColors.Primary,
                        )
                        Text(
                            text = "${state.mocks.size} logged",
                            style = KenjiTabularCounter.copy(
                                fontSize = 13.sp,
                                color = KenjiColors.Secondary,
                            ),
                        )
                    }
                }

                if (state.mocks.isEmpty()) {
                    item(key = "empty_mocks", contentType = "empty_mocks") {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .opaqueGlassCard(cornerRadius = 22.dp)
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            StudySegmentedBadgeRing(
                                progress = 0f,
                                centerValue = "3h",
                                centerLabel = "",
                                fillColor = KenjiColors.Secondary,
                                size = 48.dp,
                                useSerifValue = true,
                            )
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

                item(key = "lang_bento_row", contentType = "lang_bento") {
                    LanguageAnkiBentoRow(
                        state = state,
                        onOpenLogAnki = { showLogAnkiSheet = true },
                    )
                }

                item(key = "lang_rules_card", contentType = "lang_rules") {
                    LanguagePhaseRulesCard(state = state)
                }

                item(key = "lang_daily_blueprint", contentType = "lang_blueprint") {
                    LanguageDailyBlueprintCard(tier = state.activeTier)
                }

                item(key = "lang_tools_picks", contentType = "lang_picks") {
                    LanguageToolsAndPicksCard()
                }
            }
        }

        KenjiSheetOverlay(
            visible = selectedChapter != null,
            onDismiss = { selectedChapterId = null },
        ) {
            selectedChapter?.let { ch ->
                val list = state.chaptersForSelectedSubject
                val idx = list.indexOfFirst { it.id == ch.id }
                val prevChapter = if (idx > 0) list[idx - 1] else null
                val nextChapter = if (idx in 0 until list.lastIndex) list[idx + 1] else null
                ChapterDetailSheetContent(
                    chapter = ch,
                    subjectName = KenjiFormatters.shortSubjectName(ch.subjectId),
                    progress = state.chapterProgressMap[ch.id],
                    prevChapter = prevChapter,
                    prevProgress = prevChapter?.let { state.chapterProgressMap[it.id] },
                    nextChapter = nextChapter,
                    nextProgress = nextChapter?.let { state.chapterProgressMap[it.id] },
                    onToggleTopic = { topic -> onToggleChapterTopic(ch.id, topic) },
                    onQuickRevision = { onLogChapterRevision(ch.id) },
                    onQuickSolve = { onLogChapterSession(ch.subjectId, ch.id, SessionKind.SOLVE, 30) },
                    onUpdateStatus = { status -> onUpdateChapterStatus(ch.id, status) },
                    onSelectChapter = { target -> selectedChapterId = target.id },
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
            visible = showLogAnkiSheet,
            onDismiss = { showLogAnkiSheet = false },
        ) {
            LogAnkiSheetContent(
                activePhase = state.langConfig?.activePhase
                    ?.let { runCatching { LanguagePhase.valueOf(it) }.getOrNull() }
                    ?: LanguagePhase.KO_P1,
                onSave = { deck, mins, newCards, reviews ->
                    onLogManualAnki(deck, mins, newCards, reviews)
                    showLogAnkiSheet = false
                },
                onDismiss = { showLogAnkiSheet = false },
            )
        }

        KenjiSheetOverlay(
            visible = showPhaseGraduateSheet != null,
            onDismiss = { showPhaseGraduateSheet = null },
        ) {
            showPhaseGraduateSheet?.let { nextPhase ->
                val phaseLabel = when (nextPhase) {
                    LanguagePhase.KO_P1 -> "Korean · Phase 1"
                    LanguagePhase.KO_P2 -> "Korean · Phase 2"
                    LanguagePhase.JP_P3 -> "Japanese · Phase 3"
                }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "Graduate to $phaseLabel?",
                        fontFamily = KenjiSerif,
                        fontSize = 26.sp,
                        lineHeight = 30.sp,
                        color = KenjiColors.Primary,
                    )
                    Text(
                        text = "Language phases advance forward only (Korean Phase 1 → Korean Phase 2 → Japanese Phase 3). Cumulative hours remain preserved.",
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
private fun StudySegmentedBadgeRing(
    progress: Float,
    centerValue: String,
    centerLabel: String,
    fillColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
    useSerifValue: Boolean = false,
) {
    val animProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = KenjiMotion.SmoothSpring,
        label = "study_badge_ring",
    )
    val trackColor = KenjiColors.HairlineSubtle

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .drawWithCache {
                val segments = 10
                val gapDeg = 9f
                val sweepPerSeg = (360f - segments * gapDeg) / segments
                val strokePx = 4.dp.toPx()
                val pad = strokePx / 2f + 1.dp.toPx()
                val arcSize = Size(this.size.width - pad * 2f, this.size.height - pad * 2f)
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
                text = centerValue,
                fontFamily = if (useSerifValue) KenjiSerif else KenjiTabularCounter.fontFamily,
                fontSize = if (useSerifValue) 20.sp else 13.sp,
                lineHeight = if (useSerifValue) 22.sp else 15.sp,
                fontWeight = if (useSerifValue) FontWeight.Medium else FontWeight.Bold,
                color = KenjiColors.Primary,
                maxLines = 1,
            )
            if (centerLabel.isNotEmpty()) {
                Text(
                    text = centerLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        fontSize = 8.sp,
                        lineHeight = 9.sp,
                        color = KenjiColors.Muted,
                        letterSpacing = 0.5.sp,
                    ),
                    maxLines = 1,
                )
            }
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
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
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
                                text = "${subject.targetTheoryMin}–${subject.targetTheoryMax}",
                                style = KenjiTabular.copy(
                                    fontSize = 36.sp,
                                    lineHeight = 40.sp,
                                    letterSpacing = (-1).sp,
                                    fontWeight = FontWeight.Bold,
                                    color = KenjiColors.Primary,
                                ),
                                maxLines = 1,
                            )
                            Text(
                                text = "/ ${subject.theoryMax}",
                                style = KenjiTabular.copy(
                                    fontSize = 15.sp,
                                    lineHeight = 20.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = KenjiColors.Secondary,
                                ),
                                modifier = Modifier.padding(bottom = 5.dp),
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
                        text = if (verified) "Verified" else "Verify Carry",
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
                .padding(top = 2.dp, end = 2.dp)
                .size(width = 129.dp, height = 47.dp)
                .clip(scheduleButtonShape)
                .background(scheduleButtonBrush)
                .border(1.dp, KenjiColors.HairlineTop, scheduleButtonShape)
                .liquidPress(onClick = onLogMock)
                .padding(start = 8.dp, bottom = 8.dp),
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
                text = "Mock",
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
        RoundedCornerShape(topStart = 20.dp, topEnd = 6.dp, bottomEnd = 20.dp, bottomStart = 6.dp)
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
    val barColor = when (subject.id) {
        "042", "301" -> KenjiColors.Frozen
        "043", "049" -> KenjiColors.Terracotta
        else -> KenjiColors.Sage
    }
    val ratio = if (totalChapters > 0) (doneChapters.toFloat() / totalChapters).coerceIn(0.08f, 1f) else 0.08f

    Column(
        modifier = Modifier
            .width(114.dp)
            .clip(cardShape)
            .drawBehind { drawRect(bgColor) }
            .border(1.dp, borderColor, cardShape)
            .liquidPress(onClick = onSelect)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.Bottom,
        ) {
            Text(
                text = KenjiFormatters.shortSubjectName(subject.id),
                fontFamily = KenjiSerif,
                fontSize = 19.sp,
                lineHeight = 22.sp,
                color = KenjiColors.Primary,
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
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(3.dp)
                .clip(CircleShape)
                .background(KenjiColors.SurfaceInset),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(if (doneChapters > 0) ratio else 1f)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(if (doneChapters > 0) barColor else barColor.copy(alpha = 0.45f)),
            )
        }
        Text(
            text = "$doneChapters/$totalChapters ch",
            style = KenjiTabularCounter.copy(
                fontSize = 11.sp,
                color = if (isSelected) KenjiColors.Primary else KenjiColors.Secondary,
            ),
            maxLines = 1,
        )
    }
}

@Composable
private fun PhaseSubHeader(
    text: String,
    dotColor: Color,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp, start = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Box(
            modifier = Modifier
                .size(6.dp)
                .background(dotColor, CircleShape),
        )
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall.copy(
                color = KenjiColors.Secondary,
                letterSpacing = 0.9.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            maxLines = 1,
        )
    }
}

@Composable
private fun ChapterRowCard(
    chapter: CbseChapterEntity,
    progress: ChapterProgressUi?,
    onClick: () -> Unit,
) {
    val isDeleted = chapter.status == ChapterStatus.DELETED_2028.name
    val isPracticed = chapter.status == ChapterStatus.PRACTICED.name
    val completedTopics = progress?.completedCount ?: 0
    val totalTopics = progress?.totalCount ?: 0
    val revCount = progress?.revisionCount ?: 0

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 64.dp)
            .opaqueGlassCard(cornerRadius = 22.dp)
            .liquidPress(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(CircleShape)
                .background(
                    when {
                        isPracticed -> KenjiColors.Sage
                        isDeleted -> KenjiColors.TerracottaSurface
                        else -> KenjiColors.SurfaceElevated
                    },
                )
                .border(
                    1.dp,
                    when {
                        isPracticed -> KenjiColors.Sage
                        isDeleted -> KenjiColors.TerracottaRim
                        else -> KenjiColors.HairlineTop
                    },
                    CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            Text(
                text = "${chapter.attackOrder}",
                style = KenjiTabularCounter.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = when {
                        isPracticed -> KenjiColors.OnPrimary
                        isDeleted -> KenjiColors.Terracotta
                        else -> KenjiColors.Primary
                    },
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
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Normal,
                    color = KenjiColors.Secondary,
                ),
                maxLines = 1,
            )
        }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (revCount > 0) KenjiColors.SageSurface else KenjiColors.SurfaceInset)
                    .border(
                        1.dp,
                        if (revCount > 0) KenjiColors.SageRim else KenjiColors.HairlineSubtle,
                        RoundedCornerShape(10.dp),
                    )
                    .padding(horizontal = 8.dp, vertical = 4.dp),
            ) {
                Text(
                    text = "Rev $revCount",
                    style = KenjiTabularCounter.copy(
                        fontSize = 11.sp,
                        color = if (revCount > 0) KenjiColors.Sage else KenjiColors.Secondary,
                    ),
                )
            }
            Icon(
                imageVector = Lucide.ChevronRight,
                contentDescription = "Open chapter",
                tint = KenjiColors.Muted,
                modifier = Modifier.size(16.dp),
            )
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
            .opaqueGlassCard(cornerRadius = 22.dp)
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

    val earShape = remember {
        ScheduleEarButtonShape(
            earWidth = 10.dp,
            earHeight = 10.dp,
            topRightRadius = 28.dp,
            bottomLeftRadius = 13.dp,
            earTipRadius = 2.dp,
        )
    }
    val earBrush = remember {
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
                    text = when (activePhase) {
                        LanguagePhase.KO_P1 -> "PHASE 1 · JAN–MAY 2027"
                        LanguagePhase.KO_P2 -> "PHASE 2 · JUN–NOV 2027"
                        LanguagePhase.JP_P3 -> "PHASE 3 · 2028+"
                    },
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
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    Text(
                        text = when (activePhase) {
                            LanguagePhase.KO_P1 -> "Korean · Input Only"
                            LanguagePhase.KO_P2 -> "Korean · Immersion + Output"
                            LanguagePhase.JP_P3 -> "Japanese · N4 Sprint"
                        },
                        fontFamily = KenjiSerif,
                        fontSize = 26.sp,
                        lineHeight = 30.sp,
                        color = KenjiColors.Primary,
                    )
                    Text(
                        text = "KO $koHours / 600h · JP $jpHours",
                        style = KenjiTabularCounter.copy(
                            fontSize = 14.sp,
                            color = KenjiColors.Primary,
                        ),
                    )
                    Text(
                        text = "A2 ~350h (May–Jun 2027) · B1 600h (Sep–Nov 2027) · JP N4 (Apr–Jul 2028)",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
                            lineHeight = 15.sp,
                            color = KenjiColors.Secondary,
                            letterSpacing = 0.sp,
                        ),
                    )
                }
                Box(modifier = Modifier.padding(start = 12.dp)) {
                    StudyMasteryRing(
                        progress = b1Progress,
                        centerTitle = "$b1Pct%",
                        centerSubtitle = "600h B1",
                        size = 90.dp,
                        titleFontSize = 18.sp,
                    )
                }
            }
        }

        if (nextPhase != null) {
            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 2.dp, end = 2.dp)
                    .size(width = 129.dp, height = 47.dp)
                    .clip(earShape)
                    .background(earBrush)
                    .border(1.dp, KenjiColors.HairlineTop, earShape)
                    .liquidPress { onRequestGraduate(nextPhase) }
                    .padding(start = 8.dp, bottom = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = "Graduate",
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
private fun LanguageAnkiBentoRow(
    state: StudyUiState,
    onOpenLogAnki: () -> Unit,
) {
    val brake = state.langConfig?.brakeState ?: AnkiBrakeState.NORMAL_CARDS.name
    val comeback = state.langConfig?.comebackRemainingDays ?: 0
    val isBrake = brake == AnkiBrakeState.NEW_CARDS_LOCKED.name || comeback > 0

    val todayReviews = state.todayAnkiSnapshots.sumOf { it.reviewCount }
    val todayAnkiMin = state.todayAnkiSnapshots.sumOf { it.durationSec } / 60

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
                .opaqueGlassAsymmetricCard(
                    topStart = 14.dp,
                    topEnd = 28.dp,
                    bottomEnd = 14.dp,
                    bottomStart = 24.dp,
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "ANKI GUARDRAIL",
                style = MaterialTheme.typography.labelSmall.copy(
                    color = KenjiColors.Muted,
                    letterSpacing = 0.8.sp,
                ),
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = if (isBrake) "Brake Active" else "New Cards Active",
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontWeight = FontWeight.SemiBold,
                    color = if (isBrake) KenjiColors.Terracotta else KenjiColors.Sage,
                ),
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = if (comeback > 0) {
                    "22m cap · Comeback ${comeback}d"
                } else {
                    "22m daily cap · 15 new/day · FSRS 0.85"
                },
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
                    lineHeight = 15.sp,
                    color = KenjiColors.Secondary,
                    letterSpacing = 0.sp,
                ),
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .opaqueGlassAsymmetricCard(
                    topStart = 28.dp,
                    topEnd = 14.dp,
                    bottomEnd = 24.dp,
                    bottomStart = 14.dp,
                )
                .padding(14.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = "TODAY'S ANKI",
                style = MaterialTheme.typography.labelSmall.copy(
                    color = KenjiColors.Muted,
                    letterSpacing = 0.8.sp,
                ),
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "$todayReviews rev · ${todayAnkiMin}m",
                style = KenjiTabular.copy(
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = KenjiColors.Primary,
                ),
                maxLines = 1,
            )
            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(36.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .background(KenjiColors.Sage)
                    .liquidPress(onClick = onOpenLogAnki),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            ) {
                Icon(
                    imageVector = Lucide.Plus,
                    contentDescription = null,
                    tint = KenjiColors.OnPrimary,
                    modifier = Modifier.size(13.dp),
                )
                Text(
                    text = "Log Anki",
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = KenjiColors.OnPrimary,
                        fontWeight = FontWeight.SemiBold,
                    ),
                )
            }
        }
    }
}

@Composable
private fun LanguagePhaseRulesCard(state: StudyUiState) {
    val activePhase = state.langConfig?.activePhase
        ?.let { runCatching { LanguagePhase.valueOf(it) }.getOrNull() }
        ?: LanguagePhase.KO_P1

    val (title, rules) = when (activePhase) {
        LanguagePhase.KO_P1 -> "Phase 1 · Input Rules" to listOf(
            "Finish Korean::어휘::500 Words deck (15 new/day), then 5–10 mined cards/day",
            "Hangul + sound changes + audio-first reading (listen once, then Yomitan)",
            "No speaking sentences yet — only 5m/day sound & letter shadowing",
        )
        LanguagePhase.KO_P2 -> "Phase 2 · Output Rules" to listOf(
            "2-minute self-talks + casual -요 texting (checked with Gemini/ChatGPT)",
            "1×/week live voice chat in Months 8–10 + heavy weekend speaking",
            "Keep listening ~50% + speaking/texting ~32% · No white-noise audio",
        )
        LanguagePhase.JP_P3 -> "Phase 3 · Japanese + KO Maintenance" to listOf(
            "85–90% time on Japanese: Kaishi 1.5k + Tae Kim + Tadoku",
            "Drop Korean Anki; maintain KO with 30m/wk talking + 45–60m/wk audio/read",
            "Stop JP handwriting at ~150–300 everyday kanji",
        )
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .opaqueGlassCard(cornerRadius = 22.dp)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = title.uppercase(Locale.ENGLISH),
            style = MaterialTheme.typography.labelSmall.copy(
                color = KenjiColors.Muted,
                letterSpacing = 0.8.sp,
            ),
        )
        rules.forEach { rule ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.Top,
            ) {
                Box(
                    modifier = Modifier
                        .padding(top = 6.dp)
                        .size(5.dp)
                        .background(KenjiColors.Sage, CircleShape),
                )
                Text(
                    text = rule,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 13.sp,
                        lineHeight = 18.sp,
                        color = KenjiColors.Primary,
                    ),
                )
            }
        }
    }
}

@Composable
private fun LanguageDailyBlueprintCard(tier: ScheduleTier) {
    val isPreJob = tier == ScheduleTier.TIER_2_PRE_JOB
    val paceLabel = if (isPreJob) "Tier 2 · ~16.5h/wk" else "Tier 1 · ~13.9h/wk"
    val blocks = listOf(
        "Morning Anki" to "12m",
        "Walks Audio" to if (isPreJob) "55m" else "40m",
        "Lunch Reading" to if (isPreJob) "20m" else "15m",
        "Evening PC CI" to if (isPreJob) "30m" else "25m",
        "Pre-Sleep Anki" to "10m",
    )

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
                text = "DAILY BLUEPRINT",
                style = MaterialTheme.typography.labelSmall.copy(
                    color = KenjiColors.Muted,
                    letterSpacing = 0.8.sp,
                ),
            )
            Text(
                text = paceLabel,
                style = KenjiTabularCounter.copy(
                    fontSize = 12.sp,
                    color = KenjiColors.Sage,
                ),
            )
        }
        blocks.forEachIndexed { idx, (name, dur) ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = name,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 13.sp,
                        color = KenjiColors.Primary,
                    ),
                )
                Text(
                    text = dur,
                    style = KenjiTabularCounter.copy(
                        fontSize = 13.sp,
                        color = KenjiColors.Secondary,
                    ),
                )
            }
            if (idx < blocks.lastIndex) {
                KenjiHairlineDivider()
            }
        }
    }
}

@Composable
private fun LanguageToolsAndPicksCard() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .opaqueGlassCard(cornerRadius = 22.dp)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Text(
            text = "TOOLS & WATCH / READ",
            style = MaterialTheme.typography.labelSmall.copy(
                color = KenjiColors.Muted,
                letterSpacing = 0.8.sp,
            ),
        )
        Text(
            text = "Tools: AnkiDroid · Yomitan · mpv",
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 13.sp,
                color = KenjiColors.Primary,
                fontWeight = FontWeight.Medium,
            ),
        )
        Text(
            text = "Picks: TTMIK · Teacher Woong · Jaerim · ChoiSusu · Iyagi · Kids Dong-a",
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 13.sp,
                color = KenjiColors.Secondary,
            ),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChapterDetailSheetContent(
    chapter: CbseChapterEntity,
    subjectName: String,
    progress: ChapterProgressUi?,
    prevChapter: CbseChapterEntity?,
    prevProgress: ChapterProgressUi?,
    nextChapter: CbseChapterEntity?,
    nextProgress: ChapterProgressUi?,
    onToggleTopic: (String) -> Unit,
    onQuickRevision: () -> Unit,
    onQuickSolve: () -> Unit,
    onUpdateStatus: (ChapterStatus) -> Unit,
    onSelectChapter: (CbseChapterEntity) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    var showStatusRow by remember(chapter.id) { mutableStateOf(false) }

    val topics = progress?.topics.orEmpty()
    val completedCount = progress?.completedCount ?: 0
    val totalCount = progress?.totalCount ?: 0
    val revCount = progress?.revisionCount ?: 0
    val topicProgress = if (totalCount > 0) completedCount.toFloat() / totalCount else 0f

    val learnTopics = remember(topics) {
        topics.filter {
            !it.title.contains("PYQ", ignoreCase = true) &&
                !it.title.startsWith("Revision", ignoreCase = true)
        }
    }
    val practiseTopics = remember(topics) {
        topics.filter { it.title.contains("PYQ", ignoreCase = true) }
    }
    val reviseTopics = remember(topics) {
        topics.filter { it.title.startsWith("Revision", ignoreCase = true) }
    }

    val phaseText = when (chapter.phaseGroup) {
        ChapterPhaseGroup.PHASE_A_NON_CALC.name -> "Phase A · ${chapter.unitWeight}m unit"
        ChapterPhaseGroup.PHASE_B_CALC.name -> "Phase B · ${chapter.unitWeight}m unit"
        else -> "${chapter.unitWeight}m unit"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            StudySegmentedBadgeRing(
                progress = topicProgress,
                centerValue = "${chapter.attackOrder}",
                centerLabel = "",
                fillColor = KenjiColors.Sage,
                size = 56.dp,
                useSerifValue = true,
            )
            Column(
                modifier = Modifier.width(IntrinsicSize.Max),
                horizontalAlignment = Alignment.End,
            ) {
                Text(
                    text = subjectName,
                    fontFamily = KenjiSerif,
                    fontSize = 26.sp,
                    lineHeight = 30.sp,
                    color = KenjiColors.Primary,
                    maxLines = 1,
                )
                Spacer(modifier = Modifier.height(3.dp))
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                        .background(KenjiColors.HairlineTop),
                )
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = phaseText,
                    fontFamily = KenjiSerif,
                    fontSize = 13.sp,
                    color = KenjiColors.Secondary,
                    maxLines = 1,
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = chapter.title,
                fontFamily = KenjiSerif,
                fontSize = 26.sp,
                lineHeight = 30.sp,
                color = KenjiColors.Primary,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            Text(
                text = "$completedCount/$totalCount topics done",
                style = KenjiTabularCounter.copy(
                    fontSize = 13.sp,
                    color = KenjiColors.Secondary,
                    fontWeight = FontWeight.Normal,
                ),
            )
        }

        Box(modifier = Modifier.fillMaxWidth()) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 96.dp)
                    .opaqueGlassNotchedCard(
                        topLeftRadius = 26.dp,
                        bottomRadius = 26.dp,
                        notchWidth = 166.dp,
                        notchHeight = 46.dp,
                        shoulderRadius = 18.dp,
                        filletRadius = 20.dp,
                    )
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (learnTopics.isEmpty() && practiseTopics.isEmpty() && reviseTopics.isEmpty()) {
                    Text(
                        text = "Custom chapter",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = KenjiColors.Muted,
                            letterSpacing = 1.sp,
                        ),
                        modifier = Modifier.padding(end = 166.dp),
                    )
                    Text(
                        text = "Use +1 Rev or +30m Solve below to log progress on this chapter.",
                        style = MaterialTheme.typography.bodyMedium.copy(
                            color = KenjiColors.Secondary,
                        ),
                    )
                }
                if (learnTopics.isNotEmpty()) {
                    Text(
                        text = "LEARN · ${learnTopics.size}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = KenjiColors.Muted,
                            letterSpacing = 1.sp,
                        ),
                    )
                    val lineColor = KenjiColors.Sage.copy(alpha = 0.45f)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .drawWithCache {
                                val lineX = 11.dp.toPx()
                                val strokeW = 1.8.dp.toPx()
                                val dash = PathEffect.dashPathEffect(floatArrayOf(2.dp.toPx(), 5.dp.toPx()), 0f)
                                val topPad = 18.dp.toPx()
                                val botPad = 14.dp.toPx()
                                onDrawBehind {
                                    if (learnTopics.size > 1) {
                                        drawLine(
                                            color = lineColor,
                                            start = Offset(lineX, topPad),
                                            end = Offset(lineX, size.height - botPad),
                                            strokeWidth = strokeW,
                                            cap = StrokeCap.Round,
                                            pathEffect = dash,
                                        )
                                    }
                                }
                            },
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        learnTopics.forEach { topic ->
                            LearnTopicRow(
                                topic = topic,
                                onToggle = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleTopic(topic.title)
                                },
                            )
                        }
                    }
                }

                if (practiseTopics.isNotEmpty()) {
                    Text(
                        text = "PRACTISE",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = KenjiColors.Muted,
                            letterSpacing = 1.sp,
                        ),
                    )
                    practiseTopics.forEach { topic ->
                        PractiseTopicCard(
                            topic = topic,
                            onToggle = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onToggleTopic(topic.title)
                            },
                        )
                    }
                }

                if (reviseTopics.isNotEmpty()) {
                    Text(
                        text = "REVISE",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = KenjiColors.Muted,
                            letterSpacing = 1.sp,
                        ),
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        reviseTopics.forEach { topic ->
                            ReviseTopicPill(
                                topic = topic,
                                onToggle = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleTopic(topic.title)
                                },
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            }

            Row(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 2.dp, end = 2.dp)
                    .width(160.dp)
                    .height(42.dp)
                    .clip(RoundedCornerShape(21.dp))
                    .background(KenjiColors.SageSurface)
                    .border(1.dp, KenjiColors.SageRim, RoundedCornerShape(21.dp))
                    .liquidPress {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onQuickRevision()
                    }
                    .padding(horizontal = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
            ) {
                if (revCount > 0) {
                    RevisionTallyMarks(
                        count = revCount,
                        modifier = Modifier.height(16.dp),
                    )
                }
                Text(
                    text = "Rev $revCount",
                    style = KenjiTabularCounter.copy(
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = KenjiColors.Primary,
                    ),
                    maxLines = 1,
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(KenjiColors.SageSurface)
                    .border(1.dp, KenjiColors.SageRim, RoundedCornerShape(20.dp))
                    .liquidPress {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onQuickRevision()
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp, Alignment.CenterHorizontally),
            ) {
                Icon(
                    imageVector = Lucide.RotateCcw,
                    contentDescription = null,
                    tint = KenjiColors.Primary,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = "+1 Rev",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 14.sp,
                        color = KenjiColors.Primary,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    maxLines = 1,
                )
            }

            Row(
                modifier = Modifier
                    .weight(1.25f)
                    .height(46.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(KenjiColors.Sage)
                    .liquidPress(onClick = onQuickSolve),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = "+30m Solve",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 14.sp,
                        color = KenjiColors.OnPrimary,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    maxLines = 1,
                )
            }

            Row(
                modifier = Modifier
                    .weight(0.95f)
                    .height(46.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(KenjiColors.SurfaceElevated)
                    .border(1.dp, KenjiColors.HairlineTop, RoundedCornerShape(20.dp))
                    .liquidPress { showStatusRow = !showStatusRow },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = "Status",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 14.sp,
                        color = KenjiColors.Primary,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    maxLines = 1,
                )
            }
        }

        AnimatedVisibility(
            visible = showStatusRow,
            enter = fadeIn(tween(160)) + expandVertically(KenjiMotion.SmoothSizeSpring),
            exit = fadeOut(tween(120)) + shrinkVertically(KenjiMotion.SmoothSizeSpring),
        ) {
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
                        onClick = {
                            onUpdateStatus(st)
                            showStatusRow = false
                        },
                        minHeight = 38.dp,
                    ) {
                        Text(
                            when (st) {
                                ChapterStatus.NOT_STARTED -> "Not Started"
                                ChapterStatus.IN_PROGRESS -> "In Progress"
                                ChapterStatus.PRACTICED -> "Practiced"
                                ChapterStatus.LOCKED_ORDER -> "Locked Order"
                                ChapterStatus.DELETED_2028 -> "Deleted (2028)"
                            },
                        )
                    }
                }
            }
        }

        if (prevChapter != null || nextChapter != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                if (prevChapter != null) {
                    val prevRev = prevProgress?.revisionCount ?: 0
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .background(KenjiColors.SurfaceCard)
                            .border(1.dp, KenjiColors.HairlineSubtle, RoundedCornerShape(18.dp))
                            .liquidPress { onSelectChapter(prevChapter) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Icon(
                                imageVector = Lucide.ChevronLeft,
                                contentDescription = "Previous chapter",
                                tint = KenjiColors.Secondary,
                                modifier = Modifier.size(12.dp),
                            )
                            Text(
                                text = "${prevChapter.attackOrder} · Rev $prevRev",
                                style = KenjiTabularCounter.copy(
                                    fontSize = 11.sp,
                                    color = KenjiColors.Secondary,
                                ),
                            )
                        }
                        Text(
                            text = prevChapter.title,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 13.sp,
                                color = KenjiColors.Primary,
                                fontWeight = FontWeight.Medium,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }

                if (nextChapter != null) {
                    val nextRev = nextProgress?.revisionCount ?: 0
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(18.dp))
                            .background(KenjiColors.SurfaceCard)
                            .border(1.dp, KenjiColors.HairlineSubtle, RoundedCornerShape(18.dp))
                            .liquidPress { onSelectChapter(nextChapter) }
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp),
                        ) {
                            Text(
                                text = "${nextChapter.attackOrder} · Rev $nextRev",
                                style = KenjiTabularCounter.copy(
                                    fontSize = 11.sp,
                                    color = KenjiColors.Secondary,
                                ),
                            )
                            Icon(
                                imageVector = Lucide.ChevronRight,
                                contentDescription = "Next chapter",
                                tint = KenjiColors.Secondary,
                                modifier = Modifier.size(12.dp),
                            )
                        }
                        Text(
                            text = nextChapter.title,
                            style = MaterialTheme.typography.bodyMedium.copy(
                                fontSize = 13.sp,
                                color = KenjiColors.Primary,
                                fontWeight = FontWeight.Medium,
                            ),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
    }
}

@Composable
private fun RevisionTallyMarks(
    count: Int,
    modifier: Modifier = Modifier,
) {
    val displayCount = count.coerceIn(0, 15)
    val groups = (displayCount + 4) / 5
    val widthDp = (groups * 20 + (groups - 1).coerceAtLeast(0) * 6).coerceAtLeast(12).dp
    val tallyColor = KenjiColors.Sage

    Box(
        modifier = modifier
            .width(widthDp)
            .drawWithCache {
                val strokeW = 1.6.dp.toPx()
                val h = size.height
                val barSpacing = 4.dp.toPx()
                val groupGap = 6.dp.toPx()
                val xPad = 2.dp.toPx()
                val yPad = 2.dp.toPx()
                val slashPad = 3.dp.toPx()
                val groupW = 3 * barSpacing + 4.dp.toPx()
                onDrawBehind {
                    var remaining = displayCount
                    var groupIdx = 0
                    while (remaining > 0) {
                        val x0 = groupIdx * (groupW + groupGap)
                        val barsInGroup = remaining.coerceAtMost(4)
                        for (b in 0 until barsInGroup) {
                            val x = x0 + b * barSpacing + xPad
                            drawLine(
                                color = tallyColor,
                                start = Offset(x, yPad),
                                end = Offset(x, h - yPad),
                                strokeWidth = strokeW,
                                cap = StrokeCap.Round,
                            )
                        }
                        if (remaining >= 5) {
                            drawLine(
                                color = tallyColor,
                                start = Offset(x0, h - slashPad),
                                end = Offset(x0 + groupW, slashPad),
                                strokeWidth = strokeW,
                                cap = StrokeCap.Round,
                            )
                        }
                        remaining -= 5
                        groupIdx += 1
                    }
                }
            },
    )
}

@Composable
private fun LearnTopicRow(
    topic: ChapterTopicUi,
    onToggle: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 38.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onToggle)
            .padding(vertical = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .background(if (topic.isCompleted) KenjiColors.Sage else KenjiColors.SurfaceInset)
                .border(
                    1.5.dp,
                    if (topic.isCompleted) KenjiColors.Sage else KenjiColors.HairlineTop,
                    CircleShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (topic.isCompleted) {
                Icon(
                    imageVector = Lucide.Check,
                    contentDescription = "Completed",
                    tint = KenjiColors.OnPrimary,
                    modifier = Modifier.size(13.dp),
                )
            }
        }
        Text(
            text = topic.title,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 14.sp,
                color = if (topic.isCompleted) KenjiColors.Secondary else KenjiColors.Primary,
                textDecoration = if (topic.isCompleted) TextDecoration.LineThrough else TextDecoration.None,
            ),
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f),
        )
    }
}

@Composable
private fun PractiseTopicCard(
    topic: ChapterTopicUi,
    onToggle: () -> Unit,
) {
    val shape = remember { RoundedCornerShape(18.dp) }
    val boxShape = remember { RoundedCornerShape(7.dp) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(if (topic.isCompleted) KenjiColors.SageSurface else KenjiColors.SurfaceElevated)
            .border(
                1.dp,
                if (topic.isCompleted) KenjiColors.SageRim else KenjiColors.HairlineSubtle,
                shape,
            )
            .liquidPress(onClick = onToggle)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(boxShape)
                .background(if (topic.isCompleted) KenjiColors.Sage else Color.Transparent)
                .border(
                    1.5.dp,
                    if (topic.isCompleted) KenjiColors.Sage else KenjiColors.Terracotta,
                    boxShape,
                ),
            contentAlignment = Alignment.Center,
        ) {
            if (topic.isCompleted) {
                Icon(
                    imageVector = Lucide.Check,
                    contentDescription = "Completed",
                    tint = KenjiColors.OnPrimary,
                    modifier = Modifier.size(13.dp),
                )
            }
        }
        Text(
            text = topic.title,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                color = KenjiColors.Primary,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ReviseTopicPill(
    topic: ChapterTopicUi,
    onToggle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val shape = remember { RoundedCornerShape(20.dp) }
    val dashColor = KenjiColors.HairlineTop
    Box(
        modifier = modifier
            .height(44.dp)
            .clip(shape)
            .then(
                if (topic.isCompleted) {
                    Modifier
                        .background(KenjiColors.SageSurface)
                        .border(1.dp, KenjiColors.SageRim, shape)
                } else {
                    Modifier.drawWithCache {
                        val r = 20.dp.toPx()
                        val stroke = Stroke(
                            width = 1.2.dp.toPx(),
                            pathEffect = PathEffect.dashPathEffect(floatArrayOf(5.dp.toPx(), 4.dp.toPx()), 0f),
                        )
                        onDrawBehind {
                            drawRoundRect(
                                color = dashColor,
                                cornerRadius = CornerRadius(r, r),
                                style = stroke,
                            )
                        }
                    }
                },
            )
            .liquidPress(onClick = onToggle),
        contentAlignment = Alignment.Center,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (topic.isCompleted) {
                Icon(
                    imageVector = Lucide.Check,
                    contentDescription = null,
                    tint = KenjiColors.Sage,
                    modifier = Modifier.size(14.dp),
                )
            }
            Text(
                text = topic.title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (topic.isCompleted) KenjiColors.Sage else KenjiColors.Primary,
                ),
                maxLines = 1,
            )
        }
    }
}

@Composable
private fun LogAnkiSheetContent(
    activePhase: LanguagePhase,
    onSave: (String, Int, Int, Int) -> Unit,
    onDismiss: () -> Unit,
) {
    val defaultDeck = if (activePhase == LanguagePhase.JP_P3) "Kaishi 1.5k" else "Korean::어휘::500 Words"
    var deckName by remember(activePhase) { mutableStateOf(defaultDeck) }
    var durationMin by remember { mutableStateOf("12") }
    var newCards by remember { mutableStateOf("15") }
    var reviews by remember { mutableStateOf("40") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Log Anki",
            fontFamily = KenjiSerif,
            fontSize = 24.sp,
            lineHeight = 28.sp,
            color = KenjiColors.Primary,
        )
        KenjiTonalField(
            value = deckName,
            onValueChange = { deckName = it },
            label = "Deck",
            openInPopup = true,
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            KenjiTonalField(
                value = durationMin,
                onValueChange = { durationMin = it.filter(Char::isDigit) },
                label = "Minutes",
                isMono = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f),
            )
            KenjiTonalField(
                value = reviews,
                onValueChange = { reviews = it.filter(Char::isDigit) },
                label = "Reviews",
                isMono = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f),
            )
            KenjiTonalField(
                value = newCards,
                onValueChange = { newCards = it.filter(Char::isDigit) },
                label = "New",
                isMono = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.weight(1f),
            )
        }
        val mins = durationMin.toIntOrNull() ?: 0
        val revs = reviews.toIntOrNull() ?: 0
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
                text = "Save",
                onClick = { onSave(deckName.ifBlank { defaultDeck }, mins, newCards.toIntOrNull() ?: 0, revs) },
                enabled = mins > 0 || revs > 0,
                modifier = Modifier.weight(1f),
            )
        }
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
    val defaultGroup = if (subjectId == "041") ChapterPhaseGroup.PHASE_A_NON_CALC else ChapterPhaseGroup.STANDARD
    var title by remember { mutableStateOf("") }
    var group by remember(subjectId) { mutableStateOf(defaultGroup) }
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
                    Text(
                        when (pg) {
                            ChapterPhaseGroup.PHASE_A_NON_CALC -> "Phase A (Non-Calc)"
                            ChapterPhaseGroup.PHASE_B_CALC -> "Phase B (Calculus)"
                            ChapterPhaseGroup.STANDARD -> "Standard"
                        },
                    )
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
