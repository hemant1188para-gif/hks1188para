package com.example.model

import android.net.Uri
import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class LessonContentType(val value: String, val label: String) {
  VIDEO("video", "Video"),
  PDF("pdf", "PDF"),
  LINK("link", "Study Link"),
  NOTE("note", "Notes");

  companion object {
    fun fromValue(raw: String): LessonContentType =
      entries.firstOrNull { it.value == raw } ?: NOTE
  }
}

@Keep
@IgnoreExtraProperties
data class Lesson(
  @DocumentId val id: String = "",
  val trackId: String = FoundationTracks.BASIC_ID,
  val subjectId: String = "science",
  val title: String = "",
  val description: String = "",
  val contentType: String = LessonContentType.NOTE.value,
  val resourceUrl: String = "",
  val published: Boolean = true,
  val authorId: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val typeEnum: LessonContentType
    get() = LessonContentType.fromValue(contentType)

  val hasResourceUrl: Boolean
    get() = resourceUrl.isNotBlank()

  val isDirectVideoStream: Boolean
    get() {
      val safeUri = com.example.security.UrlSecurityValidator.parseSafeHttpsUri(resourceUrl) ?: return false
      val path = safeUri.path ?: return false
      return contentType == LessonContentType.VIDEO.value &&
        (path.endsWith(".mp4", ignoreCase = true) ||
          path.endsWith(".webm", ignoreCase = true) ||
          path.endsWith(".m3u8", ignoreCase = true))
    }

  val isYouTubeUrl: Boolean
    get() {
      val host =
        com.example.security.UrlSecurityValidator.parseSafeHttpsUri(resourceUrl)?.host?.lowercase()
          ?: return false
      return host == "youtube.com" ||
        host.endsWith(".youtube.com") ||
        host == "youtu.be"
    }

  fun youTubeWatchUrl(): String =
    if (isYouTubeUrl) {
      resourceUrl.trim()
    } else {
      val query = Uri.encode(title.ifBlank { "NCERT study" })
      "https://www.youtube.com/results?search_query=$query"
    }
}

@Keep
@IgnoreExtraProperties
data class LessonProgress(
  @DocumentId val lessonId: String = "",
  val completed: Boolean = false,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)
