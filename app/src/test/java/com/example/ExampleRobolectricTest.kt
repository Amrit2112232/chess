package com.example

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.core.app.ApplicationProvider
import android.content.Context
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun `read string from context`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val appName = context.getString(R.string.app_name)
        assertEquals("Crown Chess", appName)
    }

    @Test
    fun `launch chess screen and play opening moves in pass and play`() {
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("Crown Chess").assertIsDisplayed()
        composeTestRule.onNodeWithTag("chess_board").assertIsDisplayed()

        // Switch to Pass & Play via New Match sheet
        composeTestRule.onNodeWithTag("new_game_button").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithTag("mode_pass_and_play").performClick()
        composeTestRule.onNodeWithTag("start_match_button").performClick()
        composeTestRule.waitForIdle()

        // Play 1. e4 e5
        composeTestRule.onNodeWithTag("square_e2").performClick()
        composeTestRule.onNodeWithTag("square_e4").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("e4").assertIsDisplayed()

        composeTestRule.onNodeWithTag("square_e7").performClick()
        composeTestRule.onNodeWithTag("square_e5").performClick()
        composeTestRule.waitForIdle()
        composeTestRule.onNodeWithText("e5").assertIsDisplayed()
    }
}
