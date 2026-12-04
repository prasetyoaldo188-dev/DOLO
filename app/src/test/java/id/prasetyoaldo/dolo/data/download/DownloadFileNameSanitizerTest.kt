package id.prasetyoaldo.dolo.data.download

import id.prasetyoaldo.dolo.domain.model.MediaFormat
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DownloadFileNameSanitizerTest {
    @Test
    fun removesPathTraversalAndKeepsVerifiedExtension() {
        val name = DownloadFileNameSanitizer.sanitize(
            rawName = "../../private/video.mp4",
            fallbackBase = "fallback",
            format = MediaFormat.MP4,
        )

        assertEquals("video.mp4", name)
        assertFalse(name.contains("/"))
        assertFalse(name.contains(".."))
    }

    @Test
    fun replacesIllegalCharacters() {
        val name = DownloadFileNameSanitizer.sanitize(
            rawName = "clip:one*two?.mp4",
            fallbackBase = "fallback",
            format = MediaFormat.MP4,
        )

        assertEquals("clip one two.mp4", name)
    }

    @Test
    fun avoidsWindowsReservedNames() {
        val name = DownloadFileNameSanitizer.sanitize(
            rawName = "CON",
            fallbackBase = "fallback",
            format = MediaFormat.MP4,
        )

        assertEquals("dolo-CON.mp4", name)
    }

    @Test
    fun usesFallbackWhenNameIsBlank() {
        val name = DownloadFileNameSanitizer.sanitize(
            rawName = "   ",
            fallbackBase = "???",
            format = MediaFormat.JPEG,
        )

        assertEquals("dolo-media.jpg", name)
    }

    @Test
    fun limitsBaseNameLength() {
        val name = DownloadFileNameSanitizer.sanitize(
            rawName = "a".repeat(500) + ".mp4",
            fallbackBase = "fallback",
            format = MediaFormat.MP4,
        )

        assertTrue(name.length <= 85)
        assertTrue(name.endsWith(".mp4"))
    }

    @Test
    fun removesKnownExtensionBeforeAddingVerifiedExtension() {
        val name = DownloadFileNameSanitizer.sanitize(
            rawName = "clip.MP4",
            fallbackBase = "fallback",
            format = MediaFormat.MP4,
        )

        assertEquals("clip.mp4", name)
    }

    @Test
    fun parsesQuotedContentDisposition() {
        val name = DownloadFileNameSanitizer.parseContentDisposition(
            "attachment; filename=\"clip one.mp4\"",
        )

        assertEquals("clip one.mp4", name)
    }

    @Test
    fun parsesExtendedContentDisposition() {
        val name = DownloadFileNameSanitizer.parseContentDisposition(
            "attachment; filename*=UTF-8''clip%20one.mp4",
        )

        assertEquals("clip one.mp4", name)
    }

    @Test
    fun returnsNullForMissingContentDisposition() {
        assertEquals(null, DownloadFileNameSanitizer.parseContentDisposition(null))
        assertEquals(null, DownloadFileNameSanitizer.parseContentDisposition("attachment"))
    }
}
