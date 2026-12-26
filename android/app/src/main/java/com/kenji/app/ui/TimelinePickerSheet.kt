package com.kenji.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Plus
import com.kenji.app.domain.ActiveLang
import com.kenji.app.domain.DailyLog
import com.kenji.app.domain.ItemStatus
import com.kenji.app.domain.LangCode
import com.kenji.app.domain.LogItem
import com.kenji.app.domain.Pillar
import com.kenji.app.domain.SchedulePresets
import com.kenji.app.domain.ScheduleTier

private data class TimelineSection(
    val title: String,
    val itemKeys: List<String>,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TimelinePickerSheet(
    log: DailyLog,
    onSelectItem: (LogItem) -> Unit,
    onSelectExtra: () -> Unit,
    onDismiss: () -> Unit,
) {
    val existingByKey = log.items.associateBy { it.itemKey }
    val plannedByKey = SchedulePresets.getPlannedItems(log.date, log.scheduleTier, log.activeLang)
        .associateBy { it.itemKey }
    val isTier1 = log.scheduleTier == ScheduleTier.TIER_1_JOB
    val defaultLang = if (log.activeLang == ActiveLang.JA) LangCode.JA else LangCode.KO

    fun resolveItem(itemKey: String): LogItem {
        existingByKey[itemKey]?.let { return it }
        plannedByKey[itemKey]?.let { return it }
        return when (itemKey) {
            "lang_morning_anki" -> LogItem(itemKey, Pillar.LANG, targetMin = 12, lang = defaultLang, newCards = 15)
            "cbse_study" -> LogItem(itemKey, Pillar.CBSE, targetMin = if (isTier1) 50 else 80)
            "tech_block" -> LogItem(itemKey, Pillar.TECH, targetMin = if (isTier1) 35 else 60)
            "lang_deadtime_audio" -> LogItem(itemKey, Pillar.LANG, targetMin = if (isTier1) 40 else 55, lang = defaultLang)
            "lang_midday_read" -> LogItem(itemKey, Pillar.LANG, targetMin = if (isTier1) 15 else 20, lang = defaultLang)
            "lang_evening_block" -> LogItem(itemKey, Pillar.LANG, targetMin = if (isTier1) 25 else 30, lang = defaultLang)
            "lang_presleep_anki" -> LogItem(itemKey, Pillar.LANG, targetMin = 10, lang = defaultLang, newCards = 0)
            "lang_weekend_block" -> LogItem(itemKey, Pillar.LANG, targetMin = if (isTier1) 90 else 95, lang = defaultLang)
            else -> LogItem(itemKey, Pillar.LANG, targetMin = 20, lang = defaultLang)
        }
    }

    val eveningKeys = buildList {
        add("lang_evening_block")
        if ("lang_weekend_block" in existingByKey || "lang_weekend_block" in plannedByKey) {
            add("lang_weekend_block")
        }
    }

    val sections = listOf(
        TimelineSection("Morning", listOf("lang_morning_anki", "cbse_study", "tech_block")),
        TimelineSection("Midday", listOf("lang_deadtime_audio", "lang_midday_read")),
        TimelineSection("Evening", eveningKeys),
        TimelineSection("Pre-Sleep", listOf("lang_presleep_anki")),
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = KenjiColors.SurfaceBottom,
        contentColor = KenjiColors.Primary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = "Log Block",
                    style = MaterialTheme.typography.titleLarge.copy(color = KenjiColors.Primary),
                )
                Text(
                    text = "Chronological schedule · tap any slot to log",
                    style = MaterialTheme.typography.labelMedium.copy(color = KenjiColors.Secondary),
                )
            }

            sections.forEach { section ->
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = section.title.uppercase(),
                        style = TabularMono.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = KenjiColors.Muted,
                            letterSpacing = 0.8.sp,
                        ),
                    )
                    section.itemKeys.forEach { itemKey ->
                        val item = resolveItem(itemKey)
                        val isLogged = item.status != ItemStatus.PENDING
                        val timeSlot = SchedulePresets.timeSlotForItemKey(itemKey)
                        val label = SchedulePresets.labelForItemKey(itemKey)

                        LiquidCard(
                            cornerRadius = 16.dp,
                            isHighlighted = false,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            onClick = { onSelectItem(item) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Row(
                                    modifier = Modifier.weight(1f),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    if (timeSlot.isNotEmpty()) {
                                        Text(
                                            text = timeSlot,
                                            style = TabularMono.copy(
                                                fontSize = 11.sp,
                                                color = KenjiColors.Muted,
                                            ),
                                        )
                                    }
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            text = label,
                                            style = MaterialTheme.typography.bodyMedium.copy(
                                                color = KenjiColors.Primary,
                                                fontWeight = FontWeight.Medium,
                                            ),
                                        )
                                        Text(
                                            text = if (isLogged) {
                                                "${item.actualMin}m / ${item.targetMin}m · ${item.status.name.lowercase()}"
                                            } else {
                                                "Target ${item.targetMin}m"
                                            },
                                            style = TabularMono.copy(
                                                fontSize = 11.sp,
                                                color = if (isLogged) KenjiColors.Primary else KenjiColors.Secondary,
                                            ),
                                        )
                                    }
                                }

                                Icon(
                                    imageVector = if (isLogged) Lucide.Check else Lucide.ChevronRight,
                                    contentDescription = null,
                                    tint = if (isLogged) KenjiColors.Primary else KenjiColors.Muted,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "OTHER",
                    style = TabularMono.copy(
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = KenjiColors.Muted,
                        letterSpacing = 0.8.sp,
                    ),
                )
                LiquidCard(
                    cornerRadius = 16.dp,
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                    onClick = onSelectExtra,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Icon(
                                imageVector = Lucide.Plus,
                                contentDescription = null,
                                tint = KenjiColors.Primary,
                                modifier = Modifier.size(16.dp),
                            )
                            Column {
                                Text(
                                    text = "+ Extra / Bonus",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        color = KenjiColors.Primary,
                                        fontWeight = FontWeight.Medium,
                                    ),
                                )
                                Text(
                                    text = "Bonus session or 1-line day note",
                                    style = MaterialTheme.typography.labelSmall.copy(color = KenjiColors.Secondary),
                                )
                            }
                        }
                        Icon(
                            imageVector = Lucide.ChevronRight,
                            contentDescription = null,
                            tint = KenjiColors.Muted,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                }
            }
        }
    }
}
