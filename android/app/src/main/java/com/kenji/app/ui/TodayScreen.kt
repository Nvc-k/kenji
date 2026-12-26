package com.kenji.app.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Plus
import com.composables.icons.lucide.StickyNote
import com.kenji.app.domain.ActiveLang
import com.kenji.app.domain.CbseSubject
import com.kenji.app.domain.ExtraEntry
import com.kenji.app.domain.ItemStatus
import com.kenji.app.domain.LangCode
import com.kenji.app.domain.LogItem
import com.kenji.app.domain.Pillar
import com.kenji.app.domain.SchedulePresets
import kotlin.math.roundToInt

@Composable
fun TodayScreen(
    state: TodayUiState,
    viewModel: KenjiViewModel,
    modifier: Modifier = Modifier,
) {
    TodayScreenContent(
        state = state,
        onInstallUpdate = viewModel::installUpdate,
        onSyncNow = viewModel::syncNow,
        onExportClick = viewModel::exportJsonl,
        onStepDate = viewModel::stepDate,
        onJumpToday = viewModel::jumpToToday,
        onDayModeChange = viewModel::updateDayMode,
        onEnergyChange = viewModel::updateEnergy,
        onUpdateItem = viewModel::updateItem,
        onAddExtra = viewModel::addExtra,
        onDeleteExtra = viewModel::deleteExtra,
        onSaveNote = viewModel::saveNote,
        modifier = modifier,
    )
}

@Composable
fun TodayScreenContent(
    state: TodayUiState,
    onInstallUpdate: (com.kenji.app.data.remote.AvailableUpdate) -> Unit,
    onSyncNow: () -> Unit,
    onExportClick: () -> Unit,
    onStepDate: (Long) -> Unit,
    onJumpToday: () -> Unit,
    onDayModeChange: (com.kenji.app.domain.DayMode) -> Unit,
    onEnergyChange: (Int) -> Unit,
    onUpdateItem: (LogItem) -> Unit,
    onAddExtra: (ExtraEntry) -> Unit,
    onDeleteExtra: (String) -> Unit,
    onSaveNote: (String?) -> Unit,
    modifier: Modifier = Modifier,
) {
    var showTimelinePicker by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<LogItem?>(null) }
    var showExtrasSheet by remember { mutableStateOf(false) }

    val todayLog = state.todayLog
    val loggedItems = remember(todayLog) {
        todayLog?.items?.filter { it.status != ItemStatus.PENDING }.orEmpty()
    }
    val activeExtras = remember(todayLog) {
        todayLog?.extras?.filter { !it.isDeleted }.orEmpty()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "update_banner") {
                UpdateBanner(
                    update = state.availableUpdate,
                    isDownloading = state.isDownloadingUpdate,
                    progress = state.updateProgress,
                    onUpdateClick = onInstallUpdate,
                )
            }

            item(key = "top_strip") {
                TopStatusStrip(
                    streak = state.streak,
                    languageHours = state.languageHours,
                    activeLang = state.settings.activeLang,
                    summary = state.summary,
                    pendingSyncCount = state.pendingSyncCount,
                    isSyncing = state.isSyncing,
                    onSyncClick = onSyncNow,
                    onExportClick = onExportClick,
                )
            }

            if (todayLog != null) {
                item(key = "day_header") {
                    DayHeader(
                        log = todayLog,
                        todayDateKey = state.todayDateKey,
                        showComebackBanner = state.showComebackBanner,
                        onStepDate = onStepDate,
                        onJumpToday = onJumpToday,
                        onDayModeChange = onDayModeChange,
                        onEnergyChange = onEnergyChange,
                    )
                }

                if (loggedItems.isEmpty() && activeExtras.isEmpty() && todayLog.note.isNullOrBlank()) {
                    item(key = "empty_logger") {
                        LiquidCard(
                            cornerRadius = 20.dp,
                            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 28.dp),
                            onClick = { showTimelinePicker = true },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = "Nothing logged yet — tap + to log",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        color = KenjiColors.Secondary,
                                        fontWeight = FontWeight.Medium,
                                    ),
                                )
                            }
                        }
                    }
                } else {
                    items(
                        items = loggedItems,
                        key = { it.itemKey },
                    ) { item ->
                        LoggedEventCard(
                            item = item,
                            activeLang = todayLog.activeLang,
                            onClick = { editingItem = item },
                        )
                    }

                    items(
                        items = activeExtras,
                        key = { "extra_${it.id}" },
                    ) { extra ->
                        LoggedExtraCard(
                            extra = extra,
                            onClick = { showExtrasSheet = true },
                        )
                    }

                    if (!todayLog.note.isNullOrBlank()) {
                        item(key = "day_note") {
                            LiquidCard(
                                cornerRadius = 16.dp,
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                                onClick = { showExtrasSheet = true },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    Icon(
                                        imageVector = Lucide.StickyNote,
                                        contentDescription = null,
                                        tint = KenjiColors.Secondary,
                                        modifier = Modifier.size(15.dp),
                                    )
                                    Text(
                                        text = todayLog.note,
                                        style = MaterialTheme.typography.bodyMedium.copy(color = KenjiColors.Secondary),
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }

                item(key = "bottom_spacer") {
                    Spacer(Modifier.height(84.dp))
                }
            }
        }

        // Prominent tactile + button above the nav bar
        if (todayLog != null) {
            LiquidButton(
                onClick = { showTimelinePicker = true },
                style = LiquidButtonStyle.PRIMARY,
                cornerRadius = 18.dp,
                minHeight = 56.dp,
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .padding(end = 16.dp, bottom = 16.dp),
            ) {
                Icon(
                    imageVector = Lucide.Plus,
                    contentDescription = "Log entry",
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = "Log",
                    style = MaterialTheme.typography.titleMedium.copy(
                        color = KenjiColors.Canvas,
                        fontWeight = FontWeight.SemiBold,
                    ),
                )
            }
        }
    }

    if (showTimelinePicker && todayLog != null) {
        TimelinePickerSheet(
            log = todayLog,
            onSelectItem = { item ->
                showTimelinePicker = false
                editingItem = item
            },
            onSelectExtra = {
                showTimelinePicker = false
                showExtrasSheet = true
            },
            onDismiss = { showTimelinePicker = false },
        )
    }

    editingItem?.let { item ->
        val activeLang = todayLog?.activeLang ?: state.settings.activeLang
        QuickLogSheet(
            item = item,
            activeLang = activeLang,
            onSave = { updated ->
                onUpdateItem(updated)
                editingItem = null
            },
            onDismiss = { editingItem = null },
        )
    }

    if (showExtrasSheet && todayLog != null) {
        ExtrasSheet(
            extras = todayLog.extras,
            note = todayLog.note ?: "",
            activeLang = todayLog.activeLang,
            onAddExtra = onAddExtra,
            onDeleteExtra = onDeleteExtra,
            onSaveNote = onSaveNote,
            onDismiss = { showExtrasSheet = false },
        )
    }
}

@Composable
private fun LoggedEventCard(
    item: LogItem,
    activeLang: ActiveLang,
    onClick: () -> Unit,
) {
    val isAlert = item.status == ItemStatus.MISSED
    val statusColor = when (item.status) {
        ItemStatus.DONE -> KenjiColors.Primary
        ItemStatus.PARTIAL -> KenjiColors.Secondary
        ItemStatus.MISSED -> KenjiColors.Danger
        else -> KenjiColors.Muted
    }
    val detailText = remember(item, activeLang) {
        buildLoggedItemDetail(item, activeLang)
    }

    LiquidCard(
        cornerRadius = 20.dp,
        isAlert = isAlert,
        contentPadding = PaddingValues(14.dp),
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = SchedulePresets.labelForItemKey(item.itemKey),
                    style = MaterialTheme.typography.titleMedium.copy(color = KenjiColors.Primary),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    if (!item.loggedAt.isNullOrBlank()) {
                        Text(
                            text = item.loggedAt,
                            style = TabularMono.copy(fontSize = 11.sp, color = KenjiColors.Muted),
                        )
                    }
                    Text(
                        text = item.status.name.lowercase(),
                        style = TabularMono.copy(
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = statusColor,
                        ),
                    )
                }
            }

            Text(
                text = detailText,
                style = TabularMono.copy(fontSize = 12.sp, color = KenjiColors.Secondary),
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun LoggedExtraCard(
    extra: ExtraEntry,
    onClick: () -> Unit,
) {
    LiquidCard(
        cornerRadius = 16.dp,
        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
        onClick = onClick,
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = extra.label,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        color = KenjiColors.Primary,
                        fontWeight = FontWeight.Medium,
                    ),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = buildString {
                        append("Extra · ${extra.pillar.name.lowercase()}")
                        extra.lang?.let { append(" · ${it.name}") }
                    },
                    style = TabularMono.copy(fontSize = 11.sp, color = KenjiColors.Secondary),
                )
            }
            Text(
                text = "${extra.min}m",
                style = TabularMono.copy(
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = KenjiColors.Primary,
                ),
            )
        }
    }
}

private fun buildLoggedItemDetail(item: LogItem, activeLang: ActiveLang): String {
    val parts = mutableListOf("${item.actualMin}m / ${item.targetMin}m")
    when {
        SchedulePresets.isAnkiItem(item.itemKey) -> {
            item.newCards?.let { parts += "${it} new" }
            val rev = item.reviewed
            val cor = item.correct
            if (rev != null && rev > 0 && cor != null) {
                val pct = ((cor.toFloat() / rev.toFloat()) * 100f).roundToInt().coerceIn(0, 100)
                parts += "$cor/$rev ($pct%)"
            }
            item.deck?.takeIf { it.isNotBlank() }?.let { parts += it }
        }
        item.pillar == Pillar.CBSE -> {
            parts += (item.subject ?: CbseSubject.MATH).name
            parts += "${item.problems ?: 0} problems"
        }
        item.pillar == Pillar.TECH -> {
            item.project?.takeIf { it.isNotBlank() }?.let { parts += it }
            if (item.gitCommit == true) parts += "git ✓"
        }
        item.pillar == Pillar.LANG -> {
            val lang = item.lang ?: if (activeLang == ActiveLang.JA) LangCode.JA else LangCode.KO
            parts += lang.name
        }
        else -> Unit
    }
    item.skipReason?.let { parts += it.name.lowercase().replace('_', ' ') }
    return parts.joinToString(" · ")
}
