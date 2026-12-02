package id.prasetyoaldo.dolo

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MainActivityTest {

    @get:Rule
    val composeTestRule = createAndroidComposeRule<MainActivity>()

    @Test
    fun homeScreenShowsBrandAndFoundationStatus() {
        composeTestRule.onNodeWithText("Social Downloader").assertIsDisplayed()
        composeTestRule.onNodeWithText("Fondasi Phase 1").assertIsDisplayed()
    }
}
