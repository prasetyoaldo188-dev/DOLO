package id.prasetyoaldo.dolo.data.scraper.fetch

import id.prasetyoaldo.dolo.data.scraper.ScraperException
import id.prasetyoaldo.dolo.data.scraper.transport.ScraperHttpTransport
import id.prasetyoaldo.dolo.domain.model.ScraperStatus
import id.prasetyoaldo.dolo.domain.model.UrlPlatform
import java.nio.charset.Charset
import java.util.Locale
import okhttp3.HttpUrl
import okhttp3.MediaType.Companion.toMediaTypeOrNull

class SafeHttpFetcher(
    private val transport: ScraperHttpTransport,
    private val redirectValidator: RedirectValidator = RedirectValidator(),
    private val maxRedirects: Int = MAX_REDIRECTS,
    private val maxBodyBytes: Long = MAX_BODY_BYTES,
    private val currentTimeMillis: () -> Long = System::currentTimeMillis,
) : PageFetcher {
    override suspend fun fetch(initialUrl: HttpUrl, platform: UrlPlatform): FetchedPage {
        redirectValidator.validateInitial(initialUrl, platform)

        var currentUrl = initialUrl
        var redirectCount = 0

        while (true) {
            val response = transport.get(currentUrl, maxBodyBytes)
            if (response.statusCode in REDIRECT_CODES) {
                if (redirectCount >= maxRedirects) {
                    throw ScraperException(
                        message = "Terlalu banyak pengalihan.",
                        status = ScraperStatus.REDIRECT_REJECTED,
                        httpStatus = response.statusCode,
                    )
                }
                val location = response.location?.takeIf { it.isNotBlank() }
                    ?: throw ScraperException(
                        message = "Pengalihan tidak memiliki tujuan.",
                        status = ScraperStatus.REDIRECT_REJECTED,
                        httpStatus = response.statusCode,
                    )
                val nextUrl = currentUrl.resolve(location)
                    ?: throw ScraperException(
                        message = "Tujuan pengalihan tidak valid.",
                        status = ScraperStatus.REDIRECT_REJECTED,
                        httpStatus = response.statusCode,
                    )
                redirectValidator.validateRedirect(nextUrl, platform)
                currentUrl = nextUrl
                redirectCount++
                continue
            }

            if (response.statusCode !in 200..299) {
                val status = if (response.statusCode in ACCESS_RESTRICTED_CODES) {
                    ScraperStatus.ACCESS_RESTRICTED
                } else {
                    ScraperStatus.HTTP_ERROR
                }
                throw ScraperException(
                    message = "Server menolak permintaan.",
                    status = status,
                    httpStatus = response.statusCode,
                )
            }

            val mediaType = response.contentType?.toMediaTypeOrNull()
                ?: throw ScraperException(
                    message = "Jenis konten tidak didukung.",
                    status = ScraperStatus.UNSUPPORTED_CONTENT_TYPE,
                    httpStatus = response.statusCode,
                )
            val type = mediaType.type.lowercase(Locale.ROOT)
            val subtype = mediaType.subtype.lowercase(Locale.ROOT)
            val isHtml = (type == "text" && subtype == "html") ||
                (type == "application" && subtype == "xhtml+xml")
            if (!isHtml) {
                throw ScraperException(
                    message = "Jenis konten tidak didukung.",
                    status = ScraperStatus.UNSUPPORTED_CONTENT_TYPE,
                    httpStatus = response.statusCode,
                )
            }

            val charset = try {
                mediaType.charset(Charsets.UTF_8) ?: Charsets.UTF_8
            } catch (exception: IllegalArgumentException) {
                Charsets.UTF_8
            }
            val body = decode(response.body, charset).removePrefix("\uFEFF")

            return FetchedPage(
                requestedUrl = initialUrl,
                finalUrl = currentUrl,
                statusCode = response.statusCode,
                contentType = response.contentType,
                body = body,
                fetchedAtEpochMillis = currentTimeMillis(),
            )
        }
    }

    private fun decode(body: ByteArray, charset: Charset): String =
        try {
            String(body, charset)
        } catch (exception: IllegalArgumentException) {
            String(body, Charsets.UTF_8)
        }

    private companion object {
        const val MAX_REDIRECTS = 5
        const val MAX_BODY_BYTES = 2L * 1024L * 1024L
        val REDIRECT_CODES = setOf(300, 301, 302, 303, 307, 308)
        val ACCESS_RESTRICTED_CODES = setOf(401, 403, 407, 429)
    }
}
