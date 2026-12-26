package com.kenji.app.ui

import android.provider.Settings
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.composables.icons.lucide.BookOpen
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.NotebookPen
import com.composables.icons.lucide.RotateCcw
import com.composables.icons.lucide.Settings as SettingsIcon
import com.composables.icons.lucide.TrendingUp
import com.kenji.app.di.AppContainer
import com.kenji.app.ui.errors.ErrorsScreen
import com.kenji.app.ui.progress.ProgressScreen
import com.kenji.app.ui.settings.SettingsScreen
import com.kenji.app.ui.study.StudyScreen
import com.kenji.app.ui.today.TodayScreen
import com.kenji.app.ui.viewmodel.ErrorsViewModel
import com.kenji.app.ui.viewmodel.KenjiViewModelFactory
import com.kenji.app.ui.viewmodel.ProgressViewModel
import com.kenji.app.ui.viewmodel.SettingsViewModel
import com.kenji.app.ui.viewmodel.StudySegment
import com.kenji.app.ui.viewmodel.StudyViewModel
import com.kenji.app.ui.viewmodel.TodayViewModel

enum class KenjiTab(
    val label: String,
    val icon: ImageVector
) {
    TODAY("Today", Lucide.NotebookPen),
    STUDY("Study", Lucide.BookOpen),
    ERRORS("Errors", Lucide.RotateCcw),
    PROGRESS("Progress", Lucide.TrendingUp),
    SETTINGS("Settings", Lucide.SettingsIcon)
}

@Composable
fun KenjiAppShell(
    container: AppContainer,
    onRequestAnkiPermission: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val todayViewModel: TodayViewModel = viewModel(
        factory = KenjiViewModelFactory.today(container, context)
    )
    val studyViewModel: StudyViewModel = viewModel(
        factory = KenjiViewModelFactory.study(container)
    )
    val errorsViewModel: ErrorsViewModel = viewModel(
        factory = KenjiViewModelFactory.errors(container)
    )
    val progressViewModel: ProgressViewModel = viewModel(
        factory = KenjiViewModelFactory.progress(container)
    )
    val settingsViewModel: SettingsViewModel = viewModel(
        factory = KenjiViewModelFactory.settings(container, context)
    )

    val todayState by todayViewModel.uiState.collectAsStateWithLifecycle()
    val studyState by studyViewModel.uiState.collectAsStateWithLifecycle()
    val errorsState by errorsViewModel.uiState.collectAsStateWithLifecycle()
    val progressState by progressViewModel.uiState.collectAsStateWithLifecycle()
    val settingsState by settingsViewModel.uiState.collectAsStateWithLifecycle()

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                todayViewModel.onResumeRefresh()
                settingsViewModel.refreshHealth()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    var selectedTab by rememberSaveable { mutableStateOf(KenjiTab.TODAY) }
    var sheetProgress by remember { mutableFloatStateOf(0f) }

    val reduceMotion = remember(context) {
        runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        }.getOrDefault(false)
    }
    var splashDone by rememberSaveable { mutableStateOf(reduceMotion) }

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val screenPadding = PaddingValues(top = statusBarTop, bottom = 92.dp)

    CompositionLocalProvider(
        LocalSheetProgressUpdater provides { p -> sheetProgress = p }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(KenjiColors.Backdrop)
        ) {
            // Root canvas with 0.935f sheet depth scale
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val s = 1f - (0.065f * sheetProgress)
                        scaleX = s
                        scaleY = s
                        val corner = 16.dp.toPx() * sheetProgress
                        if (corner > 0.5f) {
                            shape = RoundedCornerShape(corner)
                            clip = true
                        }
                    }
                    .background(KenjiColors.Canvas)
            ) {
                Crossfade(
                    targetState = selectedTab,
                    label = "kenji_tab_crossfade"
                ) { tab ->
                    when (tab) {
                        KenjiTab.TODAY -> TodayScreen(
                            state = todayState,
                            onSetDayMode = todayViewModel::setDayMode,
                            onQuickLog = todayViewModel::quickLog,
                            onLogThirtyMinSolve = todayViewModel::logThirtyMinSolve,
                            onStartTimer = todayViewModel::startTimer,
                            onStopAndSaveTimer = todayViewModel::stopAndSaveTimer,
                            onDiscardTimer = todayViewModel::discardTimer,
                            onToggleLangBlock = todayViewModel::toggleLangBlock,
                            onLogManualAnki = todayViewModel::logManualAnki,
                            onAcknowledgeDeadline = todayViewModel::acknowledgeDeadline,
                            onSoftDeleteSession = todayViewModel::softDeleteSession,
                            onRefreshAnki = todayViewModel::refreshAnki,
                            onJumpToErrors = { selectedTab = KenjiTab.ERRORS },
                            onJumpToStudy = {
                                studyViewModel.selectSegment(StudySegment.CBSE)
                                selectedTab = KenjiTab.STUDY
                            },
                            contentPadding = screenPadding
                        )
                        KenjiTab.STUDY -> StudyScreen(
                            state = studyState,
                            onSelectSegment = studyViewModel::selectSegment,
                            onSelectSubject = studyViewModel::selectSubject,
                            onUpdateChapterStatus = studyViewModel::updateChapterStatus,
                            onAddChapter = studyViewModel::addChapter,
                            onLogChapterSession = studyViewModel::logChapterSession,
                            onVerifyPracticalCarry = studyViewModel::verifyPracticalCarry,
                            onLogMockExam = studyViewModel::logMockExam,
                            onSoftDeleteMock = studyViewModel::softDeleteMockExam,
                            onSwitchLanguagePhase = studyViewModel::switchLanguagePhase,
                            onLogManualAnki = studyViewModel::logManualAnki,
                            contentPadding = screenPadding
                        )
                        KenjiTab.ERRORS -> ErrorsScreen(
                            state = errorsState,
                            onSelectFilter = errorsViewModel::selectFilter,
                            onCaptureError = errorsViewModel::captureError,
                            onRecordAttempt = errorsViewModel::recordResolveAttempt,
                            contentPadding = screenPadding
                        )
                        KenjiTab.PROGRESS -> ProgressScreen(
                            state = progressState,
                            onSelectSegment = progressViewModel::selectSegment,
                            onSetTrendRangeDays = progressViewModel::setTrendRangeDays,
                            onShiftMonth = progressViewModel::shiftMonth,
                            onSelectDate = progressViewModel::selectDate,
                            onLogBackdatedSession = progressViewModel::logBackdatedSession,
                            onLogBackdatedAnki = progressViewModel::logBackdatedAnki,
                            onSoftDeleteSession = progressViewModel::softDeleteSession,
                            contentPadding = screenPadding
                        )
                        KenjiTab.SETTINGS -> SettingsScreen(
                            state = settingsState,
                            onSwitchTier = settingsViewModel::switchScheduleTier,
                            onSwitchStudyPhase = settingsViewModel::switchStudyPhase,
                            onSwitchLanguagePhase = settingsViewModel::switchLanguagePhase,
                            onSaveSyncConfig = settingsViewModel::saveSyncConfig,
                            onSyncNow = settingsViewModel::syncNow,
                            onExportJsonl = settingsViewModel::exportJsonl,
                            onCheckUpdates = settingsViewModel::checkForUpdates,
                            onDownloadInstallUpdate = settingsViewModel::downloadAndInstallUpdate,
                            onRequestAnkiPermission = onRequestAnkiPermission,
                            onRefreshHealth = settingsViewModel::refreshHealth,
                            onDismissConflict = settingsViewModel::dismissConflict,
                            onClearConflicts = settingsViewModel::clearAllConflicts,
                            onOpenIntent = { intent -> context.startActivity(intent) },
                            notificationSettingsIntent = settingsViewModel::notificationSettingsIntent,
                            exactAlarmSettingsIntent = settingsViewModel::exactAlarmSettingsIntent,
                            batteryOptimizationIntent = settingsViewModel::batteryOptimizationIntent,
                            contentPadding = screenPadding
                        )
                    }
                }

                KenjiFloatingDock(
                    selectedTab = selectedTab,
                    errorsDueCount = todayState.errorsDueCount,
                    showSettingsDot = settingsState.showDockDot,
                    onSelectTab = { selectedTab = it },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                )
            }

            if (!splashDone) {
                OpeningSplash(onFinished = { splashDone = true })
            }
        }
    }
}

@Composable
private fun KenjiFloatingDock(
    selectedTab: KenjiTab,
    errorsDueCount: Int,
    showSettingsDot: Boolean,
    onSelectTab: (KenjiTab) -> Unit,
    modifier: Modifier = Modifier
) {
    val haptics = LocalHapticFeedback.current
    val density = LocalDensity.current
    val tabs = KenjiTab.entries
    val selectedIndex = tabs.indexOf(selectedTab).coerceAtLeast(0)

    BoxWithConstraints(
        modifier = modifier
            .fillMaxWidth()
            .height(60.dp)
            .drawWithCache {
                val cr = CornerRadius(24.dp.toPx(), 24.dp.toPx())
                val strokePx = 0.75.dp.toPx()
                val half = strokePx / 2f
                val rim = Brush.verticalGradient(
                    0f to KenjiColors.DockTopRim,
                    0.35f to Color.Transparent
                )
                onDrawBehind {
                    drawRoundRect(
                        color = KenjiColors.DockBackground,
                        cornerRadius = cr
                    )
                    drawRoundRect(
                        brush = rim,
                        topLeft = Offset(half, half),
                        size = Size((size.width - strokePx).coerceAtLeast(0f), (size.height - strokePx).coerceAtLeast(0f)),
                        cornerRadius = CornerRadius((cr.x - half).coerceAtLeast(0f), (cr.y - half).coerceAtLeast(0f)),
                        style = Stroke(width = strokePx)
                    )
                }
            }
            .padding(4.dp)
    ) {
        val tabWidthDp = maxWidth / tabs.size
        val tabWidthPx = with(density) { tabWidthDp.toPx() }
        val pillOffsetPx by animateFloatAsState(
            targetValue = selectedIndex * tabWidthPx,
            animationSpec = KenjiMotion.PillSpring,
            label = "dock_pill_offset"
        )

        Box(
            modifier = Modifier
                .width(tabWidthDp)
                .height(52.dp)
                .graphicsLayer { translationX = pillOffsetPx }
                .clip(RoundedCornerShape(20.dp))
                .background(KenjiColors.DockActivePill)
        )

        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            tabs.forEach { tab ->
                val isSelected = tab == selectedTab
                val contentColor = if (isSelected) KenjiColors.Primary else KenjiColors.Secondary
                val interactionSource = remember { MutableInteractionSource() }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize()
                        .clickable(
                            interactionSource = interactionSource,
                            indication = null
                        ) {
                            if (!isSelected) {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectTab(tab)
                            }
                        },
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Box {
                            Icon(
                                imageVector = tab.icon,
                                contentDescription = tab.label,
                                tint = contentColor,
                                modifier = Modifier.size(19.dp)
                            )
                            if (tab == KenjiTab.ERRORS && errorsDueCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(start = 12.dp)
                                        .size(7.dp)
                                        .background(KenjiColors.Danger, CircleShape)
                                )
                            } else if (tab == KenjiTab.SETTINGS && showSettingsDot) {
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.TopEnd)
                                        .padding(start = 12.dp)
                                        .size(6.dp)
                                        .background(KenjiColors.Danger, CircleShape)
                                )
                            }
                        }
                        Text(
                            text = if (tab == KenjiTab.ERRORS && errorsDueCount > 0) {
                                "${tab.label} ($errorsDueCount)"
                            } else {
                                tab.label
                            },
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.labelSmall.copy(
                                fontSize = 10.sp,
                                color = contentColor,
                                fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Medium
                            )
                        )
                    }
                }
            }
        }
    }
}
