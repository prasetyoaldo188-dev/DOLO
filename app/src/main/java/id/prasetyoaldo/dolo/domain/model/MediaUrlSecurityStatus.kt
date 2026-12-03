package id.prasetyoaldo.dolo.domain.model

enum class MediaUrlSecurityStatus {
    SYNTAX_VALID_UNVERIFIED_HOST,
    REJECTED_UNSAFE_URL,
    REQUIRES_PHASE_8_NETWORK_VALIDATION,
}
