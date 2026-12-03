package id.prasetyoaldo.dolo.data.scraper

import id.prasetyoaldo.dolo.data.scraper.adapter.PlatformScraperRegistry
import id.prasetyoaldo.dolo.data.scraper.fetch.FetchedPage
import id.prasetyoaldo.dolo.data.scraper.fetch.PageFetcher
import id.prasetyoaldo.dolo.data.scraper.parser.HtmlMetadataParser
import id.prasetyoaldo.dolo.data.scraper.security.UnsafeDnsException
import id.prasetyoaldo.dolo.data.url.UrlDetectionRepositoryImpl
import id.prasetyoaldo.dolo.domain.model.MediaExtractionStatus
import id.prasetyoaldo.dolo.domain.model.MediaType
import id.prasetyoaldo.dolo.domain.model.ScraperStatus
import id.prasetyoaldo.dolo.domain.model.UrlContentKind
import id.prasetyoaldo.dolo.domain.model.UrlPlatform
import java.io.IOException
import java.net.SocketTimeoutException
import kotlinx.coroutines.test.runTest
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner

@RunWith(RobolectricTestRunner::class)
class ScraperRepositoryImplTest {
    private val registry = PlatformScraperRegistry(HtmlMetadataParser())

    @Test
    fun returnsSuccessWithFinalMetadataAndResolvedKind() = runTest {
        val fetcher = FakePageFetcher(
            page = page(
                finalUrl = "https://www.tiktok.com/@dolo/video/1",
                body = successHtml(),
            ),
        )
        val repository = repository(fetcher)

        val result = repository.scrape("https://www.tiktok.com/@dolo/video/1")

        assertEquals(ScraperStatus.SUCCESS, result.status)
        assertEquals(UrlPlatform.TIKTOK, result.platform)
        assertEquals(UrlContentKind.VIDEO, result.contentKind)
        assertEquals("Judul metadata", result.metadata.title)
        assertEquals("Deskripsi metadata", result.metadata.description)
        assertEquals(200, result.httpStatus)
        assertEquals(MediaExtractionStatus.PARTIAL_SUCCESS, result.mediaExtraction?.status)
        assertEquals(1, result.mediaExtraction?.imageCount)
    }

    @Test
    fun extractsMediaFromTheSameFetchedPageWithoutASecondRequest() = runTest {
        val body = """
            <html><head>
              <meta property="og:title" content="Judul media">
              <meta property="og:video" content="https://cdn.example.com/video.mp4">
              <meta property="og:video:type" content="video/mp4">
              <meta property="og:image" content="https://cdn.example.com/thumb.jpg">
            </head></html>
        """.trimIndent()
        val fetcher = FakePageFetcher(
            page = page(
                finalUrl = "https://www.tiktok.com/@dolo/video/1",
                body = body,
            ),
        )

        val result = repository(fetcher).scrape("https://www.tiktok.com/@dolo/video/1")
        val media = requireNotNull(result.mediaExtraction)

        assertEquals(1, fetcher.requestedUrls.size)
        assertEquals(MediaExtractionStatus.SUCCESS, media.status)
        assertEquals(1, media.videoCount)
        assertEquals(1, media.imageCount)
        assertEquals(MediaType.VIDEO, media.candidates.first { !it.isPreview }.mediaType)
        assertEquals("https://cdn.example.com/video.mp4", media.candidates.first { !it.isPreview }.url)
        assertEquals("https://www.tiktok.com/@dolo/video/1", media.sourceUrl)
    }

    @Test
    fun resolvesShortLinkThroughTheSafeFetcher() = runTest {
        val fetcher = FakePageFetcher(
            page = page(
                finalUrl = "https://www.youtube.com/watch?v=abc123",
                body = successHtml(),
            ),
        )
        val repository = repository(fetcher)

        val result = repository.scrape("https://youtu.be/abc123")

        assertEquals(ScraperStatus.SUCCESS, result.status)
        assertTrue(result.isShortLink)
        assertEquals(UrlContentKind.VIDEO, result.contentKind)
        assertEquals("youtu.be", fetcher.requestedUrls.single().host)
        assertEquals("https://www.youtube.com/watch?v=abc123", result.resolvedUrl)
    }

    @Test
    fun marksPagesWithoutMetadataAsPartialSuccess() = runTest {
        val fetcher = FakePageFetcher(
            page = page(
                finalUrl = "https://www.tiktok.com/@dolo/video/1",
                body = "<html><head></head><body></body></html>",
            ),
        )

        val result = repository(fetcher).scrape("https://www.tiktok.com/@dolo/video/1")

        assertEquals(ScraperStatus.PARTIAL_SUCCESS, result.status)
        assertFalse(result.metadata.hasAnyMetadata)
    }

    @Test
    fun rejectsUnsupportedDomainsWithoutNetworkAccess() = runTest {
        val fetcher = FakePageFetcher(page = page("https://example.com/video"))

        val result = repository(fetcher).scrape("https://example.com/video")

        assertEquals(ScraperStatus.UNSUPPORTED_DOMAIN, result.status)
        assertTrue(fetcher.requestedUrls.isEmpty())
    }

    @Test
    fun mapsScraperAndNetworkFailures() = runTest {
        val redirect = repository(
            FakePageFetcher(error = ScraperException("redirect", ScraperStatus.REDIRECT_REJECTED)),
        )
        val dns = repository(
            FakePageFetcher(
                error = IOException(
                    "dns",
                    UnsafeDnsException("ditolak"),
                ),
            ),
        )
        val timeout = repository(FakePageFetcher(error = SocketTimeoutException("timeout")))

        assertEquals(
            ScraperStatus.REDIRECT_REJECTED,
            redirect.scrape("https://www.tiktok.com/@dolo/video/1").status,
        )
        assertEquals(
            ScraperStatus.DNS_REJECTED,
            dns.scrape("https://www.tiktok.com/@dolo/video/1").status,
        )
        assertEquals(
            ScraperStatus.TIMEOUT,
            timeout.scrape("https://www.tiktok.com/@dolo/video/1").status,
        )
    }

    @Test
    fun rejectsInvalidAndUnsafeInputsBeforeFetching() = runTest {
        val fetcher = FakePageFetcher(page = page("https://www.tiktok.com/@dolo/video/1"))

        assertEquals(
            ScraperStatus.INVALID_URL,
            repository(fetcher).scrape("bukan tautan").status,
        )
        assertEquals(
            ScraperStatus.UNSAFE_URL,
            repository(fetcher).scrape("http://www.tiktok.com/@dolo/video/1").status,
        )
        assertTrue(fetcher.requestedUrls.isEmpty())
    }

    private fun repository(fetcher: PageFetcher): ScraperRepositoryImpl =
        ScraperRepositoryImpl(
            urlDetectionRepository = UrlDetectionRepositoryImpl(),
            pageFetcher = fetcher,
            scraperRegistry = registry,
        )

    private fun page(
        finalUrl: String,
        body: String = successHtml(),
    ): FetchedPage = FetchedPage(
        requestedUrl = "https://www.tiktok.com/@dolo/video/1".toHttpUrl(),
        finalUrl = finalUrl.toHttpUrl(),
        statusCode = 200,
        contentType = "text/html; charset=UTF-8",
        body = body,
        fetchedAtEpochMillis = 1_000L,
    )

    private fun successHtml(): String = """
        <html><head>
          <meta property="og:title" content="Judul metadata">
          <meta property="og:description" content="Deskripsi metadata">
          <meta property="og:image" content="https://cdn.example.com/gambar.jpg">
        </head><body></body></html>
    """.trimIndent()

    private class FakePageFetcher(
        private val page: FetchedPage? = null,
        private val error: Throwable? = null,
    ) : PageFetcher {
        val requestedUrls = mutableListOf<HttpUrl>()

        override suspend fun fetch(initialUrl: HttpUrl, platform: UrlPlatform): FetchedPage {
            requestedUrls += initialUrl
            error?.let { throw it }
            return requireNotNull(page)
        }
    }
}
