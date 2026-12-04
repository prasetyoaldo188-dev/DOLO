package id.prasetyoaldo.dolo.data.download

import id.prasetyoaldo.dolo.data.download.network.DownloadUrlRejection
import id.prasetyoaldo.dolo.data.download.network.DownloadUrlValidation
import id.prasetyoaldo.dolo.data.download.network.DownloadUrlValidator
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class DownloadUrlValidatorTest {
    private val validator = DownloadUrlValidator()

    @Test
    fun acceptsHttpsUrlOnStandardPort() {
        assertValid("https://cdn.example.com/video.mp4?token=abc")
    }

    @Test
    fun rejectsHttpUrl() {
        assertRejected("http://cdn.example.com/video.mp4", DownloadUrlRejection.NOT_HTTPS)
    }

    @Test
    fun rejectsNonStandardPort() {
        assertRejected("https://cdn.example.com:8443/video.mp4", DownloadUrlRejection.NON_STANDARD_PORT)
    }

    @Test
    fun rejectsCredentials() {
        assertRejected(
            "https://user:secret@cdn.example.com/video.mp4",
            DownloadUrlRejection.CREDENTIALS,
        )
    }

    @Test
    fun rejectsLocalHostnames() {
        assertRejected("https://localhost/video.mp4", DownloadUrlRejection.LOCAL_HOST)
        assertRejected("https://media.local/video.mp4", DownloadUrlRejection.LOCAL_HOST)
    }

    @Test
    fun rejectsIpLiteralHosts() {
        assertRejected("https://127.0.0.1/video.mp4", DownloadUrlRejection.IP_LITERAL)
        assertRejected("https://[::1]/video.mp4", DownloadUrlRejection.IP_LITERAL)
    }

    @Test
    fun rejectsControlCharacters() {
        assertRejected(
            "https://cdn.example.com/vi\ndeo.mp4",
            DownloadUrlRejection.CONTROL_CHARACTER,
        )
    }

    @Test
    fun rejectsUnsupportedSchemes() {
        assertRejected("ftp://cdn.example.com/video.mp4", DownloadUrlRejection.UNSUPPORTED_SCHEME)
        assertRejected("javascript:alert(1)", DownloadUrlRejection.UNSUPPORTED_SCHEME)
        assertRejected("data:video/mp4;base64,AAAA", DownloadUrlRejection.UNSUPPORTED_SCHEME)
    }

    @Test
    fun rejectsOverlongUrl() {
        val url = "https://cdn.example.com/" + "a".repeat(2_100)
        assertRejected(url, DownloadUrlRejection.TOO_LONG)
    }

    @Test
    fun resolvesRelativeRedirectAgainstHttpsBase() {
        val result = validator.validateRedirect(
            currentUrl = "https://cdn.example.com/path/video.mp4".toHttpUrl(),
            location = "../other/video.mp4",
        )

        assertTrue(result is DownloadUrlValidation.Valid)
        assertEquals(
            "https://cdn.example.com/other/video.mp4",
            (result as DownloadUrlValidation.Valid).url,
        )
    }

    @Test
    fun rejectsRedirectDowngrade() {
        val result = validator.validateRedirect(
            currentUrl = "https://cdn.example.com/video.mp4".toHttpUrl(),
            location = "http://cdn.example.com/video.mp4",
        )

        assertRejected(result, DownloadUrlRejection.NOT_HTTPS)
    }

    @Test
    fun rejectsRedirectToIpLiteral() {
        val result = validator.validateRedirect(
            currentUrl = "https://cdn.example.com/video.mp4".toHttpUrl(),
            location = "https://192.168.1.10/video.mp4",
        )

        assertRejected(result, DownloadUrlRejection.IP_LITERAL)
    }

    private fun assertValid(url: String) {
        val result = validator.validate(url)
        assertTrue("Expected valid URL: $url, got $result", result is DownloadUrlValidation.Valid)
    }

    private fun assertRejected(url: String, reason: DownloadUrlRejection) {
        assertRejected(validator.validate(url), reason)
    }

    private fun assertRejected(result: DownloadUrlValidation, reason: DownloadUrlRejection) {
        assertTrue("Expected rejected result, got $result", result is DownloadUrlValidation.Rejected)
        assertEquals(reason, (result as DownloadUrlValidation.Rejected).reason)
    }
}
