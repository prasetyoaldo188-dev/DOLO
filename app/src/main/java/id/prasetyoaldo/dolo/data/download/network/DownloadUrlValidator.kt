package id.prasetyoaldo.dolo.data.download.network

import java.util.Locale
import okhttp3.HttpUrl
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

enum class DownloadUrlRejection {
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

sealed interface DownloadUrlValidation {
    data class Valid(val url: String) : DownloadUrlValidation
    data class Rejected(val reason: DownloadUrlRejection) : DownloadUrlValidation
}

class DownloadUrlValidator(
    private val maxUrlLength: Int = MAX_URL_LENGTH,
) {
    fun validate(candidate: String?): DownloadUrlValidation {
        val value = candidate?.trim().orEmpty()
        if (value.isEmpty()) return DownloadUrlValidation.Rejected(DownloadUrlRejection.MALFORMED)
        if (value.length > maxUrlLength) {
            return DownloadUrlValidation.Rejected(DownloadUrlRejection.TOO_LONG)
        }
        if (value.any { it.code < 0x20 || it.code == 0x7F }) {
            return DownloadUrlValidation.Rejected(DownloadUrlRejection.CONTROL_CHARACTER)
        }

        val scheme = explicitScheme(value)
        when (scheme) {
            "https" -> Unit
            "http" -> return DownloadUrlValidation.Rejected(DownloadUrlRejection.NOT_HTTPS)
            "javascript", "data", "file", "content", "blob", "ftp" ->
                return DownloadUrlValidation.Rejected(DownloadUrlRejection.UNSUPPORTED_SCHEME)

            null -> Unit
            else -> return DownloadUrlValidation.Rejected(DownloadUrlRejection.UNSUPPORTED_SCHEME)
        }

        val url = value.toHttpUrlOrNull()
            ?: return DownloadUrlValidation.Rejected(DownloadUrlRejection.MALFORMED)
        if (!url.isHttps) {
            return DownloadUrlValidation.Rejected(DownloadUrlRejection.NOT_HTTPS)
        }
        if (url.port != HTTPS_PORT) {
            return DownloadUrlValidation.Rejected(DownloadUrlRejection.NON_STANDARD_PORT)
        }
        if (url.username.isNotEmpty() || url.password.isNotEmpty()) {
            return DownloadUrlValidation.Rejected(DownloadUrlRejection.CREDENTIALS)
        }
        if (url.toString().length > maxUrlLength) {
            return DownloadUrlValidation.Rejected(DownloadUrlRejection.TOO_LONG)
        }
        rejectHost(url.host)?.let { return DownloadUrlValidation.Rejected(it) }
        return DownloadUrlValidation.Valid(value)
    }

    fun validateRedirect(currentUrl: HttpUrl, location: String?): DownloadUrlValidation {
        val value = location?.trim().orEmpty()
        if (value.isEmpty()) return DownloadUrlValidation.Rejected(DownloadUrlRejection.MALFORMED)
        if (value.any { it.code < 0x20 || it.code == 0x7F }) {
            return DownloadUrlValidation.Rejected(DownloadUrlRejection.CONTROL_CHARACTER)
        }
        val resolved = currentUrl.resolve(value)
            ?: return DownloadUrlValidation.Rejected(DownloadUrlRejection.MALFORMED)
        return validate(resolved.toString())
    }

    private fun explicitScheme(value: String): String? {
        if (value.startsWith("/") || value.startsWith(".")) return null
        val separator = value.indexOf(':')
        if (separator <= 0) return null
        val slash = value.indexOf('/')
        if (slash in 0 until separator) return null
        return value.substring(0, separator).lowercase(Locale.ROOT)
    }

    private fun rejectHost(host: String): DownloadUrlRejection? {
        val normalized = host.lowercase(Locale.ROOT)
        if (normalized.isEmpty()) return DownloadUrlRejection.MALFORMED
        if (normalized == "localhost" || normalized.endsWith(".localhost")) {
            return DownloadUrlRejection.LOCAL_HOST
        }
        if (normalized.endsWith(".local")) return DownloadUrlRejection.LOCAL_HOST
        if (normalized.startsWith("[") ||
            normalized.endsWith("]") ||
            ':' in normalized ||
            IPV4_PATTERN.matches(normalized) ||
            (NUMERIC_HOST_PATTERN.matches(normalized) && normalized.any { it.isDigit() })
        ) {
            return DownloadUrlRejection.IP_LITERAL
        }
        if (normalized.startsWith(".") ||
            normalized.endsWith(".") ||
            !normalized.contains('.')
        ) {
            return DownloadUrlRejection.UNSAFE_HOST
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
