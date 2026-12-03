package id.prasetyoaldo.dolo.data.scraper

import id.prasetyoaldo.dolo.data.scraper.adapter.PlatformScraperRegistry
import id.prasetyoaldo.dolo.data.scraper.fetch.PageFetcher
import id.prasetyoaldo.dolo.data.scraper.security.UnsafeDnsException
import id.prasetyoaldo.dolo.data.url.PlatformCatalog
import id.prasetyoaldo.dolo.data.url.UrlSafety
import id.prasetyoaldo.dolo.domain.model.ScraperResult
import id.prasetyoaldo.dolo.domain.model.ScraperStatus
import id.prasetyoaldo.dolo.domain.model.UrlDetectionStatus
import id.prasetyoaldo.dolo.domain.model.UrlPlatform
import id.prasetyoaldo.dolo.domain.repository.ScraperRepository
import id.prasetyoaldo.dolo.domain.repository.UrlDetectionRepository
import java.io.IOException
import java.io.InterruptedIOException
import java.net.SocketTimeoutException
import kotlinx.coroutines.CancellationException
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

class ScraperRepositoryImpl(
    private val urlDetectionRepository: UrlDetectionRepository,
    private val pageFetcher: PageFetcher,
    private val scraperRegistry: PlatformScraperRegistry,
) : ScraperRepository {
    override suspend fun scrape(url: String): ScraperResult {
        val detection = urlDetectionRepository.detectCandidate(url)
        val detected = detection.detectedUrl
        val requestUrl = detected?.normalizedUrl ?: url.trim()

        when (detection.status) {
            UrlDetectionStatus.RECOGNIZED,
            UrlDetectionStatus.VALID,
            UrlDetectionStatus.SHORT_LINK_RECOGNIZED -> Unit

            UrlDetectionStatus.UNSUPPORTED_DOMAIN -> return ScraperResult.failure(
                status = ScraperStatus.UNSUPPORTED_DOMAIN,
                requestUrl = requestUrl,
            )

            UrlDetectionStatus.UNSAFE_URL,
            UrlDetectionStatus.UNSUPPORTED_SCHEME -> return ScraperResult.failure(
                status = ScraperStatus.UNSAFE_URL,
                requestUrl = requestUrl,
            )

            else -> return ScraperResult.failure(
                status = ScraperStatus.INVALID_URL,
                requestUrl = requestUrl,
            )
        }

        val detectedUrl = detected ?: return ScraperResult.failure(
            status = ScraperStatus.INVALID_URL,
            requestUrl = requestUrl,
        )
        val platform = detectedUrl.platform ?: return ScraperResult.failure(
            status = ScraperStatus.UNSUPPORTED_PLATFORM,
            requestUrl = requestUrl,
        )
        val initialUrl = requestUrl.toHttpUrlOrNull() ?: return ScraperResult.failure(
            status = ScraperStatus.INVALID_URL,
            requestUrl = requestUrl,
            platform = platform,
        )
        if (!UrlSafety.isSafeRequestUrl(initialUrl)) {
            return ScraperResult.failure(
                status = ScraperStatus.UNSAFE_URL,
                requestUrl = requestUrl,
                platform = platform,
                isShortLink = detectedUrl.isShortLink,
            )
        }

        return try {
            val page = pageFetcher.fetch(initialUrl, platform)
            val metadata = try {
                scraperRegistry.scraperFor(platform).scrape(page.body, page.finalUrl)
            } catch (exception: Exception) {
                return failure(
                    status = ScraperStatus.PARSE_ERROR,
                    requestUrl = requestUrl,
                    platform = platform,
                    detected = detectedUrl.isShortLink,
                    httpStatus = page.statusCode,
                )
            }
            ScraperResult(
                status = if (metadata.hasCoreMetadata) {
                    ScraperStatus.SUCCESS
                } else {
                    ScraperStatus.PARTIAL_SUCCESS
                },
                requestUrl = requestUrl,
                resolvedUrl = page.finalUrl.toString(),
                platform = platform,
                contentKind = PlatformCatalog.classify(platform, page.finalUrl),
                isShortLink = detectedUrl.isShortLink,
                metadata = metadata,
                httpStatus = page.statusCode,
                fetchedAtEpochMillis = page.fetchedAtEpochMillis,
            )
        } catch (exception: CancellationException) {
            throw exception
        } catch (exception: ScraperException) {
            failure(
                status = exception.status,
                requestUrl = requestUrl,
                platform = platform,
                detected = detectedUrl.isShortLink,
                httpStatus = exception.httpStatus,
            )
        } catch (exception: IOException) {
            failure(
                status = mapNetworkFailure(exception),
                requestUrl = requestUrl,
                platform = platform,
                detected = detectedUrl.isShortLink,
            )
        } catch (exception: Exception) {
            failure(
                status = ScraperStatus.PARSE_ERROR,
                requestUrl = requestUrl,
                platform = platform,
                detected = detectedUrl.isShortLink,
            )
        }
    }

    private fun failure(
        status: ScraperStatus,
        requestUrl: String,
        platform: UrlPlatform?,
        detected: Boolean,
        httpStatus: Int? = null,
    ): ScraperResult = ScraperResult.failure(
        status = status,
        requestUrl = requestUrl,
        platform = platform,
        isShortLink = detected,
        httpStatus = httpStatus,
    )

    private fun mapNetworkFailure(exception: IOException): ScraperStatus {
        if (exception.hasCause<UnsafeDnsException>()) {
            return ScraperStatus.DNS_REJECTED
        }
        if (exception is SocketTimeoutException || exception is InterruptedIOException) {
            return ScraperStatus.TIMEOUT
        }
        return ScraperStatus.NETWORK_ERROR
    }

    private inline fun <reified T : Throwable> Throwable.hasCause(): Boolean =
        generateSequence(this as Throwable?) { it.cause }.any { it is T }
}
