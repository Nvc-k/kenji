package com.kenji.app.ui.errors

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.composables.icons.lucide.Camera
import com.composables.icons.lucide.Lucide
import com.composables.icons.lucide.Plus
import com.kenji.app.data.local.entity.ErrorEntryEntity
import com.kenji.app.ui.KenjiCapsuleButton
import com.kenji.app.ui.KenjiColors
import com.kenji.app.ui.KenjiFormatters
import com.kenji.app.ui.KenjiSegmentedControl
import com.kenji.app.ui.KenjiSheetOverlay
import com.kenji.app.ui.KenjiTonalField
import com.kenji.app.ui.KenjiTypographyMono
import com.kenji.app.ui.LiquidButton
import com.kenji.app.ui.LiquidButtonStyle
import com.kenji.app.ui.LiquidChip
import com.kenji.app.ui.opaqueGlassCard
import com.kenji.app.ui.viewmodel.ErrorsFilter
import com.kenji.app.ui.viewmodel.ErrorsUiState
import com.kenji.domain.model.IstDate
import com.kenji.domain.model.MistakeType
import com.kenji.domain.model.ResolveOutcome
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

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

    val displayedList = when (state.selectedFilter) {
        ErrorsFilter.DUE_TODAY -> state.dueToday
        ErrorsFilter.UPCOMING -> state.upcoming
        ErrorsFilter.ARCHIVE -> state.archive
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = 16.dp,
                end = 16.dp,
                top = contentPadding.calculateTopPadding() + 12.dp,
                bottom = contentPadding.calculateBottomPadding() + 24.dp
            ),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item(key = "errors_header", contentType = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Errors",
                        style = MaterialTheme.typography.titleLarge.copy(color = KenjiColors.Primary)
                    )
                    LiquidButton(
                        onClick = { showCaptureSheet = true },
                        style = LiquidButtonStyle.PRIMARY,
                        minHeight = 48.dp
                    ) {
                        Icon(Lucide.Plus, contentDescription = null, modifier = Modifier.size(16.dp))
                        Text("Log Error")
                    }
                }
            }

            item(key = "errors_filter", contentType = "segmented") {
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
                    modifier = Modifier.fillMaxWidth()
                )
            }

            if (displayedList.isEmpty()) {
                item(key = "errors_empty", contentType = "empty") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .opaqueGlassCard(cornerRadius = 22.dp)
                            .padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = when (state.selectedFilter) {
                                ErrorsFilter.DUE_TODAY -> "Queue clear. New mistakes surface 3 days after logging."
                                ErrorsFilter.UPCOMING -> "No upcoming blind re-solves scheduled."
                                ErrorsFilter.ARCHIVE -> "No mastered or archived errors yet."
                            },
                            style = MaterialTheme.typography.bodyMedium.copy(color = KenjiColors.Secondary)
                        )
                        if (state.selectedFilter == ErrorsFilter.DUE_TODAY) {
                            LiquidButton(
                                onClick = { showCaptureSheet = true },
                                style = LiquidButtonStyle.SECONDARY
                            ) {
                                Icon(Lucide.Plus, contentDescription = null, modifier = Modifier.size(16.dp))
                                Text("Log Error")
                            }
                        }
                    }
                }
            } else {
                items(
                    items = displayedList,
                    key = { it.id },
                    contentType = { "error_card" }
                ) { entry ->
                    val chapterTitle = state.chapters.firstOrNull { it.id == entry.chapterId }?.title
                    ErrorEntryCard(
                        entry = entry,
                        chapterTitle = chapterTitle,
                        todayIst = state.todayIst,
                        showResolveCta = state.selectedFilter == ErrorsFilter.DUE_TODAY,
                        onOpenBlindReSolve = { activeResolveEntry = entry }
                    )
                }
            }
        }

        KenjiSheetOverlay(
            visible = showCaptureSheet,
            onDismiss = { showCaptureSheet = false }
        ) {
            CaptureErrorSheetContent(
                state = state,
                onSave = { subId, chapId, promptRef, type, note, uri ->
                    onCaptureError(subId, chapId, promptRef, type, note, uri)
                    showCaptureSheet = false
                },
                onDismiss = { showCaptureSheet = false }
            )
        }

        KenjiSheetOverlay(
            visible = activeResolveEntry != null,
            onDismiss = { activeResolveEntry = null }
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
                    }
                )
            }
        }
    }
}

@Composable
private fun ErrorEntryCard(
    entry: ErrorEntryEntity,
    chapterTitle: String?,
    todayIst: IstDate,
    showResolveCta: Boolean,
    onOpenBlindReSolve: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .opaqueGlassCard(cornerRadius = 20.dp)
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "${KenjiFormatters.shortSubjectName(entry.subjectId)}${chapterTitle?.let { " · $it" }.orEmpty()}",
                style = MaterialTheme.typography.labelMedium.copy(color = KenjiColors.Secondary),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(KenjiColors.SurfaceInset)
                    .padding(horizontal = 8.dp, vertical = 3.dp)
            ) {
                Text(
                    text = entry.mistakeType,
                    style = MaterialTheme.typography.labelSmall.copy(color = KenjiColors.Primary)
                )
            }
        }

        Text(
            text = entry.promptRef,
            style = MaterialTheme.typography.titleMedium.copy(color = KenjiColors.Primary)
        )

        val daysUntil = todayIst.daysBetween(IstDate(entry.dueResolveAt))
        val statusText = when {
            entry.status != "PENDING_RESOLVE" -> entry.status.replace('_', ' ')
            daysUntil <= 0L -> "Due today · Attempts: ${entry.resolveAttempts}"
            else -> "Due in ${daysUntil}d (${entry.dueResolveAt}) · Attempts: ${entry.resolveAttempts}"
        }
        Text(
            text = statusText,
            style = KenjiTypographyMono.copy(color = KenjiColors.Secondary)
        )

        if (showResolveCta) {
            LiquidButton(
                onClick = onOpenBlindReSolve,
                style = LiquidButtonStyle.PRIMARY,
                minHeight = 48.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text("Blind Re-Solve")
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CaptureErrorSheetContent(
    state: ErrorsUiState,
    onSave: (String, String, String, MistakeType, String, Uri?) -> Unit,
    onDismiss: () -> Unit
) {
    var selectedSubject by remember { mutableStateOf("041") }
    var selectedChapterId by remember { mutableStateOf("") }
    var promptRef by remember { mutableStateOf("") }
    var mistakeType by remember { mutableStateOf(MistakeType.PEEKED) }
    var note by remember { mutableStateOf("") }
    var photoUri by remember { mutableStateOf<Uri?>(null) }

    val photoPicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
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
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Log Error (+3 Days)",
            style = MaterialTheme.typography.titleLarge.copy(color = KenjiColors.Primary)
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            state.subjects.forEach { sub ->
                LiquidChip(
                    selected = selectedSubject == sub.id,
                    onClick = {
                        selectedSubject = sub.id
                        selectedChapterId = ""
                    },
                    minHeight = 40.dp
                ) {
                    Text(KenjiFormatters.shortSubjectName(sub.id))
                }
            }
        }

        if (subjectChapters.isNotEmpty()) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                subjectChapters.take(6).forEach { ch ->
                    LiquidChip(
                        selected = selectedChapterId == ch.id,
                        onClick = { selectedChapterId = ch.id },
                        minHeight = 36.dp
                    ) {
                        Text(ch.title, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }

        KenjiTonalField(
            value = promptRef,
            onValueChange = { promptRef = it },
            label = "Problem Reference",
            placeholder = "e.g. NCERT Ex 7.4 Q12"
        )

        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MistakeType.entries.forEach { type ->
                LiquidChip(
                    selected = mistakeType == type,
                    onClick = { mistakeType = type },
                    minHeight = 40.dp
                ) {
                    Text(type.name)
                }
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

        LiquidButton(
            onClick = { photoPicker.launch("image/*") },
            style = LiquidButtonStyle.SECONDARY,
            modifier = Modifier.fillMaxWidth()
        ) {
            Icon(Lucide.Camera, contentDescription = null, modifier = Modifier.size(16.dp))
            Text(if (photoUri != null) "Photo Attached (Tap to Change)" else "Attach Photo (Optional)")
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            KenjiCapsuleButton(
                text = "Cancel",
                onClick = onDismiss,
                isPrimary = false,
                modifier = Modifier.weight(1f)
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
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(modifier = Modifier.height(6.dp))
    }
}

@Composable
private fun BlindReSolveSheetContent(
    entry: ErrorEntryEntity,
    onSolvedClean: () -> Unit,
    onStillStuck: () -> Unit
) {
    var peekRevealed by remember(entry.id) { mutableStateOf(false) }

    val loadedBitmap by produceState<Bitmap?>(initialValue = null, entry.photoLocalPath, peekRevealed) {
        value = if (peekRevealed && !entry.photoLocalPath.isNullOrBlank()) {
            withContext(Dispatchers.IO) {
                val f = File(entry.photoLocalPath)
                if (f.exists()) BitmapFactory.decodeFile(f.absolutePath) else null
            }
        } else {
            null
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text(
            text = "Blind Re-Solve",
            style = MaterialTheme.typography.titleLarge.copy(color = KenjiColors.Primary)
        )
        Text(
            text = "${KenjiFormatters.shortSubjectName(entry.subjectId)} · ${entry.promptRef}",
            style = MaterialTheme.typography.titleMedium.copy(color = KenjiColors.Primary)
        )
        Text(
            text = "Attempt #${entry.resolveAttempts + 1} · Keep solutions closed first.",
            style = MaterialTheme.typography.bodyMedium.copy(color = KenjiColors.Secondary)
        )

        if (entry.note.isNotBlank() || !entry.photoLocalPath.isNullOrBlank()) {
            LiquidButton(
                onClick = { peekRevealed = !peekRevealed },
                style = LiquidButtonStyle.SECONDARY,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(if (peekRevealed) "Hide Hint / Photo" else "Peek Hint / Photo")
            }

            if (peekRevealed) {
                if (entry.note.isNotBlank()) {
                    Text(
                        text = entry.note,
                        style = MaterialTheme.typography.bodyMedium.copy(color = KenjiColors.Secondary),
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(KenjiColors.SurfaceInset)
                            .padding(12.dp)
                    )
                }
                if (!entry.photoLocalPath.isNullOrBlank()) {
                    val fileExists = remember(entry.photoLocalPath) {
                        File(entry.photoLocalPath).exists()
                    }
                    if (!fileExists) {
                        Text(
                            text = "Photo stored on original device only",
                            style = MaterialTheme.typography.labelMedium.copy(color = KenjiColors.Muted)
                        )
                    } else if (loadedBitmap != null) {
                        Image(
                            bitmap = loadedBitmap!!.asImageBitmap(),
                            contentDescription = "Error reference photo",
                            contentScale = ContentScale.Fit,
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 200.dp)
                                .clip(RoundedCornerShape(12.dp))
                        )
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            LiquidButton(
                onClick = onStillStuck,
                style = LiquidButtonStyle.DANGER,
                minHeight = 52.dp,
                modifier = Modifier.weight(1f)
            ) {
                Text("Stuck (+3d)")
            }
            LiquidButton(
                onClick = onSolvedClean,
                style = LiquidButtonStyle.PRIMARY,
                minHeight = 52.dp,
                modifier = Modifier.weight(1f)
            ) {
                Text("Solved Cleanly")
            }
        }
        Spacer(modifier = Modifier.height(6.dp))
    }
}
