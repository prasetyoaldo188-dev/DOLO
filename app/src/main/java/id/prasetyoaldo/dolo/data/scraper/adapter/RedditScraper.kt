package id.prasetyoaldo.dolo.data.scraper.adapter

import id.prasetyoaldo.dolo.data.scraper.parser.HtmlMetadataParser
import id.prasetyoaldo.dolo.domain.model.ScraperMetadata
import okhttp3.HttpUrl
import org.jsoup.nodes.Document

class RedditScraper(
    parser: HtmlMetadataParser,
) : BasePlatformScraper(parser) {
    override fun applyPlatform(
        document: Document,
        baseUrl: HttpUrl,
        metadata: ScraperMetadata,
    ): ScraperMetadata = metadata.copy(
        title = metadata.title ?: firstAttr(document, "shreddit-title", "title")
            ?: firstText(document, "shreddit-title"),
        author = metadata.author ?: firstAttr(document, "shreddit-post", "author"),
        description = metadata.description ?: metaContent(document, "name", "description"),
        previewImageUrl = metadata.previewImageUrl ?: safeImageUrl(
            baseUrl,
            metaContent(document, "property", "og:image"),
        ),
    )
}
