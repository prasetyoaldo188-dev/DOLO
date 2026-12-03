package id.prasetyoaldo.dolo.domain.model

data class ScraperResult(
    val status: ScraperStatus,
    val requestUrl: String,
    val resolvedUrl: String? = null,
    val platform: UrlPlatform? = null,
    val contentKind: UrlContentKind = UrlContentKind.UNKNOWN,
    val isShortLink: Boolean = false,
    val metadata: ScraperMetadata = ScraperMetadata(),
    val mediaExtraction: MediaExtractionResult? = null,
    val httpStatus: Int? = null,
    val fetchedAtEpochMillis: Long? = null,
) {
    val isSuccess: Boolean
        get() = status == ScraperStatus.SUCCESS || status == ScraperStatus.PARTIAL_SUCCESS

    val canRetry: Boolean
        get() = !isSuccess && status != ScraperStatus.FETCHING && status != ScraperStatus.IDLE

    companion object {
        fun failure(
            status: ScraperStatus,
            requestUrl: String,
            platform: UrlPlatform? = null,
            isShortLink: Boolean = false,
            httpStatus: Int? = null,
        ) = ScraperResult(
            status = status,
            requestUrl = requestUrl,
            platform = platform,
            isShortLink = isShortLink,
            httpStatus = httpStatus,
        )

        fun cancelled(
            requestUrl: String,
            platform: UrlPlatform? = null,
            isShortLink: Boolean = false,
        ) = failure(
            status = ScraperStatus.CANCELLED,
            requestUrl = requestUrl,
            platform = platform,
            isShortLink = isShortLink,
        )
    }
}
