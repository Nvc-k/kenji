package com.kenji.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.kenji.app.domain.DailyLog
import com.kenji.app.domain.DayMode
import com.kenji.app.domain.ItemStatus
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun DayHeader(
    log: DailyLog,
    onDayModeChange: (DayMode) -> Unit,
    onEnergyChange: (Int) -> Unit,
    onMarkRemainingNa: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val formattedDate = runCatching {
        LocalDate.parse(log.date).format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.US))
    }.getOrDefault(log.date)
    val hasPending = log.items.any { it.status == ItemStatus.PENDING }

    Surface(
        color = KenjiColors.Surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, KenjiColors.Border),
        modifier = modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column {
                    Text(
                        text = formattedDate,
                        style = MaterialTheme.typography.titleLarge.copy(color = KenjiColors.Primary),
                    )
                    Text(
                        text = "${log.dayType.name.lowercase()} · ${log.scheduleTier.name.lowercase()} · ${log.activeLang.name.lowercase()}",
                        style = MaterialTheme.typography.labelSmall.copy(color = KenjiColors.Secondary),
                    )
                }
            }

            // DayMode 1-tap pills
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                DayMode.entries.forEach { mode ->
                    val selected = log.dayMode == mode
                    Surface(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onDayModeChange(mode)
                        },
                        color = if (selected) KenjiColors.Primary else KenjiColors.Pressed,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (selected) KenjiColors.Primary else KenjiColors.Border),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = mode.name.lowercase().replaceFirstChar { it.uppercase() },
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = if (selected) KenjiColors.Canvas else KenjiColors.Secondary,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                ),
                            )
                        }
                    }
                }
            }

            // Energy 1..5 selector
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Text(
                    text = "Energy",
                    style = MaterialTheme.typography.labelMedium.copy(color = KenjiColors.Secondary),
                    modifier = Modifier.padding(end = 4.dp),
                )
                (1..5).forEach { level ->
                    val selected = log.energy == level
                    Surface(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onEnergyChange(level)
                        },
                        color = if (selected) KenjiColors.Primary else KenjiColors.Pressed,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (selected) KenjiColors.Primary else KenjiColors.Border),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = level.toString(),
                                style = TabularMono.copy(
                                    color = if (selected) KenjiColors.Canvas else KenjiColors.Secondary,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                ),
                            )
                        }
                    }
                }
            }

            AnimatedVisibility(
                visible = (log.dayMode == DayMode.REST || log.dayMode == DayMode.FLOOR) && hasPending,
                enter = expandVertically(KenjiMotion.expressiveSpring) + fadeIn(),
                exit = shrinkVertically(KenjiMotion.expressiveSpring) + fadeOut(),
            ) {
                OutlinedButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onMarkRemainingNa()
                    },
                    border = BorderStroke(1.dp, KenjiColors.Border),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = KenjiColors.Secondary),
                    shape = RoundedCornerShape(10.dp),
                    contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                ) {
                    Text("Mark remaining pending blocks as N/A")
                }
            }
        }
    }
}
