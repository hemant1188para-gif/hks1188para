package com.example.ui.screens

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.MediaController
import android.widget.VideoView
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Article
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.PlayCircleFilled
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.R
import com.example.model.FoundationTracks
import com.example.model.FoundationalSubjects
import com.example.model.LessonContentType
import com.example.security.UrlSecurityValidator
import com.example.ui.LessonItem
import com.example.ui.components.ConfirmDeleteLessonDialog
import com.example.ui.components.FriendlyEmptyState
import com.example.ui.components.LessonCountPill
import com.example.ui.components.lessonTypeLabel
import com.example.ui.theme.CompletedContainer
import com.example.ui.theme.CompletedGreen
import com.example.ui.theme.YouTubeContainer
import com.example.ui.theme.YouTubeRed
import java.io.File
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LessonViewerScreen(
  item: LessonItem?,
  isAdmin: Boolean,
  isDownloaded: Boolean = false,
  isDownloading: Boolean = false,
  downloadProgress: Int? = null,
  localFile: File? = null,
  downloadErrorMessage: String? = null,
  onDismissDownloadError: () -> Unit = {},
  onDownloadClick: () -> Unit = {},
  onRemoveDownloadClick: () -> Unit = {},
  createOpenFileIntent: (File, LessonContentType) -> Intent? = { _, _ -> null },
  onBackClick: () -> Unit,
  onToggleCompleted: (LessonItem) -> Unit,
  onDeleteLesson: (String) -> Unit,
) {
  val snackbarHostState = remember { SnackbarHostState() }
  val coroutineScope = rememberCoroutineScope()
  val context = LocalContext.current
  var showDeleteDialog by remember { mutableStateOf(false) }

  if (item != null && isAdmin && showDeleteDialog) {
    ConfirmDeleteLessonDialog(
      lessonTitle = item.lesson.title,
      onConfirm = {
        showDeleteDialog = false
        onDeleteLesson(item.lesson.id)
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
          val subjectName =
            item?.let { FoundationalSubjects.byId(it.lesson.subjectId).name } ?: "Lesson"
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
          if (item != null) {
            FilledTonalButton(
              onClick = { onToggleCompleted(item) },
              modifier = Modifier.testTag("viewer_toggle_completed_button"),
            ) {
              Icon(
                imageVector =
                  if (item.isCompleted) Icons.Rounded.CheckCircle
                  else Icons.Rounded.RadioButtonUnchecked,
                contentDescription = null,
                tint =
                  if (item.isCompleted) CompletedGreen else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text =
                  if (item.isCompleted) stringResource(R.string.completed_label)
                  else stringResource(R.string.mark_completed)
              )
            }
            if (isAdmin) {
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
          }
        },
        colors =
          TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
          ),
      )
    },
  ) { innerPadding ->
    if (item == null) {
      Box(
        modifier = Modifier.fillMaxSize().padding(innerPadding),
        contentAlignment = Alignment.Center,
      ) {
        CircularProgressIndicator()
      }
      return@Scaffold
    }

    val lesson = item.lesson
    val track = FoundationTracks.byId(lesson.trackId)
    val subject = FoundationalSubjects.byId(lesson.subjectId)
    val hasLocalVideo =
      localFile != null &&
        localFile.exists() &&
        (localFile.extension.equals("mp4", ignoreCase = true) ||
          localFile.extension.equals("webm", ignoreCase = true))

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
                if (item.isCompleted) {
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
          hasLocalVideo || lesson.isDirectVideoStream -> {
            item {
              StreamVideoPlayerCard(
                videoUri =
                  if (hasLocalVideo) Uri.fromFile(localFile)
                  else UrlSecurityValidator.parseSafeHttpsUri(lesson.resourceUrl),
                isPlayingOffline = hasLocalVideo,
                onOpenExternal = {
                  openSafeWebUrl(
                    context = context,
                    url = lesson.resourceUrl,
                    onError = { msg -> coroutineScope.launch { snackbarHostState.showSnackbar(msg) } },
                  )
                },
              )
            }
          }

          lesson.hasResourceUrl -> {
            item {
              val (icon, ctaLabel, subtitle) =
                when (lesson.typeEnum) {
                  LessonContentType.VIDEO ->
                    Triple(
                      Icons.Rounded.PlayCircleFilled,
                      stringResource(R.string.open_video_cta),
                      "Tap below to watch this video lesson.",
                    )
                  LessonContentType.PDF ->
                    Triple(
                      Icons.Rounded.PictureAsPdf,
                      stringResource(R.string.open_pdf_cta),
                      "Tap below to view the study PDF.",
                    )
                  else ->
                    Triple(
                      Icons.Rounded.Link,
                      stringResource(R.string.open_link_cta),
                      "Tap below to open the study material.",
                    )
                }

              ResourceLinkCard(
                icon = icon,
                title = lesson.title,
                subtitle = subtitle,
                url = lesson.resourceUrl,
                buttonLabel = ctaLabel,
                onOpen = {
                  openSafeWebUrl(
                    context = context,
                    url = lesson.resourceUrl,
                    onError = { msg -> coroutineScope.launch { snackbarHostState.showSnackbar(msg) } },
                  )
                },
              )
            }
          }

          else -> {
            item {
              FriendlyEmptyState(
                icon = Icons.AutoMirrored.Rounded.Article,
                title = lesson.title,
                subtitle = stringResource(R.string.no_attachment_message),
              )
            }
          }
        }

        item {
          LessonQuickActionIconsCard(
            hasDownloadableUrl = lesson.hasResourceUrl,
            isYouTubeLesson = lesson.isYouTubeUrl,
            isDownloaded = isDownloaded,
            isDownloading = isDownloading,
            downloadProgress = downloadProgress,
            hasLocalVideo = hasLocalVideo,
            errorMessage = downloadErrorMessage,
            onDownloadOrPlayOfflineClick = {
              onDismissDownloadError()
              if (!isDownloaded) {
                onDownloadClick()
              } else if (hasLocalVideo) {
                coroutineScope.launch {
                  snackbarHostState.showSnackbar("Playing your downloaded offline copy above.")
                }
              } else {
                val file = localFile ?: return@LessonQuickActionIconsCard
                val intent = createOpenFileIntent(file, lesson.typeEnum)
                if (intent == null) {
                  coroutineScope.launch {
                    snackbarHostState.showSnackbar("Unable to prepare downloaded file.")
                  }
                } else {
                  runCatching { context.startActivity(intent) }
                    .onFailure {
                      coroutineScope.launch {
                        snackbarHostState.showSnackbar(
                          "No app installed to open this downloaded file."
                        )
                      }
                    }
                }
              }
            },
            onWatchOnYouTubeClick = {
              openSafeWebUrl(
                context = context,
                url = lesson.youTubeWatchUrl(),
                onError = { msg -> coroutineScope.launch { snackbarHostState.showSnackbar(msg) } },
              )
            },
            onRemoveDownloadClick = onRemoveDownloadClick,
          )
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
      }
    }
  }
}

@Composable
private fun LessonQuickActionIconsCard(
  hasDownloadableUrl: Boolean,
  isYouTubeLesson: Boolean,
  isDownloaded: Boolean,
  isDownloading: Boolean,
  downloadProgress: Int?,
  hasLocalVideo: Boolean,
  errorMessage: String?,
  onDownloadOrPlayOfflineClick: () -> Unit,
  onWatchOnYouTubeClick: () -> Unit,
  onRemoveDownloadClick: () -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      if (hasDownloadableUrl) {
        Surface(
          onClick = { if (!isDownloading) onDownloadOrPlayOfflineClick() },
          modifier =
            Modifier.weight(1f)
              .testTag(if (isDownloaded) "play_offline_button" else "download_lesson_button"),
          shape = MaterialTheme.shapes.medium,
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          tonalElevation = 1.dp,
        ) {
          Column(modifier = Modifier.padding(16.dp)) {
            Box(
              contentAlignment = Alignment.Center,
              modifier =
                Modifier.size(48.dp)
                  .clip(RoundedCornerShape(14.dp))
                  .background(
                    if (isDownloaded) CompletedContainer
                    else MaterialTheme.colorScheme.primaryContainer
                  ),
            ) {
              Icon(
                imageVector =
                  if (isDownloaded) Icons.Rounded.OfflinePin
                  else Icons.Rounded.DownloadForOffline,
                contentDescription = stringResource(R.string.quick_download_play_title),
                tint = if (isDownloaded) CompletedGreen else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(26.dp),
              )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text(
              text =
                if (isDownloaded) stringResource(R.string.quick_download_play_ready)
                else stringResource(R.string.quick_download_play_title),
              style = MaterialTheme.typography.titleMedium,
              color = MaterialTheme.colorScheme.onSurface,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
            Spacer(modifier = Modifier.height(4.dp))
            Text(
              text =
                when {
                  isDownloading && downloadProgress != null ->
                    "${stringResource(R.string.downloading_label)} $downloadProgress%"
                  isDownloading -> stringResource(R.string.downloading_label)
                  isDownloaded && hasLocalVideo -> "Saved • Playing offline"
                  isDownloaded -> "Saved • Tap to open offline"
                  else -> "Save for offline viewing"
                },
              style = MaterialTheme.typography.bodyMedium,
              color =
                if (isDownloaded) CompletedGreen else MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 2,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
      }

      Surface(
        onClick = onWatchOnYouTubeClick,
        modifier = Modifier.weight(1f).testTag("watch_youtube_button"),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        tonalElevation = 1.dp,
      ) {
        Column(modifier = Modifier.padding(16.dp)) {
          Box(
            contentAlignment = Alignment.Center,
            modifier =
              Modifier.size(48.dp)
                .clip(RoundedCornerShape(14.dp))
                .background(YouTubeContainer),
          ) {
            Icon(
              imageVector = Icons.Rounded.SmartDisplay,
              contentDescription = stringResource(R.string.quick_youtube_title),
              tint = YouTubeRed,
              modifier = Modifier.size(26.dp),
            )
          }
          Spacer(modifier = Modifier.height(12.dp))
          Text(
            text = stringResource(R.string.quick_youtube_title),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text =
              if (isYouTubeLesson) stringResource(R.string.quick_youtube_subtitle)
              else stringResource(R.string.quick_youtube_search_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
      }
    }

    if (isDownloading) {
      if (downloadProgress != null) {
        LinearProgressIndicator(
          progress = { downloadProgress / 100f },
          modifier = Modifier.fillMaxWidth(),
        )
      } else {
        LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
      }
    }

    if (!errorMessage.isNullOrBlank()) {
      Surface(
        shape = MaterialTheme.shapes.small,
        color = MaterialTheme.colorScheme.errorContainer,
        modifier = Modifier.fillMaxWidth(),
      ) {
        Text(
          text = errorMessage,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onErrorContainer,
          modifier = Modifier.padding(12.dp),
        )
      }
    }

    if (isDownloaded) {
      OutlinedButton(
        onClick = onRemoveDownloadClick,
        modifier = Modifier.fillMaxWidth().testTag("remove_download_button"),
      ) {
        Text(text = stringResource(R.string.remove_download_cta))
      }
    }
  }
}

@Composable
private fun StreamVideoPlayerCard(
  videoUri: Uri?,
  isPlayingOffline: Boolean,
  onOpenExternal: () -> Unit,
) {
  var videoViewRef by remember { mutableStateOf<VideoView?>(null) }

  DisposableEffect(videoUri) {
    onDispose { videoViewRef?.stopPlayback() }
  }

  Surface(
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
  ) {
    Column(modifier = Modifier.fillMaxWidth().padding(12.dp)) {
      if (isPlayingOffline) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          modifier = Modifier.padding(bottom = 8.dp),
        ) {
          LessonCountPill(
            text = "Playing Offline Copy",
            containerColor = CompletedContainer,
            contentColor = CompletedGreen,
          )
        }
      }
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
              if (videoUri != null) {
                val controller = MediaController(ctx)
                controller.setAnchorView(this)
                setMediaController(controller)
                setVideoURI(videoUri)
                setOnPreparedListener { mediaPlayer ->
                  mediaPlayer.isLooping = false
                  start()
                }
              }
              videoViewRef = this
            }
          },
          update = { view ->
            if (videoUri != null && view.tag != videoUri.toString()) {
              view.tag = videoUri.toString()
              view.setVideoURI(videoUri)
              view.start()
            }
          },
          modifier = Modifier.fillMaxSize(),
        )
      }
      if (!isPlayingOffline) {
        Spacer(modifier = Modifier.height(10.dp))
        OutlinedButton(
          onClick = onOpenExternal,
          modifier = Modifier.fillMaxWidth(),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(8.dp))
          Text(text = stringResource(R.string.open_video_cta))
        }
      }
    }
  }
}

@Composable
private fun ResourceLinkCard(
  icon: ImageVector,
  title: String,
  subtitle: String,
  url: String,
  buttonLabel: String,
  onOpen: () -> Unit,
) {
  Surface(
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth().padding(22.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.primary,
        modifier = Modifier.size(44.dp),
      )
      Spacer(modifier = Modifier.height(12.dp))
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )
      Spacer(modifier = Modifier.height(6.dp))
      Text(
        text = url,
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.primary,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Spacer(modifier = Modifier.height(16.dp))
      Button(
        onClick = onOpen,
        modifier = Modifier.fillMaxWidth().testTag("open_resource_button"),
      ) {
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = buttonLabel, fontWeight = FontWeight.SemiBold)
      }
    }
  }
}

private fun openSafeWebUrl(
  context: Context,
  url: String,
  onError: (String) -> Unit,
) {
  val safeUri = UrlSecurityValidator.parseSafeHttpsUri(url)
  if (safeUri == null) {
    onError("Blocked unsafe link. Only verified public https:// links are allowed.")
    return
  }
  val intent =
    Intent(Intent.ACTION_VIEW, safeUri).apply { addCategory(Intent.CATEGORY_BROWSABLE) }
  runCatching { context.startActivity(intent) }
    .onFailure { onError("No compatible browser or app found to open this link.") }
}
