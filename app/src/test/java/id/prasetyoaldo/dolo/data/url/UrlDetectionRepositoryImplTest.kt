package id.prasetyoaldo.dolo.data.url

import id.prasetyoaldo.dolo.domain.model.UrlDetectionStatus
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class UrlDetectionRepositoryImplTest {
    private val repository = UrlDetectionRepositoryImpl()

    @Test
    fun reportsEmptyAndMissingUrls() {
        assertEquals(UrlDetectionStatus.EMPTY, repository.detect("  ").status)
        assertEquals(UrlDetectionStatus.NO_URL_FOUND, repository.detect("Halo DOLO").status)
    }

    @Test
    fun reportsInputThatIsTooLong() {
        val result = repository.detect("a".repeat(UrlCandidateExtractor.MAX_INPUT_LENGTH + 1))

        assertEquals(UrlDetectionStatus.INPUT_TOO_LONG, result.status)
    }

    @Test
    fun detectsSingleUrlInsideSharedText() {
        val result = repository.detect("Simpan video ini: https://www.instagram.com/reel/abc123/")

        assertEquals(UrlDetectionStatus.RECOGNIZED, result.status)
        assertEquals("www.instagram.com", result.detectedUrl?.host)
    }

    @Test
    fun returnsChoicesForMultipleUrls() {
        val result = repository.detect(
            "Pilih https://youtu.be/abc atau https://www.tiktok.com/@dolo/video/123",
        )

        assertEquals(UrlDetectionStatus.MULTIPLE_URLS, result.status)
        assertEquals(2, result.candidates.size)
        assertTrue(result.candidates.none { it.normalizedUrl.isEmpty() })
    }

    @Test
    fun validatesSelectedCandidateDirectly() {
        val result = repository.detectCandidate("http://www.tiktok.com/@dolo/video/123")

        assertEquals(UrlDetectionStatus.UNSUPPORTED_SCHEME, result.status)
    }

    @Test
    fun reportsInvalidUrlAttemptBeforeDeclaringNoUrl() {
        val result = repository.detect("https://")

        assertEquals(UrlDetectionStatus.INVALID_FORMAT, result.status)
    }
}
