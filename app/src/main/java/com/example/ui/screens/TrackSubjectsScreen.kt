package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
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
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.FoundationTracks
import com.example.model.FoundationalSubjects
import com.example.model.Subject
import com.example.ui.LessonItem
import com.example.ui.components.LessonCountPill
import com.example.ui.theme.CompletedContainer
import com.example.ui.theme.CompletedGreen

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TrackSubjectsScreen(
  trackId: String,
  lessons: List<LessonItem>,
  onBackClick: () -> Unit,
  onSubjectClick: (String) -> Unit,
) {
  val track = FoundationTracks.byId(trackId)
  val trackLessons = remember(lessons, trackId) { lessons.filter { it.lesson.trackId == trackId } }
  val subjectCounts =
    remember(trackLessons) { trackLessons.groupingBy { it.lesson.subjectId }.eachCount() }
  val completedCounts =
    remember(trackLessons) {
      trackLessons.filter { it.isCompleted }.groupingBy { it.lesson.subjectId }.eachCount()
    }

  Scaffold(
    containerColor = MaterialTheme.colorScheme.background,
    topBar = {
      TopAppBar(
        title = { Text(text = track.title, maxLines = 1, overflow = TextOverflow.Ellipsis) },
        navigationIcon = {
          IconButton(
            onClick = onBackClick,
            modifier = Modifier.testTag("track_subjects_back_button"),
          ) {
            Icon(
              imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
              contentDescription = stringResource(R.string.back_cd),
            )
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
        modifier = Modifier.widthIn(max = 860.dp).fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        item {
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
                  Modifier.size(46.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(track.containerColor),
              ) {
                Icon(
                  imageVector = track.icon,
                  contentDescription = null,
                  tint = track.accentColor,
                  modifier = Modifier.size(24.dp),
                )
              }
              Spacer(modifier = Modifier.width(14.dp))
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = track.description,
                  style = MaterialTheme.typography.bodyLarge,
                  color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                  text = stringResource(R.string.section_foundational_subtitle),
                  style = MaterialTheme.typography.bodyMedium,
                  color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
              }
            }
          }
        }

        item {
          BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
            val columns =
              when {
                maxWidth >= 640.dp -> 3
                maxWidth >= 320.dp -> 2
                else -> 1
              }
            val rows = remember(columns) { FoundationalSubjects.all.chunked(columns) }
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
              rows.forEach { rowItems ->
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                  rowItems.forEach { subject ->
                    TrackSubjectCard(
                      subject = subject,
                      lessonCount = subjectCounts[subject.id] ?: 0,
                      completedCount = completedCounts[subject.id] ?: 0,
                      onClick = { onSubjectClick(subject.id) },
                      modifier = Modifier.weight(1f),
                    )
                  }
                  repeat(columns - rowItems.size) { Spacer(modifier = Modifier.weight(1f)) }
                }
              }
            }
          }
        }

        item { Spacer(modifier = Modifier.height(16.dp)) }
      }
    }
  }
}

@Composable
private fun TrackSubjectCard(
  subject: Subject,
  lessonCount: Int,
  completedCount: Int,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  Surface(
    onClick = onClick,
    modifier = modifier.testTag("subject_card_${subject.id}"),
    shape = MaterialTheme.shapes.medium,
    color = MaterialTheme.colorScheme.surface,
    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
    tonalElevation = 1.dp,
  ) {
    Column(modifier = Modifier.padding(16.dp)) {
      Box(
        contentAlignment = Alignment.Center,
        modifier =
          Modifier.size(44.dp)
            .clip(RoundedCornerShape(12.dp))
            .background(subject.containerColor),
      ) {
        Icon(
          imageVector = subject.icon,
          contentDescription = null,
          tint = subject.accentColor,
          modifier = Modifier.size(24.dp),
        )
      }
      Spacer(modifier = Modifier.height(12.dp))
      Text(
        text = subject.name,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
      Spacer(modifier = Modifier.height(4.dp))
      Text(
        text = subject.description,
        style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        maxLines = 2,
        overflow = TextOverflow.Ellipsis,
        minLines = 2,
      )
      Spacer(modifier = Modifier.height(12.dp))
      Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        val countLabel = if (lessonCount == 1) "1 lesson" else "$lessonCount lessons"
        LessonCountPill(text = countLabel)
        if (completedCount > 0) {
          LessonCountPill(
            text = "$completedCount done",
            containerColor = CompletedContainer,
            contentColor = CompletedGreen,
          )
        }
      }
    }
  }
}
