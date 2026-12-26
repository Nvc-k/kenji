package com.kenji.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.kenji.app.BuildConfig
import com.kenji.app.data.local.AppSettings
import com.kenji.app.domain.ActiveLang
import com.kenji.app.domain.ScheduleTier
import com.kenji.app.domain.StudyPhase

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsSheet(
    settings: AppSettings,
    onSave: (
        apiUrl: String,
        apiKey: String,
        tier: ScheduleTier,
        activeLang: ActiveLang,
        studyPhase: StudyPhase,
        koBaseline: Double,
        jaBaseline: Double,
    ) -> Unit,
    onExportClick: () -> Unit,
    onDismiss: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    var apiUrl by remember(settings) { mutableStateOf(settings.apiUrl) }
    var apiKey by remember(settings) { mutableStateOf(settings.apiKey) }
    var tier by remember(settings) { mutableStateOf(settings.scheduleTier) }
    var activeLang by remember(settings) { mutableStateOf(settings.activeLang) }
    var koBaseline by remember(settings) { mutableStateOf(settings.koBaselineHours.toString()) }
    var jaBaseline by remember(settings) { mutableStateOf(settings.jaBaselineHours.toString()) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = KenjiColors.Primary,
        unfocusedBorderColor = KenjiColors.Border,
        focusedTextColor = KenjiColors.Primary,
        unfocusedTextColor = KenjiColors.Primary,
    )

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = KenjiColors.Surface,
        contentColor = KenjiColors.Primary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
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

            OutlinedTextField(
                value = apiUrl,
                onValueChange = { apiUrl = it },
                label = { Text("Worker API URL", color = KenjiColors.Secondary) },
                placeholder = { Text("https://kenji-api.workers.dev", color = KenjiColors.Muted) },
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
                        color = if (selected) KenjiColors.Primary else KenjiColors.Pressed,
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
                                text = if (option == ScheduleTier.TIER_2_OPEN) "Tier 2 (Open)" else "Tier 1 (Job)",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = if (selected) KenjiColors.Canvas else KenjiColors.Secondary,
                                ),
                            )
                        }
                    }
                }
            }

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
                        color = if (selected) KenjiColors.Primary else KenjiColors.Pressed,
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
                                ),
                            )
                        }
                    }
                }
            }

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

            Button(
                onClick = {
                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                    onSave(
                        apiUrl,
                        apiKey,
                        tier,
                        activeLang,
                        settings.studyPhase,
                        koBaseline.toDoubleOrNull() ?: 0.0,
                        jaBaseline.toDoubleOrNull() ?: 0.0,
                    )
                    onDismiss()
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
        }
    }
}
