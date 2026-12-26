package com.kenji.app.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Trash2
import com.kenji.app.domain.ErrorEntry
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private enum class ErrorSubTab(val label: String) {
    MISTAKES("Study Mistakes"),
    APP_LOGS("App / Sync Logs"),
}

private val STUDY_CATEGORIES = listOf("KO", "JA", "MATH", "CHEM", "PHYS", "CS", "TECH")
private val IST_FORMATTER = DateTimeFormatter.ofPattern("MMM d, HH:mm").withZone(ZoneId.of("Asia/Kolkata"))

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ErrorLoggerScreen(
    studyMistakes: List<ErrorEntry>,
    appErrors: List<ErrorEntry>,
    onAddMistake: (category: String, title: String, detail: String, fixRule: String) -> Unit,
    onDeleteMistake: (String) -> Unit,
    onClearAppErrors: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    var subTab by remember { mutableStateOf(ErrorSubTab.MISTAKES) }
    var selectedCategory by remember { mutableStateOf("KO") }
    var title by remember { mutableStateOf("") }
    var detail by remember { mutableStateOf("") }
    var fixRule by remember { mutableStateOf("") }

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
        item(key = "errors_header") {
            Text(
                text = "Errors & Mistakes",
                style = MaterialTheme.typography.titleLarge.copy(color = KenjiColors.Primary),
            )
        }

        // Sub-tab switcher
        item(key = "subtab_switcher") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ErrorSubTab.entries.forEach { tab ->
                    val selected = subTab == tab
                    val count = if (tab == ErrorSubTab.MISTAKES) studyMistakes.size else appErrors.size
                    Surface(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            subTab = tab
                        },
                        color = if (selected) KenjiColors.Primary else KenjiColors.Surface,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, if (selected) KenjiColors.Primary else KenjiColors.Border),
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 48.dp),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.Center,
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 8.dp),
                        ) {
                            Text(
                                text = "${tab.label} ($count)",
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

        if (subTab == ErrorSubTab.MISTAKES) {
            item(key = "add_mistake_form") {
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
                        Text(
                            text = "Log Study Mistake",
                            style = MaterialTheme.typography.titleMedium.copy(color = KenjiColors.Primary),
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            STUDY_CATEGORIES.forEach { cat ->
                                val selected = selectedCategory == cat
                                Surface(
                                    onClick = {
                                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        selectedCategory = cat
                                    },
                                    color = if (selected) KenjiColors.Primary else KenjiColors.Pressed,
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.dp, KenjiColors.Border),
                                    modifier = Modifier.heightIn(min = 48.dp),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        Text(
                                            text = cat,
                                            style = TabularMono.copy(
                                                fontSize = 12.sp,
                                                color = if (selected) KenjiColors.Canvas else KenjiColors.Secondary,
                                            ),
                                        )
                                    }
                                }
                            }
                        }

                        OutlinedTextField(
                            value = title,
                            onValueChange = { title = it },
                            label = { Text("Mistake / Concept", color = KenjiColors.Secondary) },
                            singleLine = true,
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        OutlinedTextField(
                            value = detail,
                            onValueChange = { detail = it },
                            label = { Text("What went wrong (optional)", color = KenjiColors.Secondary) },
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        OutlinedTextField(
                            value = fixRule,
                            onValueChange = { fixRule = it },
                            label = { Text("Fix / Rule to remember", color = KenjiColors.Secondary) },
                            colors = fieldColors,
                            modifier = Modifier.fillMaxWidth(),
                        )

                        Button(
                            onClick = {
                                if (title.isNotBlank()) {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    onAddMistake(selectedCategory, title, detail, fixRule)
                                    title = ""
                                    detail = ""
                                    fixRule = ""
                                }
                            },
                            enabled = title.isNotBlank(),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = KenjiColors.Primary,
                                contentColor = KenjiColors.Canvas,
                            ),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(min = 48.dp),
                        ) {
                            Text("Save Mistake")
                        }
                    }
                }
            }

            if (studyMistakes.isEmpty()) {
                item(key = "no_mistakes") {
                    Text(
                        text = "No study mistakes logged yet.",
                        style = MaterialTheme.typography.bodyMedium.copy(color = KenjiColors.Muted),
                        modifier = Modifier.padding(vertical = 8.dp),
                    )
                }
            } else {
                items(
                    items = studyMistakes,
                    key = { it.id },
                ) { entry ->
                    MistakeCard(
                        entry = entry,
                        onDelete = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onDeleteMistake(entry.id)
                        },
                    )
                }
            }
        } else {
            if (appErrors.isNotEmpty()) {
                item(key = "clear_app_logs") {
                    OutlinedButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onClearAppErrors()
                        },
                        border = BorderStroke(1.dp, KenjiColors.Border),
                        colors = ButtonDefaults.outlinedButtonColors(contentColor = KenjiColors.Secondary),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(min = 48.dp),
                    ) {
                        Text("Clear App / Sync Logs")
                    }
                }
            }

            if (appErrors.isEmpty()) {
                item(key = "no_app_errors") {
                    Surface(
                        color = KenjiColors.Surface,
                        shape = RoundedCornerShape(16.dp),
                        border = BorderStroke(1.dp, KenjiColors.Border),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = "No sync, HTTP, or update errors recorded.",
                            style = MaterialTheme.typography.bodyMedium.copy(color = KenjiColors.Muted),
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
            } else {
                items(
                    items = appErrors,
                    key = { it.id },
                ) { entry ->
                    AppErrorCard(entry = entry)
                }
            }
        }

        item(key = "errors_spacer") {
            Spacer(Modifier.height(12.dp))
        }
    }
}

@Composable
private fun MistakeCard(
    entry: ErrorEntry,
    onDelete: () -> Unit,
) {
    Surface(
        color = KenjiColors.Surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, KenjiColors.Border),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f),
                ) {
                    Surface(
                        color = KenjiColors.Pressed,
                        shape = RoundedCornerShape(6.dp),
                        border = BorderStroke(1.dp, KenjiColors.Border),
                    ) {
                        Text(
                            text = entry.category,
                            style = TabularMono.copy(fontSize = 11.sp, color = KenjiColors.Primary),
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                        )
                    }
                    Text(
                        text = entry.title,
                        style = MaterialTheme.typography.titleMedium.copy(color = KenjiColors.Primary),
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        imageVector = Lucide.Trash2,
                        contentDescription = "Delete mistake",
                        tint = KenjiColors.Danger,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            if (entry.detail.isNotBlank()) {
                Text(
                    text = entry.detail,
                    style = MaterialTheme.typography.bodyMedium.copy(color = KenjiColors.Secondary),
                )
            }
            if (entry.fixRule.isNotBlank()) {
                Text(
                    text = "Fix: ${entry.fixRule}",
                    style = MaterialTheme.typography.labelMedium.copy(color = KenjiColors.Primary),
                )
            }
            Text(
                text = IST_FORMATTER.format(Instant.ofEpochMilli(entry.createdAt)),
                style = TabularMono.copy(fontSize = 11.sp, color = KenjiColors.Muted),
            )
        }
    }
}

@Composable
private fun AppErrorCard(entry: ErrorEntry) {
    Surface(
        color = KenjiColors.Surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, KenjiColors.Danger.copy(alpha = 0.45f)),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = "${entry.category} · ${entry.title}",
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = KenjiColors.Danger,
                        fontWeight = FontWeight.SemiBold,
                    ),
                )
                Text(
                    text = IST_FORMATTER.format(Instant.ofEpochMilli(entry.createdAt)),
                    style = TabularMono.copy(fontSize = 11.sp, color = KenjiColors.Muted),
                )
            }
            if (entry.detail.isNotBlank()) {
                Text(
                    text = entry.detail,
                    style = TabularMono.copy(fontSize = 12.sp, color = KenjiColors.Secondary),
                )
            }
        }
    }
}
