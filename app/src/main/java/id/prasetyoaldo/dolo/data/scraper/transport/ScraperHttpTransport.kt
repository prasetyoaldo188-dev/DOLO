package id.prasetyoaldo.dolo.data.scraper.transport

import okhttp3.HttpUrl

data class ScraperHttpResponse(
    val statusCode: Int,
    val location: String?,
    val contentType: String?,
    val body: ByteArray,
)

interface ScraperHttpTransport {
    suspend fun get(url: HttpUrl, maxBodyBytes: Long): ScraperHttpResponse
}
