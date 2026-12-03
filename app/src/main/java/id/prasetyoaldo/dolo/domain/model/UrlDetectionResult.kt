package id.prasetyoaldo.dolo.domain.model

data class UrlDetectionResult(
    val status: UrlDetectionStatus,
    val detectedUrl: DetectedUrl? = null,
    val candidates: List<DetectedUrl> = emptyList(),
) {
    companion object {
        fun status(status: UrlDetectionStatus) = UrlDetectionResult(status = status)
    }
}
