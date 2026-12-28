package com.kenji.app.ui.errors

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.Camera
import com.composables.icons.lucide.Check
import com.composables.icons.lucide.Eye
import com.composables.icons.lucide.EyeOff
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Plus
import com.composables.icons.lucide.RotateCcw
import com.kenji.app.data.local.entity.ErrorEntryEntity
import com.kenji.app.ui.KenjiCapsuleButton
import com.kenji.app.ui.KenjiColors
import com.kenji.app.ui.KenjiFormatters
import com.kenji.app.ui.KenjiMotion
import com.kenji.app.ui.KenjiSegmentedControl
import com.kenji.app.ui.KenjiSerif
import com.kenji.app.ui.KenjiSheetOverlay
import com.kenji.app.ui.KenjiTabular
import com.kenji.app.ui.KenjiTabularCounter
import com.kenji.app.ui.KenjiTonalField
import com.kenji.app.ui.liquidPress
import com.kenji.app.ui.opaqueGlassAsymmetricCard
import com.kenji.app.ui.opaqueGlassCard
import com.kenji.app.ui.opaqueGlassNotchedCard
import com.kenji.app.ui.viewmodel.ErrorsFilter
import com.kenji.app.ui.viewmodel.ErrorsUiState
import com.kenji.domain.model.IstDate
import com.kenji.domain.model.MistakeType
import com.kenji.domain.model.ResolveOutcome
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.roundToInt

@Composable
fun ErrorsScreen(
    state: ErrorsUiState,
    onSelectFilter: (ErrorsFilter) -> Unit,
    onCaptureError: (String, String, String, MistakeType, String, Uri?) -> Unit,
    onRecordAttempt: (String, ResolveOutcome) -> Unit,
    contentPadding: PaddingValues,
    modifier: Modifier = Modifier
) {
    var showCaptureSheet by remember { mutableStateOf(false) }
    var activeResolveEntry by remember { mutableStateOf<ErrorEntryEntity?>(null) }

    val totalTracked = state.dueToday.size + state.upcoming.size + state.archive.size
    val resolvedProgress = if (totalTracked == 0) {
        1f
    } else {
        (state.archive.size.toFloat() / totalTracked.toFloat()).coerceIn(0f, 1f)
    }

    val chapterTitleById = remember(state.chapters) {
        state.chapters.associate { it.id to it.title }
    }

    Box(modifier = modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = contentPadding.calculateTopPadding() + 8.dp),
        ) {
            // Fixed Top Header + Segmented Control (matching TodayScreen & StudyScreen)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    ErrorsSegmentedBadgeRing(
                        progress = resolvedProgress,
                        centerValue = "${state.dueToday.size}",
                        centerLabel = "DUE",
                        fillColor = if (state.dueToday.isEmpty()) KenjiColors.Sage else KenjiColors.Terracotta,
                    )
                    Column(
                        modifier = Modifier.width(IntrinsicSize.Max),
                        horizontalAlignment = Alignment.End,
                    ) {
                        Text(
                            text = "Errors",
                            fontFamily = KenjiSerif,
                            fontSize = 28.sp,
                            lineHeight = 32.sp,
                            letterSpacing = (-0.4).sp,
                            fontWeight = FontWeight.Medium,
                            color = KenjiColors.Primary,
                            maxLines = 1,
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(1.dp)
                                .background(KenjiColors.HairlineTop),
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = "Blind re-solve queue",
                            fontFamily = KenjiSerif,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Normal,
                            color = KenjiColors.Secondary,
                            maxLines = 1,
                        )
                    }
                }

                KenjiSegmentedControl(
                    options = ErrorsFilter.entries,
                    selected = state.selectedFilter,
                    label = { filter ->
                        when (filter) {
                            ErrorsFilter.DUE_TODAY -> "Due (${state.dueToday.size})"
                            ErrorsFilter.UPCOMING -> "Upcoming"
                            ErrorsFilter.ARCHIVE -> "Archive"
                        }
                    },
                    onSelect = onSelectFilter,
                    modifier = Modifier.fillMaxWidth(),
                )
            }

            AnimatedContent(
                targetState = state.selectedFilter,
                modifier = Modifier.weight(1f),
                transitionSpec = {
                    val forward = targetState.ordinal >= initialState.ordinal
                    val sign = if (forward) 1 else -1
                    (
                        fadeIn(tween(220, easing = FastOutSlowInEasing)) +
                            slideInHorizontally(tween(260, easing = FastOutSlowInEasing)) { sign * (it / 8) }
                        ) togetherWith (
                        fadeOut(tween(160)) +
                            slideOutHorizontally(tween(180)) { -sign * (it / 8) }
                        )
                },
                label = "errors_filter_transition",
            ) { filter ->
                val displayedList = when (filter) {
                    ErrorsFilter.DUE_TODAY -> state.dueToday
                    ErrorsFilter.UPCOMING -> state.upcoming
                    ErrorsFilter.ARCHIVE -> state.archive
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(
                        start = 16.dp,
                        end = 16.dp,
                        top = 12.dp,
                        bottom = contentPadding.calculateBottomPadding() + 24.dp,
                    ),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    item(key = "errors_hero", contentType = "hero") {
                        ErrorsQueueHeroCard(
                            dueCount = state.dueToday.size,
                            upcomingCount = state.upcoming.size,
                            masteredCount = state.archive.size,
                            onLogError = { showCaptureSheet = true },
                        )
                    }

                    if (displayedList.isEmpty()) {
                        item(key = "errors_empty", contentType = "empty") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .opaqueGlassAsymmetricCard(
                                        topStart = 22.dp,
                                        topEnd = 10.dp,
                                        bottomEnd = 22.dp,
                                        bottomStart = 22.dp,
                                    )
                                    .padding(18.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                Text(
                                    text = when (filter) {
                                        ErrorsFilter.DUE_TODAY -> "Queue clear. New mistakes surface 3 days after logging."
                                        ErrorsFilter.UPCOMING -> "No upcoming blind re-solves scheduled."
                                        ErrorsFilter.ARCHIVE -> "No mastered or archived errors yet."
                                    },
                                    style = MaterialTheme.typography.bodyMedium.copy(color = KenjiColors.Secondary),
                                )
                                if (filter == ErrorsFilter.DUE_TODAY) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(46.dp)
                                            .clip(RoundedCornerShape(18.dp))
                                            .background(KenjiColors.SurfaceElevated)
                                            .border(0.75.dp, KenjiColors.HairlineTop, RoundedCornerShape(18.dp))
                                            .liquidPress(onClick = { showCaptureSheet = true }),
                                        contentAlignment = Alignment.Center,
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                                        ) {
                                            Icon(
                                                Lucide.Plus,
                                                contentDescription = null,
                                                tint = KenjiColors.Primary,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Text(
                                                text = "Log Mistake",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    color = KenjiColors.Primary,
                                                    fontWeight = FontWeight.SemiBold,
                                                ),
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else {
                        items(
                            items = displayedList,
                            key = { it.id },
                            contentType = { "error_card" },
                        ) { entry ->
                            ErrorEntryCard(
                                entry = entry,
                                chapterTitle = chapterTitleById[entry.chapterId],
                                todayIst = state.todayIst,
                                showResolveCta = filter == ErrorsFilter.DUE_TODAY,
                                onOpenBlindReSolve = { activeResolveEntry = entry },
                            )
                        }
                    }
                }
            }
        }

        KenjiSheetOverlay(
            visible = showCaptureSheet,
            onDismiss = { showCaptureSheet = false },
        ) {
            CaptureErrorSheetContent(
                state = state,
                onSave = { subId, chapId, promptRef, type, note, uri ->
                    onCaptureError(subId, chapId, promptRef, type, note, uri)
                    showCaptureSheet = false
                },
                onDismiss = { showCaptureSheet = false },
            )
        }

        KenjiSheetOverlay(
            visible = activeResolveEntry != null,
            onDismiss = { activeResolveEntry = null },
        ) {
            activeResolveEntry?.let { entry ->
                BlindReSolveSheetContent(
                    entry = entry,
                    onSolvedClean = {
                        onRecordAttempt(entry.id, ResolveOutcome.SOLVED_CLEAN)
                        activeResolveEntry = null
                    },
                    onStillStuck = {
                        onRecordAttempt(entry.id, ResolveOutcome.STILL_STUCK)
                        activeResolveEntry = null
                    },
                )
            }
        }
    }
}

@Composable
private fun ErrorsQueueHeroCard(
    dueCount: Int,
    upcomingCount: Int,
    masteredCount: Int,
    onLogError: () -> Unit,
) {
    Box(modifier = Modifier.fillMaxWidth()) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .opaqueGlassNotchedCard(
                    topLeftRadius = 26.dp,
                    bottomRadius = 26.dp,
                    notchWidth = 104.dp,
                    notchHeight = 44.dp,
                )
                .padding(horizontal = 18.dp, vertical = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = if (dueCount > 0) "$dueCount Ready for Re-Solve" else "Queue Caught Up",
                fontFamily = KenjiSerif,
                fontSize = 20.sp,
                fontWeight = FontWeight.Medium,
                color = KenjiColors.Primary,
                modifier = Modifier.padding(end = 100.dp),
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                QueueStatItem(label = "Due", value = dueCount.toString(), highlight = dueCount > 0)
                QueueStatItem(label = "Upcoming", value = upcomingCount.toString(), highlight = false)
                QueueStatItem(label = "Mastered", value = masteredCount.toString(), highlight = false)
            }
        }

        // Notched top-right CTA
        Box(
            modifier = Modifier
                .align(Alignment.TopEnd)
                .width(96.dp)
                .height(38.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(KenjiColors.Primary)
                .liquidPress(onClick = onLogError),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Icon(
                    Lucide.Plus,
                    contentDescription = null,
                    tint = KenjiColors.OnPrimary,
                    modifier = Modifier.size(14.dp),
                )
                Text(
                    text = "Log",
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = KenjiColors.OnPrimary,
                        fontWeight = FontWeight.SemiBold,
                    ),
                )
            }
        }
    }
}

@Composable
private fun QueueStatItem(
    label: String,
    value: String,
    highlight: Boolean,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Text(
            text = value,
            style = KenjiTabular.copy(
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = if (highlight) KenjiColors.Terracotta else KenjiColors.Primary,
            ),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(color = KenjiColors.Muted),
        )
    }
}

@Composable
private fun ErrorEntryCard(
    entry: ErrorEntryEntity,
    chapterTitle: String?,
    todayIst: IstDate,
    showResolveCta: Boolean,
    onOpenBlindReSolve: () -> Unit,
) {
    val mistakeLabel = remember(entry.mistakeType) { formatMistakeType(entry.mistakeType) }
    val daysUntil = remember(todayIst, entry.dueResolveAt) {
        todayIst.daysBetween(IstDate(entry.dueResolveAt))
    }
    val statusText = when {
        entry.status == "MASTERED" -> "Mastered · ${entry.resolveAttempts} attempts"
        entry.status == "ARCHIVED_DELETED_SYLLABUS" -> "Archived syllabus"
        daysUntil <= 0L -> "Due today · Attempt #${entry.resolveAttempts + 1}"
        else -> "Due in ${daysUntil}d (${entry.dueResolveAt})"
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .opaqueGlassCard(cornerRadius = 22.dp)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = "${KenjiFormatters.shortSubjectName(entry.subjectId)}${chapterTitle?.let { " · $it" }.orEmpty()}",
                style = MaterialTheme.typography.labelMedium.copy(color = KenjiColors.Secondary),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f),
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(10.dp))
                    .background(KenjiColors.SurfaceInset)
                    .border(0.75.dp, KenjiColors.HairlineSubtle, RoundedCornerShape(10.dp))
                    .padding(horizontal = 9.dp, vertical = 4.dp),
            ) {
                Text(
                    text = mistakeLabel,
                    style = MaterialTheme.typography.labelSmall.copy(
                        color = KenjiColors.Primary,
                        letterSpacing = 0.2.sp,
                    ),
                )
            }
        }

        Text(
            text = entry.promptRef,
            style = MaterialTheme.typography.titleMedium.copy(color = KenjiColors.Primary),
        )

        Text(
            text = statusText,
            style = KenjiTabular.copy(
                fontSize = 12.sp,
                color = if (showResolveCta) KenjiColors.Terracotta else KenjiColors.Secondary,
            ),
        )

        if (showResolveCta) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(KenjiColors.Primary)
                    .liquidPress(onClick = onOpenBlindReSolve),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        Lucide.RotateCcw,
                        contentDescription = null,
                        tint = KenjiColors.OnPrimary,
                        modifier = Modifier.size(15.dp),
                    )
                    Text(
                        text = "Blind Re-Solve",
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = KenjiColors.OnPrimary,
                            fontWeight = FontWeight.SemiBold,
                        ),
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CaptureErrorSheetContent(
    state: ErrorsUiState,
    onSave: (String, String, String, MistakeType, String, Uri?) -> Unit,
    onDismiss: () -> Unit,
) {
    var selectedSubject by remember { mutableStateOf("041") }
    var selectedChapterId by remember { mutableStateOf("") }
    var promptRef by remember { mutableStateOf("") }
    var mistakeType by remember { mutableStateOf(MistakeType.PEEKED) }
    var note by remember { mutableStateOf("") }
    var photoUri by remember { mutableStateOf<Uri?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent(),
    ) { uri ->
        photoUri = uri
    }

    val subjectChapters = remember(state.chapters, selectedSubject) {
        state.chapters.filter { it.subjectId == selectedSubject }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Log Error (+3 Days)",
            style = MaterialTheme.typography.titleLarge.copy(color = KenjiColors.Primary),
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            state.subjects.forEach { sub ->
                SheetSelectablePill(
                    label = KenjiFormatters.shortSubjectName(sub.id),
                    selected = selectedSubject == sub.id,
                    onClick = {
                        selectedSubject = sub.id
                        selectedChapterId = ""
                    },
                )
            }
        }

        if (subjectChapters.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                subjectChapters.take(6).forEach { ch ->
                    SheetSelectablePill(
                        label = ch.title,
                        selected = selectedChapterId == ch.id,
                        onClick = { selectedChapterId = ch.id },
                    )
                }
            }
        }

        KenjiTonalField(
            value = promptRef,
            onValueChange = { promptRef = it },
            label = "Problem Reference",
            placeholder = "e.g. NCERT Ex 7.4 Q12",
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            MistakeType.entries.forEach { type ->
                SheetSelectablePill(
                    label = formatMistakeType(type.name),
                    selected = mistakeType == type,
                    onClick = { mistakeType = type },
                )
            }
        }

        KenjiTonalField(
            value = note,
            onValueChange = { note = it },
            label = "Hint / Note (Hidden during blind re-solve)",
            placeholder = "Optional formula or trap note",
            singleLine = false,
            openInPopup = true,
        )

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(46.dp)
                .clip(RoundedCornerShape(18.dp))
                .background(KenjiColors.SurfaceInset)
                .border(0.75.dp, KenjiColors.HairlineSubtle, RoundedCornerShape(18.dp))
                .liquidPress(onClick = { photoPicker.launch("image/*") }),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    Lucide.Camera,
                    contentDescription = null,
                    tint = KenjiColors.Secondary,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = if (photoUri != null) "Photo Attached (Tap to Change)" else "Attach Photo (Optional)",
                    style = MaterialTheme.typography.labelMedium.copy(color = KenjiColors.Primary),
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            KenjiCapsuleButton(
                text = "Cancel",
                onClick = onDismiss,
                isPrimary = false,
                modifier = Modifier.weight(1f),
            )
            KenjiCapsuleButton(
                text = "Queue +3 Days",
                onClick = {
                    val chapId = selectedChapterId.ifBlank {
                        subjectChapters.firstOrNull()?.id ?: "general-$selectedSubject"
                    }
                    onSave(selectedSubject, chapId, promptRef, mistakeType, note, photoUri)
                },
                enabled = promptRef.isNotBlank() && !state.isSavingPhoto,
                modifier = Modifier.weight(1f),
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
    }
}

@Composable
private fun BlindReSolveSheetContent(
    entry: ErrorEntryEntity,
    onSolvedClean: () -> Unit,
    onStillStuck: () -> Unit,
) {
    var peekRevealed by remember(entry.id) { mutableStateOf(false) }

    val loadedBitmap by produceState<Bitmap?>(initialValue = null, entry.photoLocalPath, peekRevealed) {
        value = if (peekRevealed && !entry.photoLocalPath.isNullOrBlank()) {
            withContext(Dispatchers.IO) {
                val f = File(entry.photoLocalPath)
                if (!f.exists()) {
                    null
                } else {
                    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                    BitmapFactory.decodeFile(f.absolutePath, bounds)
                    val maxDim = maxOf(bounds.outWidth, bounds.outHeight)
                    var sample = 1
                    while (maxDim / sample > 1280) {
                        sample *= 2
                    }
                    BitmapFactory.decodeFile(
                        f.absolutePath,
                        BitmapFactory.Options().apply { inSampleSize = sample },
                    )
                }
            }
        } else {
            null
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = "Blind Re-Solve",
            style = MaterialTheme.typography.titleLarge.copy(color = KenjiColors.Primary),
        )
        Text(
            text = "${KenjiFormatters.shortSubjectName(entry.subjectId)} · ${entry.promptRef}",
            style = MaterialTheme.typography.titleMedium.copy(color = KenjiColors.Primary),
        )
        Text(
            text = "Attempt #${entry.resolveAttempts + 1} · Keep solutions closed first.",
            style = MaterialTheme.typography.bodyMedium.copy(color = KenjiColors.Secondary),
        )

        if (entry.note.isNotBlank() || !entry.photoLocalPath.isNullOrBlank()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(46.dp)
                    .clip(RoundedCornerShape(18.dp))
                    .background(KenjiColors.SurfaceInset)
                    .border(0.75.dp, KenjiColors.HairlineSubtle, RoundedCornerShape(18.dp))
                    .liquidPress(onClick = { peekRevealed = !peekRevealed }),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Icon(
                        if (peekRevealed) Lucide.EyeOff else Lucide.Eye,
                        contentDescription = null,
                        tint = KenjiColors.Secondary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = if (peekRevealed) "Hide Hint / Photo" else "Peek Hint / Photo",
                        style = MaterialTheme.typography.labelMedium.copy(color = KenjiColors.Primary),
                    )
                }
            }

            AnimatedVisibility(visible = peekRevealed) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (entry.note.isNotBlank()) {
                        Text(
                            text = entry.note,
                            style = MaterialTheme.typography.bodyMedium.copy(color = KenjiColors.Secondary),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(KenjiColors.SurfaceInset)
                                .padding(12.dp),
                        )
                    }
                    if (!entry.photoLocalPath.isNullOrBlank()) {
                        val fileExists = remember(entry.photoLocalPath) {
                            File(entry.photoLocalPath).exists()
                        }
                        if (!fileExists) {
                            Text(
                                text = "Photo stored on original device only",
                                style = MaterialTheme.typography.labelMedium.copy(color = KenjiColors.Muted),
                            )
                        } else if (loadedBitmap != null) {
                            Image(
                                bitmap = loadedBitmap!!.asImageBitmap(),
                                contentDescription = "Error reference photo",
                                contentScale = ContentScale.Fit,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .heightIn(max = 200.dp)
                                    .clip(RoundedCornerShape(14.dp)),
                            )
                        }
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(KenjiColors.TerracottaSurface)
                    .border(0.75.dp, KenjiColors.TerracottaRim, RoundedCornerShape(20.dp))
                    .liquidPress(onClick = onStillStuck),
                contentAlignment = Alignment.Center,
            ) {
                Text(
                    text = "Stuck (+3d)",
                    style = MaterialTheme.typography.labelMedium.copy(
                        color = KenjiColors.Terracotta,
                        fontWeight = FontWeight.SemiBold,
                    ),
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(50.dp)
                    .clip(RoundedCornerShape(20.dp))
                    .background(KenjiColors.Primary)
                    .liquidPress(onClick = onSolvedClean),
                contentAlignment = Alignment.Center,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        Lucide.Check,
                        contentDescription = null,
                        tint = KenjiColors.OnPrimary,
                        modifier = Modifier.size(16.dp),
                    )
                    Text(
                        text = "Solved Cleanly",
                        style = MaterialTheme.typography.labelMedium.copy(
                            color = KenjiColors.OnPrimary,
                            fontWeight = FontWeight.SemiBold,
                        ),
                    )
                }
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
    }
}

@Composable
private fun SheetSelectablePill(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(14.dp))
            .background(if (selected) KenjiColors.Primary else KenjiColors.SurfaceInset)
            .border(
                0.75.dp,
                if (selected) KenjiColors.Primary else KenjiColors.HairlineSubtle,
                RoundedCornerShape(14.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium.copy(
                color = if (selected) KenjiColors.OnPrimary else KenjiColors.Secondary,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            ),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun ErrorsSegmentedBadgeRing(
    progress: Float,
    centerValue: String,
    centerLabel: String,
    fillColor: Color,
    modifier: Modifier = Modifier,
    size: Dp = 56.dp,
) {
    val animProgress by animateFloatAsState(
        targetValue = progress.coerceIn(0f, 1f),
        animationSpec = KenjiMotion.SmoothSpring,
        label = "errors_badge_ring",
    )
    val trackColor = KenjiColors.HairlineSubtle

    Box(
        modifier = modifier
            .size(size)
            .clip(CircleShape)
            .drawWithCache {
                val segments = 10
                val gapDeg = 9f
                val sweepPerSeg = (360f - segments * gapDeg) / segments
                val strokePx = 4.dp.toPx()
                val pad = strokePx / 2f + 1.dp.toPx()
                val arcSize = Size(this.size.width - pad * 2f, this.size.height - pad * 2f)
                val arcTopLeft = Offset(pad, pad)
                val stroke = Stroke(width = strokePx, cap = StrokeCap.Round)

                onDrawBehind {
                    val exactFilled = animProgress * segments
                    val filledCount = exactFilled.toInt()
                    val partial = (exactFilled - filledCount).coerceIn(0f, 1f)
                    for (i in 0 until segments) {
                        val startAngle = -90f + gapDeg / 2f + i * (sweepPerSeg + gapDeg)
                        val color = when {
                            i < filledCount -> fillColor
                            i == filledCount -> lerp(trackColor, fillColor, partial)
                            else -> trackColor
                        }
                        drawArc(
                            color = color,
                            startAngle = startAngle,
                            sweepAngle = sweepPerSeg,
                            useCenter = false,
                            topLeft = arcTopLeft,
                            size = arcSize,
                            style = stroke,
                        )
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center,
        ) {
            Text(
                text = centerValue,
                fontFamily = KenjiTabularCounter.fontFamily,
                fontSize = 14.sp,
                lineHeight = 16.sp,
                fontWeight = FontWeight.Bold,
                color = KenjiColors.Primary,
                maxLines = 1,
            )
            Text(
                text = centerLabel,
                style = MaterialTheme.typography.labelSmall.copy(
                    fontSize = 8.sp,
                    lineHeight = 9.sp,
                    color = KenjiColors.Muted,
                    letterSpacing = 0.5.sp,
                ),
                maxLines = 1,
            )
        }
    }
}

private fun formatMistakeType(raw: String): String = when (raw) {
    MistakeType.CONCEPT.name -> "Concept"
    MistakeType.CALCULATION.name -> "Calculation"
    MistakeType.PEEKED.name -> "Peeked"
    MistakeType.FORMAT.name -> "Format"
    else -> raw.lowercase().replaceFirstChar { it.uppercase() }
}
