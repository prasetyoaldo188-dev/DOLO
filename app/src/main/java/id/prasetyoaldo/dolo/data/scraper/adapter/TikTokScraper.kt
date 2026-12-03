package id.prasetyoaldo.dolo.data.scraper.adapter

import id.prasetyoaldo.dolo.data.scraper.parser.HtmlMetadataParser
import id.prasetyoaldo.dolo.domain.model.ScraperMetadata
import okhttp3.HttpUrl
import org.jsoup.nodes.Document

class TikTokScraper(
    parser: HtmlMetadataParser,
) : BasePlatformScraper(parser) {
    override fun applyPlatform(
        document: Document,
        baseUrl: HttpUrl,
        metadata: ScraperMetadata,
    ): ScraperMetadata = metadata.copy(
        title = metadata.title ?: firstText(document, "[data-e2e=browse-video-desc]"),
        author = metadata.author ?: firstText(document, "[data-e2e=browse-username]"),
        previewImageUrl = metadata.previewImageUrl ?: safeImageUrl(
            baseUrl,
            firstAttr(document, "meta[property=og:image]", "content"),
        ),
    )
}
