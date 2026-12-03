package id.prasetyoaldo.dolo.domain.model

data class MediaExtractionResult(
    val status: MediaExtractionStatus,
    val sourceUrl: String,
    val platform: UrlPlatform?,
    val candidates: List<MediaCandidate> = emptyList(),
    val duplicateCount: Int = 0,
    val unsupportedCount: Int = 0,
    val error: MediaExtractionError? = null,
) {
    val candidateCount: Int
        get() = candidates.size

    val videoCount: Int
        get() = candidates.count { it.mediaType == MediaType.VIDEO }

    val audioCount: Int
        get() = candidates.count { it.mediaType == MediaType.AUDIO }

    val imageCount: Int
        get() = candidates.count { it.mediaType == MediaType.IMAGE }

    val previewCount: Int
        get() = candidates.count { it.isPreview }

    val manifestCount: Int
        get() = candidates.count { it.isManifest }

    val requiresPhase8NetworkValidation: Boolean
        get() = candidates.any {
            it.securityStatus != MediaUrlSecurityStatus.REJECTED_UNSAFE_URL
        }

    companion object {
        fun empty(
            status: MediaExtractionStatus,
            sourceUrl: String,
            platform: UrlPlatform?,
            error: MediaExtractionError? = null,
        ) = MediaExtractionResult(
            status = status,
            sourceUrl = sourceUrl,
            platform = platform,
            error = error,
        )
    }
}
