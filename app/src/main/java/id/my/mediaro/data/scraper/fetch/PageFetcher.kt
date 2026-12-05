package id.my.mediaro.data.scraper.fetch

import id.my.mediaro.domain.model.UrlPlatform
import okhttp3.HttpUrl

data class FetchedPage(
    val requestedUrl: HttpUrl,
    val finalUrl: HttpUrl,
    val statusCode: Int,
    val contentType: String,
    val body: String,
    val fetchedAtEpochMillis: Long,
)

interface PageFetcher {
    suspend fun fetch(initialUrl: HttpUrl, platform: UrlPlatform): FetchedPage
}
