package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @get:Rule val composeTestRule = createAndroidComposeRule<MainActivity>()

  @Test
  fun `app name matches Easy Way`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Easy Way", appName)
  }

  @Test
  fun `start foundation course shows three dashboards and saves lesson`() {
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithText("Give an Easy Way").assertIsDisplayed()
    composeTestRule.onNodeWithText("Foundation Course").assertIsDisplayed()
    composeTestRule.onNodeWithTag("start_foundation_button").performClick()
    composeTestRule.waitForIdle()

    // Verify all three dashboards
    composeTestRule.onNodeWithText("Basic").assertIsDisplayed()
    composeTestRule.onNodeWithText("You'll be doing NCERTs from 6 to 10.").assertIsDisplayed()
    composeTestRule.onNodeWithText("11 & 12 NCERTs").assertIsDisplayed()
    composeTestRule.onNodeWithText("You'll be doing 11 and 12 NCERTs.").assertIsDisplayed()
    composeTestRule.onNodeWithText("Advanced").assertIsDisplayed()
    composeTestRule.onNodeWithText("You'll be doing popular books for competitive exams.").assertIsDisplayed()

    // Navigate back to Home and open Content Manager
    composeTestRule.onNodeWithTag("foundation_back_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("hero_add_lesson_button").performClick()
    composeTestRule.waitForIdle()

    // Enter a lesson title and save under Basic -> General Science
    composeTestRule.onNodeWithTag("lesson_title_input").performTextInput("Newton's Laws")
    composeTestRule.onNodeWithTag("lesson_desc_input").performTextInput("Core mechanics concepts")
    composeTestRule.onNodeWithTag("save_lesson_button").performClick()
    composeTestRule.waitForIdle()

    // Navigate back to Learn -> Start -> Basic -> General Science
    composeTestRule.onNodeWithTag("nav_learn_tab").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("start_foundation_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("track_card_basic").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("subject_card_science").performClick()
    composeTestRule.waitUntil(timeoutMillis = 3_000) {
      runCatching {
          composeTestRule.onNodeWithText("Newton's Laws").assertIsDisplayed()
          true
        }
        .getOrDefault(false)
    }
  }
}
