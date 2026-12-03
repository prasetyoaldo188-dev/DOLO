package id.prasetyoaldo.dolo.data.media

import id.prasetyoaldo.dolo.domain.model.UrlPlatform

class PlatformMediaExtractorRegistry(
    embeddedJsonParser: EmbeddedJsonMediaParser,
) {
    private val extractors = mapOf(
        UrlPlatform.TIKTOK to TikTokMediaExtractor(embeddedJsonParser),
        UrlPlatform.INSTAGRAM to InstagramMediaExtractor(embeddedJsonParser),
        UrlPlatform.FACEBOOK to FacebookMediaExtractor(),
        UrlPlatform.YOUTUBE to YouTubeMediaExtractor(embeddedJsonParser),
        UrlPlatform.PINTEREST to PinterestMediaExtractor(),
        UrlPlatform.X to XMediaExtractor(embeddedJsonParser),
        UrlPlatform.REDDIT to RedditMediaExtractor(embeddedJsonParser),
    )

    fun extractorFor(platform: UrlPlatform?): PlatformMediaExtractor? =
        platform?.let(extractors::get)
}
