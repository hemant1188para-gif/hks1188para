package com.example.data

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import androidx.core.content.FileProvider
import java.io.File
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class CopiedAttachment(
  val fileName: String,
  val mimeType: String,
  val localFilePath: String,
  val sizeBytes: Long,
)

data class PickedFileMeta(
  val fileName: String,
  val mimeType: String,
  val sizeBytes: Long,
)

class LessonFileStorage(private val context: Context) {

  private fun lessonsDir(): File {
    val dir = File(context.filesDir, "lessons")
    if (!dir.exists()) {
      dir.mkdirs()
    }
    return dir
  }

  suspend fun inspectUri(uri: Uri): PickedFileMeta =
    withContext(Dispatchers.IO) {
      val resolver = context.contentResolver
      val mimeType = resolver.getType(uri).orEmpty()
      var displayName = "study_file"
      var sizeBytes = 0L

      resolver.query(uri, null, null, null, null)?.use { cursor ->
        if (cursor.moveToFirst()) {
          val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
          val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
          if (nameIdx >= 0) {
            cursor.getString(nameIdx)?.takeIf { it.isNotBlank() }?.let { displayName = it }
          }
          if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
            sizeBytes = cursor.getLong(sizeIdx)
          }
        }
      }

      PickedFileMeta(fileName = displayName, mimeType = mimeType, sizeBytes = sizeBytes)
    }

  suspend fun copyUriToPrivateStorage(uri: Uri): CopiedAttachment =
    withContext(Dispatchers.IO) {
      val meta = inspectUri(uri)
      val safeName = meta.fileName.replace(Regex("[^a-zA-Z0-9._-]"), "_")
      val destFile = File(lessonsDir(), "${UUID.randomUUID()}_$safeName")

      context.contentResolver.openInputStream(uri)?.use { input ->
        destFile.outputStream().use { output -> input.copyTo(output) }
      } ?: error("Could not read selected file")

      CopiedAttachment(
        fileName = meta.fileName,
        mimeType = meta.mimeType,
        localFilePath = destFile.absolutePath,
        sizeBytes = destFile.length(),
      )
    }

  suspend fun deleteLocalFile(path: String) =
    withContext(Dispatchers.IO) {
      if (path.isBlank()) return@withContext
      val file = File(path)
      if (file.exists()) {
        file.delete()
      }
    }

  suspend fun readTextContent(path: String): String =
    withContext(Dispatchers.IO) {
      val file = File(path)
      if (!file.exists()) return@withContext ""
      file.readText()
    }

  fun createShareableUri(path: String): Uri? {
    val file = File(path)
    if (!file.exists()) return null
    return FileProvider.getUriForFile(
      context,
      "${context.packageName}.fileprovider",
      file,
    )
  }
}
