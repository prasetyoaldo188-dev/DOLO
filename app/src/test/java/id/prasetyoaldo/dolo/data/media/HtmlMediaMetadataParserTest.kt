package id.prasetyoaldo.dolo.data.media

import id.prasetyoaldo.dolo.data.scraper.parser.HtmlMetadataParser
import id.prasetyoaldo.dolo.domain.model.MediaExtractionSource
import id.prasetyoaldo.dolo.domain.model.MediaType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class HtmlMediaMetadataParserTest {
    private val parser = HtmlMediaMetadataParser(HtmlMetadataParser())
    private val baseUrl = MediaTestSupport.youtubeUrl

    @Test
    fun extractsOpenGraphHtmlAndJsonLdCandidates() {
        val document = MediaTestSupport.document(MediaTestSupport.fixture("generic"))
        val parsed = parser.parse(document, baseUrl)

        assertTrue(parsed.candidates.any {
            it.url == "https://cdn.example.com/video.mp4" &&
                it.mediaTypeHint == MediaType.VIDEO &&
                it.source == MediaExtractionSource.OPEN_GRAPH
        })
        assertTrue(parsed.candidates.any {
            it.url == "https://cdn.example.com/audio.mp3" &&
                it.mediaTypeHint == MediaType.AUDIO
        })
        assertTrue(parsed.candidates.any {
            it.url == "https://cdn.example.com/html-video.webm" &&
                it.source == MediaExtractionSource.HTML_VIDEO
        })
        assertTrue(parsed.candidates.any {
            it.url == "https://cdn.example.com/html-audio.ogg" &&
                it.source == MediaExtractionSource.HTML_AUDIO
        })
        assertTrue(parsed.candidates.any {
            it.url == "https://cdn.example.com/jsonld.mp4" &&
                it.source == MediaExtractionSource.JSON_LD &&
                it.durationSeconds == 65L
        })
        assertTrue(parsed.candidates.any {
            it.url == "https://cdn.example.com/jsonld-thumb.jpg" && it.isPreview
        })
    }

    @Test
    fun ignoresSmallAvatarImagesButKeepsContentImages() {
        val document = MediaTestSupport.document(MediaTestSupport.fixture("generic"))
        val parsed = parser.parse(document, baseUrl)

        assertTrue(parsed.candidates.any { it.url == "https://cdn.example.com/content.jpg" })
        assertFalse(parsed.candidates.any { it.url == "https://cdn.example.com/avatar.jpg" })
    }

    @Test
    fun marksOpenGraphImagesAsPreviewOnly() {
        val document = MediaTestSupport.document(MediaTestSupport.fixture("generic"))
        val parsed = parser.parse(document, baseUrl)

        val image = parsed.candidates.first {
            it.url == "https://cdn.example.com/thumb.jpg"
        }
        assertTrue(image.isPreview)
        assertEquals(MediaType.IMAGE, image.mediaTypeHint)
        assertNotNull(image.title)
    }
}
