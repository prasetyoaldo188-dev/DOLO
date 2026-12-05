package id.my.mediaro.data.url

import org.junit.Assert.assertEquals
import org.junit.Test

class UrlCandidateExtractorTest {

    @Test
    fun extractsUrlFromSentenceAndTrimsPunctuation() {
        val candidates = UrlCandidateExtractor.extract(
            "Coba lihat https://www.tiktok.com/@mediaro/video/123, lalu simpan.",
        )

        assertEquals(listOf("https://www.tiktok.com/@mediaro/video/123"), candidates)
    }

    @Test
    fun extractsMultipleUrlsAndDeduplicatesExactMatches() {
        val candidates = UrlCandidateExtractor.extract(
            "A https://youtu.be/abc dan B https://youtu.be/abc serta https://x.com/mediaro/status/1",
        )

        assertEquals(
            listOf("https://youtu.be/abc", "https://x.com/mediaro/status/1"),
            candidates,
        )
    }

    @Test
    fun keepsBalancedParenthesesInUrl() {
        val candidates = UrlCandidateExtractor.extract(
            "Lihat (https://www.youtube.com/watch?v=abc_(def)) sekarang.",
        )

        assertEquals(listOf("https://www.youtube.com/watch?v=abc_(def)"), candidates)
    }

    @Test
    fun extractsUnsupportedSchemesForValidation() {
        val candidates = UrlCandidateExtractor.extract(
            "Buka javascript:alert(1) atau https://example.com/path.",
        )

        assertEquals(
            listOf("javascript:alert(1)", "https://example.com/path"),
            candidates,
        )
    }

    @Test
    fun returnsEmptyWhenTextHasNoUrl() {
        assertEquals(emptyList<String>(), UrlCandidateExtractor.extract("Tidak ada tautan di sini."))
    }
}
