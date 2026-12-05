package id.my.mediaro

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.test.ext.junit.runners.AndroidJUnit4
import id.my.mediaro.domain.model.MediaCandidate
import id.my.mediaro.domain.model.MediaExtractionConfidence
import id.my.mediaro.domain.model.MediaExtractionResult
import id.my.mediaro.domain.model.MediaExtractionSource
import id.my.mediaro.domain.model.MediaExtractionStatus
import id.my.mediaro.domain.model.MediaFormat
import id.my.mediaro.domain.model.MediaType
import id.my.mediaro.domain.model.ThemeMode
import id.my.mediaro.domain.model.UrlPlatform
import id.my.mediaro.ui.components.MediaRoMediaCandidatesSection
import id.my.mediaro.ui.theme.MediaRoTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class MediaRoMediaCandidatesSectionTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun showsDownloadActionForEligibleCandidate() {
        var downloaded: MediaCandidate? = null
        composeTestRule.setContent {
            MediaRoTheme(themeMode = ThemeMode.LIGHT) {
                MediaRoMediaCandidatesSection(
                    result = MediaExtractionResult(
                        status = MediaExtractionStatus.SUCCESS,
                        sourceUrl = "https://www.youtube.com/watch?v=abc123",
                        platform = UrlPlatform.YOUTUBE,
                        candidates = listOf(
                            MediaCandidate(
                                id = "media-1",
                                url = "https://cdn.example.com/video.mp4?token=abc",
                                mediaType = MediaType.VIDEO,
                                format = MediaFormat.MP4,
                                platform = UrlPlatform.YOUTUBE,
                                source = MediaExtractionSource.OPEN_GRAPH,
                                title = "Video Contoh",
                                width = 1280,
                                height = 720,
                                durationSeconds = 42,
                                qualityLabel = "720p",
                                confidence = MediaExtractionConfidence.HIGH,
                            ),
                        ),
                    ),
                    onDownload = { downloaded = it },
                )
            }
        }

        composeTestRule.onNodeWithText("Media ditemukan").assertIsDisplayed()
        composeTestRule.onNodeWithText("Video Contoh").assertIsDisplayed()
        composeTestRule.onNodeWithText("cdn.example.com", substring = true).assertIsDisplayed()
        composeTestRule.onNodeWithText("Unduh").assertIsDisplayed().performClick()
        composeTestRule.runOnIdle {
            assertEquals("media-1", downloaded?.id)
        }
    }
}
