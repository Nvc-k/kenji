package com.kenji.app.ui

import android.os.Build
import android.provider.Settings
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.ui.unit.IntOffset
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.onSizeChanged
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
    pendingStartTab: String? = null,
    pendingOpenTimerPillar: String? = null,
    onConsumeLaunchExtras: () -> Unit = {},
    onRequestAnkiPermission: () -> Unit
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    val todayViewModel: TodayViewModel = viewModel(
        factory = KenjiViewModelFactory.today(container, context)
    )
    val todayState by todayViewModel.uiState.collectAsStateWithLifecycle()

    var selectedTab by rememberSaveable { mutableStateOf(KenjiTab.TODAY) }
    var openTimerPillarRequest by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(pendingStartTab, pendingOpenTimerPillar) {
        if (pendingStartTab == "today" || pendingOpenTimerPillar != null) {
            selectedTab = KenjiTab.TODAY
        }
        if (pendingOpenTimerPillar != null) {
            openTimerPillarRequest = pendingOpenTimerPillar
        }
        if (pendingStartTab != null || pendingOpenTimerPillar != null) {
            onConsumeLaunchExtras()
        }
    }
    var visitedSettings by rememberSaveable { mutableStateOf(false) }
    var showSettingsDot by remember { mutableStateOf(false) }
    val sheetPortal = rememberSheetPortalState()
    val noteEditorPortal = rememberNoteEditorPortalState()

    val settingsViewModelOrNull: SettingsViewModel? = if (visitedSettings || selectedTab == KenjiTab.SETTINGS) {
        viewModel(factory = KenjiViewModelFactory.settings(container, context))
    } else {
        null
    }

    DisposableEffect(lifecycleOwner, settingsViewModelOrNull) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                todayViewModel.onResumeRefresh()
                settingsViewModelOrNull?.refreshHealth()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val reduceMotion = remember(context) {
        runCatching {
            Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) == 0f
        }.getOrDefault(false)
    }
    var splashDone by rememberSaveable { mutableStateOf(reduceMotion) }

    val statusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBarBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val screenPadding = PaddingValues(top = statusBarTop, bottom = navBarBottom + 84.dp)
    val maxBlurPx = with(LocalDensity.current) { 8.dp.toPx() }
    val cachedSheetBlur = remember(maxBlurPx) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            BlurEffect(maxBlurPx, maxBlurPx, TileMode.Clamp)
        } else {
            null
        }
    }

    CompositionLocalProvider(
        LocalSheetPortal provides sheetPortal,
        LocalNoteEditorPortal provides noteEditorPortal,
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(KenjiColors.Backdrop)
        ) {
            // Layer 1: Scaled content canvas + KenjiFloatingDock
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        val p = maxOf(sheetPortal.maxProgress, noteEditorPortal.blurProgress).coerceIn(0f, 1f)
                        val s = 1f - (0.055f * p)
                        scaleX = s
                        scaleY = s
                        val corner = 16.dp.toPx() * p
                        if (corner > 0.5f) {
                            shape = RoundedCornerShape(corner)
                            clip = true
                        } else {
                            shape = RectangleShape
                            clip = false
                        }
                        renderEffect = if (p > 0.85f && !sheetPortal.isDragging) cachedSheetBlur else null
                    }
                    .background(KenjiColors.Canvas)
            ) {
                AnimatedContent(
                    targetState = selectedTab,
                    transitionSpec = {
                        if (reduceMotion) {
                            EnterTransition.None togetherWith ExitTransition.None
                        } else {
                            val forward = targetState.ordinal >= initialState.ordinal
                            val inSign = if (forward) 1 else -1
                            val slideSpec = spring<IntOffset>(dampingRatio = 0.88f, stiffness = 224f)
                            (slideInHorizontally(animationSpec = slideSpec) { inSign * (it / 8) } +
                                fadeIn(animationSpec = KenjiMotion.SmoothSpring))
                                .togetherWith(
                                    slideOutHorizontally(animationSpec = slideSpec) { -inSign * (it / 8) } +
                                        fadeOut(animationSpec = KenjiMotion.SmoothSpring)
                                )
                        }
                    },
                    label = "kenji_tab_transition"
                ) { tab ->
                    when (tab) {
                        KenjiTab.TODAY -> TodayScreen(
                            state = todayState,
                            onQuickLog = todayViewModel::quickLog,
                            onConfirmBlock = todayViewModel::confirmScheduleBlock,
                            onStartTimer = todayViewModel::startTimer,
                            onStopAndSaveTimer = todayViewModel::stopAndSaveTimer,
                            onDiscardTimer = todayViewModel::discardTimer,
                            onLogManualAnki = todayViewModel::logManualAnki,
                            onAcknowledgeDeadline = todayViewModel::acknowledgeDeadline,
                            onSaveScheduleBlock = todayViewModel::saveScheduleBlock,
                            onToggleScheduleBlock = todayViewModel::toggleScheduleBlock,
                            onReorderScheduleBlocks = todayViewModel::reorderScheduleBlocks,
                            onDeleteScheduleBlock = todayViewModel::deleteScheduleBlock,
                            onSoftDeleteSession = todayViewModel::softDeleteSession,
                            pendingOpenTimerPillar = openTimerPillarRequest,
                            onConsumeOpenTimer = { openTimerPillarRequest = null },
                            onRequestAnkiPermission = onRequestAnkiPermission,
                            onJumpToErrors = { selectedTab = KenjiTab.ERRORS },
                            onJumpToStudy = { selectedTab = KenjiTab.STUDY },
                            contentPadding = screenPadding
                        )
                        KenjiTab.STUDY -> {
                            val studyViewModel: StudyViewModel = viewModel(
                                factory = KenjiViewModelFactory.study(container)
                            )
                            val studyState by studyViewModel.uiState.collectAsStateWithLifecycle()
                            StudyScreen(
                                state = studyState,
                                onSelectSegment = studyViewModel::selectSegment,
                                onSelectSubject = studyViewModel::selectSubject,
                                onUpdateChapterStatus = studyViewModel::updateChapterStatus,
                                onToggleChapterTopic = studyViewModel::toggleChapterTopic,
                                onLogChapterRevision = studyViewModel::logChapterRevision,
                                onAddChapter = studyViewModel::addChapter,
                                onLogChapterSession = studyViewModel::logChapterSession,
                                onVerifyPracticalCarry = studyViewModel::verifyPracticalCarry,
                                onLogMockExam = studyViewModel::logMockExam,
                                onSoftDeleteMock = studyViewModel::softDeleteMockExam,
                                onSwitchLanguagePhase = studyViewModel::switchLanguagePhase,
                                onLogManualAnki = studyViewModel::logManualAnki,
                                contentPadding = screenPadding
                            )
                        }
                        KenjiTab.ERRORS -> {
                            val errorsViewModel: ErrorsViewModel = viewModel(
                                factory = KenjiViewModelFactory.errors(container)
                            )
                            val errorsState by errorsViewModel.uiState.collectAsStateWithLifecycle()
                            ErrorsScreen(
                                state = errorsState,
                                onSelectFilter = errorsViewModel::selectFilter,
                                onCaptureError = errorsViewModel::captureError,
                                onRecordAttempt = errorsViewModel::recordResolveAttempt,
                                contentPadding = screenPadding
                            )
                        }
                        KenjiTab.PROGRESS -> {
                            val progressViewModel: ProgressViewModel = viewModel(
                                factory = KenjiViewModelFactory.progress(container)
                            )
                            val progressState by progressViewModel.uiState.collectAsStateWithLifecycle()
                            ProgressScreen(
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
                        }
                        KenjiTab.SETTINGS -> {
                            val settingsViewModel = settingsViewModelOrNull ?: viewModel(
                                factory = KenjiViewModelFactory.settings(container, context)
                            )
                            val settingsState by settingsViewModel.uiState.collectAsStateWithLifecycle()
                            LaunchedEffect(settingsState.showDockDot) {
                                showSettingsDot = settingsState.showDockDot
                            }
                            SettingsScreen(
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
                                onClearLoggedData = settingsViewModel::clearAllLoggedData,
                                onExportSummaryReport = settingsViewModel::exportSummaryReport,
                                onClearExportShareEvent = settingsViewModel::clearExportShareEvent,
                                onOpenIntent = { intent -> runCatching { context.startActivity(intent) } },
                                notificationSettingsIntent = settingsViewModel::notificationSettingsIntent,
                                exactAlarmSettingsIntent = settingsViewModel::exactAlarmSettingsIntent,
                                batteryOptimizationIntent = settingsViewModel::batteryOptimizationIntent,
                                contentPadding = screenPadding
                            )
                        }
                    }
                }

                KenjiFloatingDock(
                    selectedTab = selectedTab,
                    errorsDueCount = todayState.errorsDueCount,
                    showSettingsDot = showSettingsDot,
                    onSelectTab = { next ->
                        if (next == KenjiTab.SETTINGS) visitedSettings = true
                        selectedTab = next
                    },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .navigationBarsPadding()
                        .padding(horizontal = 16.dp, vertical = 10.dp)
                )
            }

            // Layer 2: Generic Sheet Portal above Layer 1 & Floating Dock
            KenjiSheetHost(
                portal = sheetPortal,
                modifier = Modifier.graphicsLayer {
                    val np = noteEditorPortal.blurProgress.coerceIn(0f, 1f)
                    val s = 1f - (0.025f * np)
                    scaleX = s
                    scaleY = s
                    renderEffect = if (np > 0.85f) cachedSheetBlur else null
                },
            )

            // Layer 2.5: Top-level Note Editor Popup above Sheets & Canvas
            KenjiNoteEditorHost(portal = noteEditorPortal)

            // Layer 3: Opening Splash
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
    val tabs = KenjiTab.entries
    val selectedIndex = tabs.indexOf(selectedTab).coerceAtLeast(0)
    var dockInnerWidthPx by remember { mutableIntStateOf(0) }
    val tabWidthPx = if (tabs.isNotEmpty()) dockInnerWidthPx.toFloat() / tabs.size else 0f
    val pillOffsetPx by animateFloatAsState(
        targetValue = selectedIndex * tabWidthPx,
        animationSpec = KenjiMotion.PillSpring,
        label = "dock_pill_offset"
    )

    Box(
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
            .onSizeChanged { dockInnerWidthPx = it.width }
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(1f / tabs.size)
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
                val contentColor by animateColorAsState(
                    targetValue = if (isSelected) KenjiColors.Primary else KenjiColors.Secondary,
                    animationSpec = tween(durationMillis = 200),
                    label = "dock_tab_color_${tab.name}",
                )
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
                            androidx.compose.animation.AnimatedVisibility(
                                visible = tab == KenjiTab.ERRORS && errorsDueCount > 0,
                                enter = scaleIn(tween(180)) + fadeIn(tween(180)),
                                exit = scaleOut(tween(140)) + fadeOut(tween(140)),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(start = 12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(7.dp)
                                        .background(KenjiColors.Danger, CircleShape)
                                )
                            }
                            androidx.compose.animation.AnimatedVisibility(
                                visible = tab == KenjiTab.SETTINGS && showSettingsDot,
                                enter = scaleIn(tween(180)) + fadeIn(tween(180)),
                                exit = scaleOut(tween(140)) + fadeOut(tween(140)),
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .padding(start = 12.dp),
                            ) {
                                Box(
                                    modifier = Modifier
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
                                fontFeatureSettings = "tnum",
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
