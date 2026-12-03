package id.prasetyoaldo.dolo.data.scraper.adapter

import id.prasetyoaldo.dolo.data.scraper.parser.HtmlMetadataParser
import id.prasetyoaldo.dolo.data.url.UrlSafety
import id.prasetyoaldo.dolo.domain.model.ScraperMetadata
import okhttp3.HttpUrl
import org.jsoup.nodes.Document

interface PlatformScraper {
    fun scrape(html: String, baseUrl: HttpUrl): ScraperMetadata
}

abstract class BasePlatformScraper(
    protected val parser: HtmlMetadataParser,
) : PlatformScraper {
    final override fun scrape(html: String, baseUrl: HttpUrl): ScraperMetadata {
        val document = parser.parseDocument(html, baseUrl)
        val metadata = parser.extract(document, baseUrl)
        return parser.sanitize(applyPlatform(document, baseUrl, metadata))
    }

    protected open fun applyPlatform(
        document: Document,
        baseUrl: HttpUrl,
        metadata: ScraperMetadata,
    ): ScraperMetadata = metadata

    protected fun firstText(document: Document, selector: String): String? =
        parser.firstText(document, selector)

    protected fun firstAttr(document: Document, selector: String, attribute: String): String? =
        parser.firstAttr(document, selector, attribute)

    protected fun metaContent(document: Document, attribute: String, value: String): String? =
        parser.metaContent(document, attribute, value)

    protected fun safeImageUrl(baseUrl: HttpUrl, candidate: String?): String? =
        UrlSafety.resolveMetadataUrl(
            candidate = candidate,
            baseUrl = baseUrl,
            requireCatalogHost = false,
        )
}
