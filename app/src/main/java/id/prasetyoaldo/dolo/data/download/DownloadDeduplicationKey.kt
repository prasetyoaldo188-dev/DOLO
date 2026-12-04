package id.prasetyoaldo.dolo.data.download

import id.prasetyoaldo.dolo.domain.model.DownloadRequest
import id.prasetyoaldo.dolo.domain.model.MediaFormat
import id.prasetyoaldo.dolo.domain.model.MediaType
import java.nio.charset.StandardCharsets
import java.security.MessageDigest
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

object DownloadDeduplicationKey {
    fun fromRequest(request: DownloadRequest): String = from(
        sourceUrl = request.sourceUrl,
        format = request.format,
        mediaType = request.mediaType,
    )

    fun from(
        sourceUrl: String,
        format: MediaFormat,
        mediaType: MediaType,
    ): String {
        val canonical = sourceUrl
            .trim()
            .toHttpUrlOrNull()
            ?.newBuilder()
            ?.fragment(null)
            ?.build()
            ?.toString()
            ?: sourceUrl.trim()
        return sha256("${format.name}|${mediaType.name}|$canonical")
    }

    private fun sha256(value: String): String =
        MessageDigest.getInstance("SHA-256")
            .digest(value.toByteArray(StandardCharsets.UTF_8))
            .joinToString(separator = "") { byte -> "%02x".format(byte.toInt() and 0xFF) }
}
