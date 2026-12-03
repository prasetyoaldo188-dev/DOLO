package id.prasetyoaldo.dolo.data.media

import id.prasetyoaldo.dolo.domain.model.MediaFormat
import id.prasetyoaldo.dolo.domain.model.MediaType
import java.util.Locale

data class DetectedMediaFormat(
    val mediaType: MediaType,
    val format: MediaFormat,
    val mimeType: String?,
    val isManifest: Boolean,
)

class MediaFormatDetector {
    fun detect(
        mimeType: String?,
        url: String?,
        declaredFormat: String? = null,
        mediaTypeHint: MediaType? = null,
    ): DetectedMediaFormat {
        val normalizedMime = mimeType
            ?.substringBefore(';')
            ?.trim()
            ?.lowercase(Locale.ROOT)
            ?.takeIf { it.isNotEmpty() }
        val mimeFormat = formatForToken(normalizedMime)
        val declared = formatForToken(declaredFormat)
        val extensionFormat = formatForToken(extensionOf(url))

        val known = listOfNotNull(mimeFormat, declared, extensionFormat)
            .filter { it != MediaFormat.UNKNOWN }
        val formats = known.map { it }.distinct()
        val types = known.map { it.mediaType }.filter { it != MediaType.UNKNOWN }.distinct()

        val mediaType = when {
            types.size > 1 -> MediaType.UNKNOWN
            types.size == 1 -> types.single()
            mediaTypeHint != null && mediaTypeHint != MediaType.UNKNOWN -> mediaTypeHint
            else -> MediaType.UNKNOWN
        }
        val format = when {
            formats.size > 1 -> MediaFormat.UNKNOWN
            formats.size == 1 -> formats.single()
            else -> MediaFormat.UNKNOWN
        }
        val isManifest = format == MediaFormat.HLS ||
            format == MediaFormat.DASH ||
            (normalizedMime != null && normalizedMime in MANIFEST_MIME_TYPES)

        return DetectedMediaFormat(
            mediaType = mediaType,
            format = format,
            mimeType = normalizedMime,
            isManifest = isManifest,
        )
    }

    private fun extensionOf(url: String?): String? {
        val path = url
            ?.substringBefore('?')
            ?.substringBefore('#')
            ?.substringAfterLast('/')
            ?.trim()
            .orEmpty()
        if (path.isEmpty()) return null
        val dot = path.lastIndexOf('.')
        if (dot < 0 || dot == path.lastIndex) return null
        return path.substring(dot + 1)
    }

    private fun formatForToken(token: String?): MediaFormat {
        val value = token
            ?.trim()
            ?.lowercase(Locale.ROOT)
            ?.substringBefore(';')
            ?.takeIf { it.isNotEmpty() }
            ?: return MediaFormat.UNKNOWN

        return when (value) {
            "video/mp4", "mp4", "mpeg4" -> MediaFormat.MP4
            "video/webm", "webm" -> MediaFormat.WEBM
            "video/quicktime", "mov", "qt" -> MediaFormat.MOV
            "video/x-m4v", "m4v" -> MediaFormat.M4V
            "application/vnd.apple.mpegurl",
            "application/x-mpegurl",
            "audio/mpegurl",
            "audio/x-mpegurl",
            "m3u8",
            "hls" -> MediaFormat.HLS

            "application/dash+xml", "mpd", "dash" -> MediaFormat.DASH
            "audio/mpeg", "audio/mp3", "mp3" -> MediaFormat.MP3
            "audio/mp4", "audio/x-m4a", "audio/m4a", "m4a" -> MediaFormat.M4A
            "audio/aac", "audio/x-aac", "aac" -> MediaFormat.AAC
            "audio/ogg", "application/ogg", "audio/x-ogg", "ogg", "oga" -> MediaFormat.OGG
            "audio/opus", "audio/x-opus", "opus" -> MediaFormat.OPUS
            "audio/wav", "audio/x-wav", "audio/wave", "wav" -> MediaFormat.WAV
            "audio/flac", "audio/x-flac", "flac" -> MediaFormat.FLAC
            "image/jpeg", "image/jpg", "jpg", "jpeg" -> MediaFormat.JPEG
            "image/png", "png" -> MediaFormat.PNG
            "image/webp", "webp" -> MediaFormat.WEBP
            "image/gif", "gif" -> MediaFormat.GIF
            "image/avif", "avif" -> MediaFormat.AVIF
            "image/heic", "image/heif", "heic", "heif" -> MediaFormat.HEIC
            else -> MediaFormat.UNKNOWN
        }
    }

    private companion object {
        val MANIFEST_MIME_TYPES = setOf(
            "application/vnd.apple.mpegurl",
            "application/x-mpegurl",
            "application/dash+xml",
        )
    }
}
