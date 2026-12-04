package id.prasetyoaldo.dolo.domain.model

enum class DownloadError {
    INVALID_URL,
    UNSAFE_URL,
    DNS_REJECTED,
    REDIRECT_REJECTED,
    NETWORK_UNAVAILABLE,
    TIMEOUT,
    HTTP_ERROR,
    ACCESS_RESTRICTED,
    CONTENT_TYPE_REJECTED,
    CONTENT_SIGNATURE_MISMATCH,
    CONTENT_ENCODING_REJECTED,
    STORAGE_ERROR,
    INSUFFICIENT_STORAGE,
    FILE_TOO_LARGE,
    EXPIRED_LINK,
    ENCRYPTION_ERROR,
    UNSUPPORTED_MANIFEST,
    INTERRUPTED,
    UNKNOWN,
    ;

    val isRetryable: Boolean
        get() = this == NETWORK_UNAVAILABLE ||
            this == TIMEOUT ||
            this == HTTP_ERROR ||
            this == STORAGE_ERROR ||
            this == INTERRUPTED

    companion object {
        fun fromStorageValue(value: String?): DownloadError? =
            value?.let { stored -> entries.firstOrNull { it.name == stored } }
    }
}
