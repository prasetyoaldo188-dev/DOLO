package id.prasetyoaldo.dolo.domain.model

enum class MediaType(val storageValue: String) {
    VIDEO("video"),
    AUDIO("audio"),
    IMAGE("image"),
    OTHER("other"),
    ;

    companion object {
        fun fromStorageValue(value: String?): MediaType =
            entries.firstOrNull { it.storageValue == value } ?: OTHER
    }
}
