package com.kenji.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Plus
import com.composables.icons.lucide.StickyNote

@Composable
fun TodayScreen(
    viewModel: KenjiViewModel,
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val haptics = LocalHapticFeedback.current

    var showExtrasSheet by remember { mutableStateOf(false) }
    var showSettingsSheet by remember { mutableStateOf(false) }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshTodayIfNeeded()
    }

    LaunchedEffect(Unit) {
        viewModel.toastEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    Scaffold(
        containerColor = KenjiColors.Canvas,
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        val todayLog = state.todayLog
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            item(key = "update_banner") {
                UpdateBanner(
                    update = state.availableUpdate,
                    isDownloading = state.isDownloadingUpdate,
                    progress = state.updateProgress,
                    onUpdateClick = viewModel::installUpdate,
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
                    onSyncClick = viewModel::syncNow,
                    onExportClick = viewModel::exportJsonl,
                    onSettingsClick = { showSettingsSheet = true },
                )
            }

            if (todayLog != null) {
                item(key = "day_header") {
                    DayHeader(
                        log = todayLog,
                        onDayModeChange = viewModel::updateDayMode,
                        onEnergyChange = viewModel::updateEnergy,
                        onMarkRemainingNa = viewModel::markRemainingNa,
                    )
                }

                items(
                    items = todayLog.items,
                    key = { it.itemKey },
                ) { item ->
                    PillarCard(
                        item = item,
                        activeLang = todayLog.activeLang,
                        onUpdate = viewModel::updateItem,
                    )
                }

                item(key = "extras_note_btn") {
                    val activeExtrasCount = todayLog.extras.count { !it.isDeleted }
                    OutlinedButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            showExtrasSheet = true
                        },
                        border = BorderStroke(1.dp, KenjiColors.Border),
                        colors = ButtonDefaults.outlinedButtonColors(
                            containerColor = KenjiColors.Surface,
                            contentColor = KenjiColors.Primary,
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = if (todayLog.note.isNullOrBlank()) Lucide.Plus else Lucide.StickyNote,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp),
                            )
                            Text(
                                text = buildString {
                                    append("+ Extra & Note")
                                    if (activeExtrasCount > 0) append(" ($activeExtrasCount)")
                                },
                                style = MaterialTheme.typography.labelMedium,
                            )
                        }
                    }
                }

                item(key = "bottom_spacer") {
                    Spacer(Modifier.height(16.dp))
                }
            }
        }
    }

    if (showExtrasSheet && state.todayLog != null) {
        val log = state.todayLog!!
        ExtrasSheet(
            extras = log.extras,
            note = log.note ?: "",
            activeLang = log.activeLang,
            onAddExtra = viewModel::addExtra,
            onDeleteExtra = viewModel::deleteExtra,
            onSaveNote = viewModel::saveNote,
            onDismiss = { showExtrasSheet = false },
        )
    }

    if (showSettingsSheet) {
        SettingsSheet(
            settings = state.settings,
            onSave = viewModel::saveSettings,
            onExportClick = viewModel::exportJsonl,
            onDismiss = { showSettingsSheet = false },
        )
    }
}
