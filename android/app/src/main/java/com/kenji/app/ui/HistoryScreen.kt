package com.kenji.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.kenji.app.domain.DailyLog
import com.kenji.app.domain.ItemStatus
import com.kenji.app.domain.RollupEngine
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun HistoryScreen(
    logs: List<DailyLog>,
    selectedDateKey: String,
    onSelectDate: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val sortedLogs = logs.sortedByDescending { it.date }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        item(key = "history_header") {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "History",
                    style = MaterialTheme.typography.titleLarge.copy(color = KenjiColors.Primary),
                )
                Text(
                    text = "${sortedLogs.size} logged days · tap any day to open in Logger",
                    style = MaterialTheme.typography.labelMedium.copy(color = KenjiColors.Secondary),
                )
            }
        }

        if (sortedLogs.isEmpty()) {
            item(key = "empty_history") {
                Surface(
                    color = KenjiColors.Surface,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(1.dp, KenjiColors.Border),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(
                        text = "No logged days yet. Start logging in the Logger tab.",
                        style = MaterialTheme.typography.bodyMedium.copy(color = KenjiColors.Muted),
                        modifier = Modifier.padding(16.dp),
                    )
                }
            }
        } else {
            items(
                items = sortedLogs,
                key = { it.date },
            ) { log ->
                HistoryDayCard(
                    log = log,
                    isSelected = log.date == selectedDateKey,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSelectDate(log.date)
                    },
                )
            }
        }

        item(key = "history_spacer") {
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun HistoryDayCard(
    log: DailyLog,
    isSelected: Boolean,
    onClick: () -> Unit,
) {
    val summary = RollupEngine.computeSummary(log.items, log.extras)
    val completed = log.items.count { it.status == ItemStatus.DONE || it.status == ItemStatus.PARTIAL }
    val total = log.items.count { it.status != ItemStatus.NA }
    val formattedDate = runCatching {
        LocalDate.parse(log.date).format(DateTimeFormatter.ofPattern("EEE, MMM d, yyyy", Locale.US))
    }.getOrDefault(log.date)

    Surface(
        onClick = onClick,
        color = KenjiColors.Surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, if (isSelected) KenjiColors.Primary else KenjiColors.Border),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = formattedDate,
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = KenjiColors.Primary,
                        fontWeight = FontWeight.SemiBold,
                    ),
                )
                Text(
                    text = "${log.dayMode.name.lowercase()} · E${log.energy}",
                    style = TabularMono.copy(fontSize = 12.sp, color = KenjiColors.Secondary),
                )
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "$completed/$total blocks",
                    style = TabularMono.copy(fontSize = 12.sp, color = KenjiColors.Primary),
                )
                Text(
                    text = "L ${summary.langTotalMin}m · C ${summary.cbseTotalMin}m · T ${summary.techTotalMin}m",
                    style = TabularMono.copy(fontSize = 12.sp, color = KenjiColors.Secondary),
                )
            }

            if (!log.note.isNullOrBlank()) {
                Text(
                    text = log.note,
                    style = MaterialTheme.typography.bodyMedium.copy(color = KenjiColors.Muted),
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}
