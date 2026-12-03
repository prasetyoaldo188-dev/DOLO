package id.prasetyoaldo.dolo.domain.model

enum class UrlDetectionStatus {
    EMPTY,
    INPUT_TOO_LONG,
    NO_URL_FOUND,
    MULTIPLE_URLS,
    VALID,
    RECOGNIZED,
    SHORT_LINK_RECOGNIZED,
    UNSUPPORTED_DOMAIN,
    UNSUPPORTED_SCHEME,
    INVALID_FORMAT,
    UNSAFE_URL,
}
