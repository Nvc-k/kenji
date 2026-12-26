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
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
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
                        LiquidChip(
                            selected = selected,
                            minHeight = 48.dp,
                            cornerRadius = 14.dp,
                            onClick = { tier = option },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(
                                text = if (option == ScheduleTier.TIER_1_JOB) "Tier 1: Job + CBSE" else "Tier 2: Pre-Job Open",
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontSize = 12.sp,
                            )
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
                        LiquidChip(
                            selected = selected,
                            minHeight = 48.dp,
                            cornerRadius = 14.dp,
                            onClick = { activeLang = option },
                            modifier = Modifier.weight(1f),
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

        // Study Phase
        item(key = "study_phase") {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Study Phase",
                    style = MaterialTheme.typography.labelMedium.copy(color = KenjiColors.Secondary),
                )
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    StudyPhase.entries.forEach { phase ->
                        val selected = studyPhase == phase
                        LiquidCard(
                            cornerRadius = 16.dp,
                            isHighlighted = selected,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            onClick = { studyPhase = phase },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    text = phase.label,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = KenjiColors.Primary,
                                        fontWeight = FontWeight.SemiBold,
                                    ),
                                )
                                Text(
                                    text = phase.description,
                                    style = MaterialTheme.typography.labelSmall.copy(
                                        color = if (selected) KenjiColors.Secondary else KenjiColors.Muted,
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
            LiquidButton(
                onClick = {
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
                style = LiquidButtonStyle.PRIMARY,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Save Settings")
            }
        }

        // Sync, Export, Check Updates
        item(key = "actions") {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                LiquidButton(
                    onClick = onSyncNow,
                    enabled = !isSyncing,
                    style = LiquidButtonStyle.SECONDARY,
                    modifier = Modifier.fillMaxWidth(),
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

                LiquidButton(
                    onClick = onExportClick,
                    style = LiquidButtonStyle.SECONDARY,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text("Export life_log.jsonl")
                }

                LiquidButton(
                    onClick = onCheckUpdates,
                    enabled = !isCheckingUpdate,
                    style = LiquidButtonStyle.SECONDARY,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(if (isCheckingUpdate) "Checking for Updates..." else "Check for Updates")
                }
            }
        }

        // Backend Status + Collapsed Advanced Override
        item(key = "backend_status") {
            LiquidCard(
                cornerRadius = 20.dp,
                contentPadding = PaddingValues(14.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        LiquidChip(
                            selected = showAdvancedOverride,
                            minHeight = 40.dp,
                            cornerRadius = 10.dp,
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                            onClick = { showAdvancedOverride = !showAdvancedOverride },
                        ) {
                            Text(
                                text = "Override",
                                fontSize = 11.sp,
                            )
                            Icon(
                                imageVector = if (showAdvancedOverride) Lucide.ChevronUp else Lucide.ChevronDown,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                            )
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
