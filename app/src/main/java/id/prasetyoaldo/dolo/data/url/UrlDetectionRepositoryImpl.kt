package id.prasetyoaldo.dolo.data.url

import id.prasetyoaldo.dolo.domain.model.UrlDetectionResult
import id.prasetyoaldo.dolo.domain.model.UrlDetectionStatus
import id.prasetyoaldo.dolo.domain.repository.UrlDetectionRepository

class UrlDetectionRepositoryImpl(
    private val extractor: UrlCandidateExtractor = UrlCandidateExtractor,
    private val parser: UrlParser = UrlParser(),
) : UrlDetectionRepository {
    override fun detect(text: String): UrlDetectionResult {
        val trimmed = text.trim()
        if (trimmed.isEmpty()) {
            return UrlDetectionResult.status(UrlDetectionStatus.EMPTY)
        }
        if (text.length > UrlCandidateExtractor.MAX_INPUT_LENGTH) {
            return UrlDetectionResult.status(UrlDetectionStatus.INPUT_TOO_LONG)
        }

        val candidates = extractor.extract(trimmed)
        if (candidates.isEmpty()) {
            return if (looksLikeUrlAttempt(trimmed)) {
                parser.parse(trimmed)
            } else {
                UrlDetectionResult.status(UrlDetectionStatus.NO_URL_FOUND)
            }
        }
        if (candidates.size == 1) {
            return parser.parse(candidates.first())
        }

        val parsed = candidates.map(parser::parse)
        val detected = parsed.mapNotNull { it.detectedUrl }.distinctBy { it.normalizedUrl }
        return when {
            detected.size > 1 -> UrlDetectionResult(
                status = UrlDetectionStatus.MULTIPLE_URLS,
                candidates = detected,
            )

            detected.size == 1 -> parsed.first { it.detectedUrl != null }
            else -> parsed.first()
        }
    }

    override fun detectCandidate(candidate: String): UrlDetectionResult = parser.parse(candidate)

    private fun looksLikeUrlAttempt(text: String): Boolean {
        return schemePattern.containsMatchIn(text) || text.startsWith("www.", ignoreCase = true)
    }

    private companion object {
        val schemePattern = Regex("^[A-Za-z][A-Za-z0-9+.-]*:")
    }
}
