package com.example.data

import android.net.Uri
import com.example.model.LessonEntity
import kotlinx.coroutines.flow.Flow

class LessonRepository(
  private val lessonDao: LessonDao,
  private val fileStorage: LessonFileStorage,
) {
  val allLessons: Flow<List<LessonEntity>> = lessonDao.getAllLessons()

  fun lessonsForTrackAndSubject(trackId: String, subjectId: String): Flow<List<LessonEntity>> =
    lessonDao.getLessonsByTrackAndSubject(trackId, subjectId)

  fun lessonById(id: Long): Flow<LessonEntity?> = lessonDao.getLessonById(id)

  suspend fun inspectAttachment(uri: Uri): PickedFileMeta = fileStorage.inspectUri(uri)

  suspend fun addLesson(
    trackId: String,
    subjectId: String,
    title: String,
    description: String,
    attachmentUri: Uri?,
  ): Long {
    val attachment = attachmentUri?.let { fileStorage.copyUriToPrivateStorage(it) }
    val entity =
      LessonEntity(
        trackId = trackId,
        subjectId = subjectId,
        title = title.trim(),
        description = description.trim(),
        fileName = attachment?.fileName.orEmpty(),
        fileMimeType = attachment?.mimeType.orEmpty(),
        localFilePath = attachment?.localFilePath.orEmpty(),
        fileSizeBytes = attachment?.sizeBytes ?: 0L,
      )
    return lessonDao.insertLesson(entity)
  }

  suspend fun setCompleted(lessonId: Long, completed: Boolean) {
    lessonDao.updateCompleted(lessonId, completed)
  }

  suspend fun deleteLesson(lesson: LessonEntity) {
    lessonDao.deleteLesson(lesson)
    fileStorage.deleteLocalFile(lesson.localFilePath)
  }

  suspend fun readTextFile(path: String): String = fileStorage.readTextContent(path)

  fun getShareableUri(path: String): Uri? = fileStorage.createShareableUri(path)
}
