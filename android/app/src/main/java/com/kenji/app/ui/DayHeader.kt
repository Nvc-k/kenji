package com.kenji.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.ChevronLeft
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.TriangleAlert
import com.kenji.app.domain.DailyLog
import com.kenji.app.domain.DayMode
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun DayHeader(
    log: DailyLog,
    todayDateKey: String,
    showComebackBanner: Boolean,
    onStepDate: (Long) -> Unit,
    onJumpToday: () -> Unit,
    onDayModeChange: (DayMode) -> Unit,
    onEnergyChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val formattedDate = runCatching {
        LocalDate.parse(log.date).format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.US))
    }.getOrDefault(log.date)
    val isToday = log.date == todayDateKey

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        AnimatedVisibility(
            visible = showComebackBanner,
            enter = expandVertically(KenjiMotion.expressiveSpring) + fadeIn(),
            exit = shrinkVertically(KenjiMotion.expressiveSpring) + fadeOut(),
        ) {
            LiquidCard(
                cornerRadius = 16.dp,
                isHighlighted = true,
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        imageVector = Lucide.TriangleAlert,
                        contentDescription = null,
                        tint = KenjiColors.Primary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "Comeback Rule: 0 new Anki cards for 2 days — due reviews only",
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = KenjiColors.Primary,
                            fontWeight = FontWeight.SemiBold,
                        ),
                    )
                }
            }
        }

        LiquidCard(
            cornerRadius = 20.dp,
            contentPadding = PaddingValues(14.dp),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Date navigation
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = formattedDate,
                            style = MaterialTheme.typography.titleLarge.copy(color = KenjiColors.Primary),
                        )
                        Text(
                            text = "${log.dayType.name.lowercase()} · ${log.activeLang.name.lowercase()}",
                            style = MaterialTheme.typography.labelSmall.copy(color = KenjiColors.Secondary),
                        )
                    }

                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onStepDate(-1)
                            },
                            modifier = Modifier.size(48.dp),
                        ) {
                            Icon(
                                imageVector = Lucide.ChevronLeft,
                                contentDescription = "Previous day",
                                tint = KenjiColors.Secondary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        if (!isToday) {
                            LiquidChip(
                                selected = false,
                                minHeight = 40.dp,
                                cornerRadius = 10.dp,
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                                onClick = onJumpToday,
                            ) {
                                Text("Today", fontSize = 11.sp)
                            }
                        }
                        IconButton(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onStepDate(1)
                            },
                            enabled = !isToday,
                            modifier = Modifier.size(48.dp),
                        ) {
                            Icon(
                                imageVector = Lucide.ChevronRight,
                                contentDescription = "Next day",
                                tint = if (isToday) KenjiColors.Muted else KenjiColors.Secondary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }

                // DayMode pills
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    DayMode.entries.forEach { mode ->
                        val selected = log.dayMode == mode
                        LiquidChip(
                            selected = selected,
                            minHeight = 40.dp,
                            cornerRadius = 12.dp,
                            contentPadding = PaddingValues(horizontal = 6.dp, vertical = 6.dp),
                            onClick = { onDayModeChange(mode) },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                text = mode.name.lowercase().replaceFirstChar { it.uppercase() },
                                fontSize = 12.sp,
                            )
                        }
                    }
                }

                // Energy 1..5 pills
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Text(
                        text = "Energy",
                        style = MaterialTheme.typography.labelMedium.copy(color = KenjiColors.Secondary),
                        modifier = Modifier.padding(end = 2.dp),
                    )
                    (1..5).forEach { level ->
                        val selected = log.energy == level
                        LiquidChip(
                            selected = selected,
                            minHeight = 40.dp,
                            cornerRadius = 12.dp,
                            contentPadding = PaddingValues(horizontal = 4.dp, vertical = 6.dp),
                            onClick = { onEnergyChange(level) },
                            modifier = Modifier.weight(1f),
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
        }
    }
}
