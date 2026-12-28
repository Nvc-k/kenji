package com.kenji.app.ui.study

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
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
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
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
import androidx.compose.ui.input.pointer.pointerInput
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
import com.composables.icons.lucide.Trash2
import com.kenji.app.data.local.entity.CbseChapterEntity
import com.kenji.app.data.local.entity.CbseSubjectEntity
import com.kenji.app.data.local.entity.MockExamEntity
import com.kenji.app.ui.KenjiCapsuleButton
import com.kenji.app.ui.KenjiColors
import com.kenji.app.ui.KenjiDropdown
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
import kotlin.math.abs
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
    var subjectSwipeDirection by remember { mutableIntStateOf(1) }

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

    val selectedChapter = remember(selectedChapterId, state.chaptersForSelectedSubject) {
        selectedChapterId?.let { id ->
            state.chaptersForSelectedSubject.firstOrNull { it.id == id }
        }
    }

    val koB1Progress = remember(state.langConfig?.totalKoBaseSec) {
        ((state.langConfig?.totalKoBaseSec ?: 0L).toFloat() / (600f * 3600f)).coerceIn(0f, 1f)
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = contentPadding.calculateTopPadding() + 8.dp),
        ) {
            // Fixed Top Header + Segmented Control (matching TodayScreen)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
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
                            letterSpacing = (-0.4).sp,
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

                KenjiSegmentedControl(
                    options = StudySegment.entries,
                    selected = state.selectedSegment,
                    label = { if (it == StudySegment.CBSE) "CBSE" else "Language" },
                    onSelect = onSelectSegment,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            // Smooth animated transition between CBSE and Language
            AnimatedContent(
                targetState = state.selectedSegment,
                modifier = Modifier.weight(1f),
                transitionSpec = {
                    val forward = targetState == StudySegment.LANGUAGE
                    val sign = if (forward) 1 else -1
                    (
                        fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                            slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { sign * (it / 8) }
                        ) togetherWith (
                        fadeOut(tween(160)) +
                            slideOutHorizontally(tween(180)) { -sign * (it / 8) }
                        )
                },
                label = "study_segment_transition",
            ) { segment ->
                if (segment == StudySegment.CBSE) {
                    val phaseAChapters = remember(state.chaptersForSelectedSubject) {
                        state.chaptersForSelectedSubject.filter {
                            it.phaseGroup == ChapterPhaseGroup.PHASE_A_NON_CALC.name
                        }
                    }
                    val phaseBChapters = remember(state.chaptersForSelectedSubject) {
                        state.chaptersForSelectedSubject.filter {
                            it.phaseGroup == ChapterPhaseGroup.PHASE_B_CALC.name
                        }
                    }
                    val standardChapters = remember(state.chaptersForSelectedSubject) {
                        state.chaptersForSelectedSubject.filter {
                            it.phaseGroup != ChapterPhaseGroup.PHASE_A_NON_CALC.name &&
                                it.phaseGroup != ChapterPhaseGroup.PHASE_B_CALC.name
                        }
                    }
                    val hasPhaseSplit = phaseAChapters.isNotEmpty() || phaseBChapters.isNotEmpty()

                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 12.dp,
                            bottom = contentPadding.calculateBottomPadding() + 24.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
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

                            item(key = "giant_subject_switcher", contentType = "subject_switcher") {
                                val counts = chapterCountsBySubject[selectedSubject.id] ?: (0 to 0)
                                SwipeableSubjectSwitcherCard(
                                    subjects = state.subjects,
                                    selectedSubject = selectedSubject,
                                    doneChapters = counts.first,
                                    totalChapters = counts.second,
                                    swipeDirection = subjectSwipeDirection,
                                    onCycleSubject = { dir ->
                                        if (state.subjects.isNotEmpty()) {
                                            subjectSwipeDirection = dir
                                            val curIdx = state.subjects.indexOfFirst { it.id == selectedSubject.id }
                                                .coerceAtLeast(0)
                                            val nextIdx = (curIdx + dir + state.subjects.size) % state.subjects.size
                                            onSelectSubject(state.subjects[nextIdx].id)
                                        }
                                    },
                                )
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
                                    .padding(top = 2.dp, start = 4.dp, end = 4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "Syllabus",
                                    fontFamily = KenjiSerif,
                                    fontSize = 22.sp,
                                    lineHeight = 26.sp,
                                    letterSpacing = (-0.2).sp,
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
                                itemsIndexed(
                                    items = phaseAChapters,
                                    key = { _, ch -> ch.id },
                                    contentType = { _, _ -> "syllabus_chapter" },
                                ) { idx, chapter ->
                                    SyllabusChapterCard(
                                        chapter = chapter,
                                        progress = state.chapterProgressMap[chapter.id],
                                        isEven = idx % 2 == 0,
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
                                itemsIndexed(
                                    items = phaseBChapters,
                                    key = { _, ch -> ch.id },
                                    contentType = { _, _ -> "syllabus_chapter" },
                                ) { idx, chapter ->
                                    SyllabusChapterCard(
                                        chapter = chapter,
                                        progress = state.chapterProgressMap[chapter.id],
                                        isEven = idx % 2 == 0,
                                        onClick = { selectedChapterId = chapter.id },
                                    )
                                }
                            }

                            if (standardChapters.isNotEmpty()) {
                                itemsIndexed(
                                    items = standardChapters,
                                    key = { _, ch -> ch.id },
                                    contentType = { _, _ -> "syllabus_chapter" },
                                ) { idx, chapter ->
                                    SyllabusChapterCard(
                                        chapter = chapter,
                                        progress = state.chapterProgressMap[chapter.id],
                                        isEven = idx % 2 == 0,
                                        onClick = { selectedChapterId = chapter.id },
                                    )
                                }
                            }
                        } else {
                            itemsIndexed(
                                items = state.chaptersForSelectedSubject,
                                key = { _, ch -> ch.id },
                                contentType = { _, _ -> "syllabus_chapter" },
                            ) { idx, chapter ->
                                SyllabusChapterCard(
                                    chapter = chapter,
                                    progress = state.chapterProgressMap[chapter.id],
                                    isEven = idx % 2 == 0,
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
                                    text = "Mocks",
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
                                        text = "No mocks logged yet.",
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
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(
                            start = 16.dp,
                            end = 16.dp,
                            top = 12.dp,
                            bottom = contentPadding.calculateBottomPadding() + 24.dp,
                        ),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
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

                        item(key = "lang_focus_card", contentType = "lang_focus") {
                            LanguageFocusCard(state = state)
                        }

                        item(key = "lang_daily_blueprint", contentType = "lang_blueprint") {
                            LanguageDailyBlueprintCard(tier = state.activeTier)
                        }
                    }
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
                    nextChapter = nextChapter,
                    onToggleTopic = { topic -> onToggleChapterTopic(ch.id, topic) },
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

private fun deriveChapterStatusLabel(
    chapter: CbseChapterEntity,
    completedTopics: Int,
    totalTopics: Int,
): Pair<String, ChapterStatus> {
    if (chapter.status == ChapterStatus.DELETED_2028.name) {
        return "Deleted 2028" to ChapterStatus.DELETED_2028
    }
    return when {
        (totalTopics > 0 && completedTopics >= totalTopics) ||
            chapter.status == ChapterStatus.PRACTICED.name -> "Practiced" to ChapterStatus.PRACTICED
        completedTopics > 0 ||
            chapter.status == ChapterStatus.IN_PROGRESS.name -> "In Progress" to ChapterStatus.IN_PROGRESS
        else -> "Not Started" to ChapterStatus.NOT_STARTED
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
    strokeWidthDp: Dp = 4.dp,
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
            .drawWithCache {
                val segments = 10
                val gapDeg = 9f
                val sweepPerSeg = (360f - segments * gapDeg) / segments
                val strokePx = strokeWidthDp.toPx()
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
                fontSize = if (useSerifValue) 18.sp else 13.sp,
                lineHeight = if (useSerifValue) 20.sp else 15.sp,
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
private fun SwipeableSubjectSwitcherCard(
    subjects: List<CbseSubjectEntity>,
    selectedSubject: CbseSubjectEntity,
    doneChapters: Int,
    totalChapters: Int,
    swipeDirection: Int,
    onCycleSubject: (Int) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val currentOnCycle by rememberUpdatedState(onCycleSubject)
    var dragAccum by remember { mutableFloatStateOf(0f) }
    var triggeredInGesture by remember { mutableStateOf(false) }

    val ratio = if (totalChapters > 0) (doneChapters.toFloat() / totalChapters).coerceIn(0f, 1f) else 0f

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .opaqueGlassCard(cornerRadius = 22.dp)
            .pointerInput(subjects.size, selectedSubject.id) {
                detectHorizontalDragGestures(
                    onDragStart = {
                        dragAccum = 0f
                        triggeredInGesture = false
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        change.consume()
                        if (!triggeredInGesture) {
                            dragAccum += dragAmount
                            if (abs(dragAccum) > 56f) {
                                triggeredInGesture = true
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                // Swipe left (negative) -> next subject (+1); swipe right -> previous (-1)
                                currentOnCycle(if (dragAccum < 0f) 1 else -1)
                            }
                        }
                    },
                    onDragEnd = {
                        dragAccum = 0f
                        triggeredInGesture = false
                    },
                    onDragCancel = {
                        dragAccum = 0f
                        triggeredInGesture = false
                    },
                )
            }
            .padding(horizontal = 12.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .liquidPress {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onCycleSubject(-1)
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Lucide.ChevronLeft,
                contentDescription = "Previous subject",
                tint = KenjiColors.Secondary,
                modifier = Modifier.size(18.dp),
            )
        }

        AnimatedContent(
            targetState = selectedSubject.id,
            modifier = Modifier.weight(1f),
            transitionSpec = {
                val sign = if (swipeDirection >= 0) 1 else -1
                (
                    fadeIn(tween(200)) +
                        slideInHorizontally(tween(240, easing = FastOutSlowInEasing)) { sign * (it / 3) }
                    ) togetherWith (
                    fadeOut(tween(150)) +
                        slideOutHorizontally(tween(160)) { -sign * (it / 3) }
                    )
            },
            label = "swipe_subject_label",
        ) { _ ->
            Column(
                modifier = Modifier.fillMaxWidth(),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(5.dp),
            ) {
                Text(
                    text = selectedSubject.name,
                    fontFamily = KenjiSerif,
                    fontSize = 22.sp,
                    lineHeight = 26.sp,
                    color = KenjiColors.Primary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Box(
                    modifier = Modifier
                        .width(128.dp)
                        .height(3.dp)
                        .clip(CircleShape)
                        .background(KenjiColors.SurfaceInset),
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(ratio.coerceAtLeast(0.06f))
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(if (doneChapters > 0) KenjiColors.Sage else KenjiColors.Sage.copy(alpha = 0.45f)),
                    )
                }
                Text(
                    text = "${selectedSubject.id} · $doneChapters/$totalChapters chapters",
                    style = KenjiTabularCounter.copy(
                        fontSize = 11.sp,
                        color = KenjiColors.Secondary,
                        fontWeight = FontWeight.Normal,
                    ),
                    maxLines = 1,
                )
            }
        }

        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .liquidPress {
                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onCycleSubject(1)
                },
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                imageVector = Lucide.ChevronRight,
                contentDescription = "Next subject",
                tint = KenjiColors.Secondary,
                modifier = Modifier.size(18.dp),
            )
        }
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
private fun SyllabusChapterCard(
    chapter: CbseChapterEntity,
    progress: ChapterProgressUi?,
    isEven: Boolean,
    onClick: () -> Unit,
) {
    val topics = progress?.topics.orEmpty()
    val completedTopics = progress?.completedCount ?: 0
    val totalTopics = progress?.totalCount ?: 0
    val topicRatio = if (totalTopics > 0) completedTopics.toFloat() / totalTopics else 0f
    val (statusLabel, resolvedStatus) = deriveChapterStatusLabel(chapter, completedTopics, totalTopics)

    val statusBg = when (resolvedStatus) {
        ChapterStatus.PRACTICED -> KenjiColors.SageSurface
        ChapterStatus.DELETED_2028 -> KenjiColors.TerracottaSurface
        ChapterStatus.IN_PROGRESS -> KenjiColors.SurfaceElevated
        ChapterStatus.NOT_STARTED, ChapterStatus.LOCKED_ORDER -> KenjiColors.SurfaceInset
    }
    val statusBorder = when (resolvedStatus) {
        ChapterStatus.PRACTICED -> KenjiColors.SageRim
        ChapterStatus.DELETED_2028 -> KenjiColors.TerracottaRim
        ChapterStatus.IN_PROGRESS -> KenjiColors.HairlineTop
        ChapterStatus.NOT_STARTED, ChapterStatus.LOCKED_ORDER -> KenjiColors.HairlineSubtle
    }
    val statusText = when (resolvedStatus) {
        ChapterStatus.PRACTICED -> KenjiColors.Sage
        ChapterStatus.DELETED_2028 -> KenjiColors.Terracotta
        ChapterStatus.IN_PROGRESS -> KenjiColors.Primary
        ChapterStatus.NOT_STARTED, ChapterStatus.LOCKED_ORDER -> KenjiColors.Muted
    }

    val ringFill = when (resolvedStatus) {
        ChapterStatus.DELETED_2028 -> KenjiColors.Terracotta
        else -> KenjiColors.Sage
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .opaqueGlassAsymmetricCard(
                topStart = if (isEven) 14.dp else 26.dp,
                topEnd = if (isEven) 26.dp else 14.dp,
                bottomEnd = if (isEven) 14.dp else 26.dp,
                bottomStart = if (isEven) 26.dp else 14.dp,
            )
            .liquidPress(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        StudySegmentedBadgeRing(
            progress = topicRatio,
            centerValue = "${chapter.attackOrder}",
            centerLabel = "",
            fillColor = ringFill,
            size = 44.dp,
            useSerifValue = true,
            strokeWidthDp = 3.5.dp,
        )

        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(5.dp),
        ) {
            Text(
                text = chapter.title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = if (resolvedStatus == ChapterStatus.DELETED_2028) KenjiColors.Muted else KenjiColors.Primary,
                    fontWeight = FontWeight.SemiBold,
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = "${chapter.unitWeight}m · $completedTopics/$totalTopics",
                    style = KenjiTabularCounter.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Normal,
                        color = KenjiColors.Secondary,
                    ),
                )
                // Mini topic dot track (drawn in 1 pass instead of 7 Box nodes)
                val dotCount = topics.size.coerceIn(0, 7)
                if (dotCount > 0) {
                    val activeDotColor = KenjiColors.Sage
                    val inactiveDotColor = KenjiColors.HairlineTop
                    Spacer(
                        modifier = Modifier
                            .width((dotCount * 8 - 3).dp)
                            .height(5.dp)
                            .drawWithCache {
                                val r = 2.5.dp.toPx()
                                val step = 8.dp.toPx()
                                onDrawBehind {
                                    for (i in 0 until dotCount) {
                                        val done = topics[i].isCompleted
                                        drawCircle(
                                            color = if (done) activeDotColor else inactiveDotColor,
                                            radius = r,
                                            center = Offset(r + i * step, r),
                                        )
                                    }
                                }
                            },
                    )
                }
            }
        }

        val badgeShape = remember { RoundedCornerShape(10.dp) }
        Box(
            modifier = Modifier
                .clip(badgeShape)
                .background(statusBg)
                .border(1.dp, statusBorder, badgeShape)
                .padding(horizontal = 9.dp, vertical = 5.dp),
        ) {
            Text(
                text = statusLabel,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 10.sp,
                    letterSpacing = 0.2.sp,
                    color = statusText,
                    fontWeight = FontWeight.SemiBold,
                ),
                maxLines = 1,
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
                        text = "A2 ~350h · B1 600h · JP N4 (2028)",
                        style = MaterialTheme.typography.labelSmall.copy(
                            fontSize = 11.sp,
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
                text = if (comeback > 0) "22m cap · ${comeback}d left" else "22m cap · 15 new/day",
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 11.sp,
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
private fun LanguageFocusCard(state: StudyUiState) {
    val activePhase = state.langConfig?.activePhase
        ?.let { runCatching { LanguagePhase.valueOf(it) }.getOrNull() }
        ?: LanguagePhase.KO_P1

    val (focusLine, ruleLine) = when (activePhase) {
        LanguagePhase.KO_P1 -> "Korean::500 Words · Hangul + audio-first reading" to "No speaking sentences yet (5m/day sound shadowing)"
        LanguagePhase.KO_P2 -> "2m self-talks · Casual -요 texting · 1×/wk voice" to "50% listening · 32% speaking/texting"
        LanguagePhase.JP_P3 -> "Kaishi 1.5k + Tae Kim + Tadoku" to "Keep KO: 30m/wk talk + 45m/wk audio"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .opaqueGlassCard(cornerRadius = 22.dp)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = "CURRENT FOCUS",
            style = MaterialTheme.typography.labelSmall.copy(
                color = KenjiColors.Muted,
                letterSpacing = 0.8.sp,
            ),
        )
        Text(
            text = focusLine,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 14.sp,
                color = KenjiColors.Primary,
                fontWeight = FontWeight.Medium,
            ),
        )
        Text(
            text = ruleLine,
            style = MaterialTheme.typography.bodyMedium.copy(
                fontSize = 13.sp,
                color = KenjiColors.Secondary,
            ),
        )
        Text(
            text = "AnkiDroid · Yomitan · mpv · TTMIK · Teacher Woong · Jaerim",
            style = MaterialTheme.typography.labelSmall.copy(
                fontSize = 11.sp,
                color = KenjiColors.Muted,
                letterSpacing = 0.sp,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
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
        "Evening CI" to if (isPreJob) "30m" else "25m",
        "Pre-Sleep Anki" to "10m",
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .opaqueGlassCard(cornerRadius = 22.dp)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "DAILY SCHEDULE",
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
private fun ChapterDetailSheetContent(
    chapter: CbseChapterEntity,
    subjectName: String,
    progress: ChapterProgressUi?,
    prevChapter: CbseChapterEntity?,
    nextChapter: CbseChapterEntity?,
    onToggleTopic: (String) -> Unit,
    onQuickSolve: () -> Unit,
    onUpdateStatus: (ChapterStatus) -> Unit,
    onSelectChapter: (CbseChapterEntity) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val topics = progress?.topics.orEmpty()
    val completedCount = progress?.completedCount ?: 0
    val totalCount = progress?.totalCount ?: 0
    val topicProgress = if (totalCount > 0) completedCount.toFloat() / totalCount else 0f
    val (statusLabel, resolvedStatus) = deriveChapterStatusLabel(chapter, completedCount, totalCount)
    val isDeleted = resolvedStatus == ChapterStatus.DELETED_2028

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
                fillColor = if (isDeleted) KenjiColors.Terracotta else KenjiColors.Sage,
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

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .opaqueGlassCard(cornerRadius = 24.dp)
                .padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            if (learnTopics.isEmpty() && practiseTopics.isEmpty() && reviseTopics.isEmpty()) {
                Text(
                    text = "No topics added for this chapter yet. Use +30m Solve below to log practice.",
                    style = MaterialTheme.typography.bodyMedium.copy(color = KenjiColors.Secondary),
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

        // Bottom Action Row: Auto Status Pill | +30m Solve | Deleted 2028 Toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(46.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(
                        when (resolvedStatus) {
                            ChapterStatus.PRACTICED -> KenjiColors.SageSurface
                            ChapterStatus.DELETED_2028 -> KenjiColors.TerracottaSurface
                            ChapterStatus.IN_PROGRESS -> KenjiColors.SurfaceElevated
                            ChapterStatus.NOT_STARTED, ChapterStatus.LOCKED_ORDER -> KenjiColors.SurfaceInset
                        },
                    )
                    .border(
                        1.dp,
                        when (resolvedStatus) {
                            ChapterStatus.PRACTICED -> KenjiColors.SageRim
                            ChapterStatus.DELETED_2028 -> KenjiColors.TerracottaRim
                            ChapterStatus.IN_PROGRESS -> KenjiColors.HairlineTop
                            ChapterStatus.NOT_STARTED, ChapterStatus.LOCKED_ORDER -> KenjiColors.HairlineSubtle
                        },
                        RoundedCornerShape(20.dp),
                    ),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = statusLabel,
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = when (resolvedStatus) {
                            ChapterStatus.PRACTICED -> KenjiColors.Sage
                            ChapterStatus.DELETED_2028 -> KenjiColors.Terracotta
                            ChapterStatus.IN_PROGRESS -> KenjiColors.Primary
                            ChapterStatus.NOT_STARTED, ChapterStatus.LOCKED_ORDER -> KenjiColors.Secondary
                        },
                        fontWeight = FontWeight.SemiBold,
                    ),
                    maxLines = 1,
                )
            }

            Row(
                modifier = Modifier
                    .weight(1.1f)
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
                    .weight(1.05f)
                    .height(46.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(if (isDeleted) KenjiColors.TerracottaSurface else KenjiColors.SurfaceElevated)
                    .border(
                        1.dp,
                        if (isDeleted) KenjiColors.TerracottaRim else KenjiColors.HairlineTop,
                        RoundedCornerShape(20.dp),
                    )
                    .liquidPress {
                        val restored = when {
                            totalCount > 0 && completedCount >= totalCount -> ChapterStatus.PRACTICED
                            completedCount > 0 -> ChapterStatus.IN_PROGRESS
                            else -> ChapterStatus.NOT_STARTED
                        }
                        onUpdateStatus(if (isDeleted) restored else ChapterStatus.DELETED_2028)
                    },
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Text(
                    text = "Deleted 2028",
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = if (isDeleted) KenjiColors.Terracotta else KenjiColors.Secondary,
                        fontWeight = FontWeight.SemiBold,
                    ),
                    maxLines = 1,
                )
            }
        }

        // Minimal Prev / Next Chapter Pill Buttons
        if (prevChapter != null || nextChapter != null) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (prevChapter != null) {
                    Row(
                        modifier = Modifier
                            .height(40.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(KenjiColors.SurfaceCard)
                            .border(1.dp, KenjiColors.HairlineSubtle, RoundedCornerShape(20.dp))
                            .liquidPress { onSelectChapter(prevChapter) }
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Icon(
                            imageVector = Lucide.ChevronLeft,
                            contentDescription = "Previous chapter",
                            tint = KenjiColors.Primary,
                            modifier = Modifier.size(15.dp),
                        )
                        Text(
                            text = "#${prevChapter.attackOrder}",
                            style = KenjiTabularCounter.copy(
                                fontSize = 13.sp,
                                color = KenjiColors.Primary,
                            ),
                        )
                    }
                } else {
                    Spacer(modifier = Modifier.width(1.dp))
                }

                if (nextChapter != null) {
                    Row(
                        modifier = Modifier
                            .height(40.dp)
                            .clip(RoundedCornerShape(20.dp))
                            .background(KenjiColors.SurfaceCard)
                            .border(1.dp, KenjiColors.HairlineSubtle, RoundedCornerShape(20.dp))
                            .liquidPress { onSelectChapter(nextChapter) }
                            .padding(horizontal = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        Text(
                            text = "#${nextChapter.attackOrder}",
                            style = KenjiTabularCounter.copy(
                                fontSize = 13.sp,
                                color = KenjiColors.Primary,
                            ),
                        )
                        Icon(
                            imageVector = Lucide.ChevronRight,
                            contentDescription = "Next chapter",
                            tint = KenjiColors.Primary,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }
            }
        }
        Spacer(modifier = Modifier.height(4.dp))
    }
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
    var deckName by remember { mutableStateOf(defaultDeck) }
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

@Composable
private fun LogMockSheetContent(
    subjects: List<CbseSubjectEntity>,
    defaultSubjectId: String,
    onSave: (String, Int, Double, Double, String) -> Unit,
    onDismiss: () -> Unit,
) {
    var subjectId by remember { mutableStateOf(defaultSubjectId) }
    var showSubjectMenu by remember { mutableStateOf(false) }
    var scoreText by remember { mutableStateOf("") }
    var maxScoreText by remember {
        mutableStateOf(subjects.firstOrNull { it.id == defaultSubjectId }?.theoryMax?.toString() ?: "80")
    }
    var durationMin by remember { mutableStateOf("180") }
    var paperRef by remember { mutableStateOf("") }

    val selectedSubject = subjects.firstOrNull { it.id == subjectId } ?: subjects.firstOrNull()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Log Mock Exam",
            fontFamily = KenjiSerif,
            fontSize = 24.sp,
            lineHeight = 28.sp,
            color = KenjiColors.Primary,
        )
        if (selectedSubject != null) {
            KenjiDropdown(
                expanded = showSubjectMenu,
                onExpandedChange = { showSubjectMenu = it },
                options = subjects,
                selected = selectedSubject,
                label = { "${it.id} · ${it.name}" },
                onSelect = { sub ->
                    subjectId = sub.id
                    maxScoreText = sub.theoryMax.toString()
                },
                modifier = Modifier.fillMaxWidth(),
            )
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
