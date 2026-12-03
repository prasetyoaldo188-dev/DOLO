package id.prasetyoaldo.dolo.data.url

import id.prasetyoaldo.dolo.domain.model.UrlContentKind
import id.prasetyoaldo.dolo.domain.model.UrlDetectionStatus
import id.prasetyoaldo.dolo.domain.model.UrlPlatform
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UrlParserTest {
    private val parser = UrlParser()

    @Test
    fun recognizesSupportedVideoUrl() {
        val result = parser.parse("https://www.tiktok.com/@dolo/video/123?is_from_webapp=1")

        assertEquals(UrlDetectionStatus.RECOGNIZED, result.status)
        val detected = requireNotNull(result.detectedUrl)
        assertEquals(UrlPlatform.TIKTOK, detected.platform)
        assertEquals(UrlContentKind.VIDEO, detected.contentKind)
        assertEquals("www.tiktok.com", detected.host)
        assertFalse(detected.isShortLink)
        assertTrue(detected.normalizedUrl.contains("?is_from_webapp=1"))
    }

    @Test
    fun recognizesShortLinksWithoutResolvingThem() {
        val result = parser.parse("https://youtu.be/dQw4w9WgXcQ")

        assertEquals(UrlDetectionStatus.SHORT_LINK_RECOGNIZED, result.status)
        val detected = requireNotNull(result.detectedUrl)
        assertEquals(UrlPlatform.YOUTUBE, detected.platform)
        assertEquals(UrlContentKind.SHORT_LINK, detected.contentKind)
        assertTrue(detected.isShortLink)
        assertEquals("https://youtu.be/dQw4w9WgXcQ", detected.normalizedUrl)
    }

    @Test
    fun recognizesProfileWhenContentKindIsUnknown() {
        val result = parser.parse("https://www.instagram.com/dolo.app/")

        assertEquals(UrlDetectionStatus.RECOGNIZED, result.status)
        assertEquals(UrlContentKind.PROFILE, result.detectedUrl?.contentKind)
    }

    @Test
    fun reportsValidForUnclassifiedPathOnSupportedHost() {
        val result = parser.parse("https://www.facebook.com/login")

        assertEquals(UrlDetectionStatus.VALID, result.status)
        assertEquals(UrlContentKind.UNKNOWN, result.detectedUrl?.contentKind)
    }

    @Test
    fun rejectsUnsupportedDomain() {
        val result = parser.parse("https://example.com/video/123")

        assertEquals(UrlDetectionStatus.UNSUPPORTED_DOMAIN, result.status)
        val detected = requireNotNull(result.detectedUrl)
        assertNull(detected.platform)
        assertEquals("example.com", detected.host)
    }

    @Test
    fun rejectsNonHttpsSchemes() {
        assertEquals(
            UrlDetectionStatus.UNSUPPORTED_SCHEME,
            parser.parse("http://www.tiktok.com/@dolo/video/123").status,
        )
        assertEquals(
            UrlDetectionStatus.UNSUPPORTED_SCHEME,
            parser.parse("ftp://www.tiktok.com/file").status,
        )
        assertEquals(
            UrlDetectionStatus.UNSUPPORTED_SCHEME,
            parser.parse("file:///storage/emulated/0/video.mp4").status,
        )
    }

    @Test
    fun rejectsCredentialsLocalHostsIpsAndUnexpectedPorts() {
        assertEquals(
            UrlDetectionStatus.UNSAFE_URL,
            parser.parse("https://user:pass@www.tiktok.com/@dolo/video/123").status,
        )
        assertEquals(
            UrlDetectionStatus.UNSAFE_URL,
            parser.parse("https://localhost/video").status,
        )
        assertEquals(
            UrlDetectionStatus.UNSAFE_URL,
            parser.parse("https://127.0.0.1/video").status,
        )
        assertEquals(
            UrlDetectionStatus.UNSAFE_URL,
            parser.parse("https://[::1]/video").status,
        )
        assertEquals(
            UrlDetectionStatus.UNSAFE_URL,
            parser.parse("https://www.tiktok.com:8443/@dolo/video/123").status,
        )
        assertEquals(
            UrlDetectionStatus.UNSAFE_URL,
            parser.parse("https://tiktok.com./@dolo/video/123").status,
        )
    }

    @Test
    fun rejectsMalformedCandidates() {
        assertEquals(UrlDetectionStatus.EMPTY, parser.parse("   ").status)
        assertEquals(UrlDetectionStatus.INVALID_FORMAT, parser.parse("www.tiktok.com").status)
        assertEquals(UrlDetectionStatus.INVALID_FORMAT, parser.parse("https://").status)
        assertEquals(UrlDetectionStatus.INVALID_FORMAT, parser.parse("https://tiktok.com/video 123").status)
    }

    @Test
    fun normalizesSchemeAndHostCase() {
        val result = parser.parse("HTTPS://WWW.TIKTOK.COM/@dolo/video/123")

        assertEquals(UrlDetectionStatus.RECOGNIZED, result.status)
        assertEquals("https://www.tiktok.com/@dolo/video/123", result.detectedUrl?.normalizedUrl)
    }
}
