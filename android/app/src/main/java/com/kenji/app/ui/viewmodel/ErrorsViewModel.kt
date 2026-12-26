package com.kenji.app.ui.viewmodel

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.kenji.app.data.local.entity.CbseChapterEntity
import com.kenji.app.data.local.entity.CbseSubjectEntity
import com.kenji.app.data.local.entity.ErrorEntryEntity
import com.kenji.app.data.repository.ErrorRepository
import com.kenji.app.data.repository.StudyRepository
import com.kenji.app.platform.ErrorPhotoStorage
import com.kenji.domain.model.ChapterId
import com.kenji.domain.model.ChapterStatus
import com.kenji.domain.model.IstClock
import com.kenji.domain.model.IstDate
import com.kenji.domain.model.MistakeType
import com.kenji.domain.model.ResolveOutcome
import com.kenji.domain.model.SubjectId
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

enum class ErrorsFilter {
    DUE_TODAY,
    UPCOMING,
    ARCHIVE
}

data class ErrorsUiState(
    val selectedFilter: ErrorsFilter = ErrorsFilter.DUE_TODAY,
    val todayIst: IstDate = IstDate("2027-01-01"),
    val dueToday: List<ErrorEntryEntity> = emptyList(),
    val upcoming: List<ErrorEntryEntity> = emptyList(),
    val archive: List<ErrorEntryEntity> = emptyList(),
    val subjects: List<CbseSubjectEntity> = emptyList(),
    val chapters: List<CbseChapterEntity> = emptyList(),
    val isSavingPhoto: Boolean = false
)

class ErrorsViewModel(
    private val errorRepository: ErrorRepository,
    private val studyRepository: StudyRepository,
    private val errorPhotoStorage: ErrorPhotoStorage,
    private val clock: IstClock
) : ViewModel() {

    private val todayIst = clock.todayIst()
    private val filterState = MutableStateFlow(ErrorsFilter.DUE_TODAY)
    private val savingPhoto = MutableStateFlow(false)

    private val errorLists = combine(
        errorRepository.observeDueToday(todayIst),
        errorRepository.observeUpcoming(todayIst),
        errorRepository.observeMastered()
    ) { due, upcoming, archive ->
        Triple(due, upcoming, archive)
    }

    val uiState: StateFlow<ErrorsUiState> = combine(
        errorLists,
        studyRepository.observeSubjects(),
        studyRepository.observeAllChapters(),
        filterState,
        savingPhoto
    ) { (due, upcoming, archive), subjects, chapters, filter, isSaving ->
        ErrorsUiState(
            selectedFilter = filter,
            todayIst = todayIst,
            dueToday = due,
            upcoming = upcoming,
            archive = archive,
            subjects = subjects,
            chapters = chapters.filter { it.status != ChapterStatus.DELETED_2028.name },
            isSavingPhoto = isSaving
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = ErrorsUiState(todayIst = todayIst)
    )

    fun selectFilter(filter: ErrorsFilter) {
        filterState.value = filter
    }

    fun captureError(
        subjectId: String,
        chapterId: String,
        promptRef: String,
        mistakeType: MistakeType,
        note: String,
        photoUri: Uri?
    ) {
        if (promptRef.isBlank()) return
        viewModelScope.launch {
            savingPhoto.value = photoUri != null
            val savedPath = if (photoUri != null) {
                runCatching { errorPhotoStorage.saveCompressedPhoto(photoUri) }.getOrNull()
            } else {
                null
            }
            savingPhoto.value = false
            errorRepository.createError(
                subjectId = SubjectId(subjectId),
                chapterId = ChapterId(chapterId.ifBlank { "general" }),
                promptRef = promptRef,
                mistakeType = mistakeType,
                note = note,
                photoLocalPath = savedPath,
                createdDateIst = todayIst
            )
        }
    }

    fun recordResolveAttempt(errorId: String, outcome: ResolveOutcome) {
        viewModelScope.launch {
            errorRepository.recordAttempt(errorId, outcome, todayIst)
        }
    }
}
