package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import com.example.model.FoundationTracks
import com.example.model.FoundationalSubjects
import com.example.model.Lesson
import com.example.model.LessonContentType
import com.example.ui.LessonItem
import com.example.ui.LessonsUiState
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.FoundationDashboardScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LessonViewerScreen
import com.example.ui.theme.EasyWayTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @get:Rule val composeTestRule = createComposeRule()

  @Test
  fun `app name matches Easy Way`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Easy Way", appName)
  }

  @Test
  fun `auth screen renders Google sign in gate`() {
    composeTestRule.setContent {
      EasyWayTheme { AuthScreen(onAuthSuccess = {}) }
    }
    composeTestRule.onNodeWithText("Give an Easy Way").assertIsDisplayed()
    composeTestRule.onNodeWithText("Sign in to Easy Way").assertIsDisplayed()
    composeTestRule.onNodeWithTag("google_sign_in_button").assertIsDisplayed()
  }

  @Test
  fun `student home screen is read only without publish controls`() {
    val sampleLesson =
      LessonItem(
        lesson =
          Lesson(
            id = "lesson-1",
            trackId = FoundationTracks.BASIC_ID,
            subjectId = "science",
            title = "Motion and Measurement",
            contentType = LessonContentType.VIDEO.value,
            resourceUrl = "https://example.com/motion.mp4",
            published = true,
          ),
        isCompleted = false,
      )

    var startClicked = false
    composeTestRule.setContent {
      EasyWayTheme {
        HomeScreen(
          lessonsState = LessonsUiState.Success(listOf(sampleLesson)),
          isAdmin = false,
          userEmail = "student@example.com",
          onStartFoundationClick = { startClicked = true },
          onPublishClick = {},
          onSignOutClick = {},
        )
      }
    }

    composeTestRule.onNodeWithText("Student View").assertIsDisplayed()
    composeTestRule.onNodeWithTag("home_offline_tile").assertIsDisplayed()
    composeTestRule.onNodeWithTag("home_youtube_tile").assertIsDisplayed()
    composeTestRule.onNodeWithTag("security_shield_button").performClick()
    composeTestRule.onNodeWithText("App Security Shield").assertIsDisplayed()
    composeTestRule.onNodeWithTag("security_dialog_close_button").performClick()
    composeTestRule.onNodeWithTag("hero_publish_lesson_button").assertDoesNotExist()
    composeTestRule.onNodeWithTag("start_foundation_button").performClick()
    assertTrue(startClicked)
  }

  @Test
  fun `admin home screen displays publish action`() {
    var publishClicked = false
    composeTestRule.setContent {
      EasyWayTheme {
        HomeScreen(
          lessonsState = LessonsUiState.Success(emptyList()),
          isAdmin = true,
          userEmail = "Hemant1188para@gmail.com",
          onStartFoundationClick = {},
          onPublishClick = { publishClicked = true },
          onSignOutClick = {},
        )
      }
    }

    composeTestRule.onNodeWithText("Instructor Admin").assertIsDisplayed()
    composeTestRule.onNodeWithTag("hero_publish_lesson_button").performClick()
    assertTrue(publishClicked)
  }

  @Test
  fun `foundation dashboard shows all three NCERT and advanced stages`() {
    composeTestRule.setContent {
      EasyWayTheme {
        FoundationDashboardScreen(
          lessons = emptyList(),
          onBackClick = {},
          onTrackClick = {},
        )
      }
    }

    composeTestRule.onNodeWithText("Basic").assertIsDisplayed()
    composeTestRule.onNodeWithText("You'll be doing NCERTs from 6 to 10.").assertIsDisplayed()
    composeTestRule.onNodeWithText("11 & 12 NCERTs").assertIsDisplayed()
    composeTestRule.onNodeWithText("You'll be doing 11 and 12 NCERTs.").assertIsDisplayed()
    composeTestRule.onNodeWithText("Advanced").assertIsDisplayed()
    composeTestRule.onNodeWithText("You'll be doing popular books for competitive exams.").assertIsDisplayed()
    assertEquals(6, FoundationalSubjects.all.size)
    assertFalse(Lesson(contentType = "video", resourceUrl = "https://youtube.com/watch?v=1").isDirectVideoStream)
    assertTrue(Lesson(contentType = "video", resourceUrl = "https://cdn.example.com/clip.mp4").isDirectVideoStream)
  }

  @Test
  fun `lesson viewer shows download button and downloaded offline controls`() {
    val item =
      LessonItem(
        lesson =
          Lesson(
            id = "lesson_dl_1",
            trackId = FoundationTracks.BASIC_ID,
            subjectId = "science",
            title = "Light and Shadows",
            contentType = LessonContentType.PDF.value,
            resourceUrl = "https://example.com/light.pdf",
            published = true,
          ),
        isCompleted = false,
      )

    var downloadClicks = 0
    composeTestRule.setContent {
      EasyWayTheme {
        LessonViewerScreen(
          item = item,
          isAdmin = false,
          isDownloaded = false,
          onDownloadClick = { downloadClicks++ },
          onBackClick = {},
          onToggleCompleted = {},
          onDeleteLesson = {},
        )
      }
    }

    composeTestRule.onNodeWithTag("download_lesson_button").performClick()
    composeTestRule.onNodeWithTag("watch_youtube_button").assertIsDisplayed()
    assertEquals(1, downloadClicks)
    assertTrue(
      Lesson(contentType = "video", resourceUrl = "https://youtube.com/watch?v=1").isYouTubeUrl
    )
    assertFalse(
      Lesson(contentType = "pdf", resourceUrl = "https://example.com/light.pdf").isYouTubeUrl
    )
  }
}
