package com.example.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Article
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.model.FoundationalSubjects
import com.example.model.LessonEntity
import com.example.ui.components.ConfirmDeleteLessonDialog
import com.example.ui.components.FriendlyEmptyState
import com.example.ui.components.LessonCountPill
import com.example.ui.components.formatFileSize
import com.example.ui.components.lessonTypeLabel
import com.example.ui.theme.CompletedContainer
import com.example.ui.theme.CompletedGreen
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LessonViewerScreen(
  lesson: LessonEntity?,
  onBackClick: () -> Unit,
  onToggleCompleted: (LessonEntity) -> Unit,
  onDeleteLesson: (LessonEntity) -> Unit,
  onReadTextFile: suspend (String) -> String,
  onGetShareableUri: (String) -> Uri?,
) {
  val snackbarHostState = remember { SnackbarHostState() }
  val coroutineScope = rememberCoroutineScope()
  val context = LocalContext.current
  var showDeleteDialog by remember { mutableStateOf(false) }

  if (lesson != null && showDeleteDialog) {
    ConfirmDeleteLessonDialog(
      lessonTitle = lesson.title,
      onConfirm = {
        showDeleteDialog = false
        onDeleteLesson(lesson)
        onBackClick()
      },
      onDismiss = { showDeleteDialog = false },
    )
  }

  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
    snackbarHost = { SnackbarHost(snackbarHostState) },
    topBar = {
      TopAppBar(
        title = {
          val subjectName = lesson?.let { FoundationalSubjects.byId(it.subjectId).name } ?: "Lesson"
          Text(text = subjectName, maxLines = 1, overflow = TextOverflow.Ellipsis)
        },
        navigationIcon = {
          IconButton(
            onClick = onBackClick,
            modifier = Modifier.testTag("lesson_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
              contentDescription = stringResource(R.string.back_cd),
            )
          }
        },
        actions = {
          if (lesson != null) {
            FilledTonalButton(
              onClick = { onToggleCompleted(lesson) },
              modifier = Modifier.testTag("viewer_toggle_completed_button"),
            ) {
              Icon(
                imageVector =
                  if (lesson.isCompleted) Icons.Rounded.CheckCircle
                  else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = null,
                tint =
                  if (lesson.isCompleted) CompletedGreen else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text =
                  if (lesson.isCompleted) stringResource(R.string.completed_label)
                  else stringResource(R.string.mark_completed)
              )
            }
            IconButton(
              onClick = { showDeleteDialog = true },
              modifier = Modifier.testTag("viewer_delete_button"),
            ) {
              Icon(
                imageVector = Icons.Rounded.DeleteOutline,
                contentDescription = "Delete lesson",
                tint = MaterialTheme.colorScheme.error,
              )
            }
          }
        },
        colors =
          TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
          ),
      )
    },
  ) { innerPadding ->
    if (lesson == null) {
      Box(
        modifier = Modifier.fillMaxSize().padding(innerPadding),
        contentAlignment = Alignment.Center,
      ) {
        CircularProgressIndicator()
      }
      return@Scaffold
    }

    val subject = FoundationalSubjects.byId(lesson.subjectId)

    val pdfPages by
      produceState<PdfLoadState>(
        initialValue = if (lesson.isPdf && lesson.hasAttachment) PdfLoadState.Loading else PdfLoadState.None,
        key1 = lesson.localFilePath,
      ) {
        if (lesson.isPdf && lesson.hasAttachment) {
          value = loadPdfPages(lesson.localFilePath)
        }
      }

    var textContent by remember(lesson.localFilePath) { mutableStateOf<String?>(null) }
    LaunchedEffect(lesson.localFilePath) {
      if (lesson.isText && lesson.hasAttachment) {
        textContent = runCatching { onReadTextFile(lesson.localFilePath) }.getOrNull()
      }
    }

    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      LazyColumn(
        modifier = Modifier.widthIn(max = 820.dp).fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        item {
          Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          ) {
            Column(modifier = Modifier.fillMaxWidth().padding(18.dp)) {
              Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
              ) {
                val track = com.example.model.FoundationTracks.byId(lesson.trackId)
                LessonCountPill(
                  text = track.title,
                  containerColor = track.containerColor,
                  contentColor = track.accentColor,
                )
                LessonCountPill(
                  text = subject.name,
                  containerColor = subject.containerColor,
                  contentColor = subject.accentColor,
                )
                LessonCountPill(text = lessonTypeLabel(lesson))
                if (lesson.isCompleted) {
                  LessonCountPill(
                    text = stringResource(R.string.completed_label),
                    containerColor = CompletedContainer,
                    contentColor = CompletedGreen,
                  )
                }
              }
              Spacer(modifier = Modifier.height(12.dp))
              Text(
                text = lesson.title,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onSurface,
              )
              if (lesson.description.isNotBlank()) {
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                  text = lesson.description,
                  style = MaterialTheme.typography.bodyLarge,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }

        when {
          !lesson.hasAttachment -> {
            item {
              FriendlyEmptyState(
                icon = Icons.AutoMirrored.Rounded.Article,
                title = lesson.title,
                subtitle =
                  lesson.description.ifBlank { stringResource(R.string.no_attachment_message) },
              )
            }
          }

          lesson.isVideo -> {
            item { LocalVideoPlayerCard(filePath = lesson.localFilePath, fileName = lesson.fileName) }
          }

          lesson.isPdf -> {
            when (val state = pdfPages) {
              PdfLoadState.Loading -> {
                item {
                  Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                  ) {
                    Row(
                      modifier = Modifier.fillMaxWidth().padding(24.dp),
                      horizontalArrangement = Arrangement.Center,
                      verticalAlignment = Alignment.CenterVertically,
                    ) {
                      CircularProgressIndicator(modifier = Modifier.size(22.dp), strokeWidth = 2.5.dp)
                      Spacer(modifier = Modifier.width(12.dp))
                      Text(text = "Loading PDF pages...")
                    }
                  }
                }
              }
              is PdfLoadState.Error -> {
                item {
                  ExternalFileFallbackCard(
                    fileName = lesson.fileName,
                    sizeBytes = lesson.fileSizeBytes,
                    onOpenExternal = {
                      openExternalFile(
                        context = context,
                        filePath = lesson.localFilePath,
                        mimeType = lesson.fileMimeType,
                        getUri = onGetShareableUri,
                        onError = { msg -> coroutineScope.launch { snackbarHostState.showSnackbar(msg) } },
                      )
                    },
                  )
                }
              }
              is PdfLoadState.Success -> {
                itemsIndexed(state.pages) { index, bitmap ->
                  Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = Color.White,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    tonalElevation = 1.dp,
                  ) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                      Text(
                        text = "Page ${index + 1} of ${state.pages.size}",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFF475569),
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
                      )
                      Image(
                        bitmap = bitmap,
                        contentDescription = "PDF page ${index + 1}",
                        contentScale = ContentScale.FillWidth,
                        modifier = Modifier.fillMaxWidth(),
                      )
                    }
                  }
                }
              }
              PdfLoadState.None -> Unit
            }
          }

          lesson.isText -> {
            item {
              Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
              ) {
                Column(modifier = Modifier.fillMaxWidth().padding(18.dp)) {
                  if (lesson.fileName.isNotBlank()) {
                    Text(
                      text = lesson.fileName,
                      style = MaterialTheme.typography.labelLarge,
                      color = MaterialTheme.colorScheme.primary,
                    )
                    Spacer(modifier = Modifier.height(10.dp))
                  }
                  Text(
                    text = textContent ?: "Loading notes...",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                  )
                }
              }
            }
          }

          else -> {
            item {
              ExternalFileFallbackCard(
                fileName = lesson.fileName,
                sizeBytes = lesson.fileSizeBytes,
                onOpenExternal = {
                  openExternalFile(
                    context = context,
                    filePath = lesson.localFilePath,
                    mimeType = lesson.fileMimeType,
                    getUri = onGetShareableUri,
                    onError = { msg -> coroutineScope.launch { snackbarHostState.showSnackbar(msg) } },
                  )
                },
              )
            }
          }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
      }
    }
  }
}

@Composable
private fun LocalVideoPlayerCard(filePath: String, fileName: String) {
  var videoViewRef by remember { mutableStateOf<VideoView?>(null) }

  DisposableEffect(filePath) {
    onDispose { videoViewRef?.stopPlayback() }
  }

  Surface(
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
      Box(
        modifier =
          Modifier.fillMaxWidth()
            .aspectRatio(16f / 9f)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF101820)),
        contentAlignment = Alignment.Center,
      ) {
        AndroidView(
          factory = { ctx ->
            VideoView(ctx).apply {
              val controller = MediaController(ctx)
              controller.setAnchorView(this)
              setMediaController(controller)
              setVideoPath(filePath)
              setOnPreparedListener { mediaPlayer ->
                mediaPlayer.isLooping = false
                start()
              }
              videoViewRef = this
            }
          },
          modifier = Modifier.fillMaxSize(),
        )
      }
      if (fileName.isNotBlank()) {
        Spacer(modifier = Modifier.height(10.dp))
        Text(
          text = fileName,
          style = MaterialTheme.typography.labelMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
          modifier = Modifier.padding(horizontal = 4.dp),
        )
      }
    }
  }
}

@Composable
private fun ExternalFileFallbackCard(
  fileName: String,
  sizeBytes: Long,
  onOpenExternal: () -> Unit,
) {
  Surface(
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(20.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Icon(
        imageVector = Icons.Rounded.Description,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(40.dp),
      )
      Spacer(modifier = Modifier.height(12.dp))
      Text(
        text = fileName.ifBlank { "Study Document" },
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      val sizeText = formatFileSize(sizeBytes)
      if (sizeText.isNotBlank()) {
        Spacer(modifier = Modifier.height(4.dp))
        Text(
          text = sizeText,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }
      Spacer(modifier = Modifier.height(16.dp))
      Button(onClick = onOpenExternal, modifier = Modifier.testTag("open_external_button")) {
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(
          text = stringResource(R.string.open_external_app),
          fontWeight = FontWeight.SemiBold,
        )
      }
    }
  }
}

private sealed interface PdfLoadState {
  data object None : PdfLoadState

  data object Loading : PdfLoadState

  data class Success(val pages: List<ImageBitmap>) : PdfLoadState

  data object Error : PdfLoadState
}

private suspend fun loadPdfPages(path: String): PdfLoadState =
  withContext(Dispatchers.IO) {
    runCatching {
        val file = File(path)
        if (!file.exists()) return@runCatching PdfLoadState.Error
        ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
          PdfRenderer(pfd).use { renderer ->
            val count = renderer.pageCount.coerceAtMost(30)
            val pages =
              (0 until count).map { idx ->
                renderer.openPage(idx).use { page ->
                  val maxWidth = 1080
                  val scale = maxWidth.toFloat() / page.width.coerceAtLeast(1)
                  val targetW = maxWidth
                  val targetH = (page.height * scale).toInt().coerceAtLeast(1)
                  val bitmap = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888)
                  val canvas = Canvas(bitmap)
                  canvas.drawColor(AndroidColor.WHITE)
                  page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                  bitmap.asImageBitmap()
                }
              }
            PdfLoadState.Success(pages)
          }
        }
      }
      .getOrElse { PdfLoadState.Error }
  }

private fun openExternalFile(
  context: android.content.Context,
  filePath: String,
  mimeType: String,
  getUri: (String) -> Uri?,
  onError: (String) -> Unit,
) {
  val uri = getUri(filePath)
  if (uri == null) {
    onError("File could not be found on this device.")
    return
  }
  val intent =
    Intent(Intent.ACTION_VIEW).apply {
      setDataAndType(uri, mimeType.ifBlank { "*/*" })
      addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
  runCatching { context.startActivity(intent) }
    .onFailure { onError("No compatible app is installed to open this file type.") }
}
