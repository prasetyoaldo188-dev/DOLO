package id.prasetyoaldo.dolo.data.url

import java.util.Locale
import okhttp3.HttpUrl

data class NormalizedUrl(
    val url: String,
    val host: String,
)

object UrlNormalizer {
    fun normalize(url: HttpUrl): NormalizedUrl {
        val normalized = url.newBuilder().build()
        return NormalizedUrl(
            url = normalized.toString(),
            host = normalized.host.lowercase(Locale.ROOT),
        )
    }
}
