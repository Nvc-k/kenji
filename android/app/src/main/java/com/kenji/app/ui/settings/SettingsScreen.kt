package com.kenji.app.ui.settings

import android.content.Intent
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.CircleAlert
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.RefreshCw
import com.composables.icons.lucide.Trash2
import com.kenji.app.data.local.entity.SyncConflictLogEntity
import com.kenji.app.data.remote.ReleaseMetadata
import com.kenji.app.ui.KenjiColors
import com.kenji.app.ui.KenjiHairlineDivider
import com.kenji.app.ui.KenjiInsetGroup
import com.kenji.app.ui.KenjiSegmentedControl
import com.kenji.app.ui.KenjiTonalField
import com.kenji.app.ui.KenjiTypographyMono
import com.kenji.app.ui.LiquidButton
import com.kenji.app.ui.LiquidButtonStyle
import com.kenji.app.ui.LiquidChip
import com.kenji.app.ui.liquidPress
import com.kenji.app.ui.opaqueGlassCard
import com.kenji.app.ui.viewmodel.AppUpdateUiState
import com.kenji.app.ui.viewmodel.SettingsUiState
import com.kenji.domain.model.LanguagePhase
import com.kenji.domain.model.ScheduleTier
import com.kenji.domain.model.StudyPhase

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun SettingsScreen(
    state: SettingsUiState,
    onSwitchTier: (ScheduleTier) -> Unit,
    onSwitchStudyPhase: (StudyPhase) -> Unit,
    onSwitchLanguagePhase: (LanguagePhase) -> Unit,
    onSaveSyncConfig: (String, String) -> Unit,
    onSyncNow: () -> Unit,
    onExportJsonl: () -> Unit,
    onCheckUpdates: () -> Unit,
    onDownloadInstallUpdate: (ReleaseMetadata) -> Unit,
    onRequestAnkiPermission: () -> Unit,
    onRefreshHealth: () -> Unit,
    onDismissConflict: (String) -> Unit,
    onClearConflicts: () -> Unit,
    onClearLoggedData: () -> Unit = {},
    onOpenIntent: (Intent) -> Unit,
    notificationSettingsIntent: () -> Intent,
    exactAlarmSettingsIntent: () -> Intent,
    batteryOptimizationIntent: () -> Intent,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var apiUrlInput by remember(state.apiBaseUrl) { mutableStateOf(state.apiBaseUrl) }
    var tokenInput by remember(state.syncToken) { mutableStateOf(state.syncToken) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(
            start = 16.dp,
            end = 16.dp,
            top = contentPadding.calculateTopPadding() + 12.dp,
            bottom = contentPadding.calculateBottomPadding() + 24.dp
        ),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "settings_header", contentType = "header") {
            Text(
                text = "Settings",
                style = MaterialTheme.typography.titleLarge.copy(color = KenjiColors.Primary)
            )
        }

        // 1. Study Configuration
        item(key = "study_config_card", contentType = "study_config") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .opaqueGlassCard(cornerRadius = 22.dp)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text(
                    text = "STUDY CONFIGURATION",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = KenjiColors.Muted,
                        letterSpacing = 0.6.sp
                    )
                )

                KenjiSegmentedControl(
                    options = ScheduleTier.entries,
                    selected = state.activeTier,
                    label = {
                        if (it == ScheduleTier.TIER_2_PRE_JOB) "Tier 2 (Pre-Job)" else "Tier 1 (Job + CBSE)"
                    },
                    onSelect = onSwitchTier,
                    modifier = Modifier.fillMaxWidth()
                )
                Text(
                    text = "Applies to today & future; past daily_state.tier_snapshot rows remain immutable.",
                    style = MaterialTheme.typography.labelSmall.copy(color = KenjiColors.Muted)
                )

                Text(
                    text = "CBSE Study Phase",
                    style = MaterialTheme.typography.labelMedium.copy(color = KenjiColors.Secondary)
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StudyPhase.entries.forEach { phase ->
                        LiquidChip(
                            selected = state.studyPhase == phase,
                            onClick = { onSwitchStudyPhase(phase) },
                            minHeight = 36.dp
                        ) {
                            Text(phase.name)
                        }
                    }
                }

                Text(
                    text = "Language Phase",
                    style = MaterialTheme.typography.labelMedium.copy(color = KenjiColors.Secondary)
                )
                KenjiSegmentedControl(
                    options = LanguagePhase.entries,
                    selected = state.languagePhase,
                    label = { it.name },
                    onSelect = onSwitchLanguagePhase,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }

        // 2. AnkiDroid & ColorOS 13 Health
        item(key = "device_health_card", contentType = "health") {
            val h = state.healthStatus
            KenjiInsetGroup(cornerRadius = 22.dp) {
                HealthRow(
                    title = "AnkiDroid ContentProvider",
                    status = when {
                        !h.ankiDroidInstalled -> "Not Installed"
                        h.ankiDroidPermissionGranted -> "Connected"
                        else -> "Permission Needed"
                    },
                    isIssue = h.ankiDroidInstalled && !h.ankiDroidPermissionGranted,
                    onClick = {
                        if (h.ankiDroidInstalled && !h.ankiDroidPermissionGranted) {
                            onRequestAnkiPermission()
                        } else {
                            onRefreshHealth()
                        }
                    }
                )
                KenjiHairlineDivider()
                HealthRow(
                    title = "Notifications (Android 13+)",
                    status = if (h.postNotificationsGranted) "Allowed" else "Tap to Enable",
                    isIssue = !h.postNotificationsGranted,
                    onClick = { onOpenIntent(notificationSettingsIntent()) }
                )
                KenjiHairlineDivider()
                HealthRow(
                    title = "Exact Alarms (CBSE Red Alerts)",
                    status = if (h.exactAlarmsAllowed) "Allowed" else "Tap to Allow",
                    isIssue = !h.exactAlarmsAllowed,
                    onClick = { onOpenIntent(exactAlarmSettingsIntent()) }
                )
                KenjiHairlineDivider()
                HealthRow(
                    title = "ColorOS Battery Optimization",
                    status = if (h.ignoringBatteryOptimizations) "Unrestricted" else "Tap to Unrestrict",
                    isIssue = !h.ignoringBatteryOptimizations,
                    onClick = { onOpenIntent(batteryOptimizationIntent()) }
                )
            }
        }

        // 3. Sync & Backup
        item(key = "sync_card", contentType = "sync") {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .opaqueGlassCard(cornerRadius = 22.dp)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "CLOUDFLARE D1 SYNC",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = KenjiColors.Muted,
                            letterSpacing = 0.6.sp
                        )
                    )
                    Text(
                        text = "Outbox: ${state.pendingSyncCount} · Terminal: ${state.terminalFailureCount}",
                        style = KenjiTypographyMono.copy(
                            color = if (state.pendingSyncCount > 0 || state.terminalFailureCount > 0) KenjiColors.Danger else KenjiColors.Secondary
                        )
                    )
                }

                KenjiTonalField(
                    value = apiUrlInput,
                    onValueChange = { apiUrlInput = it },
                    label = "Worker Base URL",
                    isMono = true
                )
                KenjiTonalField(
                    value = tokenInput,
                    onValueChange = { tokenInput = it },
                    label = "Bearer Token",
                    isMono = true
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LiquidButton(
                        onClick = { onSaveSyncConfig(apiUrlInput, tokenInput) },
                        style = LiquidButtonStyle.SECONDARY,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Save Creds")
                    }
                    LiquidButton(
                        onClick = onSyncNow,
                        enabled = !state.isSyncing,
                        style = LiquidButtonStyle.PRIMARY,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Lucide.RefreshCw, contentDescription = null, modifier = Modifier.size(15.dp))
                        Text(if (state.isSyncing) "Syncing..." else "Sync Now")
                    }
                }

                state.syncMessage?.let { msg ->
                    Text(
                        text = msg,
                        style = KenjiTypographyMono.copy(color = KenjiColors.Secondary)
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    LiquidButton(
                        onClick = onExportJsonl,
                        style = LiquidButtonStyle.SECONDARY,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Export JSONL")
                    }
                    LiquidButton(
                        onClick = onCheckUpdates,
                        style = LiquidButtonStyle.SECONDARY,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Check Nvc-k/kenji")
                    }
                }

                when (val upd = state.updateState) {
                    is AppUpdateUiState.Checking -> Text(
                        text = "Checking GitHub releases...",
                        style = KenjiTypographyMono.copy(color = KenjiColors.Secondary)
                    )
                    is AppUpdateUiState.UpToDate -> Text(
                        text = "App is up to date.",
                        style = KenjiTypographyMono.copy(color = KenjiColors.Primary)
                    )
                    is AppUpdateUiState.Available -> LiquidButton(
                        onClick = { onDownloadInstallUpdate(upd.metadata) },
                        style = LiquidButtonStyle.PRIMARY,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Download v${upd.metadata.versionName}")
                    }
                    is AppUpdateUiState.Downloading -> Text(
                        text = "Downloading & verifying SHA-256...",
                        style = KenjiTypographyMono.copy(color = KenjiColors.Secondary)
                    )
                    is AppUpdateUiState.ReadyToInstall -> LiquidButton(
                        onClick = { context.startActivity(upd.intent) },
                        style = LiquidButtonStyle.PRIMARY,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Install Update APK")
                    }
                    is AppUpdateUiState.NeedsPermission -> LiquidButton(
                        onClick = { context.startActivity(upd.intent) },
                        style = LiquidButtonStyle.DANGER,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Allow Unknown App Installs")
                    }
                    is AppUpdateUiState.Error -> Text(
                        text = "Updater: ${upd.message}",
                        style = KenjiTypographyMono.copy(color = KenjiColors.Danger)
                    )
                    AppUpdateUiState.Idle -> Unit
                }
            }
        }

        item(key = "data_reset", contentType = "card") {
            var confirmClear by remember { mutableStateOf(false) }
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .opaqueGlassCard(cornerRadius = 18.dp)
                    .padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Text(
                    text = "LOCAL DATA",
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = KenjiColors.Muted,
                        letterSpacing = 0.6.sp
                    )
                )
                if (!confirmClear) {
                    LiquidButton(
                        onClick = { confirmClear = true },
                        style = LiquidButtonStyle.DANGER,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Clear All Logged Data")
                    }
                } else {
                    Text(
                        text = "Delete all logged sessions, Anki snapshots, and daily state on this device?",
                        style = MaterialTheme.typography.bodySmall.copy(color = KenjiColors.Secondary)
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        LiquidButton(
                            onClick = { confirmClear = false },
                            style = LiquidButtonStyle.SECONDARY,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Cancel")
                        }
                        LiquidButton(
                            onClick = {
                                confirmClear = false
                                onClearLoggedData()
                            },
                            style = LiquidButtonStyle.DANGER,
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Confirm Clear")
                        }
                    }
                }
            }
        }

        if (state.conflicts.isNotEmpty()) {
            item(key = "conflicts_header", contentType = "section_header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "SYNC CONFLICT LOG (${state.conflicts.size})",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = KenjiColors.Danger,
                            letterSpacing = 0.6.sp
                        )
                    )
                    LiquidChip(selected = false, onClick = onClearConflicts, minHeight = 36.dp) {
                        Text("Clear")
                    }
                }
            }

            items(
                items = state.conflicts,
                key = { it.id },
                contentType = { "conflict_row" }
            ) { conflict ->
                ConflictRowCard(
                    conflict = conflict,
                    onDismiss = { onDismissConflict(conflict.id) }
                )
            }
        }
    }
}

@Composable
private fun HealthRow(
    title: String,
    status: String,
    isIssue: Boolean,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = if (isIssue) KenjiColors.Danger else KenjiColors.Primary,
                    fontWeight = FontWeight.Medium
                )
            )
            Text(
                text = status,
                style = KenjiTypographyMono.copy(
                    color = if (isIssue) KenjiColors.Danger else KenjiColors.Secondary
                )
            )
        }
        Icon(
            imageVector = if (isIssue) Lucide.CircleAlert else Lucide.Check,
            contentDescription = null,
            tint = if (isIssue) KenjiColors.Danger else KenjiColors.Secondary,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun ConflictRowCard(
    conflict: SyncConflictLogEntity,
    onDismiss: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .opaqueGlassCard(cornerRadius = 16.dp, isDanger = true)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "${conflict.entityType} · ${conflict.resolution}",
                style = MaterialTheme.typography.labelMedium.copy(
                    color = KenjiColors.Danger,
                    fontWeight = FontWeight.SemiBold
                )
            )
            Text(
                text = conflict.entityId,
                style = KenjiTypographyMono.copy(color = KenjiColors.Secondary)
            )
        }
        Box(
            modifier = Modifier
                .size(48.dp)
                .liquidPress(onClick = onDismiss),
            contentAlignment = Alignment.Center
        ) {
            Icon(Lucide.Trash2, contentDescription = "Dismiss conflict", tint = KenjiColors.Muted, modifier = Modifier.size(16.dp))
        }
    }
}
