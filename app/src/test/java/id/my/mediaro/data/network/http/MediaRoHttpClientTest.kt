package id.my.mediaro.data.network.http

import mockwebserver3.MockResponse
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.tls.HandshakeCertificates
import okhttp3.tls.HeldCertificate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MediaRoHttpClientTest {

    @Test
    fun appliesTimeoutAndRedirectPolicy() {
        val client = MediaRoHttpClient.create()

        assertEquals(15_000, client.connectTimeoutMillis)
        assertEquals(30_000, client.readTimeoutMillis)
        assertEquals(30_000, client.writeTimeoutMillis)
        assertEquals(60_000, client.callTimeoutMillis)
        assertTrue(client.followRedirects)
        assertFalse(client.followSslRedirects)
        assertFalse(client.retryOnConnectionFailure)
        assertTrue(client.interceptors.any { it is HttpsOnlyInterceptor })
    }

    @Test
    fun performsHttpsRequestWithTrustedTestCertificate() {
        val certificate = HeldCertificate.Builder()
            .addSubjectAlternativeName("localhost")
            .addSubjectAlternativeName("127.0.0.1")
            .build()
        val serverCertificates = HandshakeCertificates.Builder()
            .heldCertificate(certificate)
            .build()
        val clientCertificates = HandshakeCertificates.Builder()
            .addTrustedCertificate(certificate.certificate)
            .build()
        val server = MockWebServer()
        server.useHttps(serverCertificates.sslSocketFactory())
        server.enqueue(
            MockResponse.Builder()
                .code(200)
                .body("ok")
                .build(),
        )
        server.start()
        try {
            val client = testClient(clientCertificates)
            val request = Request.Builder()
                .url(server.url("/secure"))
                .build()

            client.newCall(request).execute().use { response ->
                assertEquals(200, response.code)
                assertEquals("ok", response.body.string())
            }
        } finally {
            server.close()
        }
    }

    @Test
    fun doesNotFollowHttpsToHttpRedirect() {
        val certificate = HeldCertificate.Builder()
            .addSubjectAlternativeName("localhost")
            .addSubjectAlternativeName("127.0.0.1")
            .build()
        val serverCertificates = HandshakeCertificates.Builder()
            .heldCertificate(certificate)
            .build()
        val clientCertificates = HandshakeCertificates.Builder()
            .addTrustedCertificate(certificate.certificate)
            .build()
        val insecureServer = MockWebServer()
        insecureServer.start()
        val secureServer = MockWebServer()
        secureServer.useHttps(serverCertificates.sslSocketFactory())
        secureServer.enqueue(
            MockResponse.Builder()
                .code(302)
                .addHeader("Location", insecureServer.url("/insecure").toString())
                .build(),
        )
        secureServer.start()
        try {
            val client = testClient(clientCertificates)
            val request = Request.Builder()
                .url(secureServer.url("/redirect"))
                .build()

            client.newCall(request).execute().use { response ->
                assertEquals(302, response.code)
            }
            assertEquals(0, insecureServer.requestCount)
        } finally {
            secureServer.close()
            insecureServer.close()
        }
    }

    private fun testClient(certificates: HandshakeCertificates): OkHttpClient =
        MediaRoHttpClient.create()
            .newBuilder()
            .sslSocketFactory(certificates.sslSocketFactory(), certificates.trustManager)
            .build()
}
