package id.prasetyoaldo.dolo.domain.model

data class DetectedUrl(
    val normalizedUrl: String,
    val host: String,
    val platform: UrlPlatform?,
    val contentKind: UrlContentKind,
    val isShortLink: Boolean,
)
