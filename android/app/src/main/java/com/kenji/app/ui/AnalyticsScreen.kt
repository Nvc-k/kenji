package com.kenji.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kenji.app.domain.AnalyticsSnapshot
import com.kenji.app.domain.CbseSubject
import java.util.Locale

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun AnalyticsScreen(
    analytics: AnalyticsSnapshot,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "analytics_header") {
            Text(
                text = "Analytics",
                style = MaterialTheme.typography.titleLarge.copy(color = KenjiColors.Primary),
            )
        }

        // Streak + Anki Daily Avg
        item(key = "streak_anki") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                MetricTile(
                    title = "Current Streak",
                    value = "${analytics.streak}d",
                    subtitle = "Normal / Crunch / Floor",
                    modifier = Modifier.weight(1f),
                )
                MetricTile(
                    title = "Anki Daily Avg",
                    value = String.format(Locale.US, "%.1fm", analytics.ankiDailyAvgMin),
                    subtitle = if (analytics.ankiDailyAvgMin > 22.0) ">22m cap · pause new" else "Target ≤22m/day",
                    isAlert = analytics.ankiDailyAvgMin > 22.0,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Korean Milestones
        item(key = "ko_milestones") {
            MilestoneCard(
                title = "Korean (KO)",
                currentHours = analytics.languageHours.koHours,
                milestones = listOf(
                    MilestoneTarget("A2 · May–Jun 2027", 300.0),
                    MilestoneTarget("B1 · Sep–Nov 2027", 600.0),
                ),
            )
        }

        // Japanese Milestones
        item(key = "ja_milestones") {
            MilestoneCard(
                title = "Japanese (JA)",
                currentHours = analytics.languageHours.jaHours,
                milestones = listOf(
                    MilestoneTarget("A2 / N4", 300.0),
                    MilestoneTarget("B1", 700.0),
                ),
            )
        }

        // 7-Day & 30-Day Pillar Totals
        item(key = "pillar_totals") {
            Surface(
                color = KenjiColors.Surface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, KenjiColors.Border),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "Pillar Totals",
                        style = MaterialTheme.typography.titleMedium.copy(color = KenjiColors.Primary),
                    )
                    PillarWindowRow(
                        window = "Last 7d",
                        langMin = analytics.lang7dMin,
                        cbseMin = analytics.cbse7dMin,
                        techMin = analytics.tech7dMin,
                    )
                    PillarWindowRow(
                        window = "Last 30d",
                        langMin = analytics.lang30dMin,
                        cbseMin = analytics.cbse30dMin,
                        techMin = analytics.tech30dMin,
                    )
                }
            }
        }

        // CBSE Problems Solved + Subject Split
        item(key = "cbse_problems") {
            Surface(
                color = KenjiColors.Surface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, KenjiColors.Border),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "CBSE Problems Solved",
                            style = MaterialTheme.typography.titleMedium.copy(color = KenjiColors.Primary),
                        )
                        Text(
                            text = "${analytics.totalCbseProblems}",
                            style = TabularMono.copy(
                                fontSize = 18.sp,
                                fontWeight = FontWeight.Bold,
                                color = KenjiColors.Primary,
                            ),
                        )
                    }

                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        CbseSubject.entries.forEach { subj ->
                            val count = analytics.cbseProblemsBySubject[subj] ?: 0
                            val isPriority = subj == CbseSubject.MATH || subj == CbseSubject.CHEM
                            Surface(
                                color = KenjiColors.Pressed,
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(
                                    width = 1.dp,
                                    color = if (isPriority) KenjiColors.Primary.copy(alpha = 0.55f) else KenjiColors.Border,
                                ),
                            ) {
                                Text(
                                    text = "${subj.name}: $count",
                                    style = TabularMono.copy(
                                        fontSize = 12.sp,
                                        color = if (isPriority) KenjiColors.Primary else KenjiColors.Secondary,
                                        fontWeight = if (isPriority) FontWeight.SemiBold else FontWeight.Normal,
                                    ),
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Top Skip Reasons
        item(key = "skip_reasons") {
            Surface(
                color = KenjiColors.Surface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, KenjiColors.Border),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Text(
                        text = "Top Skip Reasons",
                        style = MaterialTheme.typography.titleMedium.copy(color = KenjiColors.Primary),
                    )
                    if (analytics.topSkipReasons.isEmpty()) {
                        Text(
                            text = "No skipped or partial blocks logged yet.",
                            style = MaterialTheme.typography.bodyMedium.copy(color = KenjiColors.Muted),
                        )
                    } else {
                        analytics.topSkipReasons.forEach { item ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = item.reason.name.lowercase().replace('_', ' '),
                                    style = MaterialTheme.typography.bodyMedium.copy(color = KenjiColors.Secondary),
                                )
                                Text(
                                    text = "${item.count}×",
                                    style = TabularMono.copy(fontSize = 13.sp, color = KenjiColors.Primary),
                                )
                            }
                        }
                    }
                }
            }
        }

        item(key = "analytics_spacer") {
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun MetricTile(
    title: String,
    value: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    isAlert: Boolean = false,
) {
    Surface(
        color = KenjiColors.Surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, if (isAlert) KenjiColors.Danger else KenjiColors.Border),
        modifier = modifier,
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelMedium.copy(color = KenjiColors.Secondary),
            )
            Text(
                text = value,
                style = TabularMono.copy(
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isAlert) KenjiColors.Danger else KenjiColors.Primary,
                ),
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.labelSmall.copy(color = KenjiColors.Muted),
            )
        }
    }
}

private data class MilestoneTarget(
    val label: String,
    val targetHours: Double,
)

@Composable
private fun MilestoneCard(
    title: String,
    currentHours: Double,
    milestones: List<MilestoneTarget>,
) {
    Surface(
        color = KenjiColors.Surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, KenjiColors.Border),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium.copy(color = KenjiColors.Primary),
                )
                Text(
                    text = String.format(Locale.US, "%.1fh total", currentHours),
                    style = TabularMono.copy(fontSize = 13.sp, color = KenjiColors.Primary),
                )
            }

            milestones.forEach { m ->
                val progress = (currentHours / m.targetHours).toFloat().coerceIn(0f, 1f)
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(
                            text = m.label,
                            style = MaterialTheme.typography.labelMedium.copy(color = KenjiColors.Secondary),
                        )
                        Text(
                            text = String.format(Locale.US, "%.0f / %.0fh", currentHours, m.targetHours),
                            style = TabularMono.copy(fontSize = 11.sp, color = KenjiColors.Muted),
                        )
                    }
                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier.fillMaxWidth(),
                        color = KenjiColors.Primary,
                        trackColor = KenjiColors.Pressed,
                    )
                }
            }
        }
    }
}

@Composable
private fun PillarWindowRow(
    window: String,
    langMin: Int,
    cbseMin: Int,
    techMin: Int,
) {
    fun fmt(min: Int): String = if (min >= 60) {
        String.format(Locale.US, "%.1fh", min / 60.0)
    } else {
        "${min}m"
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = window,
            style = MaterialTheme.typography.labelMedium.copy(color = KenjiColors.Secondary),
        )
        Text(
            text = "Lang ${fmt(langMin)} · CBSE ${fmt(cbseMin)} · Tech ${fmt(techMin)}",
            style = TabularMono.copy(fontSize = 12.sp, color = KenjiColors.Primary),
        )
    }
}
