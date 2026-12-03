package id.prasetyoaldo.dolo.data.media

import id.prasetyoaldo.dolo.domain.model.MediaCandidate
import id.prasetyoaldo.dolo.domain.model.MediaExtractionConfidence
import id.prasetyoaldo.dolo.domain.model.MediaExtractionSource
import id.prasetyoaldo.dolo.domain.model.MediaFormat
import id.prasetyoaldo.dolo.domain.model.MediaType
import org.junit.Assert.assertEquals
import org.junit.Test

class MediaCandidateDeduplicatorTest {
    private val deduplicator = MediaCandidateDeduplicator()

    @Test
    fun keepsTheMostCompleteDuplicate() {
        val sparse = candidate(title = null, width = null, height = null, confidence = MediaExtractionConfidence.LOW)
        val complete = candidate(title = "Video", width = 1280, height = 720, confidence = MediaExtractionConfidence.HIGH)

        val result = deduplicator.deduplicate(listOf(sparse, complete))

        assertEquals(1, result.candidates.size)
        assertEquals(1, result.duplicateCount)
        assertEquals("Video", result.candidates.single().title)
    }

    @Test
    fun keepsDifferentQueryAndTypeSeparate() {
        val first = candidate(url = "https://cdn.example.com/video.mp4?token=a")
        val second = candidate(url = "https://cdn.example.com/video.mp4?token=b")
        val audio = candidate(
            url = "https://cdn.example.com/video.mp4?token=a",
            mediaType = MediaType.AUDIO,
            format = MediaFormat.MP3,
        )

        val result = deduplicator.deduplicate(listOf(first, second, audio))

        assertEquals(3, result.candidates.size)
        assertEquals(0, result.duplicateCount)
    }

    private fun candidate(
        url: String = "https://cdn.example.com/video.mp4",
        mediaType: MediaType = MediaType.VIDEO,
        format: MediaFormat = MediaFormat.MP4,
        title: String? = "Video",
        width: Int? = 1280,
        height: Int? = 720,
        confidence: MediaExtractionConfidence = MediaExtractionConfidence.HIGH,
    ) = MediaCandidate(
        id = "$url-$mediaType",
        url = url,
        mediaType = mediaType,
        format = format,
        source = MediaExtractionSource.OPEN_GRAPH,
        title = title,
        width = width,
        height = height,
        confidence = confidence,
    )
}
