package com.kenji.app.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LifecycleEventEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.composables.icons.lucide.Bug
import com.composables.icons.lucide.History
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.NotebookPen
import com.composables.icons.lucide.Settings
import com.composables.icons.lucide.TrendingUp

@Composable
fun KenjiAppShell(
    viewModel: KenjiViewModel,
) {
    var showSplash by remember { mutableStateOf(true) }
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LifecycleEventEffect(Lifecycle.Event.ON_RESUME) {
        viewModel.refreshTodayIfNeeded()
    }

    LaunchedEffect(Unit) {
        viewModel.toastEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    Crossfade(
        targetState = showSplash,
        animationSpec = tween(durationMillis = 220),
        label = "splash_crossfade",
    ) { isSplash ->
        if (isSplash) {
            OpeningSplash(onFinished = { showSplash = false })
        } else {
            Scaffold(
                containerColor = KenjiColors.Canvas,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    KenjiBottomBar(
                        activeTab = state.activeTab,
                        onSelectTab = viewModel::selectTab,
                    )
                },
            ) { innerPadding ->
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    AnimatedContent(
                        targetState = state.activeTab,
                        transitionSpec = {
                            val dir = if (targetState.ordinal >= initialState.ordinal) 1 else -1
                            val slideSpring = spring<IntOffset>(
                                dampingRatio = 0.82f,
                                stiffness = 420f,
                            )
                            (slideInHorizontally(slideSpring) { it / 6 * dir } +
                                fadeIn(tween(180)) +
                                scaleIn(initialScale = 0.97f, animationSpec = tween(180))) togetherWith
                                (slideOutHorizontally(slideSpring) { -it / 6 * dir } +
                                    fadeOut(tween(140)) +
                                    scaleOut(targetScale = 0.97f, animationSpec = tween(140)))
                        },
                        label = "tab_content",
                    ) { tab ->
                        when (tab) {
                            KenjiTab.LOGGER -> TodayScreen(
                                state = state,
                                viewModel = viewModel,
                            )
                            KenjiTab.HISTORY -> HistoryScreen(
                                logs = state.allLogs,
                                selectedDateKey = state.selectedDateKey,
                                onSelectDate = viewModel::openDateInLogger,
                            )
                            KenjiTab.ERRORS -> ErrorLoggerScreen(
                                studyMistakes = state.studyMistakes,
                                appErrors = state.appErrors,
                                onAddMistake = viewModel::addStudyMistake,
                                onDeleteMistake = viewModel::deleteStudyMistake,
                                onClearAppErrors = viewModel::clearAppErrors,
                            )
                            KenjiTab.ANALYTICS -> AnalyticsScreen(
                                analytics = state.analytics,
                            )
                            KenjiTab.SETTINGS -> SettingsScreen(
                                settings = state.settings,
                                pendingSyncCount = state.pendingSyncCount,
                                isSyncing = state.isSyncing,
                                isCheckingUpdate = state.isCheckingUpdate,
                                onSave = viewModel::saveSettings,
                                onSyncNow = viewModel::syncNow,
                                onExportClick = viewModel::exportJsonl,
                                onCheckUpdates = viewModel::checkForUpdatesManual,
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun iconForTab(tab: KenjiTab): ImageVector = when (tab) {
    KenjiTab.LOGGER -> Lucide.NotebookPen
    KenjiTab.HISTORY -> Lucide.History
    KenjiTab.ERRORS -> Lucide.Bug
    KenjiTab.ANALYTICS -> Lucide.TrendingUp
    KenjiTab.SETTINGS -> Lucide.Settings
}

@Composable
private fun KenjiBottomBar(
    activeTab: KenjiTab,
    onSelectTab: (KenjiTab) -> Unit,
) {
    val haptics = LocalHapticFeedback.current
    val tabs = KenjiTab.entries
    val selectedIndex = tabs.indexOf(activeTab).coerceAtLeast(0)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(KenjiColors.SurfaceBottom)
            .navigationBarsPadding(),
    ) {
        HorizontalDivider(thickness = 1.dp, color = KenjiColors.SpecularTop)
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 6.dp),
        ) {
            val tabWidth = maxWidth / tabs.size
            val pillOffset by animateDpAsState(
                targetValue = tabWidth * selectedIndex,
                animationSpec = KenjiMotion.navPillSpring,
                label = "nav_pill_offset",
            )
            val pillShape = RoundedCornerShape(16.dp)

            // Liquid-tactile sliding active pill indicator
            Box(
                modifier = Modifier
                    .offset(x = pillOffset)
                    .width(tabWidth)
                    .height(50.dp)
                    .padding(horizontal = 2.dp)
                    .clip(pillShape)
                    .background(
                        brush = Brush.verticalGradient(
                            listOf(KenjiColors.PressedTop, KenjiColors.PressedBottom),
                        ),
                        shape = pillShape,
                    )
                    .border(
                        width = 1.dp,
                        brush = Brush.verticalGradient(
                            listOf(KenjiColors.SpecularTop, KenjiColors.SideEdge, KenjiColors.ShadowBottom),
                        ),
                        shape = pillShape,
                    ),
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                tabs.forEach { tab ->
                    val selected = activeTab == tab
                    val tint = if (selected) KenjiColors.Primary else KenjiColors.Muted
                    val interactionSource = remember { MutableInteractionSource() }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .heightIn(min = 50.dp)
                            .liquidPress(interactionSource = interactionSource)
                            .clip(pillShape)
                            .clickable(
                                interactionSource = interactionSource,
                                indication = ripple(color = KenjiColors.Ripple),
                            ) {
                                if (!selected) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onSelectTab(tab)
                                }
                            }
                            .padding(vertical = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(3.dp, Alignment.CenterVertically),
                    ) {
                        Icon(
                            imageVector = iconForTab(tab),
                            contentDescription = tab.label,
                            tint = tint,
                            modifier = Modifier.size(18.dp),
                        )
                        Text(
                            text = tab.label,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                color = tint,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                            ),
                        )
                    }
                }
            }
        }
    }
}
