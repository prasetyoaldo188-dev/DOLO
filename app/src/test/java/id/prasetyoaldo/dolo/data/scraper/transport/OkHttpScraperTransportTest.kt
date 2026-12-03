package id.prasetyoaldo.dolo.data.scraper.transport

import id.prasetyoaldo.dolo.data.network.http.DoloHttpClient
import id.prasetyoaldo.dolo.data.scraper.ScraperException
import id.prasetyoaldo.dolo.domain.model.ScraperStatus
import java.io.ByteArrayOutputStream
import java.util.concurrent.TimeUnit
import java.util.zip.GZIPOutputStream
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.tls.HandshakeCertificates
import okhttp3.tls.HeldCertificate
import okio.Buffer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class OkHttpScraperTransportTest {
    @Test
    fun sendsTransparentHeadersAndReadsHtml() = runTest {
        val certificates = certificates()
        val server = MockWebServer()
        server.useHttps(certificates.server.sslSocketFactory())
        server.enqueue(htmlResponse("<html>ok</html>", "text/html; charset=UTF-8"))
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
    fun acceptsSupportedHtmlContentTypes() = runTest {
        listOf(
            "text/html",
            "text/html; charset=UTF-8",
            "application/xhtml+xml",
            "application/xhtml+xml; charset=UTF-8",
        ).forEach { contentType ->
            val response = get(htmlResponse("<html>ok</html>", contentType))
            assertEquals(contentType, response.contentType)
            assertEquals("<html>ok</html>", response.body.decodeToString())
        }
    }

    @Test
    fun rejectsUnsupportedContentTypesBeforeReadingBody() = runTest {
        listOf(
            "text/plain",
            "application/json",
            "application/octet-stream",
            "image/jpeg",
            "image/png",
            "video/mp4",
            "audio/mpeg",
        ).forEach { contentType ->
            val exception = expectFailure {
                get(htmlResponse("x".repeat(64), contentType), maxBodyBytes = 16)
            }
            assertEquals(contentType, ScraperStatus.UNSUPPORTED_CONTENT_TYPE, exception.status)
        }
    }

    @Test
    fun rejectsMissingOrMalformedContentTypeBeforeReadingBody() = runTest {
        listOf(
            null,
            "",
            "text/html; charset",
            "not-a-media-type",
        ).forEach { contentType ->
            val exception = expectFailure {
                get(htmlResponse("x".repeat(64), contentType), maxBodyBytes = 16)
            }
            assertEquals(
                contentType,
                ScraperStatus.UNSUPPORTED_CONTENT_TYPE,
                exception.status,
            )
        }
    }

    @Test
    fun rejectsDeclaredBodyLargerThanLimit() = runTest {
        val exception = expectFailure {
            get(htmlResponse("x".repeat(64)), maxBodyBytes = 16)
        }

        assertEquals(ScraperStatus.RESPONSE_TOO_LARGE, exception.status)
    }

    @Test
    fun rejectsBodyLargerThanTwoMebibytes() = runTest {
        val exception = expectFailure {
            get(
                htmlResponse("x".repeat(2 * 1024 * 1024 + 1)),
                maxBodyBytes = 2L * 1024L * 1024L,
            )
        }

        assertEquals(ScraperStatus.RESPONSE_TOO_LARGE, exception.status)
    }

    @Test
    fun rejectsChunkedBodyBeyondLimit() = runTest {
        val response = MockResponse.Builder()
            .code(200)
            .addHeader("Content-Type", "text/html")
            .chunkedBody("x".repeat(64), 8)
            .build()

        val exception = expectFailure {
            get(response, maxBodyBytes = 16)
        }

        assertEquals(ScraperStatus.RESPONSE_TOO_LARGE, exception.status)
    }

    @Test
    fun rejectsGzipDecompressedBodyBeyondLimit() = runTest {
        val response = MockResponse.Builder()
            .code(200)
            .addHeader("Content-Type", "text/html")
            .addHeader("Content-Encoding", "gzip")
            .body(Buffer().write(gzip("x".repeat(1_024))))
            .build()

        val exception = expectFailure {
            get(response, maxBodyBytes = 128)
        }

        assertEquals(ScraperStatus.RESPONSE_TOO_LARGE, exception.status)
    }

    @Test
    fun doesNotReadRestrictedResponseBody() = runTest {
        listOf(401, 403, 429).forEach { status ->
            val response = get(
                MockResponse.Builder()
                    .code(status)
                    .addHeader("Content-Type", "text/html")
                    .body("x".repeat(64))
                    .build(),
                maxBodyBytes = 16,
            )

            assertEquals(status, response.statusCode)
            assertTrue(response.body.isEmpty())
        }
    }

    @Test
    fun doesNotReadRedirectBodyAndKeepsLocation() = runTest {
        val response = get(
            MockResponse.Builder()
                .code(302)
                .addHeader("Location", "/next")
                .addHeader("Content-Type", "text/html")
                .body("x".repeat(64))
                .build(),
            maxBodyBytes = 16,
        )

        assertEquals(302, response.statusCode)
        assertEquals("/next", response.location)
        assertTrue(response.body.isEmpty())
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    @Test
    fun cancelsCallWhenCoroutineIsCancelled() = runTest {
        val certificates = certificates()
        val server = MockWebServer()
        server.useHttps(certificates.server.sslSocketFactory())
        server.enqueue(
            htmlResponse("<html>ok</html>")
                .newBuilder()
                .headersDelay(10, TimeUnit.SECONDS)
                .build(),
        )
        server.start()
        try {
            val transport = OkHttpScraperTransport(client(certificates.client))
            val job = launch {
                transport.get(server.url("/slow").toString().toHttpUrl(), 1_024)
            }
            runCurrent()

            assertNotNull(server.takeRequest(5, TimeUnit.SECONDS))
            job.cancelAndJoin()

            assertTrue(job.isCancelled)
        } finally {
            server.close()
        }
    }

    private suspend fun get(
        response: MockResponse,
        maxBodyBytes: Long = 1_024,
    ): ScraperHttpResponse {
        val certificates = certificates()
        val server = MockWebServer()
        server.useHttps(certificates.server.sslSocketFactory())
        server.enqueue(response)
        server.start()
        return try {
            OkHttpScraperTransport(client(certificates.client))
                .get(server.url("/page").toString().toHttpUrl(), maxBodyBytes)
        } finally {
            server.close()
        }
    }

    private suspend fun expectFailure(block: suspend () -> Unit): ScraperException =
        try {
            block()
            throw AssertionError("Permintaan seharusnya gagal.")
        } catch (exception: ScraperException) {
            exception
        }

    private fun htmlResponse(
        body: String,
        contentType: String? = "text/html",
    ): MockResponse = MockResponse.Builder()
        .code(200)
        .apply { contentType?.let { addHeader("Content-Type", it) } }
        .body(body)
        .build()

    private fun gzip(value: String): ByteArray {
        val output = ByteArrayOutputStream()
        GZIPOutputStream(output).use { it.write(value.toByteArray()) }
        return output.toByteArray()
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
