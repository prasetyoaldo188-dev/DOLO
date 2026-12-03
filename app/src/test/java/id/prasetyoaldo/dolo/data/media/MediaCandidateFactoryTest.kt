package id.prasetyoaldo.dolo.data.media

import id.prasetyoaldo.dolo.domain.model.MediaAvailabilityStatus
import id.prasetyoaldo.dolo.domain.model.MediaExtractionConfidence
import id.prasetyoaldo.dolo.domain.model.MediaExtractionSource
import id.prasetyoaldo.dolo.domain.model.MediaFormat
import id.prasetyoaldo.dolo.domain.model.MediaType
import id.prasetyoaldo.dolo.domain.model.MediaUrlSecurityStatus
import id.prasetyoaldo.dolo.domain.model.UrlPlatform
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaCandidateFactoryTest {
    private val factory = MediaCandidateFactory(
        urlValidator = MediaUrlValidator(),
        formatDetector = MediaFormatDetector(),
    )
    private val baseUrl = "https://www.youtube.com/watch?v=abc123".toHttpUrl()

    @Test
    fun createsAValidatedCandidateWithMetadata() {
        val result = factory.create(
            raw = raw(
                url = "https://cdn.example.com/video.mp4?token=abc",
                width = 1280,
                height = 720,
                durationSeconds = 42,
                title = "  Video   Contoh  ",
            ),
            baseUrl = baseUrl,
            platform = UrlPlatform.YOUTUBE,
            drmDetected = false,
        )

        assertTrue(result is MediaCandidateCreation.Valid)
        val candidate = (result as MediaCandidateCreation.Valid).candidate
        assertEquals(MediaType.VIDEO, candidate.mediaType)
        assertEquals(MediaFormat.MP4, candidate.format)
        assertEquals("https://cdn.example.com/video.mp4?token=abc", candidate.url)
        assertEquals("Video Contoh", candidate.title)
        assertEquals("720p", candidate.qualityLabel)
        assertEquals(MediaUrlSecurityStatus.SYNTAX_VALID_UNVERIFIED_HOST, candidate.securityStatus)
        assertEquals(MediaAvailabilityStatus.AVAILABLE_REFERENCE, candidate.availabilityStatus)
        assertEquals(UrlPlatform.YOUTUBE, candidate.platform)
    }

    @Test
    fun marksPreviewManifestAndDrmCandidates() {
        val preview = create(raw(isPreview = true))
        val manifest = create(raw(url = "https://cdn.example.com/live.m3u8"))
        val drm = create(raw(), drmDetected = true)

        assertEquals(MediaAvailabilityStatus.PREVIEW_ONLY, preview.availabilityStatus)
        assertEquals(MediaAvailabilityStatus.MANIFEST_REFERENCE, manifest.availabilityStatus)
        assertTrue(manifest.isManifest)
        assertEquals(MediaAvailabilityStatus.DRM_PROTECTED, drm.availabilityStatus)
    }

    @Test
    fun rejectsUnsafeInvalidAndUnsupportedCandidates() {
        assertEquals(
            MediaCandidateRejection.UNSAFE_URL,
            reject(raw(url = "https://localhost/video.mp4")),
        )
        assertEquals(
            MediaCandidateRejection.INVALID_URL,
            reject(raw(url = "https://")),
        )
        assertEquals(
            MediaCandidateRejection.UNSUPPORTED_MEDIA,
            reject(
                raw(
                    url = "https://cdn.example.com/media",
                    mediaTypeHint = MediaType.UNKNOWN,
                ),
            ),
        )
    }

    @Test
    fun usesStableCandidateId() {
        val first = create(raw())
        val second = create(raw(title = "Judul berbeda"))

        assertEquals(first.id, second.id)
    }

    private fun create(raw: RawMediaCandidate, drmDetected: Boolean = false) =
        (factory.create(raw, baseUrl, UrlPlatform.YOUTUBE, drmDetected) as MediaCandidateCreation.Valid)
            .candidate

    private fun reject(raw: RawMediaCandidate): MediaCandidateRejection =
        (factory.create(raw, baseUrl, UrlPlatform.YOUTUBE, drmDetected = false) as
            MediaCandidateCreation.Rejected).reason

    private fun raw(
        url: String = "https://cdn.example.com/video.mp4",
        mediaTypeHint: MediaType = MediaType.VIDEO,
        formatHint: String? = null,
        width: Int? = 1280,
        height: Int? = 720,
        durationSeconds: Long? = 42,
        title: String? = "Video Contoh",
        isPreview: Boolean = false,
    ) = RawMediaCandidate(
        url = url,
        mediaTypeHint = mediaTypeHint,
        formatHint = formatHint,
        mimeType = null,
        source = MediaExtractionSource.OPEN_GRAPH,
        title = title,
        width = width,
        height = height,
        durationSeconds = durationSeconds,
        isPreview = isPreview,
        confidence = MediaExtractionConfidence.HIGH,
    )
}
