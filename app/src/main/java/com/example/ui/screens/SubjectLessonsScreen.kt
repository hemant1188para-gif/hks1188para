package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.RadioButtonUnchecked
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.FoundationalSubjects
import com.example.model.LessonEntity
import com.example.model.Subject
import com.example.ui.components.CompletedPill
import com.example.ui.components.FriendlyEmptyState
import com.example.ui.components.LessonCountPill
import com.example.ui.components.formatFileSize
import com.example.ui.components.lessonTypeIcon
import com.example.ui.components.lessonTypeLabel
import com.example.ui.theme.CompletedGreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SubjectLessonsScreen(
  trackId: String,
  subjectId: String,
  lessons: List<LessonEntity>,
  onBackClick: () -> Unit,
  onLessonClick: (Long) -> Unit,
  onToggleCompleted: (LessonEntity) -> Unit,
  onAddLessonForSubject: (trackId: String, subjectId: String) -> Unit,
) {
  val track = com.example.model.FoundationTracks.byId(trackId)
  val subject = FoundationalSubjects.byId(subjectId)

  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
    topBar = {
      TopAppBar(
        title = {
          Column {
            Text(
              text = subject.name,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Text(
              text = track.title,
              style = MaterialTheme.typography.labelMedium,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        },
        navigationIcon = {
          IconButton(
            onClick = onBackClick,
            modifier = Modifier.testTag("subject_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
              contentDescription = stringResource(R.string.back_cd),
            )
          }
        },
        actions = {
          FilledTonalButton(
            onClick = { onAddLessonForSubject(track.id, subject.id) },
            modifier = Modifier.padding(end = 8.dp).testTag("subject_add_lesson_button"),
          ) {
            Icon(
              imageVector = Icons.Rounded.Add,
              contentDescription = null,
              modifier = Modifier.size(18.dp),
            )
            Spacer(modifier = Modifier.width(4.dp))
            Text(text = stringResource(R.string.add_lesson_cta))
          }
        },
        colors =
          TopAppBarDefaults.topAppBarColors(
            containerColor = MaterialTheme.colorScheme.background,
          ),
      )
    },
  ) { innerPadding ->
    Box(
      modifier = Modifier.fillMaxSize().padding(innerPadding),
      contentAlignment = Alignment.TopCenter,
    ) {
      LazyColumn(
        modifier = Modifier.widthIn(max = 760.dp).fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        item { SubjectHeaderCard(subject = subject, lessons = lessons) }

        if (lessons.isEmpty()) {
          item {
            FriendlyEmptyState(
              icon = subject.icon,
              title = stringResource(R.string.empty_subject_title),
              subtitle = stringResource(R.string.empty_subject_subtitle),
              actionLabel = stringResource(R.string.add_lesson_cta),
              onAction = { onAddLessonForSubject(track.id, subject.id) },
            )
          }
        } else {
          items(lessons, key = { it.id }) { lesson ->
            LessonItemCard(
              lesson = lesson,
              subject = subject,
              onClick = { onLessonClick(lesson.id) },
              onToggleCompleted = { onToggleCompleted(lesson) },
            )
          }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
      }
    }
  }
}

@Composable
private fun SubjectHeaderCard(subject: Subject, lessons: List<LessonEntity>) {
  val completed = lessons.count { it.isCompleted }
  Surface(
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(16.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        contentAlignment = Alignment.Center,
        modifier =
          Modifier.size(48.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(subject.containerColor),
      ) {
        Icon(
          imageVector = subject.icon,
          contentDescription = null,
          tint = subject.accentColor,
          modifier = Modifier.size(26.dp),
        )
      }
      Spacer(modifier = Modifier.width(14.dp))
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = subject.description,
          style = MaterialTheme.typography.bodyMedium,
          color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.height(6.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          val totalText = if (lessons.size == 1) "1 lesson" else "${lessons.size} lessons"
          LessonCountPill(text = totalText)
          if (completed > 0) {
            CompletedPill()
          }
        }
      }
    }
  }
}

@Composable
private fun LessonItemCard(
  lesson: LessonEntity,
  subject: Subject,
  onClick: () -> Unit,
  onToggleCompleted: () -> Unit,
) {
  Surface(
    onClick = onClick,
    modifier = Modifier.fillMaxWidth().testTag("lesson_card_${lesson.id}"),
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(start = 14.dp, top = 14.dp, bottom = 14.dp, end = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      Box(
        contentAlignment = Alignment.Center,
        modifier =
          Modifier.size(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(subject.containerColor),
      ) {
        Icon(
          imageVector = lessonTypeIcon(lesson),
          contentDescription = null,
          tint = subject.accentColor,
          modifier = Modifier.size(24.dp),
        )
      }

      Spacer(modifier = Modifier.width(12.dp))

      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = lesson.title,
          style = MaterialTheme.typography.titleMedium,
          color = MaterialTheme.colorScheme.onSurface,
          maxLines = 2,
          overflow = TextOverflow.Ellipsis,
        )
        if (lesson.description.isNotBlank()) {
          Spacer(modifier = Modifier.height(3.dp))
          Text(
            text = lesson.description,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            overflow = TextOverflow.Ellipsis,
          )
        }
        Spacer(modifier = Modifier.height(8.dp))
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          LessonCountPill(text = lessonTypeLabel(lesson))
          val sizeLabel = formatFileSize(lesson.fileSizeBytes)
          if (lesson.fileName.isNotBlank()) {
            val detail = if (sizeLabel.isNotBlank()) "${lesson.fileName} · $sizeLabel" else lesson.fileName
            Text(
              text = detail,
              style = MaterialTheme.typography.labelSmall,
              color = MaterialTheme.colorScheme.onSurfaceVariant,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f, fill = false),
            )
          }
        }
      }

      IconButton(
        onClick = onToggleCompleted,
        modifier = Modifier.minimumInteractiveComponentSize().testTag("toggle_done_${lesson.id}"),
      ) {
        Icon(
          imageVector =
            if (lesson.isCompleted) Icons.Rounded.CheckCircle else Icons.Rounded.RadioButtonUnchecked,
          contentDescription =
            if (lesson.isCompleted) stringResource(R.string.completed_label)
            else stringResource(R.string.mark_completed),
          tint =
            if (lesson.isCompleted) CompletedGreen else MaterialTheme.colorScheme.onSurfaceVariant,
        )
      }

      Icon(
        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
        contentDescription = null,
        tint = MaterialTheme.colorScheme.onSurfaceVariant,
        modifier = Modifier.size(20.dp),
      )
    }
  }
}
