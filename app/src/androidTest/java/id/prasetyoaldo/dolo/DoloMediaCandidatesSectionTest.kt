package id.prasetyoaldo.dolo

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.test.ext.junit.runners.AndroidJUnit4
import id.prasetyoaldo.dolo.domain.model.MediaCandidate
import id.prasetyoaldo.dolo.domain.model.MediaExtractionConfidence
import id.prasetyoaldo.dolo.domain.model.MediaExtractionResult
import id.prasetyoaldo.dolo.domain.model.MediaExtractionSource
import id.prasetyoaldo.dolo.domain.model.MediaExtractionStatus
import id.prasetyoaldo.dolo.domain.model.MediaFormat
import id.prasetyoaldo.dolo.domain.model.MediaType
import id.prasetyoaldo.dolo.domain.model.ThemeMode
import id.prasetyoaldo.dolo.domain.model.UrlPlatform
import id.prasetyoaldo.dolo.ui.components.DoloMediaCandidatesSection
import id.prasetyoaldo.dolo.ui.theme.DoloTheme
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DoloMediaCandidatesSectionTest {

    @get:Rule
    val composeTestRule = createComposeRule()

    @Test
    fun showsMediaCandidatesWithoutDownloadAction() {
        composeTestRule.setContent {
            DoloTheme(themeMode = ThemeMode.LIGHT) {
                DoloMediaCandidatesSection(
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
                )
            }
        }

        composeTestRule.onNodeWithText("Media ditemukan").assertIsDisplayed()
        composeTestRule.onNodeWithText("Video Contoh").assertIsDisplayed()
        composeTestRule.onNodeWithText("cdn.example.com", substring = true).assertIsDisplayed()
        composeTestRule.onAllNodesWithText("Unduh", substring = true).assertCountEquals(0)
    }
}
