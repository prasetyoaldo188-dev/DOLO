package id.prasetyoaldo.dolo.data.scraper.transport

import id.prasetyoaldo.dolo.BuildConfig
import id.prasetyoaldo.dolo.data.scraper.HtmlContentTypeValidator
import id.prasetyoaldo.dolo.data.scraper.ScraperException
import id.prasetyoaldo.dolo.domain.model.ScraperStatus
import java.io.ByteArrayOutputStream
import java.io.IOException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlinx.coroutines.suspendCancellableCoroutine
import okhttp3.Call
import okhttp3.Callback
import okhttp3.HttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response

class OkHttpScraperTransport(
    private val client: OkHttpClient,
) : ScraperHttpTransport {
    override suspend fun get(url: HttpUrl, maxBodyBytes: Long): ScraperHttpResponse {
        val request = Request.Builder()
            .url(url)
            .get()
            .header("User-Agent", USER_AGENT)
            .header("Accept", "text/html,application/xhtml+xml")
            .header("Accept-Language", "id-ID,id;q=0.9,en;q=0.8")
            .build()
        val call = client.newCall(request)

        return suspendCancellableCoroutine { continuation ->
            continuation.invokeOnCancellation { call.cancel() }
            call.enqueue(
                object : Callback {
                    override fun onFailure(call: Call, e: IOException) {
                        if (continuation.isActive) {
                            continuation.resumeWithException(e)
                        }
                    }

                    override fun onResponse(call: Call, response: Response) {
                        try {
                            response.use {
                                val statusCode = response.code
                                val contentType = response.header("Content-Type")
                                if (statusCode in 200..299 &&
                                    !HtmlContentTypeValidator.isSupported(contentType)
                                ) {
                                    throw ScraperException(
                                        message = "Jenis konten tidak didukung.",
                                        status = ScraperStatus.UNSUPPORTED_CONTENT_TYPE,
                                        httpStatus = statusCode,
                                    )
                                }
                                val body = if (statusCode in 200..299) {
                                    readBody(response, maxBodyBytes)
                                } else {
                                    ByteArray(0)
                                }
                                if (continuation.isActive) {
                                    continuation.resume(
                                        ScraperHttpResponse(
                                            statusCode = statusCode,
                                            location = response.header("Location"),
                                            contentType = contentType,
                                            body = body,
                                        ),
                                    )
                                }
                            }
                        } catch (exception: Throwable) {
                            if (continuation.isActive) {
                                continuation.resumeWithException(exception)
                            }
                        }
                    }
                },
            )
        }
    }

    private fun readBody(response: Response, maxBodyBytes: Long): ByteArray {
        val body = response.body
        val declaredLength = body.contentLength()
        if (declaredLength > maxBodyBytes) {
            throw ScraperException(
                message = "Halaman melebihi batas ukuran.",
                status = ScraperStatus.RESPONSE_TOO_LARGE,
                httpStatus = response.code,
            )
        }

        val output = ByteArrayOutputStream()
        val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
        body.byteStream().use { input ->
            var total = 0L
            while (true) {
                val read = input.read(buffer)
                if (read == -1) break
                total += read
                if (total > maxBodyBytes) {
                    throw ScraperException(
                        message = "Halaman melebihi batas ukuran.",
                        status = ScraperStatus.RESPONSE_TOO_LARGE,
                        httpStatus = response.code,
                    )
                }
                output.write(buffer, 0, read)
            }
        }
        return output.toByteArray()
    }

    private companion object {
        const val DEFAULT_BUFFER_SIZE = 16 * 1024
        const val USER_AGENT =
            "DOLO/${BuildConfig.VERSION_NAME} (+https://github.com/prasetyoaldo188-dev/DOLO)"
    }
}
