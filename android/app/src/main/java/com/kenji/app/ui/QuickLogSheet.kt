package com.kenji.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.Clock
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Plus
import com.kenji.app.domain.ActiveLang
import com.kenji.app.domain.CbseSubject
import com.kenji.app.domain.ItemStatus
import com.kenji.app.domain.LangCode
import com.kenji.app.domain.LogItem
import com.kenji.app.domain.Pillar
import com.kenji.app.domain.SchedulePresets
import com.kenji.app.domain.SkipReason
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun QuickLogSheet(
    item: LogItem,
    activeLang: ActiveLang,
    onSave: (LogItem) -> Unit,
    onDismiss: () -> Unit,
) {
    val isAnki = SchedulePresets.isAnkiItem(item.itemKey)
    val isPending = item.status == ItemStatus.PENDING
    val defaultLang = item.lang ?: if (activeLang == ActiveLang.JA) LangCode.JA else LangCode.KO

    val initialMinutes = when {
        !isPending -> item.actualMin
        item.itemKey == "lang_morning_anki" -> 12
        item.itemKey == "lang_presleep_anki" -> 10
        else -> item.targetMin
    }
    val initialNewCards = when {
        !isPending -> item.newCards ?: 0
        item.itemKey == "lang_morning_anki" -> 15
        item.itemKey == "lang_presleep_anki" -> 0
        else -> 0
    }
    val initialDeck = item.deck ?: SchedulePresets.defaultAnkiDeck(activeLang)
    val capturedTime = remember(item.itemKey, item.loggedAt) {
        item.loggedAt?.takeIf { it.isNotBlank() } ?: SchedulePresets.getIstTimeNow()
    }

    var status by remember(item) {
        mutableStateOf(if (isPending) ItemStatus.DONE else item.status)
    }
    var durationText by remember(item) { mutableStateOf(initialMinutes.toString()) }
    var newCardsText by remember(item) { mutableStateOf(initialNewCards.toString()) }
    var reviewedText by remember(item) { mutableStateOf(item.reviewed?.toString() ?: "") }
    var correctText by remember(item) { mutableStateOf(item.correct?.toString() ?: "") }
    var selectedDeck by remember(item) { mutableStateOf(initialDeck) }
    var selectedLang by remember(item) { mutableStateOf(defaultLang) }
    var selectedSubject by remember(item) { mutableStateOf(item.subject ?: CbseSubject.MATH) }
    var problemsText by remember(item) { mutableStateOf((item.problems ?: 0).toString()) }
    var projectText by remember(item) { mutableStateOf(item.project ?: "") }
    var gitCommit by remember(item) { mutableStateOf(item.gitCommit == true) }
    var skipReason by remember(item) { mutableStateOf(item.skipReason) }

    val fieldColors = OutlinedTextFieldDefaults.colors(
        focusedBorderColor = KenjiColors.Primary,
        unfocusedBorderColor = KenjiColors.Border,
        focusedTextColor = KenjiColors.Primary,
        unfocusedTextColor = KenjiColors.Primary,
    )

    val deckOptions = SchedulePresets.ankiDecksFor(activeLang)
    val reviewedInt = reviewedText.toIntOrNull()
    val correctInt = correctText.toIntOrNull()
    val retentionPct = if (reviewedInt != null && reviewedInt > 0 && correctInt != null) {
        ((correctInt.toFloat() / reviewedInt.toFloat()) * 100f).roundToInt().coerceIn(0, 100)
    } else {
        null
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        containerColor = KenjiColors.SurfaceBottom,
        contentColor = KenjiColors.Primary,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .imePadding()
                .padding(horizontal = 16.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            // Header + IST timestamp
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = SchedulePresets.labelForItemKey(item.itemKey),
                        style = MaterialTheme.typography.titleLarge.copy(color = KenjiColors.Primary),
                    )
                    Text(
                        text = "Target ${item.targetMin}m",
                        style = TabularMono.copy(fontSize = 12.sp, color = KenjiColors.Secondary),
                    )
                }
                LiquidCard(
                    cornerRadius = 12.dp,
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                    ) {
                        Icon(
                            imageVector = Lucide.Clock,
                            contentDescription = null,
                            tint = KenjiColors.Secondary,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = "$capturedTime IST",
                            style = TabularMono.copy(fontSize = 11.sp, color = KenjiColors.Primary),
                        )
                    }
                }
            }

            // Status pills
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Status",
                    style = MaterialTheme.typography.labelMedium.copy(color = KenjiColors.Secondary),
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    listOf(
                        ItemStatus.DONE to "Done",
                        ItemStatus.PARTIAL to "Partial",
                        ItemStatus.MISSED to "Missed",
                    ).forEach { (option, label) ->
                        LiquidChip(
                            selected = status == option,
                            isAlert = option == ItemStatus.MISSED,
                            minHeight = 48.dp,
                            onClick = {
                                status = option
                                if (option == ItemStatus.MISSED) {
                                    durationText = "0"
                                } else if (durationText == "0" || durationText.isBlank()) {
                                    durationText = if (option == ItemStatus.PARTIAL) {
                                        (item.targetMin / 2).coerceAtLeast(5).toString()
                                    } else {
                                        initialMinutes.coerceAtLeast(1).toString()
                                    }
                                }
                            },
                            modifier = Modifier.weight(1f),
                        ) {
                            Text(label)
                        }
                    }
                }
            }

            // Anki-specific fields
            if (isAnki) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Deck",
                        style = MaterialTheme.typography.labelMedium.copy(color = KenjiColors.Secondary),
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        deckOptions.forEach { deck ->
                            LiquidChip(
                                selected = selectedDeck == deck,
                                minHeight = 40.dp,
                                onClick = {
                                    selectedDeck = deck
                                    if (deck.startsWith("Japanese")) {
                                        selectedLang = LangCode.JA
                                    } else if (deck.startsWith("Korean")) {
                                        selectedLang = LangCode.KO
                                    }
                                },
                            ) {
                                Text(deck, fontSize = 12.sp)
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = durationText,
                        onValueChange = { durationText = it.filter(Char::isDigit) },
                        label = { Text("Duration (min)", color = KenjiColors.Secondary) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                        colors = fieldColors,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = newCardsText,
                        onValueChange = { newCardsText = it.filter(Char::isDigit) },
                        label = { Text("New Cards", color = KenjiColors.Secondary) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                        colors = fieldColors,
                        modifier = Modifier.weight(1f),
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = reviewedText,
                        onValueChange = { reviewedText = it.filter(Char::isDigit) },
                        label = { Text("Reviewed", color = KenjiColors.Secondary) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                        colors = fieldColors,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = correctText,
                        onValueChange = { correctText = it.filter(Char::isDigit) },
                        label = { Text("Correct", color = KenjiColors.Secondary) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                        colors = fieldColors,
                        modifier = Modifier.weight(1f),
                    )
                }

                if (retentionPct != null) {
                    LiquidCard(
                        cornerRadius = 12.dp,
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = "Retention",
                                style = MaterialTheme.typography.labelMedium.copy(color = KenjiColors.Secondary),
                            )
                            Text(
                                text = "$retentionPct% ($correctInt / $reviewedInt)",
                                style = TabularMono.copy(
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.SemiBold,
                                    color = if (retentionPct < 80) KenjiColors.Danger else KenjiColors.Primary,
                                ),
                            )
                        }
                    }
                }
            }

            // CBSE Study fields
            if (item.pillar == Pillar.CBSE) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Subject · Math (P1) & Chem (P2) first",
                        style = MaterialTheme.typography.labelMedium.copy(color = KenjiColors.Secondary),
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        CbseSubject.entries.forEach { subj ->
                            val isPriority = subj == CbseSubject.MATH || subj == CbseSubject.CHEM
                            val label = when (subj) {
                                CbseSubject.MATH -> "MATH ★"
                                CbseSubject.CHEM -> "CHEM ★"
                                else -> subj.name
                            }
                            LiquidChip(
                                selected = selectedSubject == subj,
                                isEmphasized = isPriority,
                                minHeight = 42.dp,
                                onClick = { selectedSubject = subj },
                            ) {
                                Text(label)
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    OutlinedTextField(
                        value = durationText,
                        onValueChange = { durationText = it.filter(Char::isDigit) },
                        label = { Text("Duration (min)", color = KenjiColors.Secondary) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                        colors = fieldColors,
                        modifier = Modifier.weight(1f),
                    )
                    OutlinedTextField(
                        value = problemsText,
                        onValueChange = { problemsText = it.filter(Char::isDigit) },
                        label = { Text("Problems", color = KenjiColors.Secondary) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                        colors = fieldColors,
                        modifier = Modifier.weight(1f),
                    )
                }
            }

            // Tech / Portfolio fields
            if (item.pillar == Pillar.TECH) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = durationText,
                        onValueChange = { durationText = it.filter(Char::isDigit) },
                        label = { Text("Duration (min)", color = KenjiColors.Secondary) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Next),
                        colors = fieldColors,
                        modifier = Modifier.weight(0.42f),
                    )
                    OutlinedTextField(
                        value = projectText,
                        onValueChange = { projectText = it },
                        label = { Text("Project", color = KenjiColors.Secondary) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        colors = fieldColors,
                        modifier = Modifier.weight(0.58f),
                    )
                }

                LiquidChip(
                    selected = gitCommit,
                    minHeight = 48.dp,
                    onClick = { gitCommit = !gitCommit },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Icon(
                        imageVector = if (gitCommit) Lucide.Check else Lucide.Plus,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(if (gitCommit) "Git Commit: Yes" else "Git Commit: No")
                }
            }

            // Audio / Reading / Evening CI / Weekend non-Anki language blocks
            if (item.pillar == Pillar.LANG && !isAnki) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = durationText,
                        onValueChange = { durationText = it.filter(Char::isDigit) },
                        label = { Text("Duration (min)", color = KenjiColors.Secondary) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number, imeAction = ImeAction.Done),
                        colors = fieldColors,
                        modifier = Modifier.weight(1f),
                    )

                    Row(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        modifier = Modifier.padding(top = 6.dp),
                    ) {
                        LangCode.entries.forEach { code ->
                            LiquidChip(
                                selected = selectedLang == code,
                                minHeight = 48.dp,
                                onClick = { selectedLang = code },
                            ) {
                                Text(code.name)
                            }
                        }
                    }
                }
            }

            // Skip reason chips when Missed or Partial
            AnimatedVisibility(
                visible = status == ItemStatus.MISSED || status == ItemStatus.PARTIAL,
                enter = expandVertically(KenjiMotion.expressiveSpring) + fadeIn(),
                exit = shrinkVertically(KenjiMotion.expressiveSpring) + fadeOut(),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        text = "Skip / Partial Reason",
                        style = MaterialTheme.typography.labelMedium.copy(color = KenjiColors.Secondary),
                    )
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp),
                    ) {
                        SkipReason.entries.forEach { reason ->
                            val selected = skipReason == reason
                            LiquidChip(
                                selected = selected,
                                isAlert = true,
                                minHeight = 40.dp,
                                onClick = { skipReason = if (selected) null else reason },
                            ) {
                                Text(reason.name.lowercase().replace('_', ' '))
                            }
                        }
                    }
                }
            }

            // Save button
            LiquidButton(
                onClick = {
                    val actualMin = if (status == ItemStatus.MISSED) 0 else (durationText.toIntOrNull() ?: 0)
                    val updated = item.copy(
                        status = status,
                        actualMin = actualMin,
                        loggedAt = capturedTime,
                        skipReason = if (status == ItemStatus.DONE) null else skipReason,
                        lang = if (item.pillar == Pillar.LANG) selectedLang else item.lang,
                        newCards = if (isAnki) (newCardsText.toIntOrNull() ?: 0) else item.newCards,
                        deck = if (isAnki) selectedDeck else item.deck,
                        reviewed = if (isAnki) reviewedText.toIntOrNull() else item.reviewed,
                        correct = if (isAnki) correctText.toIntOrNull() else item.correct,
                        subject = if (item.pillar == Pillar.CBSE) selectedSubject else item.subject,
                        problems = if (item.pillar == Pillar.CBSE) (problemsText.toIntOrNull() ?: 0) else item.problems,
                        project = if (item.pillar == Pillar.TECH) projectText.trim() else item.project,
                        gitCommit = if (item.pillar == Pillar.TECH) gitCommit else item.gitCommit,
                    )
                    onSave(updated)
                },
                style = LiquidButtonStyle.PRIMARY,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text("Save")
            }
        }
    }
}
