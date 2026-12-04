package id.prasetyoaldo.dolo.domain.model

enum class DownloadStatus {
    QUEUED,
    VALIDATING,
    WAITING_FOR_NETWORK,
    DOWNLOADING,
    PAUSED,
    RETRY_WAIT,
    COMPLETED,
    FAILED,
    CANCELLED,
    NEEDS_USER_ACTION,
    INSUFFICIENT_STORAGE,
    ;

    val isActive: Boolean
        get() = this == QUEUED ||
            this == VALIDATING ||
            this == WAITING_FOR_NETWORK ||
            this == DOWNLOADING ||
            this == RETRY_WAIT

    val isTerminal: Boolean
        get() = this == COMPLETED ||
            this == FAILED ||
            this == CANCELLED ||
            this == NEEDS_USER_ACTION ||
            this == INSUFFICIENT_STORAGE

    val canPause: Boolean
        get() = isActive

    val canResume: Boolean
        get() = this == PAUSED

    val canRetry: Boolean
        get() = this == FAILED ||
            this == NEEDS_USER_ACTION ||
            this == INSUFFICIENT_STORAGE

    val canCancel: Boolean
        get() = this != COMPLETED && this != CANCELLED

    val requiresUserAction: Boolean
        get() = this == NEEDS_USER_ACTION

    companion object {
        fun fromStorageValue(value: String?): DownloadStatus = when (value) {
            "RUNNING" -> DOWNLOADING
            else -> entries.firstOrNull { it.name == value } ?: FAILED
        }
    }
}

class IllegalDownloadTransitionException(
    val from: DownloadStatus,
    val to: DownloadStatus,
) : IllegalStateException("Transisi unduhan tidak sah: $from -> $to")

object DownloadStateMachine {
    private val transitions: Map<DownloadStatus, Set<DownloadStatus>> = mapOf(
        DownloadStatus.QUEUED to setOf(
            DownloadStatus.VALIDATING,
            DownloadStatus.WAITING_FOR_NETWORK,
            DownloadStatus.DOWNLOADING,
            DownloadStatus.PAUSED,
            DownloadStatus.RETRY_WAIT,
            DownloadStatus.FAILED,
            DownloadStatus.CANCELLED,
            DownloadStatus.NEEDS_USER_ACTION,
            DownloadStatus.INSUFFICIENT_STORAGE,
        ),
        DownloadStatus.VALIDATING to setOf(
            DownloadStatus.QUEUED,
            DownloadStatus.WAITING_FOR_NETWORK,
            DownloadStatus.DOWNLOADING,
            DownloadStatus.PAUSED,
            DownloadStatus.RETRY_WAIT,
            DownloadStatus.FAILED,
            DownloadStatus.CANCELLED,
            DownloadStatus.NEEDS_USER_ACTION,
            DownloadStatus.INSUFFICIENT_STORAGE,
        ),
        DownloadStatus.WAITING_FOR_NETWORK to setOf(
            DownloadStatus.QUEUED,
            DownloadStatus.VALIDATING,
            DownloadStatus.DOWNLOADING,
            DownloadStatus.PAUSED,
            DownloadStatus.RETRY_WAIT,
            DownloadStatus.FAILED,
            DownloadStatus.CANCELLED,
            DownloadStatus.NEEDS_USER_ACTION,
            DownloadStatus.INSUFFICIENT_STORAGE,
        ),
        DownloadStatus.DOWNLOADING to setOf(
            DownloadStatus.QUEUED,
            DownloadStatus.WAITING_FOR_NETWORK,
            DownloadStatus.PAUSED,
            DownloadStatus.RETRY_WAIT,
            DownloadStatus.COMPLETED,
            DownloadStatus.FAILED,
            DownloadStatus.CANCELLED,
            DownloadStatus.NEEDS_USER_ACTION,
            DownloadStatus.INSUFFICIENT_STORAGE,
        ),
        DownloadStatus.PAUSED to setOf(
            DownloadStatus.QUEUED,
            DownloadStatus.CANCELLED,
            DownloadStatus.FAILED,
        ),
        DownloadStatus.RETRY_WAIT to setOf(
            DownloadStatus.QUEUED,
            DownloadStatus.VALIDATING,
            DownloadStatus.DOWNLOADING,
            DownloadStatus.PAUSED,
            DownloadStatus.FAILED,
            DownloadStatus.CANCELLED,
            DownloadStatus.NEEDS_USER_ACTION,
            DownloadStatus.INSUFFICIENT_STORAGE,
        ),
        DownloadStatus.COMPLETED to emptySet(),
        DownloadStatus.FAILED to setOf(
            DownloadStatus.QUEUED,
            DownloadStatus.CANCELLED,
        ),
        DownloadStatus.CANCELLED to emptySet(),
        DownloadStatus.NEEDS_USER_ACTION to setOf(
            DownloadStatus.QUEUED,
            DownloadStatus.FAILED,
            DownloadStatus.CANCELLED,
        ),
        DownloadStatus.INSUFFICIENT_STORAGE to setOf(
            DownloadStatus.QUEUED,
            DownloadStatus.FAILED,
            DownloadStatus.CANCELLED,
        ),
    )

    fun canTransition(from: DownloadStatus, to: DownloadStatus): Boolean =
        from == to || transitions[from]?.contains(to) == true

    fun requireTransition(from: DownloadStatus, to: DownloadStatus): DownloadStatus {
        if (!canTransition(from, to)) throw IllegalDownloadTransitionException(from, to)
        return to
    }
}
