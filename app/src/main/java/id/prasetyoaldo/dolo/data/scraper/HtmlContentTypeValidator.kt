package id.prasetyoaldo.dolo.data.scraper

import java.nio.charset.Charset
import java.util.Locale
import okhttp3.MediaType
import okhttp3.MediaType.Companion.toMediaTypeOrNull

object HtmlContentTypeValidator {
    fun parse(contentType: String?): MediaType? = contentType?.toMediaTypeOrNull()

    fun isSupported(contentType: String?): Boolean = isSupported(parse(contentType))

    fun isSupported(mediaType: MediaType?): Boolean {
        if (mediaType == null) return false
        val type = mediaType.type.lowercase(Locale.ROOT)
        val subtype = mediaType.subtype.lowercase(Locale.ROOT)
        return (type == "text" && subtype == "html") ||
            (type == "application" && subtype == "xhtml+xml")
    }

    fun charset(mediaType: MediaType?): Charset =
        try {
            mediaType?.charset(Charsets.UTF_8) ?: Charsets.UTF_8
        } catch (exception: IllegalArgumentException) {
            Charsets.UTF_8
        }
}
