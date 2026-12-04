package id.prasetyoaldo.dolo.data.download

import id.prasetyoaldo.dolo.domain.model.MediaFormat
import java.net.URLDecoder
import java.util.Locale

object DownloadFileNameSanitizer {
    private const val MAX_BASE_LENGTH = 80
    private val illegalCharacters = Regex("""[\\/:*?"<>|\u0000-\u001F\u007F]""")
    private val repeatedWhitespace = Regex("""\s+""")
    private val reservedNames = setOf(
        "CON", "PRN", "AUX", "NUL",
        "COM1", "COM2", "COM3", "COM4", "COM5", "COM6", "COM7", "COM8", "COM9",
        "LPT1", "LPT2", "LPT3", "LPT4", "LPT5", "LPT6", "LPT7", "LPT8", "LPT9",
    )

    fun sanitize(
        rawName: String?,
        fallbackBase: String,
        format: MediaFormat,
    ): String {
        val extension = extensionFor(format)
        val cleaned = cleanBase(rawName)
            .ifBlank { cleanBase(fallbackBase) }
            .ifBlank { "dolo-media" }
            .let { removeKnownExtension(it) }
            .take(MAX_BASE_LENGTH)
            .trim()
            .trimEnd('.')
            .ifBlank { "dolo-media" }
        val reservedStem = cleaned.substringBefore('.').uppercase(Locale.ROOT)
        val safeBase = if (reservedStem in reservedNames) {
            "dolo-$cleaned"
        } else {
            cleaned
        }
        return "$safeBase.$extension"
    }

    fun parseContentDisposition(value: String?): String? {
        val header = value?.trim().orEmpty()
        if (header.isEmpty()) return null

        val extended = Regex("""(?i)filename\*\s*=\s*([^;]+)""")
            .find(header)
            ?.groupValues
            ?.getOrNull(1)
            ?.trim()
        if (extended != null) {
            decodeExtendedValue(extended)?.let { return it }
        }

        val regular = Regex("""(?i)filename\s*=\s*("([^"]*)"|[^;]+)""")
            .find(header)
            ?.groupValues
            ?.let { it.getOrNull(2)?.takeIf(String::isNotEmpty) ?: it.getOrNull(1) }
            ?.trim()
            ?.removeSurrounding("\"")
        return regular?.takeIf { it.isNotBlank() }
    }

    fun extensionFor(format: MediaFormat): String = when (format) {
        MediaFormat.MP4 -> "mp4"
        MediaFormat.WEBM -> "webm"
        MediaFormat.MOV -> "mov"
        MediaFormat.M4V -> "m4v"
        MediaFormat.HLS -> "m3u8"
        MediaFormat.DASH -> "mpd"
        MediaFormat.MP3 -> "mp3"
        MediaFormat.M4A -> "m4a"
        MediaFormat.AAC -> "aac"
        MediaFormat.OGG -> "ogg"
        MediaFormat.OPUS -> "opus"
        MediaFormat.WAV -> "wav"
        MediaFormat.FLAC -> "flac"
        MediaFormat.JPEG -> "jpg"
        MediaFormat.PNG -> "png"
        MediaFormat.WEBP -> "webp"
        MediaFormat.GIF -> "gif"
        MediaFormat.AVIF -> "avif"
        MediaFormat.HEIC -> "heic"
        MediaFormat.UNKNOWN -> "bin"
    }

    private fun cleanBase(value: String?): String {
        val withoutPath = value
            ?.substringAfterLast('/')
            ?.substringAfterLast('\\')
            .orEmpty()
        return withoutPath
            .replace(illegalCharacters, " ")
            .replace(repeatedWhitespace, " ")
            .trim()
            .trimStart('.')
            .trim()
    }

    private fun removeKnownExtension(value: String): String {
        val dot = value.lastIndexOf('.')
        if (dot <= 0 || dot == value.lastIndex) return value
        val suffix = value.substring(dot + 1).lowercase(Locale.ROOT)
        val known = MediaFormat.entries.any { it.storageValue == suffix }
        return if (known) value.substring(0, dot).trim() else value
    }

    private fun decodeExtendedValue(value: String): String? {
        val parts = value.split('\'', limit = 3)
        if (parts.size != 3) return null
        val charset = parts[0].ifBlank { "UTF-8" }
        val encoded = parts[2]
        return runCatching { URLDecoder.decode(encoded, charset) }.getOrNull()
    }
}
