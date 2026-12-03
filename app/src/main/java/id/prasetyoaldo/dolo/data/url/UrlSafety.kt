package id.prasetyoaldo.dolo.data.url

import java.util.Locale
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

object UrlSafety {
    const val HTTPS_PORT = 443
    const val MAX_METADATA_URL_LENGTH = 2_048

    private val ipv4Pattern = Regex("""^\d{1,3}(\.\d{1,3}){3}$""")
    private val numericHostPattern = Regex("""^[0-9a-fx.]+$""")

    fun isUnsafeHost(host: String): Boolean {
        val normalized = host.lowercase(Locale.ROOT)
        return normalized.isEmpty() ||
            normalized.startsWith(".") ||
            normalized.endsWith(".") ||
            !normalized.contains('.') ||
            normalized == "localhost" ||
            normalized.endsWith(".localhost") ||
            normalized.endsWith(".local") ||
            normalized.startsWith("[") ||
            ':' in normalized ||
            ipv4Pattern.matches(normalized) ||
            (numericHostPattern.matches(normalized) && normalized.any { it.isDigit() })
    }

    fun isCatalogHost(host: String): Boolean =
        PlatformCatalog.platformFor(host.lowercase(Locale.ROOT)) != null

    fun isSafeRequestUrl(url: HttpUrl, requireCatalogHost: Boolean = true): Boolean {
        if (!url.isHttps || url.port != HTTPS_PORT) return false
        if (url.username.isNotEmpty() || url.password.isNotEmpty()) return false
        if (isUnsafeHost(url.host)) return false
        return !requireCatalogHost || isCatalogHost(url.host)
    }

    fun resolveMetadataUrl(
        candidate: String?,
        baseUrl: HttpUrl,
        requireCatalogHost: Boolean,
    ): String? {
        val value = candidate?.trim().orEmpty()
        if (value.isEmpty() || value.length > MAX_METADATA_URL_LENGTH) return null
        val resolved = baseUrl.resolve(value) ?: value.toHttpUrlOrNull() ?: return null
        if (!isSafeRequestUrl(resolved, requireCatalogHost)) return null
        return resolved.toString()
    }
}
