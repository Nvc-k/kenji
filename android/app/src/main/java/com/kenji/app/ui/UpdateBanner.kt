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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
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
import com.composables.icons.lucide.CircleArrowUp
import com.composables.icons.lucide.Lucide
import com.kenji.app.data.remote.AvailableUpdate

@Composable
fun UpdateBanner(
    update: AvailableUpdate?,
    isDownloading: Boolean,
    progress: Float,
    onUpdateClick: (AvailableUpdate) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current

    AnimatedVisibility(
        visible = update != null,
        enter = expandVertically(KenjiMotion.expressiveSpring) + fadeIn(),
        exit = shrinkVertically(KenjiMotion.expressiveSpring) + fadeOut(),
        modifier = modifier,
    ) {
        if (update != null) {
            Surface(
                color = KenjiColors.Pressed,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, KenjiColors.Border),
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Icon(
                                imageVector = Lucide.CircleArrowUp,
                                contentDescription = null,
                                tint = KenjiColors.Primary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "Update v${update.versionName} available",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    color = KenjiColors.Primary,
                                    fontWeight = FontWeight.SemiBold,
                                ),
                            )
                        }
                        Button(
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onUpdateClick(update)
                            },
                            enabled = !isDownloading,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = KenjiColors.Primary,
                                contentColor = KenjiColors.Canvas,
                            ),
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 0.dp),
                            modifier = Modifier.heightIn(min = 48.dp),
                        ) {
                            Text(if (isDownloading) "Downloading..." else "Update")
                        }
                    }

                    if (isDownloading) {
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth(),
                            color = KenjiColors.Primary,
                            trackColor = KenjiColors.Border,
                        )
                    }
                }
            }
        }
    }
}
