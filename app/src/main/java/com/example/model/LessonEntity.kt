package com.example.model

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "lessons")
data class LessonEntity(
  @PrimaryKey(autoGenerate = true) val id: Long = 0,
  val trackId: String = FoundationTracks.BASIC_ID,
  val subjectId: String,
  val title: String,
  val description: String,
  val fileName: String = "",
  val fileMimeType: String = "",
  val localFilePath: String = "",
  val fileSizeBytes: Long = 0L,
  val isCompleted: Boolean = false,
  val createdAtMillis: Long = System.currentTimeMillis(),
) {
  val isVideo: Boolean
    get() = fileMimeType.startsWith("video/")

  val isPdf: Boolean
    get() =
      fileMimeType == "application/pdf" || fileName.endsWith(".pdf", ignoreCase = true)

  val isText: Boolean
    get() =
      fileMimeType.startsWith("text/") || fileName.endsWith(".txt", ignoreCase = true)

  val hasAttachment: Boolean
    get() = localFilePath.isNotBlank()
}
