package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.LibraryAdd
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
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
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.FoundationTracks
import com.example.model.FoundationalSubjects
import com.example.model.Lesson
import com.example.model.LessonContentType
import com.example.ui.LessonItem
import com.example.ui.PublishFormState
import com.example.ui.components.ConfirmDeleteLessonDialog
import com.example.ui.components.FriendlyEmptyState
import com.example.ui.components.LessonCountPill
import com.example.ui.components.lessonTypeIcon
import com.example.ui.components.lessonTypeLabel
import com.example.ui.theme.CompletedContainer
import com.example.ui.theme.CompletedGreen

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun ManageContentScreen(
  formState: PublishFormState,
  lessons: List<LessonItem>,
  onSelectTrack: (String) -> Unit,
  onSelectSubject: (String) -> Unit,
  onSelectType: (LessonContentType) -> Unit,
  onTitleChange: (String) -> Unit,
  onUrlChange: (String) -> Unit,
  onDescriptionChange: (String) -> Unit,
  onPublishLesson: (emptyTitleError: String, invalidUrlError: String, savedMessage: String) -> Unit,
  onClearForm: () -> Unit,
  onOpenLesson: (String) -> Unit,
  onDeleteLesson: (String) -> Unit,
  modifier: Modifier = Modifier,
) {
  var lessonPendingDelete by remember { mutableStateOf<Lesson?>(null) }

  val emptyTitleError = stringResource(R.string.error_title_required)
  val invalidUrlError = stringResource(R.string.error_url_required)
  val savedMessage = stringResource(R.string.lesson_saved_message)

  lessonPendingDelete?.let { target ->
    ConfirmDeleteLessonDialog(
      lessonTitle = target.title,
      onConfirm = {
        onDeleteLesson(target.id)
        lessonPendingDelete = null
      },
      onDismiss = { lessonPendingDelete = null },
    )
  }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.widthIn(max = 760.dp).fillMaxSize(),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
      item {
        Column {
          Text(
            text = stringResource(R.string.content_manager_title),
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
          )
          Spacer(modifier = Modifier.height(4.dp))
          Text(
            text = stringResource(R.string.content_manager_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
          )
        }
      }

      item {
        Surface(
          shape = MaterialTheme.shapes.medium,
          color = MaterialTheme.colorScheme.surface,
          border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
        ) {
          Column(modifier = Modifier.padding(18.dp)) {
            Text(
              text = stringResource(R.string.field_track_label),
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              FoundationTracks.all.forEach { track ->
                FilterChip(
                  selected = formState.selectedTrackId == track.id,
                  onClick = { onSelectTrack(track.id) },
                  label = { Text(text = track.title) },
                  leadingIcon = {
                    Icon(
                      imageVector = track.icon,
                      contentDescription = null,
                      modifier = Modifier.size(16.dp),
                    )
                  },
                  modifier = Modifier.testTag("select_track_${track.id}"),
                )
              }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
              text = stringResource(R.string.field_subject_label),
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              FoundationalSubjects.all.forEach { subject ->
                FilterChip(
                  selected = formState.selectedSubjectId == subject.id,
                  onClick = { onSelectSubject(subject.id) },
                  label = { Text(text = subject.name) },
                  leadingIcon = {
                    Icon(
                      imageVector = subject.icon,
                      contentDescription = null,
                      modifier = Modifier.size(16.dp),
                    )
                  },
                  modifier = Modifier.testTag("select_subject_${subject.id}"),
                )
              }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
              text = stringResource(R.string.field_type_label),
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(8.dp))
            FlowRow(
              horizontalArrangement = Arrangement.spacedBy(8.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              LessonContentType.entries.forEach { type ->
                FilterChip(
                  selected = formState.selectedType == type,
                  onClick = { onSelectType(type) },
                  label = { Text(text = type.label) },
                  modifier = Modifier.testTag("select_type_${type.value}"),
                )
              }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Text(
              text = stringResource(R.string.field_title_label),
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
              value = formState.title,
              onValueChange = onTitleChange,
              placeholder = { Text(stringResource(R.string.field_title_hint)) },
              singleLine = true,
              modifier = Modifier.fillMaxWidth().testTag("lesson_title_input"),
            )

            if (formState.selectedType != LessonContentType.NOTE) {
              Spacer(modifier = Modifier.height(14.dp))
              Text(
                text = stringResource(R.string.field_url_label),
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface,
              )
              Spacer(modifier = Modifier.height(6.dp))
              OutlinedTextField(
                value = formState.resourceUrl,
                onValueChange = onUrlChange,
                placeholder = { Text(stringResource(R.string.field_url_hint)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("lesson_url_input"),
              )
            }

            Spacer(modifier = Modifier.height(14.dp))

            Text(
              text = stringResource(R.string.field_desc_label),
              style = MaterialTheme.typography.labelLarge,
              color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedTextField(
              value = formState.description,
              onValueChange = onDescriptionChange,
              placeholder = { Text(stringResource(R.string.field_desc_hint)) },
              minLines = 2,
              maxLines = 5,
              modifier = Modifier.fillMaxWidth().testTag("lesson_desc_input"),
            )

            AnimatedVisibility(visible = formState.feedbackMessage != null) {
              val isError = formState.isError
              Surface(
                shape = MaterialTheme.shapes.small,
                color =
                  if (isError) MaterialTheme.colorScheme.errorContainer else CompletedContainer,
                modifier = Modifier.fillMaxWidth().padding(top = 12.dp),
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                ) {
                  if (!isError) {
                    Icon(
                      imageVector = Icons.Rounded.CheckCircle,
                      contentDescription = null,
                      tint = CompletedGreen,
                      modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                  }
                  Text(
                    text = formState.feedbackMessage.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color =
                      if (isError) MaterialTheme.colorScheme.onErrorContainer else CompletedGreen,
                  )
                }
              }
            }

            Spacer(modifier = Modifier.height(16.dp))

            Row(
              horizontalArrangement = Arrangement.spacedBy(10.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Button(
                onClick = { onPublishLesson(emptyTitleError, invalidUrlError, savedMessage) },
                enabled = !formState.isSaving,
                shape = MaterialTheme.shapes.small,
                modifier = Modifier.weight(1f).testTag("save_lesson_button"),
              ) {
                if (formState.isSaving) {
                  CircularProgressIndicator(
                    modifier = Modifier.size(18.dp),
                    strokeWidth = 2.dp,
                    color = MaterialTheme.colorScheme.onPrimary,
                  )
                  Spacer(modifier = Modifier.width(8.dp))
                }
                Text(
                  text = stringResource(R.string.publish_button),
                  fontWeight = FontWeight.SemiBold,
                )
              }
              TextButton(
                onClick = onClearForm,
                enabled = !formState.isSaving,
                modifier = Modifier.testTag("clear_form_button"),
              ) {
                Text(text = stringResource(R.string.clear_form_button))
              }
            }
          }
        }
      }

      item {
        Row(
          modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = stringResource(R.string.existing_lessons_title),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onBackground,
          )
          LessonCountPill(text = "${lessons.size}")
        }
      }

      if (lessons.isEmpty()) {
        item {
          FriendlyEmptyState(
            icon = Icons.Rounded.LibraryAdd,
            title = stringResource(R.string.existing_lessons_empty),
            subtitle = stringResource(R.string.content_manager_subtitle),
          )
        }
      } else {
        items(lessons, key = { it.lesson.id }) { item ->
          val lesson = item.lesson
          val track = FoundationTracks.byId(lesson.trackId)
          val subject = FoundationalSubjects.byId(lesson.subjectId)
          Surface(
            onClick = { onOpenLesson(lesson.id) },
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
          ) {
            Row(
              modifier =
                Modifier.fillMaxWidth()
                  .padding(start = 14.dp, top = 12.dp, bottom = 12.dp, end = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Box(
                contentAlignment = Alignment.Center,
                modifier =
                  Modifier.size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(subject.containerColor),
              ) {
                Icon(
                  imageVector = lessonTypeIcon(lesson),
                  contentDescription = null,
                  tint = subject.accentColor,
                  modifier = Modifier.size(20.dp),
                )
              }
              Spacer(modifier = Modifier.width(12.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = lesson.title,
                  style = MaterialTheme.typography.titleMedium,
                  color = MaterialTheme.colorScheme.onSurface,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Spacer(modifier = Modifier.height(2.dp))
                Text(
                  text = "${track.title} · ${subject.name} · ${lessonTypeLabel(lesson)}",
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
              }
              IconButton(
                onClick = { lessonPendingDelete = lesson },
                modifier =
                  Modifier.minimumInteractiveComponentSize().testTag("delete_lesson_${lesson.id}"),
              ) {
                Icon(
                  imageVector = Icons.Rounded.DeleteOutline,
                  contentDescription = "Delete ${lesson.title}",
                  tint = MaterialTheme.colorScheme.error,
                )
              }
            }
          }
        }
      }

      item { Spacer(modifier = Modifier.height(16.dp)) }
    }
  }
}
