package com.kenji.app.ui.progress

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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.ChevronLeft
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Plus
import com.composables.icons.lucide.Trash2
import com.kenji.app.data.local.dao.CalendarDaySummary
import com.kenji.app.data.local.dao.SubjectMockTrendRow
import com.kenji.app.data.local.entity.CbseSubjectEntity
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
import com.kenji.app.ui.viewmodel.ProgressSegment
import com.kenji.app.ui.viewmodel.ProgressUiState
import com.kenji.domain.model.ChapterId
import com.kenji.domain.model.IstDate
import com.kenji.domain.model.Pillar
import com.kenji.domain.model.SessionKind
import com.kenji.domain.model.SubjectId
import java.time.YearMonth
import java.util.Locale

@Composable
fun ProgressScreen(
    state: ProgressUiState,
    onSelectSegment: (ProgressSegment) -> Unit,
    onSetTrendRangeDays: (Int) -> Unit,
    onShiftMonth: (Long) -> Unit,
    onSelectDate: (IstDate) -> Unit,
    onLogBackdatedSession: (IstDate, Pillar, SubjectId?, ChapterId?, SessionKind, Int) -> Unit,
    onLogBackdatedAnki: (IstDate, String, Int, Int) -> Unit,
    onSoftDeleteSession: (String) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    var showBackdateSheet by remember { mutableStateOf(false) }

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
            item(key = "progress_header", contentType = "header") {
                Text(
                    text = "Progress",
                    style = MaterialTheme.typography.titleLarge.copy(color = KenjiColors.Primary)
                )
            }

            item(key = "progress_segment", contentType = "segmented") {
                KenjiSegmentedControl(
                    options = ProgressSegment.entries,
                    selected = state.selectedSegment,
                    label = { if (it == ProgressSegment.TRENDS) "Trends" else "History" },
                    onSelect = onSelectSegment,
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (state.selectedSegment == ProgressSegment.TRENDS) {
                item(key = "trend_range_chips", contentType = "range_chips") {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(7, 30).forEach { days ->
                            LiquidChip(
                                selected = state.trendRangeDays == days,
                                onClick = { onSetTrendRangeDays(days) },
                                minHeight = 40.dp
                            ) {
                                Text("${days}D")
                            }
                        }
                    }
                }

                item(key = "pillar_split_card", contentType = "pillar_split") {
                    PillarSplitCard(state = state)
                }

                item(key = "pen_screen_card", contentType = "pen_screen") {
                    PenScreenRatioCard(
                        videoSec = state.penScreenRatio.videoSec,
                        solveSec = state.penScreenRatio.solveSec
                    )
                }

                item(key = "lang_milestone_card", contentType = "lang_milestone") {
                    LanguageMilestoneCard(state = state)
                }

                item(key = "mock_trends_header", contentType = "section_header") {
                    Text(
                        text = "CBSE MOCK TRAJECTORY",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = KenjiColors.Muted,
                            letterSpacing = 0.6.sp
                        ),
                        modifier = Modifier.padding(top = 4.dp, start = 4.dp)
                    )
                }

                val groupedMocks = state.mockTrends.groupBy { it.subjectId }
                items(
                    items = state.subjects,
                    key = { "trend_${it.id}" },
                    contentType = { "mock_trend_row" }
                ) { subject ->
                    SubjectMockTrendCard(
                        subject = subject,
                        points = groupedMocks[subject.id].orEmpty()
                    )
                }
            } else {
                // HISTORY SEGMENT
                item(key = "month_calendar_card", contentType = "calendar") {
                    IstCalendarCard(
                        monthPrefix = state.selectedMonthPrefix,
                        heatmapDays = state.heatmapDays,
                        selectedDate = state.selectedDate,
                        onShiftMonth = onShiftMonth,
                        onSelectDate = onSelectDate
                    )
                }

                item(key = "selected_day_header", contentType = "day_header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column {
                            Text(
                                text = state.selectedDate.iso,
                                style = KenjiTypographyMono.copy(
                                    fontSize = 16.sp,
                                    color = KenjiColors.Primary,
                                    fontWeight = FontWeight.Medium
                                )
                            )
                            val meta = state.selectedDayState?.let {
                                "${it.dayMode} · ${it.tierSnapshot}"
                            } ?: "No daily state recorded"
                            Text(
                                text = meta,
                                style = MaterialTheme.typography.labelMedium.copy(color = KenjiColors.Secondary)
                            )
                        }
                        LiquidButton(
                            onClick = { showBackdateSheet = true },
                            style = LiquidButtonStyle.PRIMARY,
                            minHeight = 48.dp
                        ) {
                            Icon(Lucide.Plus, contentDescription = null, modifier = Modifier.size(16.dp))
                            Text("Backdate")
                        }
                    }
                }

                if (state.selectedDayAnki.isNotEmpty()) {
                    item(key = "selected_day_anki", contentType = "day_anki") {
                        val totalDur = state.selectedDayAnki.sumOf { it.durationSec }
                        val totalRev = state.selectedDayAnki.sumOf { it.reviewCount }
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .opaqueGlassCard(cornerRadius = 16.dp)
                                .padding(14.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "Anki Snapshot",
                                style = MaterialTheme.typography.bodyMedium.copy(color = KenjiColors.Primary)
                            )
                            Text(
                                text = "${KenjiFormatters.formatDurationShort(totalDur)} · $totalRev rev",
                                style = KenjiTypographyMono.copy(color = KenjiColors.Secondary)
                            )
                        }
                    }
                }

                items(
                    items = state.selectedDaySessions,
                    key = { it.id },
                    contentType = { "history_session" }
                ) { session ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .opaqueGlassCard(cornerRadius = 16.dp)
                            .padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            val sub = session.subjectId?.let { " · ${KenjiFormatters.shortSubjectName(it)}" }.orEmpty()
                            Text(
                                text = "${session.pillar}$sub · ${session.mode}",
                                style = MaterialTheme.typography.bodyMedium.copy(color = KenjiColors.Primary)
                            )
                            Text(
                                text = KenjiFormatters.formatDurationShort(session.durationSec),
                                style = KenjiTypographyMono.copy(color = KenjiColors.Secondary)
                            )
                        }
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .liquidPress(onClick = { onSoftDeleteSession(session.id) }),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(Lucide.Trash2, contentDescription = "Delete", tint = KenjiColors.Muted, modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }
        }

        KenjiSheetOverlay(
            visible = showBackdateSheet,
            onDismiss = { showBackdateSheet = false }
        ) {
            BackdateLogSheetContent(
                selectedDate = state.selectedDate,
                subjects = state.subjects,
                onSaveSession = { pillar, subId, kind, mins ->
                    onLogBackdatedSession(state.selectedDate, pillar, subId, null, kind, mins)
                    showBackdateSheet = false
                },
                onSaveAnki = { deck, mins, revs ->
                    onLogBackdatedAnki(state.selectedDate, deck, mins, revs)
                    showBackdateSheet = false
                },
                onDismiss = { showBackdateSheet = false }
            )
        }
    }
}

@Composable
private fun PillarSplitCard(state: ProgressUiState) {
    val cbseSec = state.pillarTotals.firstOrNull { it.pillar == Pillar.CBSE.name }?.totalSec ?: 0
    val langSec = state.pillarTotals.firstOrNull { it.pillar == Pillar.LANGUAGE.name }?.totalSec ?: 0
    val total = (cbseSec + langSec).coerceAtLeast(1)
    val cbseFraction = (cbseSec.toFloat() / total.toFloat()).coerceIn(0f, 1f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .opaqueGlassCard(cornerRadius = 22.dp)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = "${state.trendRangeDays}-DAY PILLAR SPLIT",
            style = MaterialTheme.typography.labelSmall.copy(
                color = KenjiColors.Muted,
                letterSpacing = 0.6.sp
            )
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Text(
                text = "CBSE ${KenjiFormatters.formatDurationShort(cbseSec)}",
                style = KenjiTypographyMono.copy(color = KenjiColors.Primary)
            )
            Text(
                text = "Lang ${KenjiFormatters.formatDurationShort(langSec)}",
                style = KenjiTypographyMono.copy(color = KenjiColors.Secondary)
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(8.dp)
                .clip(CircleShape)
                .background(KenjiColors.SurfaceInset)
        ) {
            if (cbseSec + langSec > 0) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth(cbseFraction)
                        .height(8.dp)
                        .clip(CircleShape)
                        .background(KenjiColors.Primary)
                )
            }
        }
    }
}

@Composable
private fun PenScreenRatioCard(videoSec: Int, solveSec: Int) {
    val ratioText = when {
        videoSec == 0 && solveSec == 0 -> "0.0 : 1"
        videoSec == 0 -> "INF : 1"
        else -> String.format(Locale.US, "%.1f : 1", solveSec.toDouble() / videoSec.toDouble())
    }
    val isHealthy = videoSec == 0 || solveSec >= videoSec * 2

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .opaqueGlassCard(cornerRadius = 22.dp, isDanger = !isHealthy)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "PEN > SCREEN RATIO",
                style = MaterialTheme.typography.labelSmall.copy(
                    color = if (isHealthy) KenjiColors.Muted else KenjiColors.Danger,
                    letterSpacing = 0.6.sp
                )
            )
            Text(
                text = ratioText,
                style = KenjiTypographyMono.copy(
                    fontSize = 18.sp,
                    color = if (isHealthy) KenjiColors.Primary else KenjiColors.Danger,
                    fontWeight = FontWeight.Medium
                )
            )
        }
        Text(
            text = "Solve ${KenjiFormatters.formatDurationShort(solveSec)} vs Video ${KenjiFormatters.formatDurationShort(videoSec)} (target >= 2.0 : 1)",
            style = MaterialTheme.typography.bodyMedium.copy(color = KenjiColors.Secondary)
        )
    }
}

@Composable
private fun LanguageMilestoneCard(state: ProgressUiState) {
    val koSec = state.langConfig?.totalKoBaseSec ?: 0L
    val jpSec = state.langConfig?.totalJpBaseSec ?: 0L
    val a2TargetSec = 350L * 3600L
    val b1TargetSec = 600L * 3600L
    val b1Progress = (koSec.toFloat() / b1TargetSec.toFloat()).coerceIn(0f, 1f)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .opaqueGlassCard(cornerRadius = 22.dp)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = "LANGUAGE MILESTONES",
            style = MaterialTheme.typography.labelSmall.copy(
                color = KenjiColors.Muted,
                letterSpacing = 0.6.sp
            )
        )
        Text(
            text = "KO ${KenjiFormatters.formatHoursDecimal(koSec)} / 600h B1 (A2: 350h) · JP ${KenjiFormatters.formatHoursDecimal(jpSec)}",
            style = KenjiTypographyMono.copy(color = KenjiColors.Primary)
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
                .background(KenjiColors.SurfaceInset)
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(b1Progress.coerceAtLeast(if (koSec > 0 && koSec < a2TargetSec) 0.02f else 0f))
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(KenjiColors.Primary)
            )
        }
    }
}

@Composable
private fun SubjectMockTrendCard(
    subject: CbseSubjectEntity,
    points: List<SubjectMockTrendRow>
) {
    val normalizedPoints = remember(subject.id, subject.baselineMay2026, subject.theoryMax, points) {
        val maxVal = subject.theoryMax.toFloat().coerceAtLeast(1f)
        buildList {
            add((subject.baselineMay2026.toFloat() / maxVal).coerceIn(0f, 1f))
            points.forEach { p ->
                add((p.score.toFloat() / p.maxScore.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f))
            }
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .opaqueGlassCard(cornerRadius = 16.dp)
            .padding(horizontal = 14.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "${KenjiFormatters.shortSubjectName(subject.id)} (${subject.id})",
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = KenjiColors.Primary,
                    fontWeight = FontWeight.Medium
                )
            )
            val latestText = points.lastOrNull()?.let { "${it.score.toInt()}/${it.maxScore.toInt()}" } ?: "No mocks"
            Text(
                text = "Base ${subject.baselineMay2026} -> Target ${subject.targetTheoryMin}-${subject.targetTheoryMax} · $latestText",
                style = KenjiTypographyMono.copy(color = KenjiColors.Secondary)
            )
        }

        Box(
            modifier = Modifier
                .size(width = 84.dp, height = 28.dp)
                .drawWithCache {
                    val path = Path()
                    val stroke = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round)
                    val pts = normalizedPoints
                    if (pts.isNotEmpty()) {
                        val stepX = if (pts.size <= 1) 0f else size.width / (pts.size - 1)
                        pts.forEachIndexed { i, v ->
                            val x = i * stepX
                            val y = size.height - (v * (size.height - 4.dp.toPx())) - 2.dp.toPx()
                            if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
                        }
                    }
                    val lastX = if (pts.size <= 1) 0f else size.width
                    val lastY = pts.lastOrNull()?.let {
                        size.height - (it * (size.height - 4.dp.toPx())) - 2.dp.toPx()
                    } ?: (size.height / 2f)
                    val dotRadius = 3.dp.toPx()
                    onDrawBehind {
                        if (pts.size >= 2) {
                            drawPath(path = path, color = KenjiColors.Primary, style = stroke)
                        }
                        drawCircle(
                            color = KenjiColors.Primary,
                            radius = dotRadius,
                            center = Offset(lastX, lastY)
                        )
                    }
                }
        )
    }
}

@Composable
private fun IstCalendarCard(
    monthPrefix: String,
    heatmapDays: List<CalendarDaySummary>,
    selectedDate: IstDate,
    onShiftMonth: (Long) -> Unit,
    onSelectDate: (IstDate) -> Unit
) {
    val ym = remember(monthPrefix) { YearMonth.parse(monthPrefix) }
    val dayTotals = remember(heatmapDays) { heatmapDays.associate { it.date to it.totalSec } }
    val daysInMonth = ym.lengthOfMonth()
    val leadingBlanks = ym.atDay(1).dayOfWeek.value - 1 // Mon=0..Sun=6
    val totalCells = leadingBlanks + daysInMonth
    val weeks = (totalCells + 6) / 7

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .opaqueGlassCard(cornerRadius = 22.dp)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .liquidPress(onClick = { onShiftMonth(-1L) }),
                contentAlignment = Alignment.Center
            ) {
                Icon(Lucide.ChevronLeft, contentDescription = "Previous month", tint = KenjiColors.Primary)
            }
            Text(
                text = monthPrefix,
                style = KenjiTypographyMono.copy(
                    fontSize = 15.sp,
                    color = KenjiColors.Primary,
                    fontWeight = FontWeight.Medium
                )
            )
            Box(
                modifier = Modifier
                    .size(48.dp)
                    .liquidPress(onClick = { onShiftMonth(1L) }),
                contentAlignment = Alignment.Center
            ) {
                Icon(Lucide.ChevronRight, contentDescription = "Next month", tint = KenjiColors.Primary)
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (week in 0 until weeks) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    for (dow in 0 until 7) {
                        val cellIndex = week * 7 + dow
                        val dayNum = cellIndex - leadingBlanks + 1
                        if (dayNum in 1..daysInMonth) {
                            val dateIso = String.format(Locale.US, "%s-%02d", monthPrefix, dayNum)
                            val totalSec = dayTotals[dateIso] ?: 0
                            val isSelected = selectedDate.iso == dateIso
                            val bg = when {
                                isSelected -> KenjiColors.Primary
                                totalSec >= 7200 -> KenjiColors.Secondary
                                totalSec >= 3600 -> KenjiColors.DockActivePill
                                totalSec > 0 -> KenjiColors.SurfaceElevated
                                else -> KenjiColors.SurfaceInset
                            }
                            val fg = if (isSelected) KenjiColors.OnPrimary else KenjiColors.Primary
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(bg)
                                    .clickable { onSelectDate(IstDate(dateIso)) },
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = dayNum.toString(),
                                    style = KenjiTypographyMono.copy(fontSize = 11.sp, color = fg)
                                )
                            }
                        } else {
                            Spacer(modifier = Modifier.weight(1f))
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun BackdateLogSheetContent(
    selectedDate: IstDate,
    subjects: List<CbseSubjectEntity>,
    onSaveSession: (Pillar, SubjectId?, SessionKind, Int) -> Unit,
    onSaveAnki: (String, Int, Int) -> Unit,
    onDismiss: () -> Unit
) {
    var mode by remember { mutableStateOf("SESSION") }
    var pillar by remember { mutableStateOf(Pillar.CBSE) }
    var subjectId by remember { mutableStateOf("041") }
    var kind by remember { mutableStateOf(SessionKind.SOLVE) }
    var durationMin by remember { mutableStateOf("30") }
    var reviews by remember { mutableStateOf("50") }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Backdate (${selectedDate.iso})",
            style = MaterialTheme.typography.titleLarge.copy(color = KenjiColors.Primary)
        )
        KenjiSegmentedControl(
            options = listOf("SESSION", "ANKI"),
            selected = mode,
            label = { it },
            onSelect = { mode = it },
            modifier = Modifier.fillMaxWidth()
        )

        if (mode == "SESSION") {
            KenjiSegmentedControl(
                options = listOf(Pillar.CBSE, Pillar.LANGUAGE),
                selected = pillar,
                label = { it.name },
                onSelect = {
                    pillar = it
                    kind = if (it == Pillar.CBSE) SessionKind.SOLVE else SessionKind.IMMERSION
                },
                modifier = Modifier.fillMaxWidth()
            )
            if (pillar == Pillar.CBSE) {
                FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    subjects.forEach { sub ->
                        LiquidChip(selected = subjectId == sub.id, onClick = { subjectId = sub.id }, minHeight = 40.dp) {
                            Text(KenjiFormatters.shortSubjectName(sub.id))
                        }
                    }
                }
            }
            val kinds = if (pillar == Pillar.CBSE) listOf(SessionKind.SOLVE, SessionKind.VIDEO, SessionKind.MOCK)
            else listOf(SessionKind.IMMERSION, SessionKind.ANKI, SessionKind.OUTPUT)
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                kinds.forEach { k ->
                    LiquidChip(selected = kind == k, onClick = { kind = k }, minHeight = 40.dp) {
                        Text(k.name)
                    }
                }
            }
        } else {
            KenjiTonalField(
                value = reviews,
                onValueChange = { reviews = it.filter(Char::isDigit) },
                label = "Anki Reviews",
                isMono = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
            )
        }

        KenjiTonalField(
            value = durationMin,
            onValueChange = { durationMin = it.filter(Char::isDigit) },
            label = "Duration (Minutes)",
            isMono = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number)
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            KenjiCapsuleButton(text = "Cancel", onClick = onDismiss, isPrimary = false, modifier = Modifier.weight(1f))
            KenjiCapsuleButton(
                text = "Save Backdate",
                onClick = {
                    val mins = durationMin.toIntOrNull() ?: 0
                    if (mode == "SESSION") {
                        onSaveSession(pillar, if (pillar == Pillar.CBSE) SubjectId(subjectId) else null, kind, mins)
                    } else {
                        onSaveAnki("Korean::어휘::500 Words", mins, reviews.toIntOrNull() ?: 0)
                    }
                },
                enabled = (durationMin.toIntOrNull() ?: 0) > 0,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
    }
}
