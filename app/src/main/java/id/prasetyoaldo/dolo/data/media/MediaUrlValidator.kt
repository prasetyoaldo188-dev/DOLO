package id.prasetyoaldo.dolo.data.media

import java.util.Locale
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

enum class MediaUrlRejection {
    MALFORMED,
    TOO_LONG,
    CONTROL_CHARACTER,
    UNSUPPORTED_SCHEME,
    NOT_HTTPS,
    NON_STANDARD_PORT,
    CREDENTIALS,
    LOCAL_HOST,
    IP_LITERAL,
    UNSAFE_HOST,
}

sealed interface MediaUrlValidation {
    data class Valid(val url: String) : MediaUrlValidation
    data class Rejected(val reason: MediaUrlRejection) : MediaUrlValidation
}

class MediaUrlValidator(
    private val maxUrlLength: Int = MAX_URL_LENGTH,
) {
    fun validate(candidate: String?, baseUrl: HttpUrl): MediaUrlValidation {
        val value = candidate?.trim().orEmpty()
        if (value.isEmpty()) return MediaUrlValidation.Rejected(MediaUrlRejection.MALFORMED)
        if (value.length > maxUrlLength) {
            return MediaUrlValidation.Rejected(MediaUrlRejection.TOO_LONG)
        }
        if (value.any { it.code < 0x20 || it.code == 0x7F }) {
            return MediaUrlValidation.Rejected(MediaUrlRejection.CONTROL_CHARACTER)
        }

        val scheme = explicitScheme(value)
        if (scheme != null) {
            when (scheme) {
                "https" -> Unit
                "http" -> return MediaUrlValidation.Rejected(MediaUrlRejection.NOT_HTTPS)
                "javascript", "data", "file", "content", "blob" ->
                    return MediaUrlValidation.Rejected(MediaUrlRejection.UNSUPPORTED_SCHEME)

                else -> return MediaUrlValidation.Rejected(MediaUrlRejection.UNSUPPORTED_SCHEME)
            }
        }

        val resolved = baseUrl.resolve(value) ?: value.toHttpUrlOrNull()
            ?: return MediaUrlValidation.Rejected(MediaUrlRejection.MALFORMED)
        if (!resolved.isHttps) {
            return MediaUrlValidation.Rejected(MediaUrlRejection.NOT_HTTPS)
        }
        if (resolved.port != HTTPS_PORT) {
            return MediaUrlValidation.Rejected(MediaUrlRejection.NON_STANDARD_PORT)
        }
        if (resolved.username.isNotEmpty() || resolved.password.isNotEmpty()) {
            return MediaUrlValidation.Rejected(MediaUrlRejection.CREDENTIALS)
        }
        if (resolved.toString().length > maxUrlLength) {
            return MediaUrlValidation.Rejected(MediaUrlRejection.TOO_LONG)
        }

        val hostRejection = rejectHost(resolved.host)
        if (hostRejection != null) {
            return MediaUrlValidation.Rejected(hostRejection)
        }

        return MediaUrlValidation.Valid(resolved.toString())
    }

    private fun explicitScheme(value: String): String? {
        if (value.startsWith("/") || value.startsWith(".")) return null
        val separator = value.indexOf(':')
        if (separator <= 0) return null
        val slash = value.indexOf('/')
        if (slash in 0 until separator) return null
        return value.substring(0, separator).lowercase(Locale.ROOT)
    }

    private fun rejectHost(host: String): MediaUrlRejection? {
        val normalized = host.lowercase(Locale.ROOT)
        if (normalized.isEmpty()) return MediaUrlRejection.MALFORMED
        if (normalized == "localhost" || normalized.endsWith(".localhost")) {
            return MediaUrlRejection.LOCAL_HOST
        }
        if (normalized.endsWith(".local")) return MediaUrlRejection.LOCAL_HOST
        if (normalized.startsWith("[") ||
            normalized.endsWith("]") ||
            ':' in normalized ||
            IPV4_PATTERN.matches(normalized) ||
            (NUMERIC_HOST_PATTERN.matches(normalized) && normalized.any { it.isDigit() })
        ) {
            return MediaUrlRejection.IP_LITERAL
        }
        if (normalized.startsWith(".") ||
            normalized.endsWith(".") ||
            !normalized.contains('.')
        ) {
            return MediaUrlRejection.UNSAFE_HOST
        }
        return null
    }

    private companion object {
        const val HTTPS_PORT = 443
        const val MAX_URL_LENGTH = 2_048
        val IPV4_PATTERN = Regex("""^\d{1,3}(\.\d{1,3}){3}$""")
        val NUMERIC_HOST_PATTERN = Regex("""^[0-9a-fx.]+$""")
    }
}
