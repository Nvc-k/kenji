package com.kenji.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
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
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Trash2
import com.kenji.app.domain.ActiveLang
import com.kenji.app.domain.ExtraEntry
import com.kenji.app.domain.LangCode
import com.kenji.app.domain.Pillar
import java.util.UUID

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ExtrasSheet(
    extras: List<ExtraEntry>,
    note: String,
    activeLang: ActiveLang,
    onAddExtra: (ExtraEntry) -> Unit,
    onDeleteExtra: (String) -> Unit,
    onSaveNote: (String?) -> Unit,
    onDismiss: () -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    var selectedPillar by remember { mutableStateOf(Pillar.LANG) }
    var selectedLang by remember {
        mutableStateOf(if (activeLang == ActiveLang.JA) LangCode.JA else LangCode.KO)
    }
    var label by remember { mutableStateOf("") }
    var minText by remember { mutableStateOf("20") }
    var noteDraft by remember(note) { mutableStateOf(note) }
    val focusManager = LocalFocusManager.current

    fun flushNote() {
        val normalized = noteDraft.trim().ifBlank { null }
        if (normalized != note.trim().ifBlank { null }) {
            onSaveNote(normalized)
        }
    }

    LaunchedEffect(noteDraft) {
        delay(600)
        flushNote()
    }

    ModalBottomSheet(
        onDismissRequest = {
            flushNote()
            onDismiss()
        },
        containerColor = KenjiColors.Surface,
        contentColor = KenjiColors.Primary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "Bonus & Note",
                style = MaterialTheme.typography.titleLarge.copy(color = KenjiColors.Primary),
            )

            // 1-line note
            OutlinedTextField(
                value = noteDraft,
                onValueChange = { noteDraft = it },
                label = { Text("1-line note / context", color = KenjiColors.Secondary) },
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(
                    onDone = {
                        focusManager.clearFocus()
                        flushNote()
                    },
                ),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = KenjiColors.Primary,
                    unfocusedBorderColor = KenjiColors.Border,
                    focusedTextColor = KenjiColors.Primary,
                    unfocusedTextColor = KenjiColors.Primary,
                ),
                modifier = Modifier.fillMaxWidth(),
            )

            Text(
                text = "Add Extra",
                style = MaterialTheme.typography.titleMedium.copy(color = KenjiColors.Primary),
            )

            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
                Pillar.entries.forEach { pillar ->
                    val selected = selectedPillar == pillar
                    Surface(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            selectedPillar = pillar
                        },
                        color = if (selected) KenjiColors.Primary else KenjiColors.Pressed,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, KenjiColors.Border),
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = pillar.name.lowercase(),
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = if (selected) KenjiColors.Canvas else KenjiColors.Secondary,
                                ),
                            )
                        }
                    }
                }
            }

            if (selectedPillar == Pillar.LANG) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    LangCode.entries.forEach { code ->
                        val selected = selectedLang == code
                        Surface(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                selectedLang = code
                            },
                            color = if (selected) KenjiColors.Primary else KenjiColors.Pressed,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, KenjiColors.Border),
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = code.name,
                                    style = TabularMono.copy(
                                        color = if (selected) KenjiColors.Canvas else KenjiColors.Secondary,
                                    ),
                                )
                            }
                        }
                    }
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                OutlinedTextField(
                    value = label,
                    onValueChange = { label = it },
                    placeholder = { Text("What did you do?", color = KenjiColors.Muted) },
                    singleLine = true,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = KenjiColors.Primary,
                        unfocusedBorderColor = KenjiColors.Border,
                        focusedTextColor = KenjiColors.Primary,
                        unfocusedTextColor = KenjiColors.Primary,
                    ),
                    modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                    value = minText,
                    onValueChange = { minText = it.filter { ch -> ch.isDigit() } },
                    placeholder = { Text("Min", color = KenjiColors.Muted) },
                    singleLine = true,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = KenjiColors.Primary,
                        unfocusedBorderColor = KenjiColors.Border,
                        focusedTextColor = KenjiColors.Primary,
                        unfocusedTextColor = KenjiColors.Primary,
                    ),
                    modifier = Modifier.weight(0.38f),
                )
            }

            Button(
                onClick = {
                    val mins = minText.toIntOrNull() ?: 0
                    if (label.isNotBlank() && mins > 0) {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onAddExtra(
                            ExtraEntry(
                                id = UUID.randomUUID().toString(),
                                pillar = selectedPillar,
                                label = label.trim(),
                                min = mins,
                                lang = if (selectedPillar == Pillar.LANG) selectedLang else null,
                            ),
                        )
                        label = ""
                    }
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
                Text("Add Extra")
            }

            val activeExtras = extras.filter { !it.isDeleted }
            if (activeExtras.isNotEmpty()) {
                Spacer(Modifier.height(4.dp))
                activeExtras.forEach { extra ->
                    Surface(
                        color = KenjiColors.Pressed,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, KenjiColors.Border),
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "${extra.pillar.name.lowercase()} · ${extra.label} (${extra.min}m)",
                                style = MaterialTheme.typography.bodyMedium.copy(color = KenjiColors.Primary),
                                modifier = Modifier.weight(1f),
                            )
                            IconButton(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onDeleteExtra(extra.id)
                                },
                                modifier = Modifier.size(48.dp),
                            ) {
                                Icon(
                                    imageVector = Lucide.Trash2,
                                    contentDescription = "Delete extra",
                                    tint = KenjiColors.Danger,
                                    modifier = Modifier.size(16.dp),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
