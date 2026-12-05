package id.my.mediaro.data.scraper.adapter

import id.my.mediaro.data.scraper.parser.HtmlMetadataParser
import id.my.mediaro.domain.model.UrlPlatform

class PlatformScraperRegistry(
    parser: HtmlMetadataParser,
) {
    private val generic = GenericMetadataScraper(parser)
    private val scrapers = mapOf(
        UrlPlatform.TIKTOK to TikTokScraper(parser),
        UrlPlatform.INSTAGRAM to InstagramScraper(parser),
        UrlPlatform.FACEBOOK to FacebookScraper(parser),
        UrlPlatform.YOUTUBE to YouTubeScraper(parser),
        UrlPlatform.PINTEREST to PinterestScraper(parser),
        UrlPlatform.X to XScraper(parser),
        UrlPlatform.REDDIT to RedditScraper(parser),
    )

    fun scraperFor(platform: UrlPlatform?): PlatformScraper =
        platform?.let(scrapers::get) ?: generic
}
