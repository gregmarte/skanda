package com.gregmarte.skanda

import androidx.test.platform.app.InstrumentationRegistry
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.assertTextContains
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.doubleClick

import org.junit.Test
import org.junit.runner.RunWith

import org.junit.Assert.*

/**
 * Instrumented test, which will execute on an Android device.
 *
 * See [testing documentation](http://d.android.com/tools/testing).
 */
@RunWith(AndroidJUnit4::class)
class ExampleInstrumentedTest {
    @get:org.junit.Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun useAppContext() {
        // Context of the app under test.
        val appContext = InstrumentationRegistry.getInstrumentation().targetContext
        assertEquals("com.gregmarte.skanda", appContext.packageName)
    }

    @Test // Bug001
    fun selectingLunarFolderDoesNotCrash() {
        composeTestRule.onNodeWithText("List").performClick()
        composeTestRule.onNodeWithText("level1").performClick()
        composeTestRule.onNodeWithText("lunar").performClick()
        composeTestRule.onNodeWithText("lunar").assertIsDisplayed()
    }

    @Test
    fun switchingFoldersDoesNotCrash() {
        composeTestRule.onNodeWithTag("list-tab").performClick()
        composeTestRule.onNodeWithTag("folder-selector").performClick()
        composeTestRule.onNodeWithText("lunar").performClick()
        composeTestRule.onNodeWithTag("folder-selector").assertTextContains("lunar")

        composeTestRule.onNodeWithTag("folder-selector").performClick()
        composeTestRule.onNodeWithText("solar").performClick()
        composeTestRule.onNodeWithTag("folder-selector").assertTextContains("solar")

        composeTestRule.onNodeWithTag("folder-selector").performClick()
        composeTestRule.onNodeWithText("level0").performClick()
        composeTestRule.onNodeWithTag("folder-selector").assertTextContains("level0")
    }

    @Test
    fun selectingLunarImageOpensFullscreen() {
        composeTestRule.onNodeWithTag("list-tab").performClick()
        composeTestRule.onNodeWithTag("folder-selector").performClick()
        composeTestRule.onNodeWithText("lunar").performClick()
        composeTestRule.onNodeWithText("01-Magnetic.jpg").performClick()

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.onAllNodes(hasTestTag("fullscreen-image"))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeTestRule.onNodeWithTag("fullscreen-image").assertIsDisplayed()
    }

    @Test
    fun selectedLunarImageRemainsHighlighted() {
        composeTestRule.onNodeWithTag("list-tab").performClick()
        composeTestRule.onNodeWithTag("folder-selector").performClick()
        composeTestRule.onNodeWithText("lunar").performClick()
        composeTestRule.onNodeWithText("01-Magnetic.jpg").performClick()

        composeTestRule.onNodeWithTag("selected-list-image").assertIsDisplayed()
    }

    @Test
    fun fullscreenImageClosesOnDoubleTap() {
        composeTestRule.onNodeWithTag("list-tab").performClick()
        composeTestRule.onNodeWithTag("folder-selector").performClick()
        composeTestRule.onNodeWithText("lunar").performClick()
        composeTestRule.onNodeWithText("01-Magnetic.jpg").performClick()

        composeTestRule.waitUntil(timeoutMillis = 5_000) {
            composeTestRule.onAllNodes(hasTestTag("fullscreen-image"))
                .fetchSemanticsNodes()
                .isNotEmpty()
        }
        composeTestRule.onNodeWithTag("fullscreen-image")
            .performTouchInput { doubleClick() }
        composeTestRule.onNodeWithTag("fullscreen-image").assertDoesNotExist()
    }

    @Test
    fun homeDateToggleReturnsToToday() {
        composeTestRule.onNodeWithTag("home-date-toggle").assertTextContains("tomorrow")
        composeTestRule.onNodeWithTag("home-date-toggle").performClick()
        composeTestRule.onNodeWithTag("home-date-toggle").assertTextContains("today")
        composeTestRule.onNodeWithTag("home-date-toggle").performClick()
        composeTestRule.onNodeWithTag("home-date-toggle").assertTextContains("tomorrow")
    }
}