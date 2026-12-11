package com.example.ui

import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.LessonRepository
import com.example.data.PickedFileMeta
import com.example.model.FoundationTracks
import com.example.model.FoundationalSubjects
import com.example.model.LessonEntity
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ManagerFormState(
  val selectedTrackId: String = FoundationTracks.BASIC_ID,
  val selectedSubjectId: String = FoundationalSubjects.all.first().id,
  val title: String = "",
  val description: String = "",
  val attachedUri: Uri? = null,
  val attachedMeta: PickedFileMeta? = null,
  val isSaving: Boolean = false,
  val feedbackMessage: String? = null,
  val isError: Boolean = false,
)

class LearningViewModel(private val repository: LessonRepository) : ViewModel() {

  val allLessons: StateFlow<List<LessonEntity>> =
    repository.allLessons.stateIn(
      scope = viewModelScope,
      started = SharingStarted.WhileSubscribed(5_000),
      initialValue = emptyList(),
    )

  private val _formState = MutableStateFlow(ManagerFormState())
  val formState: StateFlow<ManagerFormState> = _formState.asStateFlow()

  fun lessonsForTrackAndSubject(trackId: String, subjectId: String): Flow<List<LessonEntity>> =
    repository.lessonsForTrackAndSubject(trackId, subjectId)

  fun lessonById(lessonId: Long): Flow<LessonEntity?> = repository.lessonById(lessonId)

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

  fun updateTitle(title: String) {
    _formState.update { it.copy(title = title, feedbackMessage = null, isError = false) }
  }

  fun updateDescription(description: String) {
    _formState.update { it.copy(description = description, feedbackMessage = null, isError = false) }
  }

  fun attachFile(uri: Uri?) {
    if (uri == null) return
    viewModelScope.launch {
      val meta = runCatching { repository.inspectAttachment(uri) }.getOrNull()
      _formState.update {
        it.copy(
          attachedUri = uri,
          attachedMeta = meta,
          feedbackMessage = null,
          isError = false,
        )
      }
    }
  }

  fun removeAttachment() {
    _formState.update { it.copy(attachedUri = null, attachedMeta = null) }
  }

  fun clearForm() {
    _formState.update {
      ManagerFormState(
        selectedTrackId = it.selectedTrackId,
        selectedSubjectId = it.selectedSubjectId,
      )
    }
  }

  fun saveLesson(emptyTitleError: String, savedMessage: String, onSaved: () -> Unit = {}) {
    val current = _formState.value
    if (current.title.isBlank()) {
      _formState.update { it.copy(feedbackMessage = emptyTitleError, isError = true) }
      return
    }
    if (current.isSaving) return

    viewModelScope.launch {
      _formState.update { it.copy(isSaving = true, feedbackMessage = null, isError = false) }
      val result = runCatching {
        repository.addLesson(
          trackId = current.selectedTrackId,
          subjectId = current.selectedSubjectId,
          title = current.title,
          description = current.description,
          attachmentUri = current.attachedUri,
        )
      }
      if (result.isSuccess) {
        _formState.update {
          ManagerFormState(
            selectedTrackId = current.selectedTrackId,
            selectedSubjectId = current.selectedSubjectId,
            feedbackMessage = savedMessage,
            isError = false,
          )
        }
        onSaved()
      } else {
        _formState.update {
          it.copy(
            isSaving = false,
            feedbackMessage =
              result.exceptionOrNull()?.localizedMessage ?: "Could not save this lesson.",
            isError = true,
          )
        }
      }
    }
  }

  fun toggleCompleted(lesson: LessonEntity) {
    viewModelScope.launch { repository.setCompleted(lesson.id, !lesson.isCompleted) }
  }

  fun deleteLesson(lesson: LessonEntity) {
    viewModelScope.launch { repository.deleteLesson(lesson) }
  }

  suspend fun readTextFile(path: String): String = repository.readTextFile(path)

  fun getShareableUri(path: String): Uri? = repository.getShareableUri(path)

  companion object {
    fun factory(repository: LessonRepository): ViewModelProvider.Factory =
      object : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
          return LearningViewModel(repository) as T
        }
      }
  }
}
