package com.kenji.app.ui.progress

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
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
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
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
import com.kenji.app.ui.KenjiMotion
import com.kenji.app.ui.KenjiSegmentedControl
import com.kenji.app.ui.KenjiSerif
import com.kenji.app.ui.KenjiSheetOverlay
import com.kenji.app.ui.KenjiTabular
import com.kenji.app.ui.KenjiTabularCounter
import com.kenji.app.ui.KenjiTonalField
import com.kenji.app.ui.liquidPress
import com.kenji.app.ui.opaqueGlassAsymmetricCard
import com.kenji.app.ui.opaqueGlassCard
import com.kenji.app.ui.opaqueGlassNotchedCard
import com.kenji.app.ui.viewmodel.ProgressSegment
import com.kenji.app.ui.viewmodel.ProgressUiState
import com.kenji.domain.model.ChapterId
import com.kenji.domain.model.IstDate
import com.kenji.domain.model.Pillar
import com.kenji.domain.model.SessionKind
import com.kenji.domain.model.SubjectId
import java.time.YearMonth
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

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

    val totalRangeSec = remember(state.pillarTotals) {
        state.pillarTotals.sumOf { it.totalSec }
    }
    val videoSec = state.penScreenRatio.videoSec
    val solveSec = state.penScreenRatio.solveSec
    val isPenHealthy = videoSec == 0 || solveSec >= videoSec * 2
    val ratioProgress = when {
        videoSec == 0 && solveSec == 0 -> 0f
        videoSec == 0 -> 1f
        else -> (solveSec.toFloat() / (videoSec * 2f)).coerceIn(0f, 1f)
    }
    val totalHoursBadge = remember(totalRangeSec) {
        val hrs = totalRangeSec / 3600.0
        if (hrs >= 10.0) "${hrs.roundToInt()}h" else String.format(Locale.US, "%.1fh", hrs)
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = contentPadding.calculateTopPadding() + 8.dp),
        ) {
            // Fixed Top Header + Segmented Control (matching TodayScreen & StudyScreen)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    ProgressSegmentedBadgeRing(
                        progress = ratioProgress,
                        centerValue = totalHoursBadge,
                        centerLabel = "${state.trendRangeDays}D",
                        fillColor = if (isPenHealthy) KenjiColors.Sage else KenjiColors.Terracotta,
                    )
                    Column(
                        modifier = Modifier.width(IntrinsicSize.Max),
                        horizontalAlignment = Alignment.End,
                    ) {
                        Text(
                            text = "Progress",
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
                            text = "Analytics & history",
                            fontFamily = KenjiSerif,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Normal,
                            color = KenjiColors.Secondary,
                            maxLines = 1,
                        )
                    }
                }

                KenjiSegmentedControl(
                    options = ProgressSegment.entries,
                    selected = state.selectedSegment,
                    label = { if (it == ProgressSegment.TRENDS) "Analytics" else "History" },
                    onSelect = onSelectSegment,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            AnimatedContent(
                targetState = state.selectedSegment,
                modifier = Modifier.weight(1f),
                transitionSpec = {
                    val forward = targetState == ProgressSegment.HISTORY
                    val sign = if (forward) 1 else -1
                    (
                        fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                            slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { sign * (it / 8) }
                        ) togetherWith (
                        fadeOut(tween(160)) +
                            slideOutHorizontally(tween(180)) { -sign * (it / 8) }
                        )
                },
                label = "progress_segment_transition",
            ) { segment ->
                if (segment == ProgressSegment.TRENDS) {
                    val groupedMocks = remember(state.mockTrends) {
                        state.mockTrends.groupBy { it.subjectId }
                    }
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
                        item(key = "analytics_hero", contentType = "hero") {
                            AnalyticsHeroCard(
                                state = state,
                                totalRangeSec = totalRangeSec,
                                onSetTrendRangeDays = onSetTrendRangeDays,
                            )
                        }

                        item(key = "daily_bar_chart", contentType = "bar_chart") {
                            DailyStudyBarChartCard(
                                todayIst = state.todayIst,
                                rangeDays = state.trendRangeDays,
                                dailyTotals = state.dailyTotals,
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
                                    letterSpacing = 0.6.sp,
                                ),
                                modifier = Modifier.padding(top = 4.dp, start = 4.dp),
                            )
                        }

                        items(
                            items = state.subjects,
                            key = { "trend_${it.id}" },
                            contentType = { "mock_trend_row" },
                        ) { subject ->
                            SubjectMockTrendCard(
                                subject = subject,
                                points = groupedMocks[subject.id].orEmpty(),
                            )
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
                        item(key = "month_calendar_card", contentType = "calendar") {
                            IstCalendarCard(
                                monthPrefix = state.selectedMonthPrefix,
                                heatmapDays = state.heatmapDays,
                                selectedDate = state.selectedDate,
                                onShiftMonth = onShiftMonth,
                                onSelectDate = onSelectDate,
                            )
                        }

                        item(key = "selected_day_header", contentType = "day_header") {
                            SelectedDaySummaryCard(
                                selectedDate = state.selectedDate,
                                dayMode = state.selectedDayState?.dayMode,
                                tierSnapshot = state.selectedDayState?.tierSnapshot,
                                totalSec = state.selectedDaySessions.sumOf { it.durationSec },
                                onBackdate = { showBackdateSheet = true },
                            )
                        }

                        if (state.selectedDayAnki.isNotEmpty()) {
                            item(key = "selected_day_anki", contentType = "day_anki") {
                                val totalDur = state.selectedDayAnki.sumOf { it.durationSec }
                                val totalRev = state.selectedDayAnki.sumOf { it.reviewCount }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .opaqueGlassCard(cornerRadius = 18.dp)
                                        .padding(16.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "Anki Snapshot",
                                        style = MaterialTheme.typography.bodyMedium.copy(
                                            color = KenjiColors.Primary,
                                            fontWeight = FontWeight.Medium,
                                        ),
                                    )
                                    Text(
                                        text = "${KenjiFormatters.formatDurationShort(totalDur)} · $totalRev rev",
                                        style = KenjiTabular.copy(
                                            fontSize = 13.sp,
                                            color = KenjiColors.Sage,
                                            fontWeight = FontWeight.SemiBold,
                                        ),
                                    )
                                }
                            }
                        }

                        if (state.selectedDaySessions.isEmpty()) {
                            item(key = "history_empty_day", contentType = "empty_day") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .opaqueGlassCard(cornerRadius = 18.dp)
                                        .padding(18.dp),
                                ) {
                                    Text(
                                        text = "No study sessions logged on ${state.selectedDate.iso}.",
                                        style = MaterialTheme.typography.bodyMedium.copy(color = KenjiColors.Secondary),
                                    )
                                }
                            }
                        } else {
                            items(
                                items = state.selectedDaySessions,
                                key = { it.id },
                                contentType = { "history_session" },
                            ) { session ->
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .opaqueGlassCard(cornerRadius = 18.dp)
                                        .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = 12.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Column(
                                        modifier = Modifier.weight(1f),
                                        verticalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        val sub = session.subjectId?.let { " · ${KenjiFormatters.shortSubjectName(it)}" }.orEmpty()
                                        Text(
                                            text = "${formatPillarLabel(session.pillar)}$sub · ${formatSessionModeLabel(session.mode)}",
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                color = KenjiColors.Primary,
                                                fontWeight = FontWeight.Medium,
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                        Text(
                                            text = KenjiFormatters.formatDurationShort(session.durationSec),
                                            style = KenjiTabular.copy(
                                                fontSize = 12.sp,
                                                color = KenjiColors.Secondary,
                                            ),
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .size(44.dp)
                                            .clip(CircleShape)
                                            .liquidPress(onClick = { onSoftDeleteSession(session.id) }),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Icon(
                                            Lucide.Trash2,
                                            contentDescription = "Delete",
                                            tint = KenjiColors.Muted,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        KenjiSheetOverlay(
            visible = showBackdateSheet,
            onDismiss = { showBackdateSheet = false },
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
                onDismiss = { showBackdateSheet = false },
            )
        }
    }
}

@Composable
private fun AnalyticsHeroCard(
    state: ProgressUiState,
    totalRangeSec: Int,
    onSetTrendRangeDays: (Int) -> Unit,
) {
    val cbseSec = state.pillarTotals.firstOrNull { it.pillar == Pillar.CBSE.name }?.totalSec ?: 0
    val langSec = state.pillarTotals.firstOrNull { it.pillar == Pillar.LANGUAGE.name }?.totalSec ?: 0
    val splitTotal = (cbseSec + langSec).coerceAtLeast(1)
    val cbseFraction = (cbseSec.toFloat() / splitTotal.toFloat()).coerceIn(0f, 1f)

    val videoSec = state.penScreenRatio.videoSec
    val solveSec = state.penScreenRatio.solveSec
    val ratioText = when {
        videoSec == 0 && solveSec == 0 -> "0.0 : 1"
        videoSec == 0 -> "∞ : 1"
        else -> String.format(Locale.US, "%.1f : 1", solveSec.toDouble() / videoSec.toDouble())
    }
    val isHealthy = videoSec == 0 || solveSec >= videoSec * 2

    Box(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .opaqueGlassNotchedCard(
                    topLeftRadius = 26.dp,
                    bottomRadius = 26.dp,
                    notchWidth = 112.dp,
                    notchHeight = 44.dp,
                )
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(
                modifier = Modifier.padding(end = 108.dp),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = KenjiFormatters.formatHoursDecimal(totalRangeSec.toLong()),
                    fontFamily = KenjiSerif,
                    fontSize = 26.sp,
                    fontWeight = FontWeight.Medium,
                    color = KenjiColors.Primary,
                )
                Text(
                    text = "Logged in last ${state.trendRangeDays} days",
                    style = MaterialTheme.typography.labelMedium.copy(color = KenjiColors.Secondary),
                )
            }

            // Pen > Screen + Pillar split metrics
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = "PEN > SCREEN",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = if (isHealthy) KenjiColors.Muted else KenjiColors.Terracotta,
                            letterSpacing = 0.5.sp,
                        ),
                    )
                    Text(
                        text = ratioText,
                        style = KenjiTabular.copy(
                            fontSize = 16.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (isHealthy) KenjiColors.Sage else KenjiColors.Terracotta,
                        ),
                    )
                }

                Column(
                    horizontalAlignment = Alignment.End,
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "CBSE ${KenjiFormatters.formatDurationShort(cbseSec)}",
                        style = KenjiTabular.copy(fontSize = 12.sp, color = KenjiColors.Primary),
                    )
                    Text(
                        text = "Lang ${KenjiFormatters.formatDurationShort(langSec)}",
                        style = KenjiTabular.copy(fontSize = 12.sp, color = KenjiColors.Secondary),
                    )
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(KenjiColors.SurfaceInset),
            ) {
                if (cbseSec + langSec > 0) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(cbseFraction)
                            .height(6.dp)
                            .clip(CircleShape)
                            .background(KenjiColors.Sage),
                    )
                }
            }
        }

        // Top-right 7D | 30D pill selector tucked into notch
        Row(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .clip(RoundedCornerShape(18.dp))
                .background(KenjiColors.SurfaceInset)
                .border(0.75.dp, KenjiColors.HairlineSubtle, RoundedCornerShape(18.dp))
                .padding(3.dp),
            horizontalArrangement = Arrangement.spacedBy(2.dp),
        ) {
            listOf(7, 30).forEach { days ->
                val selected = state.trendRangeDays == days
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(14.dp))
                        .background(if (selected) KenjiColors.Primary else Color.Transparent)
                        .clickable { onSetTrendRangeDays(days) }
                        .padding(horizontal = 12.dp, vertical = 7.dp),
                ) {
                    Text(
                        text = "${days}D",
                        style = KenjiTabular.copy(
                            fontSize = 12.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = if (selected) KenjiColors.OnPrimary else KenjiColors.Secondary,
                        ),
                    )
                }
            }
        }
    }
}

@Composable
private fun DailyStudyBarChartCard(
    todayIst: IstDate,
    rangeDays: Int,
    dailyTotals: List<CalendarDaySummary>,
) {
    val bars = remember(todayIst, rangeDays, dailyTotals) {
        val totalsMap = dailyTotals.associate { it.date to it.totalSec }
        (rangeDays - 1 downTo 0).map { offset ->
            val date = todayIst.plusDays(-offset.toLong())
            date to (totalsMap[date.iso] ?: 0)
        }
    }
    val maxSec = remember(bars) { (bars.maxOfOrNull { it.second } ?: 0).coerceAtLeast(3600) }
    val avgSec = remember(bars) {
        if (bars.isEmpty()) 0 else bars.sumOf { it.second } / bars.size
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .opaqueGlassAsymmetricCard(
                topStart = 22.dp,
                topEnd = 10.dp,
                bottomEnd = 22.dp,
                bottomStart = 22.dp,
            )
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "DAILY CADENCE",
                style = MaterialTheme.typography.labelSmall.copy(
                    color = KenjiColors.Muted,
                    letterSpacing = 0.6.sp,
                ),
            )
            Text(
                text = "Avg ${KenjiFormatters.formatDurationShort(avgSec)}/day",
                style = KenjiTabular.copy(fontSize = 12.sp, color = KenjiColors.Secondary),
            )
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(92.dp)
                .drawWithCache {
                    val count = bars.size.coerceAtLeast(1)
                    val gap = if (count <= 7) 8.dp.toPx() else 3.dp.toPx()
                    val totalGap = gap * (count - 1)
                    val barW = ((size.width - totalGap) / count.toFloat()).coerceAtLeast(2f)
                    val corner = CornerRadius(if (count <= 7) 6.dp.toPx() else 3.dp.toPx())
                    val minBarH = 4.dp.toPx()
                    val baselineY = size.height

                    onDrawBehind {
                        bars.forEachIndexed { index, (date, sec) ->
                            val frac = (sec.toFloat() / maxSec.toFloat()).coerceIn(0f, 1f)
                            val barH = if (sec == 0) minBarH else (frac * (size.height - 6.dp.toPx())).coerceAtLeast(6.dp.toPx())
                            val left = index * (barW + gap)
                            val top = baselineY - barH
                            val color = when {
                                date.iso == todayIst.iso -> KenjiColors.Primary
                                sec >= 7200 -> KenjiColors.Sage
                                sec > 0 -> KenjiColors.Sage.copy(alpha = 0.55f)
                                else -> KenjiColors.SurfaceInset
                            }
                            drawRoundRect(
                                color = color,
                                topLeft = Offset(left, top),
                                size = Size(barW, barH),
                                cornerRadius = corner,
                            )
                        }
                    }
                },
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
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "LANGUAGE MILESTONES",
                style = MaterialTheme.typography.labelSmall.copy(
                    color = KenjiColors.Muted,
                    letterSpacing = 0.6.sp,
                ),
            )
            Text(
                text = "${(b1Progress * 100f).roundToInt()}% B1",
                style = KenjiTabular.copy(
                    fontSize = 12.sp,
                    color = KenjiColors.Sage,
                    fontWeight = FontWeight.SemiBold,
                ),
            )
        }
        Text(
            text = "KO ${KenjiFormatters.formatHoursDecimal(koSec)} / 600h B1 · JP ${KenjiFormatters.formatHoursDecimal(jpSec)}",
            style = KenjiTabular.copy(fontSize = 13.sp, color = KenjiColors.Primary),
        )
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(CircleShape)
                .background(KenjiColors.SurfaceInset),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(b1Progress.coerceAtLeast(if (koSec > 0 && koSec < a2TargetSec) 0.02f else 0f))
                    .height(6.dp)
                    .clip(CircleShape)
                    .background(KenjiColors.Sage),
            )
        }
    }
}

@Composable
private fun SubjectMockTrendCard(
    subject: CbseSubjectEntity,
    points: List<SubjectMockTrendRow>,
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
            .opaqueGlassCard(cornerRadius = 18.dp)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "${KenjiFormatters.shortSubjectName(subject.id)} (${subject.id})",
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = KenjiColors.Primary,
                    fontWeight = FontWeight.Medium,
                ),
            )
            val latestText = points.lastOrNull()?.let { "${it.score.toInt()}/${it.maxScore.toInt()}" } ?: "No mocks"
            Text(
                text = "Base ${subject.baselineMay2026} -> Target ${subject.targetTheoryMin}-${subject.targetTheoryMax} · $latestText",
                style = KenjiTabular.copy(fontSize = 12.sp, color = KenjiColors.Secondary),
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
                            drawPath(path = path, color = KenjiColors.Sage, style = stroke)
                        }
                        drawCircle(
                            color = KenjiColors.Primary,
                            radius = dotRadius,
                            center = Offset(lastX, lastY),
                        )
                    }
                },
        )
    }
}

@Composable
private fun SelectedDaySummaryCard(
    selectedDate: IstDate,
    dayMode: String?,
    tierSnapshot: String?,
    totalSec: Int,
    onBackdate: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .opaqueGlassCard(cornerRadius = 22.dp)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = selectedDate.iso,
                style = KenjiTabular.copy(
                    fontSize = 16.sp,
                    color = KenjiColors.Primary,
                    fontWeight = FontWeight.SemiBold,
                ),
            )
            val tierLabel = when (tierSnapshot) {
                "TIER_2_PRE_JOB" -> "Tier 2"
                "TIER_1_JOB_CBSE" -> "Tier 1"
                else -> tierSnapshot
            }
            val meta = if (dayMode != null) {
                "$dayMode · ${tierLabel.orEmpty()} · ${KenjiFormatters.formatDurationShort(totalSec)}"
            } else {
                "Total ${KenjiFormatters.formatDurationShort(totalSec)}"
            }
            Text(
                text = meta,
                style = MaterialTheme.typography.labelMedium.copy(color = KenjiColors.Secondary),
            )
        }

        Box(
            modifier = Modifier
                .height(40.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(KenjiColors.Primary)
                .liquidPress(onClick = onBackdate)
                .padding(horizontal = 14.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Icon(
                    Lucide.Plus,
                    contentDescription = null,
                    tint = KenjiColors.OnPrimary,
                    modifier = Modifier.size(15.dp),
                )
                Text(
                    text = "Backdate",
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
private fun IstCalendarCard(
    monthPrefix: String,
    heatmapDays: List<CalendarDaySummary>,
    selectedDate: IstDate,
    onShiftMonth: (Long) -> Unit,
    onSelectDate: (IstDate) -> Unit,
) {
    val ym = remember(monthPrefix) { YearMonth.parse(monthPrefix) }
    val monthTitle = remember(ym) {
        val m = ym.month.getDisplayName(TextStyle.FULL, Locale.US)
        "$m ${ym.year}"
    }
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
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .liquidPress(onClick = { onShiftMonth(-1L) }),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Lucide.ChevronLeft, contentDescription = "Previous month", tint = KenjiColors.Primary, modifier = Modifier.size(18.dp))
            }
            Text(
                text = monthTitle,
                fontFamily = KenjiSerif,
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium,
                color = KenjiColors.Primary,
            )
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .liquidPress(onClick = { onShiftMonth(1L) }),
                contentAlignment = Alignment.Center,
            ) {
                Icon(Lucide.ChevronRight, contentDescription = "Next month", tint = KenjiColors.Primary, modifier = Modifier.size(18.dp))
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            for (week in 0 until weeks) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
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
                                totalSec >= 7200 -> KenjiColors.Sage
                                totalSec >= 3600 -> KenjiColors.Sage.copy(alpha = 0.55f)
                                totalSec > 0 -> KenjiColors.SurfaceElevated
                                else -> KenjiColors.SurfaceInset
                            }
                            val fg = when {
                                isSelected -> KenjiColors.OnPrimary
                                totalSec >= 7200 -> KenjiColors.OnPrimary
                                else -> KenjiColors.Primary
                            }
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .aspectRatio(1f)
                                    .clip(RoundedCornerShape(9.dp))
                                    .background(bg)
                                    .clickable { onSelectDate(IstDate(dateIso)) },
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = dayNum.toString(),
                                    style = KenjiTabular.copy(
                                        fontSize = 11.sp,
                                        color = fg,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                    ),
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
    onDismiss: () -> Unit,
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
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Backdate (${selectedDate.iso})",
            style = MaterialTheme.typography.titleLarge.copy(color = KenjiColors.Primary),
        )
        KenjiSegmentedControl(
            options = listOf("SESSION", "ANKI"),
            selected = mode,
            label = { if (it == "SESSION") "Session" else "Anki" },
            onSelect = { mode = it },
            modifier = Modifier.fillMaxWidth(),
        )

        if (mode == "SESSION") {
            KenjiSegmentedControl(
                options = listOf(Pillar.CBSE, Pillar.LANGUAGE),
                selected = pillar,
                label = { if (it == Pillar.CBSE) "CBSE" else "Language" },
                onSelect = {
                    pillar = it
                    kind = if (it == Pillar.CBSE) SessionKind.SOLVE else SessionKind.IMMERSION
                },
                modifier = Modifier.fillMaxWidth(),
            )
            if (pillar == Pillar.CBSE) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    subjects.forEach { sub ->
                        BackdatePill(
                            label = KenjiFormatters.shortSubjectName(sub.id),
                            selected = subjectId == sub.id,
                            onClick = { subjectId = sub.id },
                        )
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
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                kinds.forEach { k ->
                    BackdatePill(
                        label = formatSessionModeLabel(k.name),
                        selected = kind == k,
                        onClick = { kind = k },
                    )
                }
            }
        } else {
            KenjiTonalField(
                value = reviews,
                onValueChange = { reviews = it.filter(Char::isDigit) },
                label = "Anki Reviews",
                isMono = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            )
        }

        KenjiTonalField(
            value = durationMin,
            onValueChange = { durationMin = it.filter(Char::isDigit) },
            label = "Duration (Minutes)",
            isMono = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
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
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
    }
}

@Composable
private fun BackdatePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) KenjiColors.Primary else KenjiColors.SurfaceInset)
            .border(
                0.75.dp,
                if (selected) KenjiColors.Primary else KenjiColors.HairlineSubtle,
                RoundedCornerShape(14.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                color = if (selected) KenjiColors.OnPrimary else KenjiColors.Secondary,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            ),
        )
    }
}

@Composable
private fun ProgressSegmentedBadgeRing(
    progress: Float,
    centerValue: String,
    centerLabel: String,
    fillColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
) {
    val animProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = KenjiMotion.SmoothSpring,
        label = "progress_badge_ring",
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
                fontFamily = KenjiTabularCounter.fontFamily,
                fontSize = 13.sp,
                lineHeight = 15.sp,
                fontWeight = FontWeight.Bold,
                color = KenjiColors.Primary,
                maxLines = 1,
            )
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

private fun formatPillarLabel(raw: String): String = when (raw) {
    Pillar.CBSE.name -> "CBSE"
    Pillar.LANGUAGE.name -> "Language"
    Pillar.OTHER.name -> "Other"
    Pillar.TECH.name -> "Tech"
    Pillar.FINANCE.name -> "Finance"
    else -> raw.lowercase().replaceFirstChar { it.uppercase() }
}

private fun formatSessionModeLabel(raw: String): String = when (raw) {
    SessionKind.SOLVE_PEN.name -> "Solve (Pen)"
    SessionKind.SOLVE_NO_PEN.name -> "Solve (No Pen)"
    SessionKind.SOLVE.name -> "Solve"
    SessionKind.VIDEO.name -> "Video"
    SessionKind.MOCK.name -> "Mock"
    SessionKind.REVIEW.name -> "Review"
    SessionKind.CONCEPT.name -> "Concept"
    SessionKind.ANKI.name -> "Anki"
    SessionKind.IMMERSION.name -> "Immersion"
    SessionKind.READING.name -> "Reading"
    SessionKind.OUTPUT.name -> "Output"
    SessionKind.CUSTOM.name -> "Custom"
    SessionKind.OTHER.name -> "Other"
    else -> raw.lowercase().replaceFirstChar { it.uppercase() }
}
