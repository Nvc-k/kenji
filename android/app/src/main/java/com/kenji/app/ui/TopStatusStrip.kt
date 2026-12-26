package com.kenji.app.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.Flame
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.RefreshCw
import com.composables.icons.lucide.Settings
import com.composables.icons.lucide.Share2
import com.composables.icons.lucide.TriangleAlert
import com.kenji.app.domain.ActiveLang
import com.kenji.app.domain.DailySummary
import com.kenji.app.domain.LanguageHours
import java.util.Locale

@Composable
fun TopStatusStrip(
    streak: Int,
    languageHours: LanguageHours,
    activeLang: ActiveLang,
    summary: DailySummary,
    pendingSyncCount: Int,
    isSyncing: Boolean,
    onSyncClick: () -> Unit,
    onExportClick: () -> Unit,
    onSettingsClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Surface(
            color = KenjiColors.Surface,
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, KenjiColors.Border),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = Lucide.Flame,
                            contentDescription = "Streak",
                            tint = if (streak > 0) KenjiColors.Primary else KenjiColors.Muted,
                            modifier = Modifier.size(16.dp),
                        )
                        Spacer(Modifier.width(4.dp))
                        Text(
                            text = "${streak}d",
                            style = TabularMono.copy(
                                fontSize = 14.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = KenjiColors.Primary,
                            ),
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        if (activeLang == ActiveLang.KO || activeLang == ActiveLang.BOTH) {
                            Text(
                                text = String.format(Locale.US, "KO %.1fh/300", languageHours.koHours),
                                style = TabularMono.copy(
                                    fontSize = 12.sp,
                                    color = KenjiColors.Secondary,
                                ),
                            )
                        }
                        if (activeLang == ActiveLang.JA || activeLang == ActiveLang.BOTH) {
                            Text(
                                text = String.format(Locale.US, "JA %.1fh/700", languageHours.jaHours),
                                style = TabularMono.copy(
                                    fontSize = 12.sp,
                                    color = KenjiColors.Secondary,
                                ),
                            )
                        }
                    }
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(contentAlignment = Alignment.TopEnd) {
                        IconButton(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSyncClick()
                            },
                            enabled = !isSyncing,
                            modifier = Modifier.size(48.dp),
                        ) {
                            if (isSyncing) {
                                CircularProgressIndicator(
                                    modifier = Modifier.size(18.dp),
                                    strokeWidth = 2.dp,
                                    color = KenjiColors.Primary,
                                )
                            } else {
                                Icon(
                                    imageVector = Lucide.RefreshCw,
                                    contentDescription = "Sync",
                                    tint = if (pendingSyncCount > 0) KenjiColors.Primary else KenjiColors.Secondary,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                        if (pendingSyncCount > 0 && !isSyncing) {
                            Box(
                                modifier = Modifier
                                    .padding(top = 8.dp, end = 8.dp)
                                    .size(8.dp)
                                    .background(KenjiColors.Danger, RoundedCornerShape(4.dp)),
                            )
                        }
                    }

                    IconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onExportClick()
                        },
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            imageVector = Lucide.Share2,
                            contentDescription = "Export JSONL",
                            tint = KenjiColors.Secondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }

                    IconButton(
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onSettingsClick()
                        },
                        modifier = Modifier.size(48.dp),
                    ) {
                        Icon(
                            imageVector = Lucide.Settings,
                            contentDescription = "Settings",
                            tint = KenjiColors.Secondary,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }

        AnimatedVisibility(
            visible = summary.ankiOver22m,
            enter = expandVertically(KenjiMotion.expressiveSpring) + fadeIn(),
            exit = shrinkVertically(KenjiMotion.expressiveSpring) + fadeOut(),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(KenjiColors.Danger.copy(alpha = 0.16f), RoundedCornerShape(12.dp))
                    .border(1.dp, KenjiColors.Danger.copy(alpha = 0.6f), RoundedCornerShape(12.dp))
                    .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Lucide.TriangleAlert,
                    contentDescription = null,
                    tint = KenjiColors.Danger,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = "Anki ${summary.ankiTotalMin}m (>22m) — Set New Cards to 0 until <15m/day",
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = KenjiColors.Danger,
                        fontWeight = FontWeight.SemiBold,
                    ),
                )
            }
        }
    }
}
