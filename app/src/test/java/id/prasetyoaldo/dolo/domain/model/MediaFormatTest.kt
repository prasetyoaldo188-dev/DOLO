package id.prasetyoaldo.dolo.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Test

class MediaFormatTest {
    @Test
    fun exposesExactlyTheApprovedDownloadFormats() {
        val downloadable = MediaFormat.entries
            .filter { it != MediaFormat.HLS && it != MediaFormat.DASH && it != MediaFormat.UNKNOWN }
            .map { it.name }
            .toSet()

        assertEquals(
            setOf(
                "MP4", "MOV", "WEBM",
                "JPEG", "PNG", "GIF", "WEBP", "AVIF", "HEIC",
                "MP3", "AAC", "OGG", "OPUS", "WAV", "FLAC",
            ),
            downloadable,
        )
        assertEquals(15, downloadable.size)
        assertFalse(MediaFormat.entries.any { it.name == "M4V" || it.name == "M4A" })
    }
}
