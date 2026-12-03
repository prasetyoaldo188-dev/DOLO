package id.prasetyoaldo.dolo.data.scraper.adapter

import id.prasetyoaldo.dolo.data.scraper.parser.HtmlMetadataParser
import id.prasetyoaldo.dolo.domain.model.ScraperMetadata
import okhttp3.HttpUrl
import org.jsoup.nodes.Document

class YouTubeScraper(
    parser: HtmlMetadataParser,
) : BasePlatformScraper(parser) {
    override fun applyPlatform(
        document: Document,
        baseUrl: HttpUrl,
        metadata: ScraperMetadata,
    ): ScraperMetadata = metadata.copy(
        title = metadata.title ?: firstAttr(document, "meta[itemprop=name]", "content"),
        description = metadata.description ?: firstAttr(
            document,
            "meta[itemprop=description]",
            "content",
        ),
        previewImageUrl = metadata.previewImageUrl ?: safeImageUrl(
            baseUrl,
            firstAttr(document, "meta[itemprop=thumbnailUrl]", "content"),
        ),
    )
}
