package com.example.ui.screens

import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DownloadForOffline
import androidx.compose.material.icons.rounded.OfflinePin
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SmartDisplay
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.FoundationTracks
import com.example.model.FoundationalSubjects
import com.example.security.UrlSecurityValidator
import com.example.ui.LessonItem
import com.example.ui.LessonsUiState
import com.example.ui.components.LessonCountPill
import com.example.ui.theme.AcademicBlue
import com.example.ui.theme.CompletedContainer
import com.example.ui.theme.CompletedGreen
import com.example.ui.theme.DeepNavy
import com.example.ui.theme.WarmAmber
import com.example.ui.theme.WarmAmberContainer
import com.example.ui.theme.YouTubeContainer
import com.example.ui.theme.YouTubeRed

@Composable
fun HomeScreen(
  lessonsState: LessonsUiState,
  downloadedLessonIds: Set<String> = emptySet(),
  isAdmin: Boolean,
  userEmail: String?,
  onStartFoundationClick: () -> Unit,
  onOpenLesson: (String) -> Unit = {},
  onPublishClick: () -> Unit,
  onSignOutClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val context = LocalContext.current
  val items = (lessonsState as? LessonsUiState.Success)?.items.orEmpty()
  val totalLessons = items.size
  val totalCompleted = items.count { it.isCompleted }
  val downloadedLessons =
    remember(items, downloadedLessonIds) {
      items.filter { downloadedLessonIds.contains(it.lesson.id) }
    }
  var showSecurityDialog by remember { mutableStateOf(false) }
  var showOfflineDialog by remember { mutableStateOf(false) }

  if (showSecurityDialog) {
    SecurityShieldDialog(
      isAdmin = isAdmin,
      onDismiss = { showSecurityDialog = false },
    )
  }

  if (showOfflineDialog) {
    OfflineDownloadsDialog(
      downloadedLessons = downloadedLessons,
      onOpenLesson = { lessonId ->
        showOfflineDialog = false
        onOpenLesson(lessonId)
      },
      onBrowseCourses = {
        showOfflineDialog = false
        onStartFoundationClick()
      },
      onDismiss = { showOfflineDialog = false },
    )
  }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.widthIn(max = 860.dp).fillMaxSize(),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
      verticalArrangement = Arrangement.spacedBy(18.dp),
    ) {
      item {
        TopSessionRow(
          isAdmin = isAdmin,
          userEmail = userEmail,
          onSecurityClick = { showSecurityDialog = true },
          onSignOutClick = onSignOutClick,
        )
      }

      item {
        HeroBanner(
          isAdmin = isAdmin,
          totalLessons = totalLessons,
          totalCompleted = totalCompleted,
          onPrimaryAction = if (isAdmin) onPublishClick else onStartFoundationClick,
        )
      }

      if (lessonsState is LessonsUiState.Loading) {
        item {
          Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth().padding(18.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.Center,
            ) {
              CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
              Spacer(modifier = Modifier.width(12.dp))
              Text(
                text = "Loading published lessons...",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
              )
            }
          }
        }
      } else if (lessonsState is LessonsUiState.Error) {
        item {
          Surface(
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.errorContainer,
            modifier = Modifier.fillMaxWidth(),
          ) {
            Text(
              text = lessonsState.message,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onErrorContainer,
              modifier = Modifier.padding(16.dp),
            )
          }
        }
      }

      item {
        Column(modifier = Modifier.fillMaxWidth()) {
          Text(
            text = stringResource(R.string.section_course_library),
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Spacer(modifier = Modifier.height(2.dp))
          Text(
            text = stringResource(R.string.section_course_library_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      item {
        FoundationCourseCard(
          totalLessons = totalLessons,
          totalCompleted = totalCompleted,
          onStartClick = onStartFoundationClick,
        )
      }

      item {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          QuickFeatureIconTile(
            icon =
              if (downloadedLessons.isNotEmpty()) Icons.Rounded.OfflinePin
              else Icons.Rounded.DownloadForOffline,
            iconTint =
              if (downloadedLessons.isNotEmpty()) CompletedGreen
              else MaterialTheme.colorScheme.primary,
            iconContainerColor =
              if (downloadedLessons.isNotEmpty()) CompletedContainer
              else MaterialTheme.colorScheme.primaryContainer,
            title = stringResource(R.string.quick_download_play_title),
            subtitle =
              if (downloadedLessons.isEmpty()) "Save lessons for offline study"
              else "${downloadedLessons.size} saved offline",
            onClick = { showOfflineDialog = true },
            modifier = Modifier.weight(1f).testTag("home_offline_tile"),
          )

          QuickFeatureIconTile(
            icon = Icons.Rounded.SmartDisplay,
            iconTint = YouTubeRed,
            iconContainerColor = YouTubeContainer,
            title = stringResource(R.string.quick_youtube_title),
            subtitle = "Open study videos on YouTube",
            onClick = {
              UrlSecurityValidator.parseSafeHttpsUri("https://www.youtube.com")?.let { safeUri ->
                val intent =
                  Intent(Intent.ACTION_VIEW, safeUri).apply {
                    addCategory(Intent.CATEGORY_BROWSABLE)
                  }
                runCatching { context.startActivity(intent) }
              }
            },
            modifier = Modifier.weight(1f).testTag("home_youtube_tile"),
          )
        }
      }

      item { Spacer(modifier = Modifier.height(12.dp)) }
    }
  }
}

@Composable
private fun TopSessionRow(
  isAdmin: Boolean,
  userEmail: String?,
  onSecurityClick: () -> Unit,
  onSignOutClick: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(8.dp),
      modifier = Modifier.weight(1f),
    ) {
      if (isAdmin) {
        Surface(
          shape = RoundedCornerShape(999.dp),
          color = WarmAmberContainer,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.VerifiedUser,
              contentDescription = null,
              tint = WarmAmber,
              modifier = Modifier.size(14.dp),
            )
            Spacer(modifier = Modifier.width(5.dp))
            Text(
              text = stringResource(R.string.admin_badge),
              style = MaterialTheme.typography.labelMedium,
              color = Color(0xFF78350F),
            )
          }
        }
      } else {
        LessonCountPill(text = stringResource(R.string.student_badge))
      }

      if (!userEmail.isNullOrBlank()) {
        Text(
          text = userEmail,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }

    IconButton(
      onClick = onSecurityClick,
      modifier = Modifier.minimumInteractiveComponentSize().testTag("security_shield_button"),
    ) {
      Icon(
        imageVector = Icons.Rounded.Shield,
        contentDescription = stringResource(R.string.security_status_cd),
        tint = CompletedGreen,
      )
    }

    IconButton(
      onClick = onSignOutClick,
      modifier = Modifier.minimumInteractiveComponentSize().testTag("sign_out_button"),
    ) {
      Icon(
        imageVector = Icons.AutoMirrored.Rounded.Logout,
        contentDescription = stringResource(R.string.sign_out_cta),
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
      )
    }
  }
}

@Composable
private fun SecurityShieldDialog(
  isAdmin: Boolean,
  onDismiss: () -> Unit,
) {
  val protections =
    listOf(
      "Verified Google Sign-In with replay protection",
      "Role-locked publishing (only verified admin can publish or delete)",
      "Encrypted HTTPS-only media and study links",
      "Tapjacking, task-hijacking, and cloud-backup protection",
      if (isAdmin) "Instructor admin access verified" else "Read-only student mode active",
    )

  AlertDialog(
    onDismissRequest = onDismiss,
    icon = {
      Icon(
        imageVector = Icons.Rounded.Shield,
        contentDescription = null,
        tint = CompletedGreen,
        modifier = Modifier.size(30.dp),
      )
    },
    title = { Text(text = stringResource(R.string.security_dialog_title)) },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
          text = stringResource(R.string.security_dialog_subtitle),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        protections.forEach { item ->
          Row(verticalAlignment = Alignment.Top) {
            Icon(
              imageVector = Icons.Rounded.CheckCircle,
              contentDescription = null,
              tint = CompletedGreen,
              modifier = Modifier.padding(top = 2.dp).size(16.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = item,
              style = MaterialTheme.typography.bodyMedium,
              color = MaterialTheme.colorScheme.onSurface,
            )
          }
        }
      }
    },
    confirmButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier.testTag("security_dialog_close_button"),
      ) {
        Text(text = stringResource(R.string.security_dialog_close))
      }
    },
  )
}

@Composable
private fun QuickFeatureIconTile(
  icon: ImageVector,
  iconTint: Color,
  iconContainerColor: Color,
  title: String,
  subtitle: String,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onClick,
    modifier = modifier,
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
            .background(iconContainerColor),
      ) {
        Icon(
          imageVector = icon,
          contentDescription = title,
          tint = iconTint,
          modifier = Modifier.size(26.dp),
        )
      }
      Spacer(modifier = Modifier.height(12.dp))
      Text(
        text = title,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = subtitle,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
private fun OfflineDownloadsDialog(
  downloadedLessons: List<LessonItem>,
  onOpenLesson: (String) -> Unit,
  onBrowseCourses: () -> Unit,
  onDismiss: () -> Unit,
) {
  AlertDialog(
    onDismissRequest = onDismiss,
    icon = {
      Icon(
        imageVector = Icons.Rounded.OfflinePin,
        contentDescription = null,
        tint = CompletedGreen,
        modifier = Modifier.size(30.dp),
      )
    },
    title = { Text(text = stringResource(R.string.offline_library_title)) },
    text = {
      if (downloadedLessons.isEmpty()) {
        Text(
          text = stringResource(R.string.offline_library_empty),
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
      } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          downloadedLessons.forEach { item ->
            Surface(
              onClick = { onOpenLesson(item.lesson.id) },
              shape = MaterialTheme.shapes.small,
              color = MaterialTheme.colorScheme.surfaceVariant,
              modifier = Modifier.fillMaxWidth(),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.OfflinePin,
                  contentDescription = null,
                  tint = CompletedGreen,
                  modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                  text = item.lesson.title,
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
            }
          }
        }
      }
    },
    confirmButton = {
      TextButton(onClick = onBrowseCourses) {
        Text(text = stringResource(R.string.browse_courses_cta))
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss) {
        Text(text = stringResource(R.string.security_dialog_close))
      }
    },
  )
}

@Composable
private fun HeroBanner(
  isAdmin: Boolean,
  totalLessons: Int,
  totalCompleted: Int,
  onPrimaryAction: () -> Unit,
) {
  Box(
    modifier =
      Modifier.fillMaxWidth()
        .clip(MaterialTheme.shapes.large)
        .background(brush = Brush.linearGradient(colors = listOf(DeepNavy, AcademicBlue)))
  ) {
    Canvas(modifier = Modifier.matchParentSize()) {
      drawCircle(
        color = Color.White.copy(alpha = 0.06f),
        radius = size.minDimension * 0.55f,
        center = Offset(size.width * 0.92f, size.height * 0.15f),
      )
      drawCircle(
        color = Color.White.copy(alpha = 0.04f),
        radius = size.minDimension * 0.35f,
        center = Offset(size.width * 0.78f, size.height * 0.92f),
      )
    }

    Column(modifier = Modifier.padding(horizontal = 22.dp, vertical = 24.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Icon(
          imageVector = Icons.Rounded.AutoStories,
          contentDescription = null,
          tint = Color(0xFFBCD5F0),
          modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(6.dp))
        Text(
          text = stringResource(R.string.hero_eyebrow),
          style = MaterialTheme.typography.labelMedium,
          color = Color(0xFFBCD5F0),
        )
      }
      Spacer(modifier = Modifier.height(8.dp))
      Text(
        text = stringResource(R.string.brand_full_title),
        style = MaterialTheme.typography.displaySmall,
        color = Color.White,
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = stringResource(R.string.brand_tagline),
        style = MaterialTheme.typography.titleMedium,
        color = Color(0xFFD7E5F5),
      )
      Spacer(modifier = Modifier.height(10.dp))
      Text(
        text = stringResource(R.string.hero_subtitle),
        style = MaterialTheme.typography.bodyMedium,
        color = Color(0xFFE1EBF7),
      )
      Spacer(modifier = Modifier.height(18.dp))
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Button(
          onClick = onPrimaryAction,
          shape = MaterialTheme.shapes.small,
          colors =
            ButtonDefaults.buttonColors(
              containerColor = Color.White,
              contentColor = DeepNavy,
            ),
          modifier =
            Modifier.testTag(
              if (isAdmin) "hero_publish_lesson_button" else "hero_start_learning_button"
            ),
        ) {
          Icon(
            imageVector =
              if (isAdmin) Icons.Rounded.Add else Icons.AutoMirrored.Rounded.ArrowForward,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text =
              if (isAdmin) stringResource(R.string.publish_lesson_cta)
              else stringResource(R.string.start_course_cta),
            fontWeight = FontWeight.SemiBold,
          )
        }

        if (totalLessons > 0) {
          Surface(
            shape = RoundedCornerShape(999.dp),
            color = Color.White.copy(alpha = 0.16f),
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.CheckCircle,
                contentDescription = null,
                tint = Color(0xFF86EFAC),
                modifier = Modifier.size(15.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = "$totalCompleted/$totalLessons done",
                style = MaterialTheme.typography.labelMedium,
                color = Color.White,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun FoundationCourseCard(
  totalLessons: Int,
  totalCompleted: Int,
  onStartClick: () -> Unit,
) {
  Surface(
    onClick = onStartClick,
    modifier = Modifier.fillMaxWidth().testTag("foundation_course_card"),
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    tonalElevation = 1.dp,
  ) {
    Column(modifier = Modifier.padding(20.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
          contentAlignment = Alignment.Center,
          modifier =
            Modifier.size(48.dp)
              .clip(RoundedCornerShape(14.dp))
              .background(MaterialTheme.colorScheme.primaryContainer),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.MenuBook,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(26.dp),
          )
        }
        Spacer(modifier = Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
          Text(
            text = stringResource(R.string.foundation_course_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            LessonCountPill(text = "${FoundationTracks.all.size} levels")
            LessonCountPill(text = "${FoundationalSubjects.all.size} subjects")
            if (totalCompleted > 0) {
              LessonCountPill(
                text = "$totalCompleted/$totalLessons done",
                containerColor = CompletedContainer,
                contentColor = CompletedGreen,
              )
            }
          }
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      Text(
        text = stringResource(R.string.foundation_course_desc),
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
      )

      Spacer(modifier = Modifier.height(16.dp))

      Button(
        onClick = onStartClick,
        shape = MaterialTheme.shapes.small,
        modifier = Modifier.fillMaxWidth().testTag("start_foundation_button"),
      ) {
        Text(
          text = stringResource(R.string.start_course_cta),
          fontWeight = FontWeight.SemiBold,
        )
        Spacer(modifier = Modifier.width(8.dp))
        Icon(
          imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
          contentDescription = null,
          modifier = Modifier.size(18.dp),
        )
      }
    }
  }
}
