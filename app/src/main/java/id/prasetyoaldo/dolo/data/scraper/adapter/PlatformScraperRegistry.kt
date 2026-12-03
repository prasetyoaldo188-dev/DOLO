package id.prasetyoaldo.dolo.data.scraper.adapter

import id.prasetyoaldo.dolo.data.scraper.parser.HtmlMetadataParser
import id.prasetyoaldo.dolo.domain.model.UrlPlatform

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
