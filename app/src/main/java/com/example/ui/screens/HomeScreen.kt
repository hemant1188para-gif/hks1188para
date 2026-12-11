package com.example.ui.screens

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
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoStories
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.FoundationTracks
import com.example.model.FoundationalSubjects
import com.example.model.LessonEntity
import com.example.ui.components.LessonCountPill
import com.example.ui.theme.AcademicBlue
import com.example.ui.theme.CompletedContainer
import com.example.ui.theme.CompletedGreen
import com.example.ui.theme.DeepNavy

@Composable
fun HomeScreen(
  lessons: List<LessonEntity>,
  onStartFoundationClick: () -> Unit,
  onAddLessonClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val totalLessons = lessons.size
  val totalCompleted = lessons.count { it.isCompleted }

  Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
    LazyColumn(
      modifier = Modifier.widthIn(max = 860.dp).fillMaxSize(),
      contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
      verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
      item {
        HeroBanner(
          totalLessons = totalLessons,
          totalCompleted = totalCompleted,
          onAddLessonClick = onAddLessonClick,
        )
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

      item { Spacer(modifier = Modifier.height(12.dp)) }
    }
  }
}

@Composable
private fun HeroBanner(
  totalLessons: Int,
  totalCompleted: Int,
  onAddLessonClick: () -> Unit,
) {
  Box(
    modifier =
      Modifier.fillMaxWidth()
        .clip(MaterialTheme.shapes.large)
        .background(
          brush = Brush.linearGradient(colors = listOf(DeepNavy, AcademicBlue)),
        )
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
          onClick = onAddLessonClick,
          shape = MaterialTheme.shapes.small,
          colors =
            ButtonDefaults.buttonColors(
              containerColor = Color.White,
              contentColor = DeepNavy,
            ),
          modifier = Modifier.testTag("hero_add_lesson_button"),
        ) {
          Icon(
            imageVector = Icons.Rounded.Add,
            contentDescription = null,
            modifier = Modifier.size(18.dp),
          )
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = stringResource(R.string.add_lesson_cta),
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
