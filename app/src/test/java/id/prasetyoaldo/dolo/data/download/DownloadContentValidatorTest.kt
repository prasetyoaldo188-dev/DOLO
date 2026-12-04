package id.prasetyoaldo.dolo.data.download

import id.prasetyoaldo.dolo.domain.model.MediaType
import org.junit.Assert.assertEquals
import org.junit.Test

class DownloadContentValidatorTest {
    private val validator = DownloadContentValidator()

    @Test
    fun acceptsMatchingMediaType() {
        assertEquals(
            DownloadContentValidation.ACCEPTED,
            validator.validate("video/mp4", null, MediaType.VIDEO),
        )
        assertEquals(
            DownloadContentValidation.ACCEPTED,
            validator.validate("audio/mpeg", "identity", MediaType.AUDIO),
        )
        assertEquals(
            DownloadContentValidation.ACCEPTED,
            validator.validate("image/webp; charset=binary", null, MediaType.IMAGE),
        )
    }

    @Test
    fun acceptsMissingContentType() {
        assertEquals(
            DownloadContentValidation.ACCEPTED,
            validator.validate(null, null, MediaType.VIDEO),
        )
    }

    @Test
    fun rejectsHtmlAndJsonResponses() {
        assertEquals(
            DownloadContentValidation.TYPE_REJECTED,
            validator.validate("text/html; charset=utf-8", null, MediaType.VIDEO),
        )
        assertEquals(
            DownloadContentValidation.TYPE_REJECTED,
            validator.validate("application/json", null, MediaType.VIDEO),
        )
        assertEquals(
            DownloadContentValidation.TYPE_REJECTED,
            validator.validate("application/ld+json", null, MediaType.VIDEO),
        )
    }

    @Test
    fun rejectsImageForVideoCandidate() {
        assertEquals(
            DownloadContentValidation.TYPE_REJECTED,
            validator.validate("image/jpeg", null, MediaType.VIDEO),
        )
    }

    @Test
    fun rejectsVideoForImageCandidate() {
        assertEquals(
            DownloadContentValidation.TYPE_REJECTED,
            validator.validate("video/mp4", null, MediaType.IMAGE),
        )
    }

    @Test
    fun rejectsNonIdentityEncoding() {
        assertEquals(
            DownloadContentValidation.ENCODING_REJECTED,
            validator.validate("video/mp4", "gzip", MediaType.VIDEO),
        )
    }

    @Test
    fun rejectsManifestContentTypes() {
        assertEquals(
            DownloadContentValidation.TYPE_REJECTED,
            validator.validate("application/vnd.apple.mpegurl", null, MediaType.VIDEO),
        )
        assertEquals(
            DownloadContentValidation.TYPE_REJECTED,
            validator.validate("application/dash+xml", null, MediaType.VIDEO),
        )
    }
}
