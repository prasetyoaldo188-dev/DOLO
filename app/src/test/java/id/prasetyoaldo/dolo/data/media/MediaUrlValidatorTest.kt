package id.prasetyoaldo.dolo.data.media

import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaUrlValidatorTest {
    private val validator = MediaUrlValidator()
    private val baseUrl = "https://www.youtube.com/watch?v=abc123".toHttpUrl()

    @Test
    fun acceptsHttpsMediaAndPreservesQuery() {
        val result = validator.validate(
            "https://cdn.example.com/video.mp4?token=abc&expires=123",
            baseUrl,
        )

        assertTrue(result is MediaUrlValidation.Valid)
        assertEquals(
            "https://cdn.example.com/video.mp4?token=abc&expires=123",
            (result as MediaUrlValidation.Valid).url,
        )
    }

    @Test
    fun resolvesRelativeAndProtocolRelativeUrls() {
        val relative = validator.validate("/media/video.mp4", baseUrl)
        val protocolRelative = validator.validate("//cdn.example.com/video.mp4", baseUrl)

        assertEquals(
            "https://www.youtube.com/media/video.mp4",
            (relative as MediaUrlValidation.Valid).url,
        )
        assertEquals(
            "https://cdn.example.com/video.mp4",
            (protocolRelative as MediaUrlValidation.Valid).url,
        )
    }

    @Test
    fun rejectsUnsupportedAndInsecureSchemes() {
        assertRejected(MediaUrlRejection.UNSUPPORTED_SCHEME, "javascript:alert(1)")
        assertRejected(MediaUrlRejection.UNSUPPORTED_SCHEME, "data:video/mp4;base64,AAAA")
        assertRejected(MediaUrlRejection.UNSUPPORTED_SCHEME, "file:///etc/passwd")
        assertRejected(MediaUrlRejection.UNSUPPORTED_SCHEME, "blob:https://cdn.example.com/abc")
        assertRejected(MediaUrlRejection.UNSUPPORTED_SCHEME, "ftp://cdn.example.com/video.mp4")
        assertRejected(MediaUrlRejection.NOT_HTTPS, "http://cdn.example.com/video.mp4")
    }

    @Test
    fun rejectsUnsafeAuthorities() {
        assertRejected(MediaUrlRejection.NON_STANDARD_PORT, "https://cdn.example.com:8443/video.mp4")
        assertRejected(MediaUrlRejection.CREDENTIALS, "https://user:pass@cdn.example.com/video.mp4")
        assertRejected(MediaUrlRejection.LOCAL_HOST, "https://localhost/video.mp4")
        assertRejected(MediaUrlRejection.LOCAL_HOST, "https://cdn.local/video.mp4")
        assertRejected(MediaUrlRejection.IP_LITERAL, "https://127.0.0.1/video.mp4")
        assertRejected(MediaUrlRejection.IP_LITERAL, "https://[::1]/video.mp4")
        assertRejected(MediaUrlRejection.UNSAFE_HOST, "https://example/video.mp4")
    }

    @Test
    fun rejectsMalformedAndOversizedValues() {
        assertRejected(MediaUrlRejection.MALFORMED, "")
        assertRejected(MediaUrlRejection.MALFORMED, "https://")
        assertRejected(MediaUrlRejection.TOO_LONG, "https://cdn.example.com/${"a".repeat(2_100)}")
        assertRejected(MediaUrlRejection.CONTROL_CHARACTER, "https://cdn.example.com/a\nb.mp4")
    }

    private fun assertRejected(reason: MediaUrlRejection, value: String) {
        val result = validator.validate(value, baseUrl)
        assertTrue("$value seharusnya ditolak", result is MediaUrlValidation.Rejected)
        assertEquals(reason, (result as MediaUrlValidation.Rejected).reason)
    }
}
