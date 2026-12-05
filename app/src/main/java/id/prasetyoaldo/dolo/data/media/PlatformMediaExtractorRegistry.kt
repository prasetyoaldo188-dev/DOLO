package id.prasetyoaldo.dolo.data.media

import id.prasetyoaldo.dolo.domain.model.UrlPlatform

class PlatformMediaExtractorRegistry(
    embeddedJsonParser: EmbeddedJsonMediaParser,
    additionalExtractors: Map<UrlPlatform, PlatformMediaExtractor> = emptyMap(),
) {
    private val extractors = mapOf(
        UrlPlatform.TIKTOK to TikTokMediaExtractor(embeddedJsonParser),
        UrlPlatform.INSTAGRAM to InstagramMediaExtractor(embeddedJsonParser),
        UrlPlatform.YOUTUBE to YouTubeMediaExtractor(embeddedJsonParser),
        UrlPlatform.X to XMediaExtractor(embeddedJsonParser),
        UrlPlatform.REDDIT to RedditMediaExtractor(embeddedJsonParser),
    ) + additionalExtractors

    fun extractorFor(platform: UrlPlatform?): PlatformMediaExtractor? =
        platform?.let(extractors::get)
}
