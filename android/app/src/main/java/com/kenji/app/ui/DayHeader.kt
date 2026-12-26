package com.kenji.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.ChevronLeft
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.TriangleAlert
import com.kenji.app.domain.DailyLog
import com.kenji.app.domain.DayMode
import com.kenji.app.domain.ItemStatus
import com.kenji.app.domain.StudyPhase
import java.time.LocalDate
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
fun DayHeader(
    log: DailyLog,
    todayDateKey: String,
    studyPhase: StudyPhase,
    showComebackBanner: Boolean,
    onStepDate: (Long) -> Unit,
    onJumpToday: () -> Unit,
    onStudyPhaseChange: (StudyPhase) -> Unit,
    onDayModeChange: (DayMode) -> Unit,
    onEnergyChange: (Int) -> Unit,
    onBusyDay: () -> Unit,
    onTwoMinFloor: () -> Unit,
    onMarkRemainingNa: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val formattedDate = runCatching {
        LocalDate.parse(log.date).format(DateTimeFormatter.ofPattern("EEE, MMM d", Locale.US))
    }.getOrDefault(log.date)
    val isToday = log.date == todayDateKey
    val hasPending = log.items.any { it.status == ItemStatus.PENDING }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        // Comeback Rule Banner (3+ consecutive absent days)
        AnimatedVisibility(
            visible = showComebackBanner,
            enter = expandVertically(KenjiMotion.expressiveSpring) + fadeIn(),
            exit = shrinkVertically(KenjiMotion.expressiveSpring) + fadeOut(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(KenjiColors.Pressed, RoundedCornerShape(12.dp))
                    .border(1.dp, KenjiColors.Primary.copy(alpha = 0.45f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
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

        Surface(
            color = KenjiColors.Surface,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, KenjiColors.Border),
            modifier = Modifier.fillMaxWidth(),
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                // Date Navigation Row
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
                            text = "${log.dayType.name.lowercase()} · ${log.scheduleTier.name.lowercase()} · ${log.activeLang.name.lowercase()}",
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
                            Surface(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onJumpToday()
                                },
                                color = KenjiColors.Pressed,
                                shape = RoundedCornerShape(8.dp),
                                border = BorderStroke(1.dp, KenjiColors.Border),
                                modifier = Modifier.heightIn(min = 48.dp),
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = "Today",
                                        style = MaterialTheme.typography.labelSmall.copy(color = KenjiColors.Primary),
                                    )
                                }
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
                                tint = if (isToday) KenjiColors.Muted.copy(alpha = 0.4f) else KenjiColors.Secondary,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                    }
                }

                // Study Phase selector/badge
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    StudyPhase.entries.forEach { phase ->
                        val selected = studyPhase == phase
                        Surface(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onStudyPhaseChange(phase)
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
                                modifier = Modifier.padding(horizontal = 4.dp),
                            ) {
                                Text(
                                    text = phase.shortLabel,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        fontSize = 11.sp,
                                        color = if (selected) KenjiColors.Canvas else KenjiColors.Secondary,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    ),
                                )
                            }
                        }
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

                // Bad-Day QoL Chips: Busy Day & 2-Min Floor
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Surface(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onBusyDay()
                        },
                        color = KenjiColors.Pressed,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, KenjiColors.Border),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Busy Day",
                                style = MaterialTheme.typography.labelMedium.copy(color = KenjiColors.Primary),
                            )
                        }
                    }
                    Surface(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onTwoMinFloor()
                        },
                        color = KenjiColors.Pressed,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, KenjiColors.Border),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "2-Min Floor",
                                style = MaterialTheme.typography.labelMedium.copy(color = KenjiColors.Primary),
                            )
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
}
