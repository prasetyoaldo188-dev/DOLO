package id.prasetyoaldo.dolo.data.media

import java.util.Locale
import org.jsoup.nodes.Document

data class DrmDetection(
    val detected: Boolean,
    val indicators: Set<String> = emptySet(),
)

class DrmDetector {
    fun detect(document: Document): DrmDetection {
        val indicators = linkedSetOf<String>()
        var remaining = MAX_SCAN_CHARACTERS

        fun scan(value: String?) {
            if (value.isNullOrBlank() || remaining <= 0) return
            val text = value.lowercase(Locale.ROOT)
            remaining -= text.length
            if (WIDEVINE.containsMatchIn(text)) indicators += "widevine"
            if (FAIRPLAY.containsMatchIn(text)) indicators += "fairplay"
            if (PLAYREADY.containsMatchIn(text)) indicators += "playready"
            if (PSSH.containsMatchIn(text)) indicators += "pssh"
            if (CONTENT_PROTECTION.containsMatchIn(text)) indicators += "contentprotection"
            if (LICENSE_URL.containsMatchIn(text)) indicators += "license"
            if (ENCRYPTED.containsMatchIn(text)) indicators += "encrypted"
            if (DRM.containsMatchIn(text)) indicators += "drm"
        }

        document.select("meta").take(MAX_ELEMENTS).forEach { element ->
            scan(element.attr("name"))
            scan(element.attr("property"))
            scan(element.attr("content"))
        }
        document.select("link").take(MAX_ELEMENTS).forEach { element ->
            scan(element.attr("rel"))
            scan(element.attr("href"))
        }
        document.select("script").take(MAX_ELEMENTS).forEach { element ->
            scan(element.data())
        }
        document.select("video, audio, source").take(MAX_ELEMENTS).forEach { element ->
            scan(element.attr("src"))
            scan(element.attr("type"))
            scan(element.attr("data-drm"))
            scan(element.attr("data-protected"))
            scan(element.attr("data-encrypted"))
        }

        return DrmDetection(detected = indicators.isNotEmpty(), indicators = indicators)
    }

    private companion object {
        const val MAX_ELEMENTS = 40
        const val MAX_SCAN_CHARACTERS = 96_000
        val WIDEVINE = Regex("""\bwidevine\b""")
        val FAIRPLAY = Regex("""\bfairplay\b""")
        val PLAYREADY = Regex("""\bplayready\b""")
        val PSSH = Regex("""\bpssh\b""")
        val CONTENT_PROTECTION = Regex("""contentprotection|content_protection""")
        val LICENSE_URL = Regex("""licenseurl|license_url|licenseserver|license_server""")
        val ENCRYPTED = Regex("""\bencrypted\b""")
        val DRM = Regex("""\bdrm\b""")
    }
}
