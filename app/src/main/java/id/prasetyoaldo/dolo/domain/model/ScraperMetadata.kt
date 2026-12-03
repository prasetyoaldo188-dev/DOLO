package id.prasetyoaldo.dolo.domain.model

data class ScraperMetadata(
    val title: String? = null,
    val description: String? = null,
    val siteName: String? = null,
    val author: String? = null,
    val canonicalUrl: String? = null,
    val previewImageUrl: String? = null,
) {
    val hasAnyMetadata: Boolean
        get() = title != null ||
            description != null ||
            siteName != null ||
            author != null ||
            canonicalUrl != null ||
            previewImageUrl != null

    val hasCoreMetadata: Boolean
        get() = title != null && description != null
}
