package id.prasetyoaldo.dolo.domain.repository

import id.prasetyoaldo.dolo.domain.model.UrlDetectionResult

interface UrlDetectionRepository {
    fun detect(text: String): UrlDetectionResult

    fun detectCandidate(candidate: String): UrlDetectionResult
}
