package id.prasetyoaldo.dolo.data.media

import id.prasetyoaldo.dolo.data.scraper.parser.HtmlMetadataParser
import id.prasetyoaldo.dolo.domain.model.MediaExtractionConfidence
import id.prasetyoaldo.dolo.domain.model.MediaExtractionSource
import id.prasetyoaldo.dolo.domain.model.MediaType
import java.util.Locale
import okhttp3.HttpUrl
import org.json.JSONArray
import org.json.JSONObject
import org.jsoup.nodes.Document
import org.jsoup.nodes.Element

class HtmlMediaMetadataParser(
    private val metadataParser: HtmlMetadataParser,
) {
    fun parse(document: Document, baseUrl: HttpUrl): ParsedMediaMetadata {
        val candidates = mutableListOf<RawMediaCandidate>()

        val add: (RawMediaCandidate) -> Unit = { candidate ->
            if (candidates.size < MAX_RAW_CANDIDATES) {
                candidates += candidate
            }
        }

        addOpenGraph(document, add)
        addTwitterCard(document, add)
        addHtmlMedia(document, add)
        addHtmlImages(document, add)
        addJsonLd(document, add)

        return ParsedMediaMetadata(candidates = candidates)
    }

    private fun addOpenGraph(
        document: Document,
        add: (RawMediaCandidate) -> Unit,
    ) {
        val title = meta(document, "property", "og:title")
        val videoType = meta(document, "property", "og:video:type")
        val videoWidth = intValue(meta(document, "property", "og:video:width"))
        val videoHeight = intValue(meta(document, "property", "og:video:height"))
        val videoDuration = durationValue(meta(document, "property", "og:video:duration"))
        if (!isTextMime(videoType)) {
            listOf(
                meta(document, "property", "og:video"),
                meta(document, "property", "og:video:url"),
                meta(document, "property", "og:video:secure_url"),
            ).filterNotNull().distinct().forEach { url ->
                add(
                    RawMediaCandidate(
                        url = url,
                        mediaTypeHint = MediaType.VIDEO,
                        mimeType = videoType,
                        source = MediaExtractionSource.OPEN_GRAPH,
                        title = title,
                        width = videoWidth,
                        height = videoHeight,
                        durationSeconds = videoDuration,
                        confidence = MediaExtractionConfidence.HIGH,
                    ),
                )
            }
        }

        val audioType = meta(document, "property", "og:audio:type")
        val audioDuration = durationValue(meta(document, "property", "og:audio:duration"))
        if (!isTextMime(audioType)) {
            listOf(
                meta(document, "property", "og:audio"),
                meta(document, "property", "og:audio:url"),
                meta(document, "property", "og:audio:secure_url"),
            ).filterNotNull().distinct().forEach { url ->
                add(
                    RawMediaCandidate(
                        url = url,
                        mediaTypeHint = MediaType.AUDIO,
                        mimeType = audioType,
                        source = MediaExtractionSource.OPEN_GRAPH,
                        title = title,
                        durationSeconds = audioDuration,
                        confidence = MediaExtractionConfidence.HIGH,
                    ),
                )
            }
        }

        val imageType = meta(document, "property", "og:image:type")
        if (!isTextMime(imageType)) {
            listOf(
                meta(document, "property", "og:image"),
                meta(document, "property", "og:image:url"),
                meta(document, "property", "og:image:secure_url"),
            ).filterNotNull().distinct().forEach { url ->
                add(
                    RawMediaCandidate(
                        url = url,
                        mediaTypeHint = MediaType.IMAGE,
                        mimeType = imageType,
                        source = MediaExtractionSource.OPEN_GRAPH,
                        title = meta(document, "property", "og:image:alt") ?: title,
                        width = intValue(meta(document, "property", "og:image:width")),
                        height = intValue(meta(document, "property", "og:image:height")),
                        isPreview = true,
                        confidence = MediaExtractionConfidence.HIGH,
                    ),
                )
            }
        }
    }

    private fun addTwitterCard(
        document: Document,
        add: (RawMediaCandidate) -> Unit,
    ) {
        val title = meta(document, "name", "twitter:title")
        val streamType = meta(document, "name", "twitter:player:stream:content_type")
        if (!isTextMime(streamType)) {
            meta(document, "name", "twitter:player:stream")?.let { url ->
                add(
                    RawMediaCandidate(
                        url = url,
                        mediaTypeHint = MediaType.VIDEO,
                        mimeType = streamType,
                        source = MediaExtractionSource.TWITTER_CARD,
                        title = title,
                        confidence = MediaExtractionConfidence.MEDIUM,
                    ),
                )
            }
        }

        val imageType = meta(document, "name", "twitter:image:type")
        if (!isTextMime(imageType)) {
            listOf(
                meta(document, "name", "twitter:image"),
                meta(document, "name", "twitter:image:src"),
            ).filterNotNull().distinct().forEach { url ->
                add(
                    RawMediaCandidate(
                        url = url,
                        mediaTypeHint = MediaType.IMAGE,
                        mimeType = imageType,
                        source = MediaExtractionSource.TWITTER_CARD,
                        title = meta(document, "name", "twitter:image:alt") ?: title,
                        isPreview = true,
                        confidence = MediaExtractionConfidence.MEDIUM,
                    ),
                )
            }
        }
    }

    private fun addHtmlMedia(
        document: Document,
        add: (RawMediaCandidate) -> Unit,
    ) {
        document.select("video").take(MAX_ELEMENTS).forEach { element ->
            val title = element.attr("title").takeIf { it.isNotBlank() }
            val width = intValue(element.attr("width"))
            val height = intValue(element.attr("height"))
            val duration = durationValue(element.attr("duration"))
            element.attr("src").takeIf { it.isNotBlank() }?.let { url ->
                add(
                    RawMediaCandidate(
                        url = url,
                        mediaTypeHint = MediaType.VIDEO,
                        source = MediaExtractionSource.HTML_VIDEO,
                        title = title,
                        width = width,
                        height = height,
                        durationSeconds = duration,
                        confidence = MediaExtractionConfidence.HIGH,
                    ),
                )
            }
            element.select("source[src]").take(MAX_SOURCES).forEach { source ->
                add(
                    RawMediaCandidate(
                        url = source.attr("src"),
                        mediaTypeHint = MediaType.VIDEO,
                        mimeType = source.attr("type").takeIf { it.isNotBlank() },
                        source = MediaExtractionSource.HTML_VIDEO,
                        title = title,
                        width = width,
                        height = height,
                        durationSeconds = duration,
                        confidence = MediaExtractionConfidence.HIGH,
                    ),
                )
            }
            element.attr("poster").takeIf { it.isNotBlank() }?.let { url ->
                add(
                    RawMediaCandidate(
                        url = url,
                        mediaTypeHint = MediaType.IMAGE,
                        source = MediaExtractionSource.HTML_VIDEO,
                        title = title,
                        isPreview = true,
                        confidence = MediaExtractionConfidence.MEDIUM,
                    ),
                )
            }
        }

        document.select("audio").take(MAX_ELEMENTS).forEach { element ->
            val title = element.attr("title").takeIf { it.isNotBlank() }
            val duration = durationValue(element.attr("duration"))
            element.attr("src").takeIf { it.isNotBlank() }?.let { url ->
                add(
                    RawMediaCandidate(
                        url = url,
                        mediaTypeHint = MediaType.AUDIO,
                        source = MediaExtractionSource.HTML_AUDIO,
                        title = title,
                        durationSeconds = duration,
                        confidence = MediaExtractionConfidence.HIGH,
                    ),
                )
            }
            element.select("source[src]").take(MAX_SOURCES).forEach { source ->
                add(
                    RawMediaCandidate(
                        url = source.attr("src"),
                        mediaTypeHint = MediaType.AUDIO,
                        mimeType = source.attr("type").takeIf { it.isNotBlank() },
                        source = MediaExtractionSource.HTML_AUDIO,
                        title = title,
                        durationSeconds = duration,
                        confidence = MediaExtractionConfidence.HIGH,
                    ),
                )
            }
        }
    }

    private fun addHtmlImages(
        document: Document,
        add: (RawMediaCandidate) -> Unit,
    ) {
        document.select("img[src]").take(MAX_IMAGES).forEach { element ->
            if (!isContentImage(element)) return@forEach
            add(
                RawMediaCandidate(
                    url = element.attr("src"),
                    mediaTypeHint = MediaType.IMAGE,
                    source = MediaExtractionSource.GENERIC_METADATA,
                    title = element.attr("alt").takeIf { it.isNotBlank() },
                    width = intValue(element.attr("width")),
                    height = intValue(element.attr("height")),
                    confidence = MediaExtractionConfidence.LOW,
                ),
            )
        }
    }

    private fun addJsonLd(
        document: Document,
        add: (RawMediaCandidate) -> Unit,
    ) {
        val roots = metadataParser.readJsonLdRoots(document)
        for (root in roots) {
            walkJsonLd(root, depth = 0, add)
        }
    }

    private fun walkJsonLd(
        value: Any?,
        depth: Int,
        add: (RawMediaCandidate) -> Unit,
    ) {
        if (depth > MAX_JSON_LD_DEPTH) return
        when (value) {
            is JSONObject -> {
                val types = typesOf(value.opt("@type"))
                if ("videoobject" in types) addVideoObject(value, add)
                if ("audioobject" in types) addAudioObject(value, add)
                if ("imageobject" in types) addImageObject(value, add)
                if ("mediaobject" in types) addMediaObject(value, add)
                val keys = value.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    if (key == "@context" || key == "author" || key == "publisher") continue
                    walkJsonLd(value.opt(key), depth + 1, add)
                }
            }

            is JSONArray -> {
                for (index in 0 until value.length()) {
                    walkJsonLd(value.opt(index), depth + 1, add)
                }
            }
        }
    }

    private fun addVideoObject(
        value: JSONObject,
        add: (RawMediaCandidate) -> Unit,
    ) {
        val contentUrl = stringValue(value.opt("contentUrl"))
        if (contentUrl != null) {
            add(
                RawMediaCandidate(
                    url = contentUrl,
                    mediaTypeHint = MediaType.VIDEO,
                    formatHint = stringValue(value.opt("encodingFormat")),
                    source = MediaExtractionSource.JSON_LD,
                    title = firstNonBlank(
                        stringValue(value.opt("name")),
                        stringValue(value.opt("headline")),
                    ),
                    width = intValue(value.opt("width")),
                    height = intValue(value.opt("height")),
                    durationSeconds = durationValue(value.opt("duration")),
                    fileSizeBytes = longValue(value.opt("contentSize")),
                    confidence = MediaExtractionConfidence.HIGH,
                ),
            )
        }
        thumbnailUrl(value.opt("thumbnailUrl"))?.let { url ->
            add(
                RawMediaCandidate(
                    url = url,
                    mediaTypeHint = MediaType.IMAGE,
                    source = MediaExtractionSource.JSON_LD,
                    title = stringValue(value.opt("name")),
                    isPreview = true,
                    confidence = MediaExtractionConfidence.MEDIUM,
                ),
            )
        }
    }

    private fun addAudioObject(
        value: JSONObject,
        add: (RawMediaCandidate) -> Unit,
    ) {
        val contentUrl = stringValue(value.opt("contentUrl"))
        if (contentUrl != null) {
            add(
                RawMediaCandidate(
                    url = contentUrl,
                    mediaTypeHint = MediaType.AUDIO,
                    formatHint = stringValue(value.opt("encodingFormat")),
                    source = MediaExtractionSource.JSON_LD,
                    title = stringValue(value.opt("name")),
                    durationSeconds = durationValue(value.opt("duration")),
                    fileSizeBytes = longValue(value.opt("contentSize")),
                    confidence = MediaExtractionConfidence.HIGH,
                ),
            )
        }
    }

    private fun addImageObject(
        value: JSONObject,
        add: (RawMediaCandidate) -> Unit,
    ) {
        val url = firstNonBlank(
            stringValue(value.opt("contentUrl")),
            stringValue(value.opt("url")),
        )
        if (url != null) {
            add(
                RawMediaCandidate(
                    url = url,
                    mediaTypeHint = MediaType.IMAGE,
                    formatHint = stringValue(value.opt("encodingFormat")),
                    source = MediaExtractionSource.JSON_LD,
                    title = firstNonBlank(
                        stringValue(value.opt("caption")),
                        stringValue(value.opt("name")),
                    ),
                    width = intValue(value.opt("width")),
                    height = intValue(value.opt("height")),
                    fileSizeBytes = longValue(value.opt("contentSize")),
                    confidence = MediaExtractionConfidence.HIGH,
                ),
            )
        }
    }

    private fun addMediaObject(
        value: JSONObject,
        add: (RawMediaCandidate) -> Unit,
    ) {
        val contentUrl = stringValue(value.opt("contentUrl"))
        if (contentUrl == null) return
        val format = stringValue(value.opt("encodingFormat"))
        val mediaType = mediaTypeFor(format)
        if (mediaType == MediaType.UNKNOWN) return
        add(
            RawMediaCandidate(
                url = contentUrl,
                mediaTypeHint = mediaType,
                formatHint = format,
                source = MediaExtractionSource.JSON_LD,
                title = stringValue(value.opt("name")),
                width = intValue(value.opt("width")),
                height = intValue(value.opt("height")),
                durationSeconds = durationValue(value.opt("duration")),
                fileSizeBytes = longValue(value.opt("contentSize")),
                confidence = MediaExtractionConfidence.MEDIUM,
            ),
        )
    }

    private fun isContentImage(element: Element): Boolean {
        val tokens = (
            element.className() + " " +
                element.id() + " " +
                element.attr("data-testid")
            ).lowercase(Locale.ROOT)
        if (tokens.split(Regex("\\s+")).any { it in IGNORED_IMAGE_TOKENS }) return false
        if (element.attr("itemprop").equals("image", ignoreCase = true)) return true
        if (tokens.contains("media") ||
            tokens.contains("photo") ||
            tokens.contains("image") ||
            tokens.contains("content")
        ) {
            return true
        }
        val width = intValue(element.attr("width")) ?: 0
        val height = intValue(element.attr("height")) ?: 0
        return width >= MIN_IMAGE_DIMENSION || height >= MIN_IMAGE_DIMENSION
    }

    private fun meta(document: Document, attribute: String, value: String): String? =
        metadataParser.metaContent(document, attribute, value)

    private fun typesOf(value: Any?): Set<String> = when (value) {
        is String -> setOf(value.lowercase(Locale.ROOT))
        is JSONArray -> (0 until value.length())
            .mapNotNull { value.optString(it, null) }
            .map { it.lowercase(Locale.ROOT) }
            .toSet()

        else -> emptySet()
    }

    private fun stringValue(value: Any?): String? = when (value) {
        is String -> value.trim().takeIf { it.isNotEmpty() }
        is Number -> value.toString()
        is JSONArray -> (0 until value.length())
            .mapNotNull { stringValue(value.opt(it)) }
            .firstOrNull()

        is JSONObject -> firstNonBlank(
            stringValue(value.opt("url")),
            stringValue(value.opt("contentUrl")),
        )

        else -> null
    }

    private fun thumbnailUrl(value: Any?): String? = when (value) {
        is String -> value.takeIf { it.isNotBlank() }
        is JSONObject -> stringValue(value.opt("url"))
        is JSONArray -> (0 until value.length())
            .mapNotNull { thumbnailUrl(value.opt(it)) }
            .firstOrNull()

        else -> null
    }

    private fun intValue(value: Any?): Int? = when (value) {
        is Number -> value.toInt().takeIf { it > 0 }
        is String -> value.trim().toIntOrNull()?.takeIf { it > 0 }
        else -> null
    }

    private fun longValue(value: Any?): Long? = when (value) {
        is Number -> value.toLong().takeIf { it > 0 }
        is String -> value.trim().toLongOrNull()?.takeIf { it > 0 }
        else -> null
    }

    private fun durationValue(value: Any?): Long? = when (value) {
        is Number -> value.toLong().takeIf { it > 0 }
        is String -> parseDuration(value)
        else -> null
    }

    private fun parseDuration(value: String): Long? {
        val text = value.trim()
        if (text.isEmpty()) return null
        text.toLongOrNull()?.let { return it.takeIf { seconds -> seconds > 0 } }
        val match = ISO_DURATION.matchEntire(text.uppercase(Locale.ROOT)) ?: return null
        val days = match.groupValues[1].toLongOrNull() ?: 0
        val hours = match.groupValues[2].toLongOrNull() ?: 0
        val minutes = match.groupValues[3].toLongOrNull() ?: 0
        val seconds = match.groupValues[4].toDoubleOrNull()?.toLong() ?: 0
        return (days * 86_400 + hours * 3_600 + minutes * 60 + seconds).takeIf { it > 0 }
    }

    private fun mediaTypeFor(format: String?): MediaType {
        val value = format?.lowercase(Locale.ROOT).orEmpty()
        return when {
            value.startsWith("video/") -> MediaType.VIDEO
            value.startsWith("audio/") -> MediaType.AUDIO
            value.startsWith("image/") -> MediaType.IMAGE
            else -> MediaType.UNKNOWN
        }
    }

    private fun isTextMime(value: String?): Boolean =
        value?.trim()?.lowercase(Locale.ROOT)?.startsWith("text/") == true

    private fun firstNonBlank(vararg values: String?): String? =
        values.firstOrNull { !it.isNullOrBlank() }?.trim()

    private companion object {
        const val MAX_RAW_CANDIDATES = 120
        const val MAX_ELEMENTS = 30
        const val MAX_SOURCES = 8
        const val MAX_IMAGES = 30
        const val MAX_JSON_LD_DEPTH = 6
        const val MIN_IMAGE_DIMENSION = 200
        val ISO_DURATION = Regex("""^P(?:(\d+)D)?T?(?:(\d+)H)?(?:(\d+)M)?(?:([\d.]+)S)?$""")
        val IGNORED_IMAGE_TOKENS = setOf(
            "avatar",
            "emoji",
            "icon",
            "logo",
            "profile",
            "sprite",
            "thumbnail",
        )
    }
}
