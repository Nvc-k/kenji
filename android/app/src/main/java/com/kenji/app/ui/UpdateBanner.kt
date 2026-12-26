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
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
    AnimatedVisibility(
        visible = update != null,
        enter = expandVertically(KenjiMotion.expressiveSpring) + fadeIn(),
        exit = shrinkVertically(KenjiMotion.expressiveSpring) + fadeOut(),
        modifier = modifier,
    ) {
        if (update != null) {
            LiquidCard(
                cornerRadius = 16.dp,
                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.weight(1f),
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
                        LiquidButton(
                            onClick = { onUpdateClick(update) },
                            enabled = !isDownloading,
                            style = LiquidButtonStyle.PRIMARY,
                            cornerRadius = 12.dp,
                            minHeight = 40.dp,
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                        ) {
                            Text(if (isDownloading) "Downloading..." else "Update")
                        }
                    }

                    if (isDownloading) {
                        LinearProgressIndicator(
                            progress = { progress },
                            modifier = Modifier.fillMaxWidth(),
                            color = KenjiColors.Primary,
                            trackColor = KenjiColors.PressedBottom,
                        )
                    }
                }
            }
        }
    }
}
