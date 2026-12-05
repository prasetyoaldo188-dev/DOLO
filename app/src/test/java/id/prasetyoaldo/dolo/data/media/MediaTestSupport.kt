package id.prasetyoaldo.dolo.data.media

import id.prasetyoaldo.dolo.data.scraper.parser.HtmlMetadataParser
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.jsoup.Jsoup
import org.jsoup.nodes.Document

object MediaTestSupport {
    val youtubeUrl = "https://www.youtube.com/watch?v=abc123".toHttpUrl()

    fun engine(
        extractorRegistry: PlatformMediaExtractorRegistry =
            PlatformMediaExtractorRegistry(EmbeddedJsonMediaParser()),
    ): MediaExtractionEngine = MediaExtractionEngine(
        genericParser = HtmlMediaMetadataParser(HtmlMetadataParser()),
        extractorRegistry = extractorRegistry,
        candidateFactory = MediaCandidateFactory(
            urlValidator = MediaUrlValidator(),
            formatDetector = MediaFormatDetector(),
        ),
        deduplicator = MediaCandidateDeduplicator(),
        drmDetector = DrmDetector(),
    )

    fun document(html: String, baseUrl: String = youtubeUrl.toString()): Document =
        Jsoup.parse(html, baseUrl)

    fun fixture(name: String): String =
        requireNotNull(javaClass.classLoader?.getResource("media/$name.html")) {
            "Fixture media/$name.html tidak ditemukan."
        }.readText()
}
