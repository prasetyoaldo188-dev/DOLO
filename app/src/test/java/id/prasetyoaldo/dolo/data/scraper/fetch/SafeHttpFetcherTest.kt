package id.prasetyoaldo.dolo.data.scraper.fetch

import id.prasetyoaldo.dolo.data.scraper.ScraperException
import id.prasetyoaldo.dolo.data.scraper.security.SafeDns
import id.prasetyoaldo.dolo.data.scraper.transport.ScraperHttpResponse
import id.prasetyoaldo.dolo.data.scraper.transport.ScraperHttpTransport
import id.prasetyoaldo.dolo.domain.model.ScraperStatus
import id.prasetyoaldo.dolo.domain.model.UrlPlatform
import java.net.InetAddress
import kotlinx.coroutines.test.runTest
import okhttp3.Dns
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrl
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class SafeHttpFetcherTest {
    @Test
    fun fetchesHtmlAndKeepsFinalUrl() = runTest {
        val transport = FakeTransport(
            response(
                status = 200,
                contentType = "text/html; charset=UTF-8",
                body = "<html>ok</html>",
            ),
        )
        val fetcher = fetcher(transport)

        val page = fetcher.fetch(initialTikTok(), UrlPlatform.TIKTOK)

        assertEquals("https://www.tiktok.com/@dolo/video/1", page.finalUrl.toString())
        assertEquals("<html>ok</html>", page.body)
        assertEquals(200, page.statusCode)
        assertEquals(1_000L, page.fetchedAtEpochMillis)
        assertEquals(2L * 1024L * 1024L, transport.maxBodyBytes.single())
    }

    @Test
    fun followsRelativeRedirectOnTheSamePlatform() = runTest {
        val transport = FakeTransport(
            response(status = 302, location = "/@dolo/video/1"),
            response(status = 200, contentType = "application/xhtml+xml", body = "<html/>"),
        )
        val fetcher = fetcher(transport)

        val page = fetcher.fetch("https://vm.tiktok.com/abc".toHttpUrl(), UrlPlatform.TIKTOK)

        assertEquals("https://vm.tiktok.com/@dolo/video/1", page.finalUrl.toString())
        assertEquals(2, transport.urls.size)
    }

    @Test
    fun followsTikTokShortLinkWithNat64DnsAndFakeHttpTransport() = runTest {
        val nat64Addresses = listOf("64:ff9b::17db:b8b0", "64:ff9b::1727:ad22")
        val nat64Dns = SafeDns(Nat64Dns(nat64Addresses))
        assertEquals(
            nat64Addresses.map { InetAddress.getByName(it).hostAddress },
            nat64Dns.lookup("vt.tiktok.com").map { it.hostAddress },
        )

        val transport = DnsAwareTransport(
            dns = nat64Dns,
            response(
                status = 302,
                location = "https://www.tiktok.com/@dolo/video/1?lang=id",
            ),
            response(status = 200, contentType = "text/html; charset=UTF-8", body = "<html>ok</html>"),
        )
        val page = fetcher(transport).fetch(
            "https://vt.tiktok.com/ZS123456/".toHttpUrl(),
            UrlPlatform.TIKTOK,
        )

        assertEquals("https://www.tiktok.com/@dolo/video/1?lang=id", page.finalUrl.toString())
        assertEquals(2, transport.urls.size)
    }

    @Test
    fun rejectsRedirectToAnotherPlatform() = runTest {
        val transport = FakeTransport(
            response(status = 302, location = "https://example.com/video"),
        )
        val fetcher = fetcher(transport)

        val exception = failure {
            fetcher.fetch(initialTikTok(), UrlPlatform.TIKTOK)
        }

        assertEquals(ScraperStatus.REDIRECT_REJECTED, exception.status)
    }

    @Test
    fun rejectsWhenRedirectLimitIsExceeded() = runTest {
        val responses = List(6) {
            response(status = 302, location = "/@dolo/video/1")
        }
        val fetcher = fetcher(FakeTransport(*responses.toTypedArray()))

        val exception = failure {
            fetcher.fetch(initialTikTok(), UrlPlatform.TIKTOK)
        }

        assertEquals(ScraperStatus.REDIRECT_REJECTED, exception.status)
    }

    @Test
    fun rejectsMissingLocationAndUnsupportedContentType() = runTest {
        val missingLocation = fetcher(
            FakeTransport(response(status = 302, location = null)),
        )
        val wrongType = fetcher(
            FakeTransport(response(status = 200, contentType = "text/plain", body = "ok")),
        )

        assertEquals(
            ScraperStatus.REDIRECT_REJECTED,
            failure { missingLocation.fetch(initialTikTok(), UrlPlatform.TIKTOK) }.status,
        )
        assertEquals(
            ScraperStatus.UNSUPPORTED_CONTENT_TYPE,
            failure { wrongType.fetch(initialTikTok(), UrlPlatform.TIKTOK) }.status,
        )
    }

    @Test
    fun mapsRestrictedAndServerErrors() = runTest {
        val restricted = fetcher(FakeTransport(response(status = 403)))
        val serverError = fetcher(FakeTransport(response(status = 500)))

        assertEquals(
            ScraperStatus.ACCESS_RESTRICTED,
            failure { restricted.fetch(initialTikTok(), UrlPlatform.TIKTOK) }.status,
        )
        assertEquals(
            ScraperStatus.HTTP_ERROR,
            failure { serverError.fetch(initialTikTok(), UrlPlatform.TIKTOK) }.status,
        )
    }

    @Test
    fun rejectsUnsafeInitialUrl() = runTest {
        val fetcher = fetcher(FakeTransport(response(status = 200)))

        val exception = failure {
            fetcher.fetch("https://127.0.0.1/video".toHttpUrl(), UrlPlatform.TIKTOK)
        }

        assertEquals(ScraperStatus.UNSAFE_URL, exception.status)
    }

    @Test
    fun usesUtf8WhenCharsetIsUnavailable() = runTest {
        val transport = FakeTransport(
            response(
                status = 200,
                contentType = "text/html; charset=not-a-real-charset",
                body = "<html>halo</html>",
            ),
        )
        val fetcher = fetcher(transport)

        val page = fetcher.fetch(initialTikTok(), UrlPlatform.TIKTOK)

        assertTrue(page.body.contains("halo"))
    }

    private fun fetcher(transport: ScraperHttpTransport): SafeHttpFetcher =
        SafeHttpFetcher(
            transport = transport,
            currentTimeMillis = { 1_000L },
        )

    private fun initialTikTok(): HttpUrl =
        "https://www.tiktok.com/@dolo/video/1".toHttpUrl()

    private fun response(
        status: Int,
        location: String? = null,
        contentType: String? = null,
        body: String = "",
    ) = ScraperHttpResponse(
        statusCode = status,
        location = location,
        contentType = contentType,
        body = body.toByteArray(),
    )

    private suspend fun failure(block: suspend () -> Unit): ScraperException {
        return try {
            block()
            throw AssertionError("Permintaan seharusnya gagal.")
        } catch (exception: ScraperException) {
            exception
        }
    }

    private class Nat64Dns(
        private val addresses: List<String>,
    ) : Dns {
        override fun lookup(hostname: String): List<InetAddress> =
            addresses.map { InetAddress.getByName(it) }
    }

    private class DnsAwareTransport(
        private val dns: Dns,
        vararg responses: ScraperHttpResponse,
    ) : ScraperHttpTransport {
        private val delegate = FakeTransport(*responses)
        val urls: List<HttpUrl> get() = delegate.urls

        override suspend fun get(url: HttpUrl, maxBodyBytes: Long): ScraperHttpResponse {
            dns.lookup(url.host)
            return delegate.get(url, maxBodyBytes)
        }
    }

    private class FakeTransport(
        vararg responses: ScraperHttpResponse,
    ) : ScraperHttpTransport {
        private val queued = responses.toMutableList()
        val urls = mutableListOf<HttpUrl>()
        val maxBodyBytes = mutableListOf<Long>()

        override suspend fun get(url: HttpUrl, maxBodyBytes: Long): ScraperHttpResponse {
            urls += url
            this.maxBodyBytes += maxBodyBytes
            return queued.removeAt(0)
        }
    }
}
