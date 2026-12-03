package id.prasetyoaldo.dolo.data.scraper.adapter

import id.prasetyoaldo.dolo.data.scraper.parser.HtmlMetadataParser
import id.prasetyoaldo.dolo.domain.model.ScraperMetadata
import okhttp3.HttpUrl
import org.jsoup.nodes.Document

class PinterestScraper(
    parser: HtmlMetadataParser,
) : BasePlatformScraper(parser) {
    override fun applyPlatform(
        document: Document,
        baseUrl: HttpUrl,
        metadata: ScraperMetadata,
    ): ScraperMetadata = metadata.copy(
        title = metadata.title ?: metaContent(document, "name", "twitter:title"),
        description = metadata.description ?: metaContent(
            document,
            "name",
            "twitter:description",
        ),
        author = metadata.author ?: metaContent(document, "name", "twitter:creator"),
        previewImageUrl = metadata.previewImageUrl ?: safeImageUrl(
            baseUrl,
            metaContent(document, "name", "twitter:image"),
        ),
    )
}
