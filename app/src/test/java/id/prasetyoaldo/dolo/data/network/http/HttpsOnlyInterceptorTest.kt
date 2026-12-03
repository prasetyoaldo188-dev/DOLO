package id.prasetyoaldo.dolo.data.network.http

import java.io.IOException
import mockwebserver3.MockWebServer
import okhttp3.OkHttpClient
import okhttp3.Request
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class HttpsOnlyInterceptorTest {

    @Test
    fun rejectsCleartextBeforeItReachesTheServer() {
        val server = MockWebServer()
        server.start()
        try {
            val client = OkHttpClient.Builder()
                .addInterceptor(HttpsOnlyInterceptor())
                .build()
            val request = Request.Builder()
                .url(server.url("/cleartext"))
                .build()

            val error = assertThrows(IOException::class.java) {
                client.newCall(request).execute()
            }

            assertTrue(error.message.orEmpty().contains("HTTPS"))
            assertEquals(0, server.requestCount)
        } finally {
            server.close()
        }
    }
}
