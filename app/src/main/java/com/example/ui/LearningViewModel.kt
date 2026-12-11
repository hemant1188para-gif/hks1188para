package com.example.ui

import android.content.Intent
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.FirestoreRepository
import com.example.data.OfflineLessonManager
import com.example.model.FoundationTracks
import com.example.model.FoundationalSubjects
import com.example.model.Lesson
import com.example.model.LessonContentType
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestoreException
import java.io.File
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class LessonItem(
  val lesson: Lesson,
  val isCompleted: Boolean,
)

sealed interface LessonsUiState {
  data object Loading : LessonsUiState

  data class Success(val items: List<LessonItem>) : LessonsUiState

  data class Error(val message: String) : LessonsUiState
}

data class PublishFormState(
  val selectedTrackId: String = FoundationTracks.BASIC_ID,
  val selectedSubjectId: String = FoundationalSubjects.all.first().id,
  val selectedType: LessonContentType = LessonContentType.VIDEO,
  val title: String = "",
  val resourceUrl: String = "",
  val description: String = "",
  val isSaving: Boolean = false,
  val feedbackMessage: String? = null,
  val isError: Boolean = false,
)

class LearningViewModel(
  private val repository: FirestoreRepository,
  private val offlineManager: OfflineLessonManager,
  private val currentUserId: String,
  initialIsAdmin: Boolean,
) : ViewModel() {

  val isAdmin: StateFlow<Boolean> =
    repository
      .observeIsAdmin(FirebaseAuth.getInstance().currentUser)
      .catch { error ->
        if (error is CancellationException) throw error
        emit(initialIsAdmin)
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = initialIsAdmin,
      )

  val lessonsState: StateFlow<LessonsUiState> =
    combine(
        repository.observePublishedLessons(),
        repository.observeUserProgress(currentUserId),
      ) { lessons, progressMap ->
        lessons.map { lesson ->
          LessonItem(
            lesson = lesson,
            isCompleted = progressMap[lesson.id] == true,
          )
        }
      }
      .map<List<LessonItem>, LessonsUiState> { LessonsUiState.Success(it) }
      .catch { error ->
        val firestoreError =
          generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
        if (firestoreError == null && error is CancellationException) throw error
        val rootError = firestoreError ?: error
        Log.w(TAG, "Error observing lessons", rootError)
        emit(LessonsUiState.Error(rootError.localizedMessage ?: "Failed to load lessons"))
      }
      .stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
        initialValue = LessonsUiState.Loading,
      )

  private val _formState = MutableStateFlow(PublishFormState())
  val formState: StateFlow<PublishFormState> = _formState.asStateFlow()

  private val _downloadedLessonIds = MutableStateFlow(offlineManager.listDownloadedIds())
  val downloadedLessonIds: StateFlow<Set<String>> = _downloadedLessonIds.asStateFlow()

  private val _downloadProgress = MutableStateFlow<Map<String, Int?>>(emptyMap())
  val downloadProgress: StateFlow<Map<String, Int?>> = _downloadProgress.asStateFlow()

  private val _downloadError = MutableStateFlow<Pair<String, String>?>(null)
  val downloadError: StateFlow<Pair<String, String>?> = _downloadError.asStateFlow()

  fun lessonItemById(lessonId: String): Flow<LessonItem?> =
    lessonsState.map { state ->
      (state as? LessonsUiState.Success)?.items?.firstOrNull { it.lesson.id == lessonId }
    }

  fun localFileForLesson(lessonId: String): File? = offlineManager.getLocalFile(lessonId)

  fun createOpenDownloadedFileIntent(file: File, contentType: LessonContentType): Intent? =
    offlineManager.createOpenFileIntent(file, contentType)

  fun clearDownloadError() {
    _downloadError.value = null
  }

  fun downloadLesson(lesson: Lesson) {
    if (lesson.id.isBlank() || _downloadProgress.value.containsKey(lesson.id)) return
    _downloadError.value = null
    viewModelScope.launch {
      _downloadProgress.update { it + (lesson.id to null) }
      val result =
        offlineManager.downloadLesson(lesson) { percent ->
          _downloadProgress.update { it + (lesson.id to percent) }
        }
      _downloadProgress.update { it - lesson.id }
      _downloadedLessonIds.value = offlineManager.listDownloadedIds()
      if (result.isFailure) {
        _downloadError.value =
          lesson.id to (result.exceptionOrNull()?.localizedMessage ?: "Download failed.")
      }
    }
  }

  fun removeDownload(lessonId: String) {
    offlineManager.deleteDownload(lessonId)
    _downloadedLessonIds.value = offlineManager.listDownloadedIds()
  }

  fun preselectTrack(trackId: String) {
    _formState.update {
      it.copy(selectedTrackId = trackId, feedbackMessage = null, isError = false)
    }
  }

  fun preselectSubject(subjectId: String) {
    _formState.update {
      it.copy(selectedSubjectId = subjectId, feedbackMessage = null, isError = false)
    }
  }

  fun preselectTrackAndSubject(trackId: String, subjectId: String) {
    _formState.update {
      it.copy(
        selectedTrackId = trackId,
        selectedSubjectId = subjectId,
        feedbackMessage = null,
        isError = false,
      )
    }
  }

  fun selectContentType(type: LessonContentType) {
    _formState.update {
      it.copy(selectedType = type, feedbackMessage = null, isError = false)
    }
  }

  fun updateTitle(title: String) {
    _formState.update { it.copy(title = title, feedbackMessage = null, isError = false) }
  }

  fun updateResourceUrl(url: String) {
    _formState.update { it.copy(resourceUrl = url, feedbackMessage = null, isError = false) }
  }

  fun updateDescription(description: String) {
    _formState.update { it.copy(description = description, feedbackMessage = null, isError = false) }
  }

  fun clearForm() {
    _formState.update {
      PublishFormState(
        selectedTrackId = it.selectedTrackId,
        selectedSubjectId = it.selectedSubjectId,
        selectedType = it.selectedType,
      )
    }
  }

  fun publishLesson(
    emptyTitleError: String,
    invalidUrlError: String,
    savedMessage: String,
  ) {
    if (!isAdmin.value) {
      _formState.update {
        it.copy(
          feedbackMessage = "Only the verified instructor admin can publish lessons.",
          isError = true,
        )
      }
      return
    }
    val current = _formState.value
    if (current.title.isBlank()) {
      _formState.update { it.copy(feedbackMessage = emptyTitleError, isError = true) }
      return
    }
    val urlTrimmed = current.resourceUrl.trim()
    val requiresUrl = current.selectedType != LessonContentType.NOTE
    val validUrl = com.example.security.UrlSecurityValidator.isSafeHttpsUrl(urlTrimmed)
    if ((requiresUrl && !validUrl) || (urlTrimmed.isNotEmpty() && !validUrl)) {
      _formState.update { it.copy(feedbackMessage = invalidUrlError, isError = true) }
      return
    }
    if (current.isSaving) return

    viewModelScope.launch {
      _formState.update { it.copy(isSaving = true, feedbackMessage = null, isError = false) }
      val result =
        repository.publishLesson(
          trackId = current.selectedTrackId,
          subjectId = current.selectedSubjectId,
          title = current.title,
          description = current.description,
          contentType = current.selectedType,
          resourceUrl = urlTrimmed,
        )
      if (result.isSuccess) {
        _formState.update {
          PublishFormState(
            selectedTrackId = current.selectedTrackId,
            selectedSubjectId = current.selectedSubjectId,
            selectedType = current.selectedType,
            feedbackMessage = savedMessage,
            isError = false,
          )
        }
      } else {
        _formState.update {
          it.copy(
            isSaving = false,
            feedbackMessage =
              result.exceptionOrNull()?.localizedMessage ?: "Could not publish lesson.",
            isError = true,
          )
        }
      }
    }
  }

  fun toggleCompleted(item: LessonItem) {
    viewModelScope.launch {
      repository.setLessonCompleted(currentUserId, item.lesson.id, !item.isCompleted)
    }
  }

  fun deleteLesson(lessonId: String) {
    if (!isAdmin.value) return
    viewModelScope.launch {
      repository.deleteLesson(lessonId)
      offlineManager.deleteDownload(lessonId)
      _downloadedLessonIds.value = offlineManager.listDownloadedIds()
    }
  }

  private companion object {
    const val TAG = "LearningVM"
    const val STOP_TIMEOUT_MILLIS = 5_000L
  }
}
