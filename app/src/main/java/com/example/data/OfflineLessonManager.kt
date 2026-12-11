package com.example.data

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.example.model.Lesson
import com.example.model.LessonContentType
import com.example.security.UrlSecurityValidator
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext

class OfflineLessonManager(private val context: Context) {

  private val appContext = context.applicationContext
  private val offlineDir: File by lazy {
    File(appContext.filesDir, OFFLINE_DIR_NAME).apply {
      if (!exists()) mkdirs()
    }
  }

  fun listDownloadedIds(): Set<String> {
    val files = offlineDir.listFiles() ?: return emptySet()
    return files
      .asSequence()
      .filter { it.isFile && !it.name.endsWith(".part") }
      .map { it.nameWithoutExtension }
      .filter { SAFE_ID_REGEX.matches(it) }
      .toSet()
  }

  fun getLocalFile(lessonId: String): File? {
    if (!SAFE_ID_REGEX.matches(lessonId)) return null
    val match =
      offlineDir.listFiles()?.firstOrNull {
        it.isFile && !it.name.endsWith(".part") && it.nameWithoutExtension == lessonId
      } ?: return null
    return if (isConfinedInsideOfflineDir(match)) match else null
  }

  fun deleteDownload(lessonId: String): Boolean {
    val existing = getLocalFile(lessonId) ?: return false
    return existing.delete()
  }

  fun createOpenFileIntent(file: File, contentType: LessonContentType): Intent? {
    if (!file.exists() || !isConfinedInsideOfflineDir(file)) return null
    val uri: Uri =
      FileProvider.getUriForFile(appContext, "${appContext.packageName}.fileprovider", file)
    val mimeType =
      when {
        file.extension.equals("pdf", ignoreCase = true) || contentType == LessonContentType.PDF ->
          "application/pdf"
        file.extension.equals("webm", ignoreCase = true) -> "video/webm"
        file.extension.equals("mp4", ignoreCase = true) || contentType == LessonContentType.VIDEO ->
          "video/mp4"
        else -> "*/*"
      }
    return Intent(Intent.ACTION_VIEW).apply {
      setDataAndType(uri, mimeType)
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
  }

  suspend fun downloadLesson(
    lesson: Lesson,
    onProgress: (Int?) -> Unit,
  ): Result<File> =
    withContext(Dispatchers.IO) {
      var tempFile: File? = null
      try {
        require(SAFE_ID_REGEX.matches(lesson.id)) { "Invalid lesson identifier." }
        val initialUrl = lesson.resourceUrl.trim()
        require(UrlSecurityValidator.isSafeHttpsUrl(initialUrl)) {
          "Only verified public https:// links can be downloaded."
        }

        val connection = openValidatedHttpsConnection(initialUrl)
        try {
          val mimeType = connection.contentType?.substringBefore(';')?.trim()?.lowercase(Locale.US)
          if (mimeType == "text/html" || mimeType == "application/xhtml+xml") {
            return@withContext Result.failure(
              IllegalArgumentException(
                "This link opens a web page rather than a direct video or PDF file. Use Watch Video / Open Link instead."
              )
            )
          }

          val contentLength = connection.contentLengthLong
          if (contentLength > MAX_DOWNLOAD_BYTES) {
            return@withContext Result.failure(
              IllegalArgumentException("File exceeds the 250 MB offline download limit.")
            )
          }

          val extension = resolveSafeExtension(lesson, connection.url.toString(), mimeType)
          val finalFile = File(offlineDir, "${lesson.id}.$extension")
          val partFile = File(offlineDir, "${lesson.id}.$extension.part")
          tempFile = partFile

          require(isConfinedInsideOfflineDir(finalFile) && isConfinedInsideOfflineDir(partFile)) {
            "Unsafe download destination."
          }

          // Remove any previous downloaded variant for this lesson ID
          offlineDir
            .listFiles()
            ?.filter { it.nameWithoutExtension == lesson.id && it != partFile }
            ?.forEach { it.delete() }

          var totalRead = 0L
          var lastReportedPercent = -1
          connection.inputStream.use { input ->
            FileOutputStream(partFile).use { output ->
              val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
              while (true) {
                coroutineContext.ensureActive()
                val bytes = input.read(buffer)
                if (bytes < 0) break
                totalRead += bytes
                if (totalRead > MAX_DOWNLOAD_BYTES) {
                  throw IllegalArgumentException("Download exceeded the 250 MB safety limit.")
                }
                output.write(buffer, 0, bytes)
                if (contentLength > 0L) {
                  val percent = ((totalRead * 100L) / contentLength).toInt().coerceIn(0, 100)
                  if (percent != lastReportedPercent) {
                    lastReportedPercent = percent
                    onProgress(percent)
                  }
                } else if (lastReportedPercent == -1) {
                  lastReportedPercent = 0
                  onProgress(null)
                }
              }
              output.flush()
            }
          }

          if (totalRead <= 0L) {
            partFile.delete()
            return@withContext Result.failure(IllegalStateException("Downloaded file was empty."))
          }

          if (finalFile.exists()) finalFile.delete()
          if (!partFile.renameTo(finalFile)) {
            partFile.copyTo(finalFile, overwrite = true)
            partFile.delete()
          }
          onProgress(100)
          Result.success(finalFile)
        } finally {
          connection.disconnect()
        }
      } catch (e: Exception) {
        tempFile?.delete()
        Result.failure(e)
      }
    }

  private fun openValidatedHttpsConnection(initialUrl: String): HttpURLConnection {
    var currentUrl = initialUrl
    repeat(MAX_REDIRECTS + 1) { attempt ->
      require(UrlSecurityValidator.isSafeHttpsUrl(currentUrl)) {
        "Blocked unsafe redirect target."
      }
      val conn = (URL(currentUrl).openConnection() as HttpURLConnection).apply {
        instanceFollowRedirects = false
        connectTimeout = CONNECT_TIMEOUT_MS
        readTimeout = READ_TIMEOUT_MS
        requestMethod = "GET"
      }
      val code = conn.responseCode
      if (code in 300..399) {
        val location = conn.getHeaderField("Location")?.trim().orEmpty()
        conn.disconnect()
        if (attempt == MAX_REDIRECTS || location.isEmpty()) {
          throw IllegalStateException("Too many redirects while downloading file.")
        }
        val resolved = URL(URL(currentUrl), location).toString()
        require(UrlSecurityValidator.isSafeHttpsUrl(resolved)) {
          "Redirected to an unsafe non-HTTPS or restricted address."
        }
        currentUrl = resolved
      } else if (code in 200..299) {
        return conn
      } else {
        conn.disconnect()
        throw IllegalStateException("Download failed with server status $code.")
      }
    }
    throw IllegalStateException("Unable to reach download server.")
  }

  private fun resolveSafeExtension(
    lesson: Lesson,
    finalUrl: String,
    mimeType: String?,
  ): String {
    val cleanPath = finalUrl.substringBefore('?').substringBefore('#').lowercase(Locale.US)
    return when {
      mimeType == "application/pdf" || cleanPath.endsWith(".pdf") -> "pdf"
      mimeType == "video/webm" || cleanPath.endsWith(".webm") -> "webm"
      mimeType == "video/mp4" || cleanPath.endsWith(".mp4") -> "mp4"
      lesson.typeEnum == LessonContentType.VIDEO -> "mp4"
      lesson.typeEnum == LessonContentType.PDF -> "pdf"
      else -> "dat"
    }
  }

  private fun isConfinedInsideOfflineDir(file: File): Boolean {
    val baseCanonical = offlineDir.canonicalPath
    val targetCanonical = file.canonicalPath
    return targetCanonical.startsWith(baseCanonical + File.separator)
  }

  companion object {
    private const val OFFLINE_DIR_NAME = "offline_lessons"
    private const val MAX_REDIRECTS = 3
    private const val CONNECT_TIMEOUT_MS = 15_000
    private const val READ_TIMEOUT_MS = 30_000
    private const val MAX_DOWNLOAD_BYTES = 250L * 1024L * 1024L
    private val SAFE_ID_REGEX = Regex("^[a-zA-Z0-9_\\-]+$")
  }
}
