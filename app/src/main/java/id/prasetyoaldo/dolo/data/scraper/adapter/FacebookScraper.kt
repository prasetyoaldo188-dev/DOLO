package id.prasetyoaldo.dolo.data.scraper.adapter

import id.prasetyoaldo.dolo.data.scraper.parser.HtmlMetadataParser
import id.prasetyoaldo.dolo.domain.model.ScraperMetadata
import okhttp3.HttpUrl
import org.jsoup.nodes.Document

class FacebookScraper(
    parser: HtmlMetadataParser,
) : BasePlatformScraper(parser) {
    override fun applyPlatform(
        document: Document,
        baseUrl: HttpUrl,
        metadata: ScraperMetadata,
    ): ScraperMetadata = metadata.copy(
        title = metadata.title ?: metaContent(document, "name", "title"),
        description = metadata.description ?: metaContent(document, "name", "description"),
        author = metadata.author ?: metaContent(document, "property", "article:author"),
        previewImageUrl = metadata.previewImageUrl ?: safeImageUrl(
            baseUrl,
            metaContent(document, "property", "og:image:secure_url"),
        ),
    )
}
