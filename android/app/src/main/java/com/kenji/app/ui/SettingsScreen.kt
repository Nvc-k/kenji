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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.ChevronDown
import com.composables.icons.lucide.ChevronUp
import com.composables.icons.lucide.Lucide
import com.kenji.app.BuildConfig
import com.kenji.app.data.local.AppSettings
import com.kenji.app.domain.ActiveLang
import com.kenji.app.domain.ScheduleTier
import com.kenji.app.domain.StudyPhase

@Composable
fun SettingsScreen(
    settings: AppSettings,
    pendingSyncCount: Int,
    isSyncing: Boolean,
    isCheckingUpdate: Boolean,
    onSave: (
        apiUrl: String,
        apiKey: String,
        tier: ScheduleTier,
        activeLang: ActiveLang,
        studyPhase: StudyPhase,
        koBaseline: Double,
        jaBaseline: Double,
    ) -> Unit,
    onSyncNow: () -> Unit,
    onExportClick: () -> Unit,
    onCheckUpdates: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    var apiUrl by remember(settings) { mutableStateOf(settings.apiUrl) }
    var apiKey by remember(settings) { mutableStateOf(settings.apiKey) }
    var tier by remember(settings) { mutableStateOf(settings.scheduleTier) }
    var activeLang by remember(settings) { mutableStateOf(settings.activeLang) }
    var studyPhase by remember(settings) { mutableStateOf(settings.studyPhase) }
    var koBaseline by remember(settings) { mutableStateOf(settings.koBaselineHours.toString()) }
    var jaBaseline by remember(settings) { mutableStateOf(settings.jaBaselineHours.toString()) }
    var showAdvancedOverride by remember { mutableStateOf(false) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = KenjiColors.Primary,
        unfocusedBorderColor = KenjiColors.Border,
        focusedTextColor = KenjiColors.Primary,
        unfocusedTextColor = KenjiColors.Primary,
    )

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .imePadding(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        item(key = "settings_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Text(
                    text = "Settings",
                    style = MaterialTheme.typography.titleLarge.copy(color = KenjiColors.Primary),
                )
                Text(
                    text = "v${BuildConfig.VERSION_NAME}",
                    style = TabularMono.copy(color = KenjiColors.Muted),
                )
            }
        }

        // Schedule Tier
        item(key = "schedule_tier") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Schedule Tier",
                    style = MaterialTheme.typography.labelMedium.copy(color = KenjiColors.Secondary),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ScheduleTier.entries.forEach { option ->
                        val selected = tier == option
                        Surface(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                tier = option
                            },
                            color = if (selected) KenjiColors.Primary else KenjiColors.Surface,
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
                                    text = if (option == ScheduleTier.TIER_1_JOB) "Tier 1: Job + CBSE" else "Tier 2: Pre-Job Open",
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = if (selected) KenjiColors.Canvas else KenjiColors.Secondary,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    ),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Active Language
        item(key = "active_lang") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Active Language",
                    style = MaterialTheme.typography.labelMedium.copy(color = KenjiColors.Secondary),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ActiveLang.entries.forEach { option ->
                        val selected = activeLang == option
                        Surface(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                activeLang = option
                            },
                            color = if (selected) KenjiColors.Primary else KenjiColors.Surface,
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
                                    text = option.name,
                                    style = TabularMono.copy(
                                        color = if (selected) KenjiColors.Canvas else KenjiColors.Secondary,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                    ),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Study Phase
        item(key = "study_phase") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Study Phase",
                    style = MaterialTheme.typography.labelMedium.copy(color = KenjiColors.Secondary),
                )
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    StudyPhase.entries.forEach { phase ->
                        val selected = studyPhase == phase
                        Surface(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                studyPhase = phase
                            },
                            color = if (selected) KenjiColors.Primary else KenjiColors.Surface,
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(1.dp, KenjiColors.Border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
                                Text(
                                    text = phase.label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = if (selected) KenjiColors.Canvas else KenjiColors.Primary,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                )
                                Text(
                                    text = phase.description,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = if (selected) KenjiColors.Canvas.copy(alpha = 0.78f) else KenjiColors.Muted,
                                    ),
                                )
                            }
                        }
                    }
                }
            }
        }

        // Baseline KO/JA Hours
        item(key = "baselines") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = koBaseline,
                    onValueChange = { koBaseline = it },
                    label = { Text("KO Baseline (h)", color = KenjiColors.Secondary) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = jaBaseline,
                    onValueChange = { jaBaseline = it },
                    label = { Text("JA Baseline (h)", color = KenjiColors.Secondary) },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    colors = fieldColors,
                    modifier = Modifier.weight(1f),
                )
            }
        }

        // Save Settings
        item(key = "save_btn") {
            Button(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onSave(
                        apiUrl,
                        apiKey,
                        tier,
                        activeLang,
                        studyPhase,
                        koBaseline.toDoubleOrNull() ?: 0.0,
                        jaBaseline.toDoubleOrNull() ?: 0.0,
                    )
                },
                colors = ButtonDefaults.buttonColors(
                    containerColor = KenjiColors.Primary,
                    contentColor = KenjiColors.Canvas,
                ),
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(min = 48.dp),
            ) {
                Text("Save Settings")
            }
        }

        // Sync, Export, Check Updates
        item(key = "actions") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onSyncNow()
                    },
                    enabled = !isSyncing,
                    border = BorderStroke(1.dp, KenjiColors.Border),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = KenjiColors.Primary),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                ) {
                    if (isSyncing) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(16.dp),
                            strokeWidth = 2.dp,
                            color = KenjiColors.Primary,
                        )
                    } else {
                        Text(
                            text = if (pendingSyncCount > 0) "Sync Now ($pendingSyncCount pending)" else "Sync Now",
                        )
                    }
                }

                OutlinedButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onExportClick()
                    },
                    border = BorderStroke(1.dp, KenjiColors.Border),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = KenjiColors.Secondary),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                ) {
                    Text("Export life_log.jsonl")
                }

                OutlinedButton(
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onCheckUpdates()
                    },
                    enabled = !isCheckingUpdate,
                    border = BorderStroke(1.dp, KenjiColors.Border),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = KenjiColors.Secondary),
                    shape = RoundedCornerShape(10.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 48.dp),
                ) {
                    Text(if (isCheckingUpdate) "Checking for Updates..." else "Check for Updates")
                }
            }
        }

        // Backend Status + Collapsed Advanced Override
        item(key = "backend_status") {
            Surface(
                color = KenjiColors.Surface,
                shape = RoundedCornerShape(16.dp),
                border = BorderStroke(1.dp, KenjiColors.Border),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    val isConfigured = settings.apiUrl.isNotBlank() && settings.apiKey.isNotBlank()
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (isConfigured) "Backend: Connected ✓" else "Backend: Missing API Key",
                            style = MaterialTheme.typography.labelMedium.copy(
                                color = if (isConfigured) KenjiColors.Primary else KenjiColors.Danger,
                                fontWeight = FontWeight.SemiBold,
                            ),
                        )
                        Surface(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                showAdvancedOverride = !showAdvancedOverride
                            },
                            color = KenjiColors.Pressed,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, KenjiColors.Border),
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                Text(
                                    text = "Advanced Override",
                                    style = MaterialTheme.typography.labelSmall.copy(color = KenjiColors.Secondary),
                                )
                                Icon(
                                    imageVector = if (showAdvancedOverride) Lucide.ChevronUp else Lucide.ChevronDown,
                                    contentDescription = null,
                                    tint = KenjiColors.Secondary,
                                    modifier = Modifier.size(14.dp),
                                )
                            }
                        }
                    }

                    AnimatedVisibility(
                        visible = showAdvancedOverride,
                        enter = expandVertically(KenjiMotion.expressiveSpring) + fadeIn(),
                        exit = shrinkVertically(KenjiMotion.expressiveSpring) + fadeOut(),
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            OutlinedTextField(
                                value = apiUrl,
                                onValueChange = { apiUrl = it },
                                label = { Text("Worker API URL", color = KenjiColors.Secondary) },
                                placeholder = { Text(BuildConfig.DEFAULT_API_URL, color = KenjiColors.Muted) },
                                singleLine = true,
                                colors = fieldColors,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            OutlinedTextField(
                                value = apiKey,
                                onValueChange = { apiKey = it },
                                label = { Text("Bearer API Key", color = KenjiColors.Secondary) },
                                visualTransformation = PasswordVisualTransformation(),
                                singleLine = true,
                                colors = fieldColors,
                                modifier = Modifier.fillMaxWidth(),
                            )
                            Text(
                                text = "Leave blank to use baked-in BuildConfig defaults.",
                                style = MaterialTheme.typography.labelSmall.copy(color = KenjiColors.Muted, fontSize = 11.sp),
                            )
                        }
                    }
                }
            }
        }

        item(key = "settings_spacer") {
            Spacer(Modifier.height(12.dp))
        }
    }
}
