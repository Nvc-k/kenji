package com.kenji.app.ui.settings

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.ChevronDown
import com.composables.icons.lucide.ChevronRight
import com.composables.icons.lucide.ChevronUp
import com.composables.icons.lucide.CircleAlert
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.RefreshCw
import com.composables.icons.lucide.Trash2
import com.kenji.app.BuildConfig
import com.kenji.app.data.local.entity.SyncConflictLogEntity
import com.kenji.app.data.remote.ReleaseMetadata
import com.kenji.app.ui.KenjiCapsuleButton
import com.kenji.app.ui.KenjiColors
import com.kenji.app.ui.KenjiHairlineDivider
import com.kenji.app.ui.KenjiInsetGroup
import com.kenji.app.ui.KenjiMotion
import com.kenji.app.ui.KenjiSegmentedControl
import com.kenji.app.ui.KenjiSerif
import com.kenji.app.ui.KenjiTabular
import com.kenji.app.ui.KenjiTabularCounter
import com.kenji.app.ui.KenjiTonalField
import com.kenji.app.ui.liquidPress
import com.kenji.app.ui.opaqueGlassCard
import com.kenji.app.ui.viewmodel.AppUpdateUiState
import com.kenji.app.ui.viewmodel.SettingsUiState
import com.kenji.domain.model.LanguagePhase
import com.kenji.domain.model.ScheduleTier
import com.kenji.domain.model.StudyPhase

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
    modifier: Modifier = Modifier,
    onExportSummaryReport: (() -> Unit)? = null,
    onClearExportShareEvent: () -> Unit = {},
) {
    val resolvedUrl = state.apiBaseUrl.ifBlank { BuildConfig.DEFAULT_API_URL }
    var apiUrlInput by remember(resolvedUrl) { mutableStateOf(resolvedUrl) }
    var tokenInput by remember(state.syncToken) { mutableStateOf(state.syncToken) }
    var showConnection by remember { mutableStateOf(false) }

    var lastHandledExportId by remember { mutableStateOf<String?>(null) }
    LaunchedEffect(state.exportShareEvent?.id) {
        val event = state.exportShareEvent
        if (event != null && event.id != lastHandledExportId) {
            lastHandledExportId = event.id
            onOpenIntent(event.intent)
            onClearExportShareEvent()
        }
    }

    val health = state.healthStatus
    val healthChecksTotal = 4
    val healthChecksPassed = remember(health) {
        var passed = 0
        if (!health.ankiDroidInstalled || health.ankiDroidPermissionGranted) passed++
        if (health.postNotificationsGranted) passed++
        if (health.exactAlarmsAllowed) passed++
        if (health.ignoringBatteryOptimizations) passed++
        passed
    }
    val healthProgress = healthChecksPassed.toFloat() / healthChecksTotal.toFloat()

    Column(
        modifier = modifier
            .fillMaxSize()
            .padding(top = contentPadding.calculateTopPadding() + 8.dp),
    ) {
        // Header
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            SettingsSegmentedBadgeRing(
                progress = healthProgress,
                centerValue = "$healthChecksPassed/$healthChecksTotal",
                centerLabel = "OK",
                fillColor = if (healthChecksPassed == healthChecksTotal) KenjiColors.Sage else KenjiColors.Terracotta,
            )
            Column(
                modifier = Modifier.width(IntrinsicSize.Max),
                horizontalAlignment = Alignment.End,
            ) {
                Text(
                    text = "Settings",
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
                    text = "v${BuildConfig.VERSION_NAME}",
                    style = KenjiTabular.copy(fontSize = 12.sp, color = KenjiColors.Muted),
                    maxLines = 1,
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(
                start = 20.dp,
                end = 20.dp,
                top = 14.dp,
                bottom = contentPadding.calculateBottomPadding() + 28.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            // 1. Sync & Backups
            item(key = "sync_group", contentType = "sync") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionLabel("SYNC & BACKUPS")
                    KenjiInsetGroup(cornerRadius = 22.dp) {
                        // Top Sync Row
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.spacedBy(2.dp),
                            ) {
                                Text(
                                    text = "Cloud Sync",
                                    style = MaterialTheme.typography.titleMedium.copy(color = KenjiColors.Primary),
                                )
                                val statusText = when {
                                    state.syncToken.isBlank() -> "No token"
                                    state.terminalFailureCount > 0 -> "${state.terminalFailureCount} failed · ${state.pendingSyncCount} pending"
                                    state.pendingSyncCount > 0 -> "${state.pendingSyncCount} pending"
                                    else -> "Synced"
                                }
                                Text(
                                    text = state.syncMessage ?: statusText,
                                    style = KenjiTabular.copy(
                                        fontSize = 12.sp,
                                        color = if (state.syncToken.isBlank() || state.terminalFailureCount > 0) {
                                            KenjiColors.Terracotta
                                        } else {
                                            KenjiColors.Secondary
                                        },
                                    ),
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(modifier = Modifier.width(12.dp))
                            Box(
                                modifier = Modifier
                                    .height(36.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(KenjiColors.Primary)
                                    .liquidPress(enabled = !state.isSyncing, onClick = onSyncNow)
                                    .padding(horizontal = 14.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        Lucide.RefreshCw,
                                        contentDescription = null,
                                        tint = KenjiColors.OnPrimary,
                                        modifier = Modifier.size(13.dp),
                                    )
                                    Text(
                                        text = if (state.isSyncing) "Syncing" else "Sync",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            color = KenjiColors.OnPrimary,
                                            fontWeight = FontWeight.SemiBold,
                                        ),
                                    )
                                }
                            }
                        }

                        KenjiHairlineDivider()
                        SettingsActionRow(
                            title = "Export JSONL",
                            trailing = if (state.isExporting) "Exporting..." else null,
                            enabled = !state.isExporting,
                            onClick = onExportJsonl,
                        )

                        if (onExportSummaryReport != null) {
                            KenjiHairlineDivider()
                            SettingsActionRow(
                                title = "Summary Report",
                                enabled = !state.isExporting,
                                onClick = onExportSummaryReport,
                            )
                        }

                        KenjiHairlineDivider()
                        val updateTrailing = when (val upd = state.updateState) {
                            is AppUpdateUiState.Checking -> "Checking..."
                            is AppUpdateUiState.UpToDate -> "Up to date"
                            is AppUpdateUiState.Available -> "v${upd.metadata.versionName}"
                            is AppUpdateUiState.Downloading -> "Downloading..."
                            is AppUpdateUiState.ReadyToInstall -> "Install"
                            is AppUpdateUiState.NeedsPermission -> "Allow"
                            is AppUpdateUiState.Error -> "Failed"
                            AppUpdateUiState.Idle -> null
                        }
                        SettingsActionRow(
                            title = "Check for Updates",
                            trailing = updateTrailing,
                            trailingColor = when (state.updateState) {
                                is AppUpdateUiState.Available, is AppUpdateUiState.ReadyToInstall -> KenjiColors.Primary
                                is AppUpdateUiState.Error, is AppUpdateUiState.NeedsPermission -> KenjiColors.Terracotta
                                else -> KenjiColors.Muted
                            },
                            onClick = {
                                when (val upd = state.updateState) {
                                    is AppUpdateUiState.Available -> onDownloadInstallUpdate(upd.metadata)
                                    is AppUpdateUiState.ReadyToInstall -> onOpenIntent(upd.intent)
                                    is AppUpdateUiState.NeedsPermission -> onOpenIntent(upd.intent)
                                    else -> onCheckUpdates()
                                }
                            },
                        )

                        if (state.updateState is AppUpdateUiState.Error) {
                            Text(
                                text = (state.updateState as AppUpdateUiState.Error).message,
                                style = KenjiTabular.copy(fontSize = 12.sp, color = KenjiColors.Terracotta),
                                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 12.dp),
                            )
                        }

                        KenjiHairlineDivider()
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 50.dp)
                                .clickable { showConnection = !showConnection }
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Connection",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    color = KenjiColors.Primary,
                                    fontWeight = FontWeight.Medium,
                                ),
                            )
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                val hasToken = state.syncToken.isNotBlank()
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .clip(CircleShape)
                                        .background(if (hasToken) KenjiColors.Sage else KenjiColors.Terracotta),
                                )
                                Text(
                                    text = if (hasToken) "Connected" else "Missing token",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = if (hasToken) KenjiColors.Secondary else KenjiColors.Terracotta,
                                    ),
                                )
                                Icon(
                                    imageVector = if (showConnection) Lucide.ChevronUp else Lucide.ChevronDown,
                                    contentDescription = null,
                                    tint = KenjiColors.Muted,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }

                        AnimatedVisibility(
                            visible = showConnection,
                            enter = expandVertically(spring(dampingRatio = 0.88f, stiffness = 224f)) + fadeIn(),
                            exit = shrinkVertically() + fadeOut(),
                        ) {
                            Column(
                                modifier = Modifier.padding(start = 16.dp, end = 16.dp, bottom = 16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                KenjiTonalField(
                                    value = apiUrlInput,
                                    onValueChange = { apiUrlInput = it },
                                    label = "Worker URL",
                                    isMono = true,
                                )
                                KenjiTonalField(
                                    value = tokenInput,
                                    onValueChange = { tokenInput = it },
                                    label = "API Token",
                                    isMono = true,
                                )
                                KenjiCapsuleButton(
                                    text = "Save Connection",
                                    onClick = { onSaveSyncConfig(apiUrlInput, tokenInput) },
                                    isPrimary = false,
                                )
                            }
                        }
                    }
                }
            }

            // 2. Study Plan
            item(key = "study_plan_group", contentType = "study_config") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionLabel("STUDY PLAN")
                    KenjiInsetGroup(cornerRadius = 22.dp) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(14.dp),
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Schedule Tier",
                                    style = MaterialTheme.typography.labelMedium.copy(color = KenjiColors.Secondary),
                                )
                                KenjiSegmentedControl(
                                    options = ScheduleTier.entries,
                                    selected = state.activeTier,
                                    label = { formatTierLabel(it) },
                                    onSelect = onSwitchTier,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "Language Phase",
                                    style = MaterialTheme.typography.labelMedium.copy(color = KenjiColors.Secondary),
                                )
                                KenjiSegmentedControl(
                                    options = LanguagePhase.entries,
                                    selected = state.languagePhase,
                                    label = { formatLanguagePhaseLabel(it) },
                                    onSelect = onSwitchLanguagePhase,
                                    modifier = Modifier.fillMaxWidth(),
                                )
                            }

                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Text(
                                    text = "CBSE Phase",
                                    style = MaterialTheme.typography.labelMedium.copy(color = KenjiColors.Secondary),
                                )
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                ) {
                                    StudyPhase.entries.forEach { phase ->
                                        val selected = state.studyPhase == phase
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(14.dp))
                                                .background(if (selected) KenjiColors.Primary else KenjiColors.SurfaceInset)
                                                .clickable { onSwitchStudyPhase(phase) }
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                        ) {
                                            Text(
                                                text = formatStudyPhaseLabel(phase),
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    color = if (selected) KenjiColors.OnPrimary else KenjiColors.Secondary,
                                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                                ),
                                                maxLines = 1,
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 3. Device & AnkiDroid Health
            item(key = "device_health_group", contentType = "health") {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionLabel("DEVICE & ANKI")
                    KenjiInsetGroup(cornerRadius = 22.dp) {
                        HealthRow(
                            title = "AnkiDroid",
                            status = when {
                                !health.ankiDroidInstalled -> "Not Installed"
                                health.ankiDroidPermissionGranted -> "Connected"
                                else -> "Permission Needed"
                            },
                            isIssue = health.ankiDroidInstalled && !health.ankiDroidPermissionGranted,
                            onClick = {
                                if (health.ankiDroidInstalled && !health.ankiDroidPermissionGranted) {
                                    onRequestAnkiPermission()
                                } else {
                                    onRefreshHealth()
                                }
                            },
                        )
                        KenjiHairlineDivider()
                        HealthRow(
                            title = "Notifications",
                            status = if (health.postNotificationsGranted) "Allowed" else "Off",
                            isIssue = !health.postNotificationsGranted,
                            onClick = { onOpenIntent(notificationSettingsIntent()) },
                        )
                        KenjiHairlineDivider()
                        HealthRow(
                            title = "Exact Alarms",
                            status = if (health.exactAlarmsAllowed) "Allowed" else "Off",
                            isIssue = !health.exactAlarmsAllowed,
                            onClick = { onOpenIntent(exactAlarmSettingsIntent()) },
                        )
                        KenjiHairlineDivider()
                        HealthRow(
                            title = "Battery Optimization",
                            status = if (health.ignoringBatteryOptimizations) "Unrestricted" else "Restricted",
                            isIssue = !health.ignoringBatteryOptimizations,
                            onClick = { onOpenIntent(batteryOptimizationIntent()) },
                        )
                    }
                }
            }

            // 4. Local Data Reset
            item(key = "data_reset", contentType = "card") {
                var confirmClear by remember { mutableStateOf(false) }
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SectionLabel("DATA")
                    KenjiInsetGroup(cornerRadius = 22.dp) {
                        if (!confirmClear) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(min = 50.dp)
                                    .clickable { confirmClear = true }
                                    .padding(horizontal = 16.dp, vertical = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween,
                            ) {
                                Text(
                                    text = "Clear Local Logs",
                                    style = MaterialTheme.typography.bodyMedium.copy(
                                        color = KenjiColors.Terracotta,
                                        fontWeight = FontWeight.Medium,
                                    ),
                                )
                                Icon(
                                    imageVector = Lucide.Trash2,
                                    contentDescription = null,
                                    tint = KenjiColors.Terracotta,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        } else {
                            Column(
                                modifier = Modifier.padding(16.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text(
                                    text = "Remove all logged sessions, Anki snapshots, and daily state on this device?",
                                    style = MaterialTheme.typography.bodyMedium.copy(color = KenjiColors.Secondary),
                                )
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(KenjiColors.SurfaceInset)
                                            .liquidPress(onClick = { confirmClear = false }),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = "Cancel",
                                            style = MaterialTheme.typography.labelMedium.copy(color = KenjiColors.Primary),
                                        )
                                    }
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(44.dp)
                                            .clip(RoundedCornerShape(16.dp))
                                            .background(KenjiColors.TerracottaSurface)
                                            .border(0.75.dp, KenjiColors.TerracottaRim, RoundedCornerShape(16.dp))
                                            .liquidPress(
                                                onClick = {
                                                    confirmClear = false
                                                    onClearLoggedData()
                                                },
                                            ),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Text(
                                            text = "Clear",
                                            style = MaterialTheme.typography.labelMedium.copy(
                                                color = KenjiColors.Terracotta,
                                                fontWeight = FontWeight.SemiBold,
                                            ),
                                        )
                                    }
                                }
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
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = "SYNC CONFLICTS (${state.conflicts.size})",
                            style = MaterialTheme.typography.labelSmall.copy(
                                color = KenjiColors.Terracotta,
                                letterSpacing = 0.6.sp,
                            ),
                        )
                        Text(
                            text = "Clear",
                            style = MaterialTheme.typography.labelMedium.copy(color = KenjiColors.Secondary),
                            modifier = Modifier
                                .clip(RoundedCornerShape(10.dp))
                                .clickable(onClick = onClearConflicts)
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                        )
                    }
                }

                items(
                    items = state.conflicts,
                    key = { it.id },
                    contentType = { "conflict_row" },
                ) { conflict ->
                    ConflictRowCard(
                        conflict = conflict,
                        onDismiss = { onDismissConflict(conflict.id) },
                    )
                }
            }
        }
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelSmall.copy(
            color = KenjiColors.Muted,
            letterSpacing = 0.6.sp,
        ),
        modifier = Modifier.padding(start = 4.dp),
    )
}

@Composable
private fun SettingsActionRow(
    title: String,
    trailing: String? = null,
    trailingColor: Color = KenjiColors.Muted,
    enabled: Boolean = true,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium.copy(
                color = KenjiColors.Primary,
                fontWeight = FontWeight.Medium,
            ),
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            if (trailing != null) {
                Text(
                    text = trailing,
                    style = KenjiTabular.copy(fontSize = 12.sp, color = trailingColor),
                    maxLines = 1,
                )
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

@Composable
private fun HealthRow(
    title: String,
    status: String,
    isIssue: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.bodyMedium.copy(
                color = if (isIssue) KenjiColors.Terracotta else KenjiColors.Primary,
                fontWeight = FontWeight.Medium,
            ),
            modifier = Modifier.weight(1f),
        )
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Text(
                text = status,
                style = KenjiTabular.copy(
                    fontSize = 12.sp,
                    color = if (isIssue) KenjiColors.Terracotta else KenjiColors.Secondary,
                ),
            )
            Icon(
                imageVector = if (isIssue) Lucide.CircleAlert else Lucide.Check,
                contentDescription = null,
                tint = if (isIssue) KenjiColors.Terracotta else KenjiColors.Sage,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
private fun ConflictRowCard(
    conflict: SyncConflictLogEntity,
    onDismiss: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .opaqueGlassCard(cornerRadius = 18.dp, isDanger = true)
            .padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = "${conflict.entityType} · ${conflict.resolution}",
                style = MaterialTheme.typography.labelMedium.copy(
                    color = KenjiColors.Terracotta,
                    fontWeight = FontWeight.SemiBold,
                ),
            )
            Text(
                text = conflict.entityId,
                style = KenjiTabular.copy(fontSize = 12.sp, color = KenjiColors.Secondary),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
        Box(
            modifier = Modifier
                .size(44.dp)
                .clip(CircleShape)
                .liquidPress(onClick = onDismiss),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                Lucide.Trash2,
                contentDescription = "Dismiss conflict",
                tint = KenjiColors.Muted,
                modifier = Modifier.size(16.dp),
            )
        }
    }
}

@Composable
private fun SettingsSegmentedBadgeRing(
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
        label = "settings_badge_ring",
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

private fun formatTierLabel(tier: ScheduleTier): String = when (tier) {
    ScheduleTier.TIER_2_PRE_JOB -> "Tier 2 · Open"
    ScheduleTier.TIER_1_JOB_CBSE -> "Tier 1 · Job"
}

private fun formatStudyPhaseLabel(phase: StudyPhase): String = when (phase) {
    StudyPhase.BASE_MATH_A -> "Math A"
    StudyPhase.BASE_MATH_B -> "Math B"
    StudyPhase.BRANCH_A_JULY_SPRINT -> "July Sprint"
    StudyPhase.CBSE_PASSED_5_OF_6 -> "Passed 5/6"
    StudyPhase.BRANCH_B_2028_FLOOR -> "2028 Floor"
    StudyPhase.BRANCH_B_SEP_OCT -> "Sep–Oct"
    StudyPhase.BRANCH_B_NOV_DEC -> "Nov–Dec"
    StudyPhase.BRANCH_B_JAN_2028 -> "Jan 2028"
    StudyPhase.BRANCH_B_EXAMS_FEB_MAR_2028 -> "Exams"
}

private fun formatLanguagePhaseLabel(phase: LanguagePhase): String = when (phase) {
    LanguagePhase.KO_P1 -> "KO P1"
    LanguagePhase.KO_P2 -> "KO P2"
    LanguagePhase.JP_P3 -> "JP P3"
}
