package id.my.mediaro.domain.repository

import id.my.mediaro.domain.model.UrlDetectionResult

interface UrlDetectionRepository {
    fun detect(text: String): UrlDetectionResult

    fun detectCandidate(candidate: String): UrlDetectionResult
}
