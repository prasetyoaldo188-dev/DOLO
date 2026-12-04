package id.prasetyoaldo.dolo.domain.model

enum class DownloadStatus {
    QUEUED,
    RUNNING,
    PAUSED,
    COMPLETED,
    FAILED,
    CANCELLED,
    ;

    val isActive: Boolean
        get() = this == QUEUED || this == RUNNING

    val isTerminal: Boolean
        get() = this == COMPLETED || this == FAILED || this == CANCELLED

    val canPause: Boolean
        get() = this == QUEUED || this == RUNNING

    val canResume: Boolean
        get() = this == PAUSED

    val canRetry: Boolean
        get() = this == FAILED

    companion object {
        fun fromStorageValue(value: String?): DownloadStatus =
            entries.firstOrNull { it.name == value } ?: FAILED
    }
}
