package id.prasetyoaldo.dolo.domain.model

enum class NetworkError {
    NO_CONNECTION,
    DNS_FAILURE,
    CONNECTION_TIMEOUT,
    READ_TIMEOUT,
    SSL_FAILURE,
    CONNECTION_RESET,
    HTTP_ERROR,
    UNKNOWN,
}
