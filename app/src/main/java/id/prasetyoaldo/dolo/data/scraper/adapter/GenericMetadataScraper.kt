package id.prasetyoaldo.dolo.data.scraper.adapter

import id.prasetyoaldo.dolo.data.scraper.parser.HtmlMetadataParser
import id.prasetyoaldo.dolo.domain.model.ScraperMetadata
import okhttp3.HttpUrl

class GenericMetadataScraper(
    private val parser: HtmlMetadataParser,
) : PlatformScraper {
    override fun scrape(html: String, baseUrl: HttpUrl): ScraperMetadata =
        parser.parse(html, baseUrl)
}
