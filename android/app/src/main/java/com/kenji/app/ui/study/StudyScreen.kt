package com.kenji.app.ui.study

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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Plus
import com.composables.icons.lucide.Trash2
import com.kenji.app.data.local.entity.CbseChapterEntity
import com.kenji.app.data.local.entity.CbseSubjectEntity
import com.kenji.app.data.local.entity.MockExamEntity
import com.kenji.app.ui.KenjiCapsuleButton
import com.kenji.app.ui.KenjiColors
import com.kenji.app.ui.KenjiFormatters
import com.kenji.app.ui.KenjiSegmentedControl
import com.kenji.app.ui.KenjiSheetOverlay
import com.kenji.app.ui.KenjiTonalField
import com.kenji.app.ui.KenjiTypographyMono
import com.kenji.app.ui.LiquidButton
import com.kenji.app.ui.LiquidButtonStyle
import com.kenji.app.ui.LiquidChip
import com.kenji.app.ui.liquidPress
import com.kenji.app.ui.opaqueGlassCard
import com.kenji.app.ui.viewmodel.StudySegment
import com.kenji.app.ui.viewmodel.StudyUiState
import com.kenji.domain.model.AnkiBrakeState
import com.kenji.domain.model.ChapterPhaseGroup
import com.kenji.domain.model.ChapterStatus
import com.kenji.domain.model.LanguagePhase
import com.kenji.domain.model.ScheduleTier
import com.kenji.domain.model.SessionKind
import com.kenji.domain.model.StudyPhase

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
    modifier: Modifier = Modifier
) {
    var selectedChapter by remember { mutableStateOf<CbseChapterEntity?>(null) }
    var showAddChapterSheet by remember { mutableStateOf(false) }
    var showLogMockSheet by remember { mutableStateOf(false) }
    var showPhaseGraduateSheet by remember { mutableStateOf<LanguagePhase?>(null) }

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
            item(key = "study_header", contentType = "header") {
                Text(
                    text = "Study",
                    style = MaterialTheme.typography.titleLarge.copy(color = KenjiColors.Primary)
                )
            }

            item(key = "study_segment", contentType = "segmented") {
                KenjiSegmentedControl(
                    options = StudySegment.entries,
                    selected = state.selectedSegment,
                    label = { if (it == StudySegment.CBSE) "CBSE" else "Language" },
                    onSelect = onSelectSegment,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (state.selectedSegment == StudySegment.CBSE) {
                item(key = "cbse_track_card", contentType = "track_card") {
                    CbseTrackBannerCard(state = state)
                }

                item(key = "subjects_header", contentType = "section_header") {
                    Text(
                        text = "6 SUBJECTS · PRACTICALS ${state.totalBankedPractical}/${state.totalMaxPractical}",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = KenjiColors.Muted,
                            letterSpacing = 0.6.sp
                        ),
                        modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                    )
                }

                items(
                    items = state.subjects.chunked(2),
                    key = { pair -> pair.joinToString("_") { it.id } },
                    contentType = { "subject_pair" }
                ) { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { subject ->
                            SubjectCard(
                                subject = subject,
                                isSelected = subject.id == state.selectedSubjectId,
                                latestMock = state.mocks.firstOrNull { it.subjectId == subject.id },
                                onSelect = { onSelectSubject(subject.id) },
                                onToggleVerify = { onVerifyPracticalCarry(subject.id, !subject.practicalCarryVerified) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                        if (pair.size == 1) {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }

                item(key = "chapters_header", contentType = "section_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "ATTACK ORDER · ${KenjiFormatters.shortSubjectName(state.selectedSubjectId).uppercase()}",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = KenjiColors.Muted,
                                letterSpacing = 0.6.sp
                            )
                        )
                        LiquidChip(
                            selected = false,
                            onClick = { showAddChapterSheet = true },
                            minHeight = 36.dp
                        ) {
                            Icon(Lucide.Plus, contentDescription = null, modifier = Modifier.size(14.dp))
                            Text("Add Chapter")
                        }
                    }
                }

                if (state.chaptersForSelectedSubject.isEmpty()) {
                    item(key = "empty_chapters", contentType = "empty") {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .opaqueGlassCard(cornerRadius = 18.dp)
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "No chapters added for ${KenjiFormatters.shortSubjectName(state.selectedSubjectId)} yet.",
                                style = MaterialTheme.typography.bodyMedium.copy(color = KenjiColors.Secondary)
                            )
                        }
                    }
                } else {
                    items(
                        items = state.chaptersForSelectedSubject,
                        key = { it.id },
                        contentType = { "chapter_row" }
                    ) { chapter ->
                        ChapterRowCard(
                            chapter = chapter,
                            onClick = { selectedChapter = chapter }
                        )
                    }
                }

                item(key = "mocks_header", contentType = "section_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "3-HOUR TIMED MOCKS",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = KenjiColors.Muted,
                                letterSpacing = 0.6.sp
                            )
                        )
                        LiquidChip(
                            selected = true,
                            onClick = { showLogMockSheet = true },
                            minHeight = 36.dp
                        ) {
                            Icon(Lucide.Plus, contentDescription = null, modifier = Modifier.size(14.dp))
                            Text("Log Mock")
                        }
                    }
                }

                items(
                    items = state.mocks,
                    key = { it.id },
                    contentType = { "mock_row" }
                ) { mock ->
                    MockExamRowCard(
                        mock = mock,
                        onDelete = { onSoftDeleteMock(mock.id) }
                    )
                }
            } else {
                // LANGUAGE SEGMENT
                item(key = "lang_phase_card", contentType = "lang_phase") {
                    LanguagePhaseHeroCard(
                        state = state,
                        onRequestGraduate = { next -> showPhaseGraduateSheet = next }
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
            onDismiss = { selectedChapter = null }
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
                    onDismiss = { selectedChapter = null }
                )
            }
        }

        KenjiSheetOverlay(
            visible = showAddChapterSheet,
            onDismiss = { showAddChapterSheet = false }
        ) {
            AddChapterSheetContent(
                subjectId = state.selectedSubjectId,
                onSave = { title, group, weight ->
                    onAddChapter(state.selectedSubjectId, title, group, weight)
                    showAddChapterSheet = false
                },
                onDismiss = { showAddChapterSheet = false }
            )
        }

        KenjiSheetOverlay(
            visible = showLogMockSheet,
            onDismiss = { showLogMockSheet = false }
        ) {
            LogMockSheetContent(
                subjects = state.subjects,
                defaultSubjectId = state.selectedSubjectId,
                onSave = { subId, mins, score, maxScore, ref ->
                    onLogMockExam(subId, mins, score, maxScore, ref)
                    showLogMockSheet = false
                },
                onDismiss = { showLogMockSheet = false }
            )
        }

        KenjiSheetOverlay(
            visible = showPhaseGraduateSheet != null,
            onDismiss = { showPhaseGraduateSheet = null }
        ) {
            showPhaseGraduateSheet?.let { nextPhase ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Text(
                        text = "Graduate to ${nextPhase.name}?",
                        style = MaterialTheme.typography.titleLarge.copy(color = KenjiColors.Primary)
                    )
                    Text(
                        text = "Language phases advance forward only (KO_P1 -> KO_P2 -> JP_P3). Cumulative hours remain preserved.",
                        style = MaterialTheme.typography.bodyMedium.copy(color = KenjiColors.Secondary)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        KenjiCapsuleButton(
                            text = "Cancel",
                            onClick = { showPhaseGraduateSheet = null },
                            isPrimary = false,
                            modifier = Modifier.weight(1f)
                        )
                        KenjiCapsuleButton(
                            text = "Confirm",
                            onClick = {
                                onSwitchLanguagePhase(nextPhase)
                                showPhaseGraduateSheet = null
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                }
            }
        }
    }
}

@Composable
private fun CbseTrackBannerCard(state: StudyUiState) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .opaqueGlassCard(cornerRadius = 22.dp)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "CBSE TWO-TRACK",
                style = MaterialTheme.typography.labelSmall.copy(
                    color = KenjiColors.Muted,
                    letterSpacing = 0.6.sp
                )
            )
            Text(
                text = state.studyPhase.name,
                style = KenjiTypographyMono.copy(color = KenjiColors.Primary)
            )
        }
        Text(
            text = "Guaranteed Floor: CBSE 2028 (All 6 Theory · 198/200 Practicals Banked)",
            style = MaterialTheme.typography.bodyMedium.copy(
                color = KenjiColors.Primary,
                fontWeight = FontWeight.Medium
            )
        )
        Text(
            text = "Bonus Upside: July 2027 Math Supplementary (Chance 3)",
            style = MaterialTheme.typography.labelMedium.copy(color = KenjiColors.Secondary)
        )
    }
}

@Composable
private fun SubjectCard(
    subject: CbseSubjectEntity,
    isSelected: Boolean,
    latestMock: MockExamEntity?,
    onSelect: () -> Unit,
    onToggleVerify: () -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .opaqueGlassCard(cornerRadius = 18.dp)
            .liquidPress(onClick = onSelect)
            .padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${KenjiFormatters.shortSubjectName(subject.id)} (${subject.id})",
                style = MaterialTheme.typography.titleMedium.copy(
                    color = if (isSelected) KenjiColors.Primary else KenjiColors.Secondary
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            if (isSelected) {
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(6.dp))
                        .background(KenjiColors.Primary)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = "ACTIVE",
                        style = MaterialTheme.typography.labelSmall.copy(color = KenjiColors.OnPrimary)
                    )
                }
            }
        }
        Text(
            text = "Prac ${subject.practicalBanked}/${subject.practicalMax} · Base ${subject.baselineMay2026}",
            style = KenjiTypographyMono.copy(color = KenjiColors.Secondary)
        )
        Text(
            text = "2028 Target ${subject.targetTheoryMin}-${subject.targetTheoryMax}/${subject.theoryMax}",
            style = KenjiTypographyMono.copy(color = KenjiColors.Primary)
        )
        if (latestMock != null) {
            Text(
                text = "Mock ${latestMock.score.toInt()}/${latestMock.maxScore.toInt()}",
                style = KenjiTypographyMono.copy(color = KenjiColors.Secondary)
            )
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onToggleVerify)
                .padding(top = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Icon(
                imageVector = Lucide.Check,
                contentDescription = null,
                tint = if (subject.practicalCarryVerified) KenjiColors.Primary else KenjiColors.Muted,
                modifier = Modifier.size(14.dp)
            )
            Text(
                text = if (subject.practicalCarryVerified) "Carry Verified" else "Verify Carry",
                style = MaterialTheme.typography.labelSmall.copy(
                    color = if (subject.practicalCarryVerified) KenjiColors.Primary else KenjiColors.Muted
                )
            )
        }
    }
}

@Composable
private fun ChapterRowCard(
    chapter: CbseChapterEntity,
    onClick: () -> Unit
) {
    val isDeleted = chapter.status == ChapterStatus.DELETED_2028.name
    val isPracticed = chapter.status == ChapterStatus.PRACTICED.name
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 56.dp)
            .opaqueGlassCard(cornerRadius = 16.dp)
            .liquidPress(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Text(
                text = "#${chapter.attackOrder} · ${chapter.title}",
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = if (isDeleted) KenjiColors.Muted else KenjiColors.Primary,
                    fontWeight = FontWeight.Medium
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "${chapter.phaseGroup.replace('_', ' ')} · Weight ${chapter.unitWeight}",
                style = KenjiTypographyMono.copy(color = KenjiColors.Secondary)
            )
        }
        Box(
            modifier = Modifier
                .clip(RoundedCornerShape(10.dp))
                .background(if (isPracticed) KenjiColors.Primary else KenjiColors.SurfaceInset)
                .padding(horizontal = 10.dp, vertical = 5.dp)
        ) {
            Text(
                text = chapter.status.replace('_', ' '),
                style = MaterialTheme.typography.labelSmall.copy(
                    color = if (isPracticed) KenjiColors.OnPrimary else KenjiColors.Secondary
                )
            )
        }
    }
}

@Composable
private fun MockExamRowCard(
    mock: MockExamEntity,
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
            Text(
                text = "${KenjiFormatters.shortSubjectName(mock.subjectId)} · ${mock.paperRef.ifBlank { "3h Mock" }}",
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = KenjiColors.Primary,
                    fontWeight = FontWeight.Medium
                )
            )
            Text(
                text = "${mock.date} · ${mock.score.toInt()}/${mock.maxScore.toInt()} · ${KenjiFormatters.formatDurationShort(mock.durationSec)}",
                style = KenjiTypographyMono.copy(color = KenjiColors.Secondary)
            )
        }
        Box(
            modifier = Modifier
                .size(48.dp)
                .liquidPress(onClick = onDelete),
            contentAlignment = Alignment.Center
        ) {
            Icon(Lucide.Trash2, contentDescription = "Delete mock", tint = KenjiColors.Muted, modifier = Modifier.size(16.dp))
        }
    }
}

@Composable
private fun LanguagePhaseHeroCard(
    state: StudyUiState,
    onRequestGraduate: (LanguagePhase) -> Unit
) {
    val activePhase = state.langConfig?.activePhase
        ?.let { runCatching { LanguagePhase.valueOf(it) }.getOrNull() }
        ?: LanguagePhase.KO_P1
    val koHours = KenjiFormatters.formatHoursDecimal(state.langConfig?.totalKoBaseSec ?: 0L)
    val jpHours = KenjiFormatters.formatHoursDecimal(state.langConfig?.totalJpBaseSec ?: 0L)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .opaqueGlassCard(cornerRadius = 22.dp)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "ACTIVE LANGUAGE PHASE",
            style = MaterialTheme.typography.labelSmall.copy(
                color = KenjiColors.Muted,
                letterSpacing = 0.6.sp
            )
        )
        Text(
            text = when (activePhase) {
                LanguagePhase.KO_P1 -> "KO Phase 1 · Input Only"
                LanguagePhase.KO_P2 -> "KO Phase 2 · Immersion + Output"
                LanguagePhase.JP_P3 -> "JP Phase 3 · Japanese"
            },
            style = MaterialTheme.typography.titleLarge.copy(color = KenjiColors.Primary)
        )
        Text(
            text = "KO: $koHours / 600h B1 · JP: $jpHours",
            style = KenjiTypographyMono.copy(color = KenjiColors.Secondary)
        )
        val nextPhase = when (activePhase) {
            LanguagePhase.KO_P1 -> LanguagePhase.KO_P2
            LanguagePhase.KO_P2 -> LanguagePhase.JP_P3
            LanguagePhase.JP_P3 -> null
        }
        if (nextPhase != null) {
            LiquidButton(
                onClick = { onRequestGraduate(nextPhase) },
                style = LiquidButtonStyle.SECONDARY,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Graduate to ${nextPhase.name}")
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
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "ANKI GUARDRAIL",
            style = MaterialTheme.typography.labelSmall.copy(
                color = if (isDanger) KenjiColors.Danger else KenjiColors.Muted,
                letterSpacing = 0.6.sp
            )
        )
        Text(
            text = "State: $brake · Comeback: ${comeback}d",
            style = KenjiTypographyMono.copy(
                color = if (isDanger) KenjiColors.Danger else KenjiColors.Primary
            )
        )
        Text(
            text = "Threshold: >22m locks new cards until a Normal/Crunch day logs <15m.",
            style = MaterialTheme.typography.bodyMedium.copy(color = KenjiColors.Secondary)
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
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "SCHEDULE TIER BLUEPRINT",
            style = MaterialTheme.typography.labelSmall.copy(
                color = KenjiColors.Muted,
                letterSpacing = 0.6.sp
            )
        )
        Text(
            text = if (tier == ScheduleTier.TIER_2_PRE_JOB) {
                "Tier 2 (Pre-Job) · ~16.5h/wk Language + 80m/day CBSE"
            } else {
                "Tier 1 (Job + CBSE) · ~13.9h/wk Language + 50m/day CBSE"
            },
            style = MaterialTheme.typography.bodyMedium.copy(color = KenjiColors.Primary)
        )
        Text(
            text = "Phase 1 Rule: Input only · No speaking sentences.",
            style = MaterialTheme.typography.labelMedium.copy(color = KenjiColors.Secondary)
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ChapterActionSheetContent(
    chapter: CbseChapterEntity,
    onLogSession: (SessionKind, Int) -> Unit,
    onUpdateStatus: (ChapterStatus) -> Unit,
    onDismiss: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "#${chapter.attackOrder} ${chapter.title}",
            style = MaterialTheme.typography.titleLarge.copy(color = KenjiColors.Primary)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            LiquidButton(
                onClick = { onLogSession(SessionKind.SOLVE, 30) },
                style = LiquidButtonStyle.PRIMARY,
                modifier = Modifier.weight(1f)
            ) {
                Text("+30m Solve")
            }
            LiquidButton(
                onClick = { onLogSession(SessionKind.VIDEO, 20) },
                style = LiquidButtonStyle.SECONDARY,
                modifier = Modifier.weight(1f)
            ) {
                Text("+20m Video")
            }
        }
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            listOf(
                ChapterStatus.NOT_STARTED,
                ChapterStatus.IN_PROGRESS,
                ChapterStatus.PRACTICED,
                ChapterStatus.DELETED_2028
            ).forEach { st ->
                LiquidChip(
                    selected = chapter.status == st.name,
                    isAlert = st == ChapterStatus.DELETED_2028,
                    onClick = { onUpdateStatus(st) },
                    minHeight = 42.dp
                ) {
                    Text(st.name.replace('_', ' '))
                }
            }
        }
        Text(
            text = "Flagging DELETED_2028 preserves historical logs and archives pending errors to ARCHIVED_DELETED_SYLLABUS.",
            style = MaterialTheme.typography.labelSmall.copy(color = KenjiColors.Muted)
        )
        KenjiCapsuleButton(
            text = "Close",
            onClick = onDismiss,
            isPrimary = false,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(6.dp))
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AddChapterSheetContent(
    subjectId: String,
    onSave: (String, ChapterPhaseGroup, Int) -> Unit,
    onDismiss: () -> Unit
) {
    var title by remember { mutableStateOf("") }
    var group by remember { mutableStateOf(ChapterPhaseGroup.PHASE_A_NON_CALC) }
    var weight by remember { mutableStateOf("8") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Add Chapter (${KenjiFormatters.shortSubjectName(subjectId)})",
            style = MaterialTheme.typography.titleLarge.copy(color = KenjiColors.Primary)
        )
        KenjiTonalField(
            value = title,
            onValueChange = { title = it },
            label = "Chapter Title",
            placeholder = "e.g. Matrices & Determinants"
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ChapterPhaseGroup.entries.forEach { pg ->
                LiquidChip(
                    selected = group == pg,
                    onClick = { group = pg },
                    minHeight = 40.dp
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
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            KenjiCapsuleButton(text = "Cancel", onClick = onDismiss, isPrimary = false, modifier = Modifier.weight(1f))
            KenjiCapsuleButton(
                text = "Add",
                onClick = { onSave(title, group, weight.toIntOrNull() ?: 5) },
                enabled = title.isNotBlank(),
                modifier = Modifier.weight(1f)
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
    onDismiss: () -> Unit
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
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Log 3-Hour Mock Exam",
            style = MaterialTheme.typography.titleLarge.copy(color = KenjiColors.Primary)
        )
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            subjects.forEach { sub ->
                LiquidChip(
                    selected = subjectId == sub.id,
                    onClick = {
                        subjectId = sub.id
                        maxScoreText = sub.theoryMax.toString()
                    },
                    minHeight = 40.dp
                ) {
                    Text(KenjiFormatters.shortSubjectName(sub.id))
                }
            }
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            KenjiTonalField(
                value = scoreText,
                onValueChange = { scoreText = it },
                label = "Score",
                placeholder = "42",
                isMono = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f)
            )
            KenjiTonalField(
                value = maxScoreText,
                onValueChange = { maxScoreText = it },
                label = "Max Score",
                isMono = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.weight(1f)
            )
        }
        KenjiTonalField(
            value = durationMin,
            onValueChange = { durationMin = it.filter(Char::isDigit) },
            label = "Duration (Minutes)",
            isMono = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )
        KenjiTonalField(
            value = paperRef,
            onValueChange = { paperRef = it },
            label = "Paper Reference",
            placeholder = "e.g. CBSE SQP 2027"
        )
        val score = scoreText.toDoubleOrNull()
        val maxScore = maxScoreText.toDoubleOrNull()
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            KenjiCapsuleButton(text = "Cancel", onClick = onDismiss, isPrimary = false, modifier = Modifier.weight(1f))
            KenjiCapsuleButton(
                text = "Save Mock",
                onClick = {
                    if (score != null && maxScore != null && maxScore > 0.0) {
                        onSave(subjectId, durationMin.toIntOrNull() ?: 180, score, maxScore, paperRef)
                    }
                },
                enabled = score != null && maxScore != null && maxScore > 0.0,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
    }
}
