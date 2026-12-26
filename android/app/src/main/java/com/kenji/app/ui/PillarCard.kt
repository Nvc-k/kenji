package com.kenji.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Minus
import com.composables.icons.lucide.Plus
import com.composables.icons.lucide.X
import com.kenji.app.domain.ActiveLang
import com.kenji.app.domain.CbseSubject
import com.kenji.app.domain.ItemStatus
import com.kenji.app.domain.LangCode
import com.kenji.app.domain.LogItem
import com.kenji.app.domain.Pillar
import com.kenji.app.domain.SchedulePresets
import com.kenji.app.domain.SkipReason

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun PillarCard(
    item: LogItem,
    activeLang: ActiveLang,
    onUpdate: (LogItem) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    val borderColor = when (item.status) {
        ItemStatus.DONE -> KenjiColors.Primary.copy(alpha = 0.45f)
        ItemStatus.PARTIAL -> KenjiColors.Secondary.copy(alpha = 0.45f)
        ItemStatus.MISSED -> KenjiColors.Danger.copy(alpha = 0.55f)
        else -> KenjiColors.Border
    }

    Surface(
        color = KenjiColors.Surface,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, borderColor),
        modifier = modifier
            .fillMaxWidth()
            .animateContentSize(animationSpec = KenjiMotion.expressiveSpring),
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            // Title + actual/target minutes
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = SchedulePresets.labelForItemKey(item.itemKey),
                        style = MaterialTheme.typography.titleMedium.copy(
                            color = if (item.status == ItemStatus.NA) KenjiColors.Muted else KenjiColors.Primary,
                        ),
                    )
                    Text(
                        text = "${item.actualMin}m / ${item.targetMin}m · ${item.status.name.lowercase()}",
                        style = TabularMono.copy(
                            fontSize = 12.sp,
                            color = when (item.status) {
                                ItemStatus.DONE -> KenjiColors.Primary
                                ItemStatus.PARTIAL -> KenjiColors.Secondary
                                ItemStatus.MISSED -> KenjiColors.Danger
                                else -> KenjiColors.Muted
                            },
                        ),
                    )
                }

                // Language toggle when activeLang == BOTH
                if (item.pillar == Pillar.LANG && activeLang == ActiveLang.BOTH) {
                    val currentLang = item.lang ?: LangCode.KO
                    Surface(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            val next = if (currentLang == LangCode.KO) LangCode.JA else LangCode.KO
                            onUpdate(item.copy(lang = next))
                        },
                        color = KenjiColors.Pressed,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, KenjiColors.Border),
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = currentLang.name,
                                style = TabularMono.copy(
                                    color = KenjiColors.Primary,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                            )
                        }
                    }
                }
            }

            // 1-tap Done / Partial / Missed + -5m/+5m stepper
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                StatusActionChip(
                    selected = item.status == ItemStatus.DONE,
                    accent = KenjiColors.Primary,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        val nextStatus = if (item.status == ItemStatus.DONE) ItemStatus.PENDING else ItemStatus.DONE
                        val nextMin = if (nextStatus == ItemStatus.DONE && item.actualMin == 0) item.targetMin else if (nextStatus == ItemStatus.PENDING) 0 else item.actualMin
                        onUpdate(item.copy(status = nextStatus, actualMin = nextMin, skipReason = null))
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Lucide.Check, contentDescription = "Done", modifier = Modifier.size(16.dp))
                }

                StatusActionChip(
                    selected = item.status == ItemStatus.PARTIAL,
                    accent = KenjiColors.Secondary,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val nextStatus = if (item.status == ItemStatus.PARTIAL) ItemStatus.PENDING else ItemStatus.PARTIAL
                        val nextMin = if (nextStatus == ItemStatus.PARTIAL && item.actualMin == 0) (item.targetMin / 2).coerceAtLeast(5) else if (nextStatus == ItemStatus.PENDING) 0 else item.actualMin
                        onUpdate(item.copy(status = nextStatus, actualMin = nextMin))
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Lucide.Minus, contentDescription = "Partial", modifier = Modifier.size(16.dp))
                }

                StatusActionChip(
                    selected = item.status == ItemStatus.MISSED,
                    accent = KenjiColors.Danger,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val nextStatus = if (item.status == ItemStatus.MISSED) ItemStatus.PENDING else ItemStatus.MISSED
                        onUpdate(item.copy(status = nextStatus, actualMin = 0))
                    },
                    modifier = Modifier.weight(1f),
                ) {
                    Icon(Lucide.X, contentDescription = "Missed", modifier = Modifier.size(16.dp))
                }

                StepperButton(
                    label = "-5m",
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val nextMin = (item.actualMin - 5).coerceAtLeast(0)
                        val nextStatus = if (nextMin == 0 && item.status == ItemStatus.DONE) ItemStatus.PENDING else item.status
                        onUpdate(item.copy(actualMin = nextMin, status = nextStatus))
                    },
                )
                StepperButton(
                    label = "+5m",
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        val nextMin = item.actualMin + 5
                        val nextStatus = if (item.status == ItemStatus.PENDING) {
                            if (nextMin >= item.targetMin) ItemStatus.DONE else ItemStatus.PARTIAL
                        } else {
                            item.status
                        }
                        onUpdate(item.copy(actualMin = nextMin, status = nextStatus))
                    },
                )
            }

            // Anki new_cards stepper
            if (SchedulePresets.isAnkiItem(item.itemKey)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "New cards: ${item.newCards ?: 0}",
                        style = TabularMono.copy(fontSize = 12.sp, color = KenjiColors.Secondary),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StepperButton(
                            label = "-5",
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onUpdate(item.copy(newCards = ((item.newCards ?: 0) - 5).coerceAtLeast(0)))
                            },
                        )
                        StepperButton(
                            label = "+5",
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onUpdate(item.copy(newCards = (item.newCards ?: 0) + 5))
                            },
                        )
                    }
                }
            }

            // CBSE subject + problems
            if (item.pillar == Pillar.CBSE) {
                Text(
                    text = "Priority: Math-first (P1) · Chem (P2)",
                    style = MaterialTheme.typography.labelSmall.copy(color = KenjiColors.Secondary),
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    CbseSubject.entries.forEach { subj ->
                        val selected = item.subject == subj
                        val isPriority = subj == CbseSubject.MATH || subj == CbseSubject.CHEM
                        val chipLabel = when (subj) {
                            CbseSubject.MATH -> "math ★"
                            CbseSubject.CHEM -> "chem ★"
                            else -> subj.name.lowercase()
                        }
                        Surface(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onUpdate(item.copy(subject = subj))
                            },
                            color = if (selected) KenjiColors.Primary else KenjiColors.Pressed,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(
                                width = 1.dp,
                                color = if (isPriority && !selected) KenjiColors.Secondary.copy(alpha = 0.5f) else KenjiColors.Border,
                            ),
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = chipLabel,
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = if (selected) KenjiColors.Canvas else if (isPriority) KenjiColors.Primary else KenjiColors.Secondary,
                                        fontWeight = if (isPriority || selected) FontWeight.SemiBold else FontWeight.Medium,
                                    ),
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = "Problems solved: ${item.problems ?: 0}",
                        style = TabularMono.copy(fontSize = 12.sp, color = KenjiColors.Secondary),
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        StepperButton(
                            label = "-1",
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onUpdate(item.copy(problems = ((item.problems ?: 0) - 1).coerceAtLeast(0)))
                            },
                        )
                        StepperButton(
                            label = "+5",
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onUpdate(item.copy(problems = (item.problems ?: 0) + 5))
                            },
                        )
                    }
                }
            }

            // Tech project + git_commit
            if (item.pillar == Pillar.TECH) {
                val focusManager = LocalFocusManager.current
                var projectDraft by remember(item.itemKey, item.project) {
                    mutableStateOf(item.project ?: "")
                }
                LaunchedEffect(projectDraft) {
                    if (projectDraft != (item.project ?: "")) {
                        delay(600)
                        onUpdate(item.copy(project = projectDraft))
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    OutlinedTextField(
                        value = projectDraft,
                        onValueChange = { projectDraft = it },
                        placeholder = { Text("Project tag", color = KenjiColors.Muted) },
                        singleLine = true,
                        keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                        keyboardActions = KeyboardActions(
                            onDone = {
                                focusManager.clearFocus()
                                if (projectDraft != (item.project ?: "")) {
                                    onUpdate(item.copy(project = projectDraft))
                                }
                            },
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = KenjiColors.Primary,
                            unfocusedBorderColor = KenjiColors.Border,
                            focusedTextColor = KenjiColors.Primary,
                            unfocusedTextColor = KenjiColors.Primary,
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .onFocusChanged { focusState ->
                                if (!focusState.isFocused && projectDraft != (item.project ?: "")) {
                                    onUpdate(item.copy(project = projectDraft))
                                }
                            },
                    )
                    val committed = item.gitCommit == true
                    Surface(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onUpdate(item.copy(gitCommit = !committed))
                        },
                        color = if (committed) KenjiColors.Primary else KenjiColors.Pressed,
                        shape = RoundedCornerShape(10.dp),
                        border = BorderStroke(1.dp, KenjiColors.Border),
                        modifier = Modifier.heightIn(min = 48.dp),
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            Icon(
                                imageVector = if (committed) Lucide.Check else Lucide.Plus,
                                contentDescription = null,
                                tint = if (committed) KenjiColors.Canvas else KenjiColors.Secondary,
                                modifier = Modifier.size(14.dp),
                            )
                            Text(
                                text = "git",
                                style = TabularMono.copy(
                                    color = if (committed) KenjiColors.Canvas else KenjiColors.Secondary,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                            )
                        }
                    }
                }
            }

            // 1-tap skip_reason drawer when Missed or Partial
            AnimatedVisibility(
                visible = item.status == ItemStatus.MISSED || item.status == ItemStatus.PARTIAL,
                enter = expandVertically(KenjiMotion.expressiveSpring) + fadeIn(),
                exit = shrinkVertically(KenjiMotion.expressiveSpring) + fadeOut(),
            ) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    SkipReason.entries.forEach { reason ->
                        val selected = item.skipReason == reason
                        Surface(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onUpdate(item.copy(skipReason = if (selected) null else reason))
                            },
                            color = if (selected) KenjiColors.Danger else KenjiColors.Pressed,
                            shape = RoundedCornerShape(8.dp),
                            border = BorderStroke(1.dp, if (selected) KenjiColors.Danger else KenjiColors.Border),
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    text = reason.name.lowercase().replace('_', ' '),
                                    style = MaterialTheme.typography.labelMedium.copy(
                                        color = if (selected) KenjiColors.Canvas else KenjiColors.Secondary,
                                    ),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatusActionChip(
    selected: Boolean,
    accent: androidx.compose.ui.graphics.Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Surface(
        onClick = onClick,
        color = if (selected) accent else KenjiColors.Pressed,
        contentColor = if (selected) KenjiColors.Canvas else KenjiColors.Secondary,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, if (selected) accent else KenjiColors.Border),
        modifier = modifier.heightIn(min = 48.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            content()
        }
    }
}

@Composable
private fun StepperButton(
    label: String,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        color = KenjiColors.Pressed,
        shape = RoundedCornerShape(10.dp),
        border = BorderStroke(1.dp, KenjiColors.Border),
        modifier = Modifier.heightIn(min = 48.dp),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = label,
                style = TabularMono.copy(
                    fontSize = 12.sp,
                    color = KenjiColors.Primary,
                    fontWeight = FontWeight.Medium,
                ),
            )
        }
    }
}
