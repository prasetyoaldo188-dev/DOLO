package id.my.mediaro.domain.model

enum class MediaExtractionError {
    PARSE_ERROR,
    CANDIDATE_LIMIT_REACHED,
    ACCESS_RESTRICTED,
    UNKNOWN,
}
