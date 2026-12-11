package com.example.model

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.AccountBalance
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Science
import androidx.compose.material.icons.rounded.Spellcheck
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector

data class CourseTrack(
  val id: String,
  val stepLabel: String,
  val title: String,
  val description: String,
  val icon: ImageVector,
  val accentColor: Color,
  val containerColor: Color,
)

object FoundationTracks {
  const val BASIC_ID = "basic"
  const val NCERT_11_12_ID = "ncert_11_12"
  const val ADVANCED_ID = "advanced"

  val all: List<CourseTrack> =
    listOf(
      CourseTrack(
        id = BASIC_ID,
        stepLabel = "Level 1",
        title = "Basic",
        description = "You'll be doing NCERTs from 6 to 10.",
        icon = Icons.Rounded.School,
        accentColor = Color(0xFF1D4ED8),
        containerColor = Color(0xFFEFF6FF),
      ),
      CourseTrack(
        id = NCERT_11_12_ID,
        stepLabel = "Level 2",
        title = "11 & 12 NCERTs",
        description = "You'll be doing 11 and 12 NCERTs.",
        icon = Icons.Rounded.AutoAwesome,
        accentColor = Color(0xFF0F766E),
        containerColor = Color(0xFFF0FDFA),
      ),
      CourseTrack(
        id = ADVANCED_ID,
        stepLabel = "Level 3",
        title = "Advanced",
        description = "You'll be doing popular books for competitive exams.",
        icon = Icons.Rounded.EmojiEvents,
        accentColor = Color(0xFFB45309),
        containerColor = Color(0xFFFFFBEB),
      ),
    )

  fun byId(id: String): CourseTrack = all.firstOrNull { it.id == id } ?: all.first()
}

data class Subject(
  val id: String,
  val name: String,
  val description: String,
  val icon: ImageVector,
  val accentColor: Color,
  val containerColor: Color,
)

object FoundationalSubjects {
  val all: List<Subject> =
    listOf(
      Subject(
        id = "science",
        name = "General Science",
        description = "Physics, chemistry and biology foundations.",
        icon = Icons.Rounded.Science,
        accentColor = Color(0xFF1D4ED8),
        containerColor = Color(0xFFEFF6FF),
      ),
      Subject(
        id = "economics",
        name = "Economics",
        description = "Understand basic economic concepts.",
        icon = Icons.AutoMirrored.Rounded.TrendingUp,
        accentColor = Color(0xFF0F766E),
        containerColor = Color(0xFFF0FDFA),
      ),
      Subject(
        id = "polity",
        name = "Polity",
        description = "Constitution, governance and institutions.",
        icon = Icons.Rounded.AccountBalance,
        accentColor = Color(0xFF7C3AED),
        containerColor = Color(0xFFF5F3FF),
      ),
      Subject(
        id = "history",
        name = "History",
        description = "Explore the past and its significance.",
        icon = Icons.AutoMirrored.Rounded.MenuBook,
        accentColor = Color(0xFFB45309),
        containerColor = Color(0xFFFFFBEB),
      ),
      Subject(
        id = "geography",
        name = "Geography",
        description = "Understand the Earth, people and places.",
        icon = Icons.Rounded.Public,
        accentColor = Color(0xFF15803D),
        containerColor = Color(0xFFF0FDF4),
      ),
      Subject(
        id = "english",
        name = "English",
        description = "Grammar, vocabulary and comprehension.",
        icon = Icons.Rounded.Spellcheck,
        accentColor = Color(0xFFBE185D),
        containerColor = Color(0xFFFDF2F8),
      ),
    )

  fun byId(id: String): Subject = all.firstOrNull { it.id == id } ?: all.first()
}
