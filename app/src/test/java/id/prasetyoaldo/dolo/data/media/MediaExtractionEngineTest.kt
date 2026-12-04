package id.prasetyoaldo.dolo.data.media

import id.prasetyoaldo.dolo.domain.model.MediaAvailabilityStatus
import id.prasetyoaldo.dolo.domain.model.MediaExtractionError
import id.prasetyoaldo.dolo.domain.model.MediaExtractionStatus
import id.prasetyoaldo.dolo.domain.model.MediaType
import id.prasetyoaldo.dolo.domain.model.UrlPlatform
import okhttp3.HttpUrl
import org.jsoup.nodes.Document
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class MediaExtractionEngineTest {
    private val engine = MediaTestSupport.engine()

    @Test
    fun extractsAllSupportedMediaFromGenericHtml() {
        val result = engine.extract(
            document = MediaTestSupport.document(MediaTestSupport.fixture("generic")),
            baseUrl = MediaTestSupport.youtubeUrl,
            platform = UrlPlatform.YOUTUBE,
            sourceUrl = MediaTestSupport.youtubeUrl.toString(),
        )

        assertEquals(MediaExtractionStatus.SUCCESS, result.status)
        assertEquals(4, result.videoCount)
        assertEquals(2, result.audioCount)
        assertEquals(4, result.imageCount)
        assertTrue(result.candidates.any { it.url == "https://cdn.example.com/jsonld.mp4" })
        assertTrue(result.candidates.any { it.url == "https://cdn.example.com/html-video-alt.mp4" })
        assertTrue(result.candidates.all { it.securityStatus.name == "SYNTAX_VALID_UNVERIFIED_HOST" })
    }

    @Test
    fun rejectsUnsafeCandidatesAndReportsTheReason() {
        val result = engine.extract(
            document = MediaTestSupport.document(MediaTestSupport.fixture("unsafe")),
            baseUrl = MediaTestSupport.youtubeUrl,
            platform = UrlPlatform.YOUTUBE,
            sourceUrl = MediaTestSupport.youtubeUrl.toString(),
        )

        assertEquals(MediaExtractionStatus.UNSAFE_MEDIA_URL, result.status)
        assertTrue(result.candidates.isEmpty())
        assertTrue(result.unsupportedCount >= 1)
    }

    @Test
    fun marksDrmProtectedMediaWithoutBypassingIt() {
        val result = engine.extract(
            document = MediaTestSupport.document(MediaTestSupport.fixture("drm")),
            baseUrl = MediaTestSupport.youtubeUrl,
            platform = UrlPlatform.YOUTUBE,
            sourceUrl = MediaTestSupport.youtubeUrl.toString(),
        )

        assertEquals(MediaExtractionStatus.DRM_PROTECTED, result.status)
        assertEquals(1, result.candidateCount)
        assertEquals(
            MediaAvailabilityStatus.DRM_PROTECTED,
            result.candidates.single().availabilityStatus,
        )
    }

    @Test
    fun returnsNoMediaForEmptyPages() {
        val result = engine.extract(
            document = MediaTestSupport.document("<html><head></head><body></body></html>"),
            baseUrl = MediaTestSupport.youtubeUrl,
            platform = UrlPlatform.YOUTUBE,
            sourceUrl = MediaTestSupport.youtubeUrl.toString(),
        )

        assertEquals(MediaExtractionStatus.NO_MEDIA_FOUND, result.status)
        assertTrue(result.candidates.isEmpty())
    }

    @Test
    fun reportsPreviewOnlyAsPartialSuccess() {
        val result = engine.extract(
            document = MediaTestSupport.document(
                """<html><head><meta property="og:image" content="https://cdn.example.com/a.jpg"></head></html>""",
            ),
            baseUrl = MediaTestSupport.youtubeUrl,
            platform = UrlPlatform.YOUTUBE,
            sourceUrl = MediaTestSupport.youtubeUrl.toString(),
        )

        assertEquals(MediaExtractionStatus.PARTIAL_SUCCESS, result.status)
        assertEquals(MediaType.IMAGE, result.candidates.single().mediaType)
        assertTrue(result.candidates.single().isPreview)
    }

    @Test
    fun reportsManifestOnlyAsPartialSuccess() {
        val result = engine.extract(
            document = MediaTestSupport.document(
                """<html><head><meta property="og:video" content="https://cdn.example.com/live.m3u8"><meta property="og:video:type" content="application/vnd.apple.mpegurl"></head></html>""",
            ),
            baseUrl = MediaTestSupport.youtubeUrl,
            platform = UrlPlatform.YOUTUBE,
            sourceUrl = MediaTestSupport.youtubeUrl.toString(),
        )

        assertEquals(MediaExtractionStatus.PARTIAL_SUCCESS, result.status)
        assertTrue(result.candidates.single().isManifest)
        assertFalse(result.candidates.single().url.contains("token"))
    }

    @Test
    fun reportsParseErrorWhenPlatformExtractorFails() {
        val registry = PlatformMediaExtractorRegistry(
            EmbeddedJsonMediaParser(),
            mapOf(
                UrlPlatform.YOUTUBE to object : PlatformMediaExtractor {
                    override val platform: UrlPlatform = UrlPlatform.YOUTUBE

                    override fun extract(
                        document: Document,
                        baseUrl: HttpUrl,
                    ): List<RawMediaCandidate> = throw IllegalStateException("parser rusak")
                },
            ),
        )
        val result = MediaTestSupport.engine(registry).extract(
            document = MediaTestSupport.document("<html><head></head><body></body></html>"),
            baseUrl = MediaTestSupport.youtubeUrl,
            platform = UrlPlatform.YOUTUBE,
            sourceUrl = MediaTestSupport.youtubeUrl.toString(),
        )

        assertEquals(MediaExtractionStatus.PARSE_ERROR, result.status)
        assertEquals(MediaExtractionError.PARSE_ERROR, result.error)
    }
}
