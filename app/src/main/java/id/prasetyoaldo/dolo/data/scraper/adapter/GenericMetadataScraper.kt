package id.prasetyoaldo.dolo.data.scraper.adapter

import id.prasetyoaldo.dolo.data.scraper.parser.HtmlMetadataParser
import id.prasetyoaldo.dolo.domain.model.ScraperMetadata
import okhttp3.HttpUrl
import org.jsoup.nodes.Document

class GenericMetadataScraper(
    private val parser: HtmlMetadataParser,
) : PlatformScraper {
    override fun scrape(html: String, baseUrl: HttpUrl): ScraperMetadata =
        parser.parse(html, baseUrl)

    override fun scrape(document: Document, baseUrl: HttpUrl): ScraperMetadata =
        parser.extract(document, baseUrl)
}
