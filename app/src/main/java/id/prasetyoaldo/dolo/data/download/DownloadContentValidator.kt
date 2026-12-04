package id.prasetyoaldo.dolo.data.download

import id.prasetyoaldo.dolo.domain.model.MediaType
import java.util.Locale

enum class DownloadContentValidation {
    ACCEPTED,
    ENCODING_REJECTED,
    TYPE_REJECTED,
}

class DownloadContentValidator {
    fun validate(
        contentType: String?,
        contentEncoding: String?,
        mediaType: MediaType,
    ): DownloadContentValidation {
        val encoding = contentEncoding
            ?.substringBefore(',')
            ?.trim()
            ?.lowercase(Locale.ROOT)
        if (!encoding.isNullOrEmpty() && encoding != "identity") {
            return DownloadContentValidation.ENCODING_REJECTED
        }

        val normalized = contentType
            ?.substringBefore(';')
            ?.trim()
            ?.lowercase(Locale.ROOT)
            ?.takeIf { it.isNotEmpty() }
            ?: return DownloadContentValidation.ACCEPTED

        if (normalized in REJECTED_TYPES ||
            normalized.startsWith("text/") ||
            normalized.endsWith("+json") ||
            normalized.endsWith("+xml")
        ) {
            return DownloadContentValidation.TYPE_REJECTED
        }

        val category = normalized.substringBefore('/')
        if (category == "image" && mediaType != MediaType.IMAGE) {
            return DownloadContentValidation.TYPE_REJECTED
        }
        if (category == "video" && mediaType != MediaType.VIDEO) {
            return DownloadContentValidation.TYPE_REJECTED
        }
        if (category == "audio" && mediaType != MediaType.AUDIO) {
            return DownloadContentValidation.TYPE_REJECTED
        }
        return DownloadContentValidation.ACCEPTED
    }

    private companion object {
        val REJECTED_TYPES = setOf(
            "application/json",
            "application/xml",
            "application/xhtml+xml",
            "application/javascript",
            "application/x-javascript",
            "application/vnd.apple.mpegurl",
            "application/x-mpegurl",
            "application/dash+xml",
        )
    }
}
