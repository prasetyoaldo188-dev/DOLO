package id.prasetyoaldo.dolo.data.download

import id.prasetyoaldo.dolo.domain.model.MediaFormat
import id.prasetyoaldo.dolo.domain.model.MediaType
import java.nio.charset.StandardCharsets

enum class MediaSignatureResult {
    VALID,
    EMPTY,
    TEXT_RESPONSE,
    MISMATCH,
}

class MediaSignatureValidator {
    fun validate(
        prefix: ByteArray,
        format: MediaFormat,
        mediaType: MediaType,
    ): MediaSignatureResult {
        if (prefix.isEmpty()) return MediaSignatureResult.EMPTY
        if (format != MediaFormat.UNKNOWN && format.mediaType != mediaType) {
            return MediaSignatureResult.MISMATCH
        }
        if (looksLikeText(prefix)) return MediaSignatureResult.TEXT_RESPONSE

        val valid = when (format) {
            MediaFormat.MP4,
            MediaFormat.MOV,
            MediaFormat.M4V,
            MediaFormat.M4A -> isIsoBaseMedia(prefix)

            MediaFormat.AVIF -> isIsoBaseMedia(prefix) && hasIsoBrand(prefix, AVIF_BRANDS)
            MediaFormat.HEIC -> isIsoBaseMedia(prefix) && hasIsoBrand(prefix, HEIC_BRANDS)
            MediaFormat.WEBM -> startsWith(prefix, 0x1A, 0x45, 0xDF, 0xA3)
            MediaFormat.MP3 -> startsWithAscii(prefix, "ID3") || isMp3Frame(prefix)
            MediaFormat.AAC -> isAdtsFrame(prefix)
            MediaFormat.OGG,
            MediaFormat.OPUS -> startsWithAscii(prefix, "OggS")

            MediaFormat.WAV -> startsWithAscii(prefix, "RIFF") &&
                asciiAt(prefix, 8, "WAVE")

            MediaFormat.FLAC -> startsWithAscii(prefix, "fLaC")
            MediaFormat.JPEG -> startsWith(prefix, 0xFF, 0xD8, 0xFF)
            MediaFormat.PNG -> startsWith(
                prefix,
                0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A,
            )

            MediaFormat.WEBP -> startsWithAscii(prefix, "RIFF") &&
                asciiAt(prefix, 8, "WEBP")

            MediaFormat.GIF -> startsWithAscii(prefix, "GIF87a") ||
                startsWithAscii(prefix, "GIF89a")

            MediaFormat.HLS,
            MediaFormat.DASH,
            MediaFormat.UNKNOWN -> false
        }

        if (valid) return MediaSignatureResult.VALID
        return MediaSignatureResult.MISMATCH
    }

    private fun looksLikeText(prefix: ByteArray): Boolean {
        val text = prefix
            .take(32)
            .map { (it.toInt() and 0xFF).toChar() }
            .joinToString("")
            .trimStart()
        return text.startsWith("<") ||
            text.startsWith("{") ||
            text.startsWith("[") ||
            text.startsWith("<!DOCTYPE", ignoreCase = true)
    }

    private fun isIsoBaseMedia(prefix: ByteArray): Boolean = asciiAt(prefix, 4, "ftyp")

    private fun hasIsoBrand(prefix: ByteArray, brands: Set<String>): Boolean {
        if (prefix.size < 12) return false
        val majorBrand = String(prefix, 8, 4, StandardCharsets.ISO_8859_1)
        if (majorBrand in brands) return true
        var index = 16
        while (index + 4 <= prefix.size) {
            val brand = String(prefix, index, 4, StandardCharsets.ISO_8859_1)
            if (brand in brands) return true
            index += 4
        }
        return false
    }

    private fun isMp3Frame(prefix: ByteArray): Boolean {
        if (prefix.size < 2) return false
        val first = prefix[0].toInt() and 0xFF
        val second = prefix[1].toInt() and 0xFF
        return first == 0xFF && (second and 0xE0) == 0xE0
    }

    private fun isAdtsFrame(prefix: ByteArray): Boolean {
        if (prefix.size < 2) return false
        val first = prefix[0].toInt() and 0xFF
        val second = prefix[1].toInt() and 0xFF
        return first == 0xFF && (second and 0xF6) == 0xF0
    }

    private fun startsWith(prefix: ByteArray, vararg bytes: Int): Boolean {
        if (prefix.size < bytes.size) return false
        return bytes.indices.all { index ->
            (prefix[index].toInt() and 0xFF) == bytes[index]
        }
    }

    private fun startsWithAscii(prefix: ByteArray, value: String): Boolean =
        asciiAt(prefix, 0, value)

    private fun asciiAt(prefix: ByteArray, offset: Int, value: String): Boolean {
        val bytes = value.toByteArray(StandardCharsets.ISO_8859_1)
        if (offset < 0 || prefix.size < offset + bytes.size) return false
        return bytes.indices.all { index -> prefix[offset + index] == bytes[index] }
    }

    private companion object {
        val AVIF_BRANDS = setOf("avif", "avis")
        val HEIC_BRANDS = setOf("heic", "heix", "hevc", "hevx", "mif1", "msf1")
    }
}
