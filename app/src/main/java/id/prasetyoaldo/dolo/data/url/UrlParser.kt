package id.prasetyoaldo.dolo.data.url

import id.prasetyoaldo.dolo.domain.model.DetectedUrl
import id.prasetyoaldo.dolo.domain.model.UrlContentKind
import id.prasetyoaldo.dolo.domain.model.UrlDetectionResult
import id.prasetyoaldo.dolo.domain.model.UrlDetectionStatus
import java.util.Locale
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

class UrlParser {
    fun parse(raw: String): UrlDetectionResult {
        val candidate = raw.trim()
        if (candidate.isEmpty()) {
            return UrlDetectionResult.status(UrlDetectionStatus.EMPTY)
        }
        if (candidate.length > UrlCandidateExtractor.MAX_INPUT_LENGTH) {
            return UrlDetectionResult.status(UrlDetectionStatus.INPUT_TOO_LONG)
        }
        if (candidate.any { it.isWhitespace() || it.isISOControl() } || '\\' in candidate) {
            return UrlDetectionResult.status(UrlDetectionStatus.INVALID_FORMAT)
        }

        val scheme = schemePattern.find(candidate)?.groupValues?.get(1)?.lowercase(Locale.ROOT)
            ?: return UrlDetectionResult.status(UrlDetectionStatus.INVALID_FORMAT)

        if (scheme != "https") {
            return UrlDetectionResult.status(UrlDetectionStatus.UNSUPPORTED_SCHEME)
        }

        val url = candidate.toHttpUrlOrNull()
            ?: return UrlDetectionResult.status(UrlDetectionStatus.INVALID_FORMAT)

        if (!url.isHttps) {
            return UrlDetectionResult.status(UrlDetectionStatus.UNSUPPORTED_SCHEME)
        }
        if (url.port != HTTPS_PORT) {
            return UrlDetectionResult.status(UrlDetectionStatus.UNSAFE_URL)
        }
        if (url.username.isNotEmpty() || url.password.isNotEmpty()) {
            return UrlDetectionResult.status(UrlDetectionStatus.UNSAFE_URL)
        }

        val normalized = UrlNormalizer.normalize(url)
        if (isUnsafeHost(normalized.host)) {
            return UrlDetectionResult.status(UrlDetectionStatus.UNSAFE_URL)
        }

        val platform = PlatformCatalog.platformFor(normalized.host)
        val isShortLink = PlatformCatalog.isShortLink(normalized.host)
        val contentKind = PlatformCatalog.classify(platform, url)
        val detectedUrl = DetectedUrl(
            normalizedUrl = normalized.url,
            host = normalized.host,
            platform = platform,
            contentKind = contentKind,
            isShortLink = isShortLink,
        )

        return UrlDetectionResult(
            status = when {
                isShortLink -> UrlDetectionStatus.SHORT_LINK_RECOGNIZED
                platform == null -> UrlDetectionStatus.UNSUPPORTED_DOMAIN
                contentKind != UrlContentKind.UNKNOWN -> UrlDetectionStatus.RECOGNIZED
                else -> UrlDetectionStatus.VALID
            },
            detectedUrl = detectedUrl,
        )
    }

    private fun isUnsafeHost(host: String): Boolean {
        return host.isEmpty() ||
            host.startsWith(".") ||
            host.endsWith(".") ||
            !host.contains('.') ||
            host == "localhost" ||
            host.endsWith(".localhost") ||
            host.endsWith(".local") ||
            host.startsWith("[") ||
            ':' in host ||
            ipv4Pattern.matches(host)
    }

    private companion object {
        const val HTTPS_PORT = 443
        val schemePattern = Regex("^([A-Za-z][A-Za-z0-9+.-]*):")
        val ipv4Pattern = Regex("""^\d{1,3}(\.\d{1,3}){3}$""")
    }
}
