package id.my.mediaro.data.scraper.fetch

import id.my.mediaro.data.scraper.ScraperException
import id.my.mediaro.data.url.PlatformCatalog
import id.my.mediaro.data.url.UrlSafety
import id.my.mediaro.domain.model.ScraperStatus
import id.my.mediaro.domain.model.UrlPlatform
import okhttp3.HttpUrl

class RedirectValidator {
    fun validateInitial(url: HttpUrl, platform: UrlPlatform) {
        if (!UrlSafety.isSafeRequestUrl(url) ||
            PlatformCatalog.platformFor(url.host) != platform
        ) {
            throw ScraperException(
                message = "Tautan awal ditolak.",
                status = ScraperStatus.UNSAFE_URL,
            )
        }
    }

    fun validateRedirect(url: HttpUrl, originalPlatform: UrlPlatform) {
        if (!UrlSafety.isSafeRequestUrl(url) ||
            PlatformCatalog.platformFor(url.host) != originalPlatform
        ) {
            throw ScraperException(
                message = "Pengalihan tautan ditolak.",
                status = ScraperStatus.REDIRECT_REJECTED,
            )
        }
    }
}
