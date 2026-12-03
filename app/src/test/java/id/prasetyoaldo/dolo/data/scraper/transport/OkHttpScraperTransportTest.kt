package id.prasetyoaldo.dolo.data.scraper.transport

import id.prasetyoaldo.dolo.data.network.http.DoloHttpClient
import id.prasetyoaldo.dolo.data.scraper.ScraperException
import id.prasetyoaldo.dolo.domain.model.ScraperStatus
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.tls.HandshakeCertificates
import okhttp3.tls.HeldCertificate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class OkHttpScraperTransportTest {
    @Test
    fun sendsTransparentHeadersAndReadsHtml() = runTest {
        val certificates = certificates()
        val server = MockWebServer()
        server.useHttps(certificates.server.sslSocketFactory())
        server.enqueue(
            MockResponse.Builder()
                .code(200)
                .addHeader("Content-Type", "text/html; charset=UTF-8")
                .body("<html>ok</html>")
                .build(),
        )
        server.start()
        try {
            val transport = OkHttpScraperTransport(client(certificates.client))

            val response = transport.get(server.url("/page").toString().toHttpUrl(), 1_024)

            assertEquals(200, response.statusCode)
            assertEquals("text/html; charset=UTF-8", response.contentType)
            assertEquals("<html>ok</html>", response.body.decodeToString())
            val request = server.takeRequest()
            assertEquals("GET", request.method)
            assertTrue(request.headers["User-Agent"].orEmpty().startsWith("DOLO/"))
            assertEquals("text/html,application/xhtml+xml", request.headers["Accept"])
            assertEquals(null, request.headers["Cookie"])
        } finally {
            server.close()
        }
    }

    @Test
    fun rejectsDeclaredBodyLargerThanLimit() = runTest {
        val certificates = certificates()
        val server = MockWebServer()
        server.useHttps(certificates.server.sslSocketFactory())
        server.enqueue(
            MockResponse.Builder()
                .code(200)
                .addHeader("Content-Type", "text/html")
                .body("x".repeat(64))
                .build(),
        )
        server.start()
        try {
            val transport = OkHttpScraperTransport(client(certificates.client))

            val exception = try {
                transport.get(server.url("/large").toString().toHttpUrl(), 16)
                null
            } catch (exception: ScraperException) {
                exception
            }

            assertEquals(ScraperStatus.RESPONSE_TOO_LARGE, exception?.status)
        } finally {
            server.close()
        }
    }

    private fun client(certificates: HandshakeCertificates): OkHttpClient =
        DoloHttpClient.create()
            .newBuilder()
            .sslSocketFactory(certificates.sslSocketFactory(), certificates.trustManager)
            .followRedirects(false)
            .build()

    private fun certificates(): Certificates {
        val certificate = HeldCertificate.Builder()
            .addSubjectAlternativeName("localhost")
            .addSubjectAlternativeName("127.0.0.1")
            .build()
        return Certificates(
            server = HandshakeCertificates.Builder()
                .heldCertificate(certificate)
                .build(),
            client = HandshakeCertificates.Builder()
                .addTrustedCertificate(certificate.certificate)
                .build(),
        )
    }

    private data class Certificates(
        val server: HandshakeCertificates,
        val client: HandshakeCertificates,
    )
}
