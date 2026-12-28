package com.kenji.app.ui.settings

import android.content.Intent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import com.composables.icons.lucide.ChevronUp
import com.composables.icons.lucide.CircleAlert
import com.composables.icons.lucide.Download
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.RefreshCw
import com.composables.icons.lucide.Share2
import com.composables.icons.lucide.Trash2
import com.kenji.app.BuildConfig
import com.kenji.app.data.local.entity.SyncConflictLogEntity
import com.kenji.app.data.remote.ReleaseMetadata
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
import com.kenji.app.ui.opaqueGlassAsymmetricCard
import com.kenji.app.ui.opaqueGlassCard
import com.kenji.app.ui.opaqueGlassNotchedCard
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
    modifier: Modifier = Modifier,
    onExportSummaryReport: (() -> Unit)? = null,
    onClearExportShareEvent: () -> Unit = {},
) {
    val resolvedUrl = state.apiBaseUrl.ifBlank { BuildConfig.DEFAULT_API_URL }
    var apiUrlInput by remember(resolvedUrl) { mutableStateOf(resolvedUrl) }
    var tokenInput by remember(state.syncToken) { mutableStateOf(state.syncToken) }
    var showAdvancedSync by remember { mutableStateOf(false) }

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
        // Fixed Top Header (matching TodayScreen, StudyScreen, ErrorsScreen, ProgressScreen)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 4.dp),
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
                    text = "Sync, device & backups",
                    fontFamily = KenjiSerif,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Normal,
                    color = KenjiColors.Secondary,
                    maxLines = 1,
                )
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = 12.dp,
                bottom = contentPadding.calculateBottomPadding() + 24.dp,
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            // 1. Sync & Backups Hero Card (out-of-the-box ready, no API key nag)
            item(key = "sync_hero_card", contentType = "sync") {
                Box(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .opaqueGlassNotchedCard(
                                topLeftRadius = 26.dp,
                                bottomRadius = 26.dp,
                                notchWidth = 114.dp,
                                notchHeight = 44.dp,
                            )
                            .padding(horizontal = 18.dp, vertical = 16.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(end = 110.dp),
                            verticalArrangement = Arrangement.spacedBy(2.dp),
                        ) {
                            Text(
                                text = "Cloudflare D1",
                                fontFamily = KenjiSerif,
                                fontSize = 21.sp,
                                fontWeight = FontWeight.Medium,
                                color = KenjiColors.Primary,
                            )
                            val statusText = when {
                                state.terminalFailureCount > 0 -> "${state.terminalFailureCount} failed · ${state.pendingSyncCount} pending"
                                state.pendingSyncCount > 0 -> "${state.pendingSyncCount} pending in outbox"
                                else -> "Synced & ready"
                            }
                            Text(
                                text = statusText,
                                style = KenjiTabular.copy(
                                    fontSize = 12.sp,
                                    color = if (state.terminalFailureCount > 0) KenjiColors.Terracotta else KenjiColors.Sage,
                                ),
                            )
                        }

                        // Export & Update Actions
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(KenjiColors.SurfaceElevated)
                                    .border(0.75.dp, KenjiColors.HairlineTop, RoundedCornerShape(18.dp))
                                    .liquidPress(enabled = !state.isExporting, onClick = onExportJsonl),
                                contentAlignment = Alignment.Center,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        Lucide.Share2,
                                        contentDescription = null,
                                        tint = KenjiColors.Primary,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = if (state.isExporting) "Exporting..." else "Export JSONL",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            color = KenjiColors.Primary,
                                            fontWeight = FontWeight.SemiBold,
                                        ),
                                    )
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(KenjiColors.SurfaceElevated)
                                    .border(0.75.dp, KenjiColors.HairlineTop, RoundedCornerShape(18.dp))
                                    .liquidPress(onClick = onCheckUpdates),
                                contentAlignment = Alignment.Center,
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                                ) {
                                    Icon(
                                        Lucide.Download,
                                        contentDescription = null,
                                        tint = KenjiColors.Primary,
                                        modifier = Modifier.size(14.dp),
                                    )
                                    Text(
                                        text = "Check Update",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            color = KenjiColors.Primary,
                                            fontWeight = FontWeight.SemiBold,
                                        ),
                                    )
                                }
                            }
                        }

                        if (onExportSummaryReport != null) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(42.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(KenjiColors.SurfaceInset)
                                    .border(0.75.dp, KenjiColors.HairlineSubtle, RoundedCornerShape(18.dp))
                                    .liquidPress(enabled = !state.isExporting, onClick = onExportSummaryReport),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "Export Summary Report",
                                    style = MaterialTheme.typography.labelMedium.copy(color = KenjiColors.Secondary),
                                )
                            }
                        }

                        state.syncMessage?.let { msg ->
                            Text(
                                text = msg,
                                style = KenjiTabular.copy(fontSize = 12.sp, color = KenjiColors.Secondary),
                            )
                        }

                        when (val upd = state.updateState) {
                            is AppUpdateUiState.Checking -> Text(
                                text = "Checking Nvc-k/kenji releases...",
                                style = KenjiTabular.copy(fontSize = 12.sp, color = KenjiColors.Secondary),
                            )
                            is AppUpdateUiState.UpToDate -> Text(
                                text = "App is up to date (v${BuildConfig.VERSION_NAME}).",
                                style = KenjiTabular.copy(fontSize = 12.sp, color = KenjiColors.Sage),
                            )
                            is AppUpdateUiState.Available -> Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(KenjiColors.Primary)
                                    .liquidPress(onClick = { onDownloadInstallUpdate(upd.metadata) }),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "Download v${upd.metadata.versionName}",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = KenjiColors.OnPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                )
                            }
                            is AppUpdateUiState.Downloading -> Text(
                                text = "Downloading APK...",
                                style = KenjiTabular.copy(fontSize = 12.sp, color = KenjiColors.Secondary),
                            )
                            is AppUpdateUiState.ReadyToInstall -> Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(KenjiColors.Primary)
                                    .liquidPress(onClick = { onOpenIntent(upd.intent) }),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "Install Update APK",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = KenjiColors.OnPrimary,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                )
                            }
                            is AppUpdateUiState.NeedsPermission -> Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(46.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(KenjiColors.TerracottaSurface)
                                    .border(0.75.dp, KenjiColors.TerracottaRim, RoundedCornerShape(18.dp))
                                    .liquidPress(onClick = { onOpenIntent(upd.intent) }),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "Allow Unknown App Installs",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = KenjiColors.Terracotta,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                )
                            }
                            is AppUpdateUiState.Error -> Text(
                                text = "Updater: ${upd.message}",
                                style = KenjiTabular.copy(fontSize = 12.sp, color = KenjiColors.Terracotta),
                            )
                            AppUpdateUiState.Idle -> Unit
                        }

                        // Collapsible Advanced Sync Overrides
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(12.dp))
                                .clickable { showAdvancedSync = !showAdvancedSync }
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Advanced Sync Overrides",
                                style = MaterialTheme.typography.labelMedium.copy(color = KenjiColors.Muted),
                            )
                            Icon(
                                imageVector = if (showAdvancedSync) Lucide.ChevronUp else Lucide.ChevronDown,
                                contentDescription = null,
                                tint = KenjiColors.Muted,
                                modifier = Modifier.size(16.dp),
                            )
                        }

                        AnimatedVisibility(visible = showAdvancedSync) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                KenjiTonalField(
                                    value = apiUrlInput,
                                    onValueChange = { apiUrlInput = it },
                                    label = "Worker Base URL",
                                    isMono = true,
                                )
                                KenjiTonalField(
                                    value = tokenInput,
                                    onValueChange = { tokenInput = it },
                                    label = "Bearer Token",
                                    isMono = true,
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(44.dp)
                                        .clip(RoundedCornerShape(18.dp))
                                        .background(KenjiColors.SurfaceInset)
                                        .border(0.75.dp, KenjiColors.HairlineSubtle, RoundedCornerShape(18.dp))
                                        .liquidPress(onClick = { onSaveSyncConfig(apiUrlInput, tokenInput) }),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = "Save Overrides",
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            color = KenjiColors.Primary,
                                            fontWeight = FontWeight.SemiBold,
                                        ),
                                    )
                                }
                            }
                        }
                    }

                    // Top-right notched Sync Now CTA
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .width(106.dp)
                            .height(38.dp)
                            .clip(RoundedCornerShape(18.dp))
                            .background(KenjiColors.Primary)
                            .liquidPress(enabled = !state.isSyncing, onClick = onSyncNow),
                        contentAlignment = Alignment.Center,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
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
            }

            // 2. Study Configuration (with clean human-readable labels)
            item(key = "study_config_card", contentType = "study_config") {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .opaqueGlassAsymmetricCard(
                            topStart = 22.dp,
                            topEnd = 10.dp,
                            bottomEnd = 22.dp,
                            bottomStart = 22.dp,
                        )
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Text(
                        text = "STUDY CONFIGURATION",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = KenjiColors.Muted,
                            letterSpacing = 0.6.sp,
                        ),
                    )

                    KenjiSegmentedControl(
                        options = ScheduleTier.entries,
                        selected = state.activeTier,
                        label = { formatTierLabel(it) },
                        onSelect = onSwitchTier,
                        modifier = Modifier.fillMaxWidth(),
                    )

                    Text(
                        text = "CBSE Study Phase",
                        style = MaterialTheme.typography.labelMedium.copy(color = KenjiColors.Secondary),
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        StudyPhase.entries.forEach { phase ->
                            val selected = state.studyPhase == phase
                            Box(
                                modifier = Modifier
                                    .clip(RoundedCornerShape(14.dp))
                                    .background(if (selected) KenjiColors.Primary else KenjiColors.SurfaceInset)
                                    .border(
                                        0.75.dp,
                                        if (selected) KenjiColors.Primary else KenjiColors.HairlineSubtle,
                                        RoundedCornerShape(14.dp),
                                    )
                                    .clickable { onSwitchStudyPhase(phase) }
                                    .padding(horizontal = 12.dp, vertical = 8.dp),
                            ) {
                                Text(
                                    text = formatStudyPhaseLabel(phase),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = if (selected) KenjiColors.OnPrimary else KenjiColors.Secondary,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    ),
                                )
                            }
                        }
                    }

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
            }

            // 3. Device & AnkiDroid Health
            item(key = "device_health_card", contentType = "health") {
                KenjiInsetGroup(cornerRadius = 22.dp) {
                    HealthRow(
                        title = "AnkiDroid ContentProvider",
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
                        title = "Notifications (Android 13+)",
                        status = if (health.postNotificationsGranted) "Allowed" else "Tap to Enable",
                        isIssue = !health.postNotificationsGranted,
                        onClick = { onOpenIntent(notificationSettingsIntent()) },
                    )
                    KenjiHairlineDivider()
                    HealthRow(
                        title = "Exact Alarms (CBSE Red Alerts)",
                        status = if (health.exactAlarmsAllowed) "Allowed" else "Tap to Allow",
                        isIssue = !health.exactAlarmsAllowed,
                        onClick = { onOpenIntent(exactAlarmSettingsIntent()) },
                    )
                    KenjiHairlineDivider()
                    HealthRow(
                        title = "ColorOS Battery Optimization",
                        status = if (health.ignoringBatteryOptimizations) "Unrestricted" else "Tap to Unrestrict",
                        isIssue = !health.ignoringBatteryOptimizations,
                        onClick = { onOpenIntent(batteryOptimizationIntent()) },
                    )
                }
            }

            // 4. Local Data Reset
            item(key = "data_reset", contentType = "card") {
                var confirmClear by remember { mutableStateOf(false) }
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .opaqueGlassCard(cornerRadius = 22.dp)
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = "LOCAL DATA",
                        style = MaterialTheme.typography.labelSmall.copy(
                            color = KenjiColors.Muted,
                            letterSpacing = 0.6.sp,
                        ),
                    )
                    if (!confirmClear) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(46.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(KenjiColors.TerracottaSurface)
                                .border(0.75.dp, KenjiColors.TerracottaRim, RoundedCornerShape(18.dp))
                                .liquidPress(onClick = { confirmClear = true }),
                            contentAlignment = Alignment.Center,
                        ) {
                            Text(
                                text = "Clear All Logged Data",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = KenjiColors.Terracotta,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                            )
                        }
                    } else {
                        Text(
                            text = "Delete all logged sessions, Anki snapshots, and daily state on this device?",
                            style = MaterialTheme.typography.bodyMedium.copy(color = KenjiColors.Secondary),
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(46.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(KenjiColors.SurfaceInset)
                                    .border(0.75.dp, KenjiColors.HairlineSubtle, RoundedCornerShape(18.dp))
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
                                    .height(46.dp)
                                    .clip(RoundedCornerShape(18.dp))
                                    .background(KenjiColors.TerracottaSurface)
                                    .border(0.75.dp, KenjiColors.TerracottaRim, RoundedCornerShape(18.dp))
                                    .liquidPress(
                                        onClick = {
                                            confirmClear = false
                                            onClearLoggedData()
                                        },
                                    ),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = "Confirm Clear",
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
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(12.dp))
                                .background(KenjiColors.SurfaceInset)
                                .clickable(onClick = onClearConflicts)
                                .padding(horizontal = 10.dp, vertical = 6.dp),
                        ) {
                            Text(
                                text = "Clear",
                                style = MaterialTheme.typography.labelMedium.copy(color = KenjiColors.Secondary),
                            )
                        }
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
private fun HealthRow(
    title: String,
    status: String,
    isIssue: Boolean,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 52.dp)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyMedium.copy(
                    color = if (isIssue) KenjiColors.Terracotta else KenjiColors.Primary,
                    fontWeight = FontWeight.Medium,
                ),
            )
            Text(
                text = status,
                style = KenjiTabular.copy(
                    fontSize = 12.sp,
                    color = if (isIssue) KenjiColors.Terracotta else KenjiColors.Secondary,
                ),
            )
        }
        Icon(
            imageVector = if (isIssue) Lucide.CircleAlert else Lucide.Check,
            contentDescription = null,
            tint = if (isIssue) KenjiColors.Terracotta else KenjiColors.Sage,
            modifier = Modifier.size(18.dp),
        )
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
    ScheduleTier.TIER_2_PRE_JOB -> "Tier 2 · Pre-Job"
    ScheduleTier.TIER_1_JOB_CBSE -> "Tier 1 · Job + CBSE"
}

private fun formatStudyPhaseLabel(phase: StudyPhase): String = when (phase) {
    StudyPhase.BASE_MATH_A -> "Base · Math A"
    StudyPhase.BASE_MATH_B -> "Base · Math B"
    StudyPhase.BRANCH_A_JULY_SPRINT -> "July Sprint"
    StudyPhase.CBSE_PASSED_5_OF_6 -> "Passed 5/6"
    StudyPhase.BRANCH_B_2028_FLOOR -> "2028 · Floor"
    StudyPhase.BRANCH_B_SEP_OCT -> "2028 · Sep–Oct"
    StudyPhase.BRANCH_B_NOV_DEC -> "2028 · Nov–Dec"
    StudyPhase.BRANCH_B_JAN_2028 -> "2028 · Jan"
    StudyPhase.BRANCH_B_EXAMS_FEB_MAR_2028 -> "2028 · Exams"
}

private fun formatLanguagePhaseLabel(phase: LanguagePhase): String = when (phase) {
    LanguagePhase.KO_P1 -> "KO Phase 1"
    LanguagePhase.KO_P2 -> "KO Phase 2"
    LanguagePhase.JP_P3 -> "JP Phase 3"
}
