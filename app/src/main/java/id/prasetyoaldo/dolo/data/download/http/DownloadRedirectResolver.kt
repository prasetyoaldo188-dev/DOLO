package id.prasetyoaldo.dolo.data.download.http

import id.prasetyoaldo.dolo.data.download.network.DownloadUrlValidation
import id.prasetyoaldo.dolo.data.download.network.DownloadUrlValidator
import okhttp3.HttpUrl

class DownloadRedirectResolver(
    private val validator: DownloadUrlValidator,
    private val maxRedirects: Int = MAX_REDIRECTS,
) {
    fun resolve(
        currentUrl: HttpUrl,
        location: String?,
        redirectCount: Int,
    ): Result {
        if (redirectCount >= maxRedirects) return Result.Rejected(Rejection.TOO_MANY)
        return when (val validation = validator.validateRedirect(currentUrl, location)) {
            is DownloadUrlValidation.Valid ->
                Result.Resolved(validation.url, redirectCount + 1)

            is DownloadUrlValidation.Rejected ->
                Result.Rejected(Rejection.UNSAFE)
        }
    }

    sealed interface Result {
        data class Resolved(val url: String, val redirectCount: Int) : Result
        data class Rejected(val reason: Rejection) : Result
    }

    enum class Rejection {
        TOO_MANY,
        UNSAFE,
    }

    companion object {
        const val MAX_REDIRECTS = 5
    }
}
