package id.prasetyoaldo.dolo.data.media

import id.prasetyoaldo.dolo.domain.model.MediaExtractionConfidence
import id.prasetyoaldo.dolo.domain.model.MediaExtractionSource
import id.prasetyoaldo.dolo.domain.model.MediaType
import id.prasetyoaldo.dolo.domain.model.UrlPlatform
import okhttp3.HttpUrl
import org.json.JSONArray
import org.json.JSONObject
import org.jsoup.nodes.Document

class XMediaExtractor(
    private val embedded: EmbeddedJsonMediaParser,
) : PlatformMediaExtractor {
    override val platform: UrlPlatform = UrlPlatform.X

    override fun extract(document: Document, baseUrl: HttpUrl): List<RawMediaCandidate> {
        val output = mutableListOf<RawMediaCandidate>()
        for (root in embedded.parseJsonScripts(document)) {
            embedded.walk(root) { value ->
                addXObject(value, output)
            }
        }
        return output
    }

    private fun addXObject(
        value: JSONObject,
        output: MutableList<RawMediaCandidate>,
    ) {
        val title = embedded.firstNonBlank(
            embedded.string(value.opt("full_text")),
            embedded.string(value.opt("text")),
        )
        val videoInfo = value.optJSONObject("video_info")
        val mediaUrl = embedded.firstNonBlank(
            embedded.string(value.opt("media_url_https")),
            embedded.string(value.opt("media_url")),
        )

        if (videoInfo != null) {
            val duration = embedded.long(videoInfo.opt("duration_millis"))?.div(1_000)
            val variants = videoInfo.optJSONArray("variants")
            if (variants != null) {
                addVariants(variants, title, duration, output)
            }
            if (mediaUrl != null) {
                output += RawMediaCandidate(
                    url = mediaUrl,
                    mediaTypeHint = MediaType.IMAGE,
                    source = MediaExtractionSource.EMBEDDED_JSON,
                    title = title,
                    isPreview = true,
                    confidence = MediaExtractionConfidence.MEDIUM,
                )
            }
            return
        }

        if (mediaUrl != null && value.optString("type").equals("photo", ignoreCase = true)) {
            val originalInfo = value.optJSONObject("original_info")
            output += RawMediaCandidate(
                url = mediaUrl,
                mediaTypeHint = MediaType.IMAGE,
                source = MediaExtractionSource.EMBEDDED_JSON,
                title = title,
                width = embedded.int(originalInfo?.opt("width")),
                height = embedded.int(originalInfo?.opt("height")),
                confidence = MediaExtractionConfidence.MEDIUM,
            )
        }
    }

    private fun addVariants(
        variants: JSONArray,
        title: String?,
        duration: Long?,
        output: MutableList<RawMediaCandidate>,
    ) {
        for (index in 0 until variants.length()) {
            val variant = variants.optJSONObject(index) ?: continue
            val url = embedded.string(variant.opt("url")) ?: continue
            val mime = embedded.string(variant.opt("content_type"))
            val mediaType = when {
                mime?.startsWith("video/", ignoreCase = true) == true -> MediaType.VIDEO
                mime?.startsWith("audio/", ignoreCase = true) == true -> MediaType.AUDIO
                embedded.isManifestMime(mime) -> MediaType.VIDEO
                else -> MediaType.VIDEO
            }
            output += RawMediaCandidate(
                url = url,
                mediaTypeHint = mediaType,
                formatHint = mime,
                mimeType = mime,
                source = MediaExtractionSource.EMBEDDED_JSON,
                title = title,
                durationSeconds = duration,
                bitrateKbps = embedded.int(variant.opt("bitrate"))?.let { it / 1_000 },
                isManifest = embedded.isManifestMime(mime),
                confidence = MediaExtractionConfidence.HIGH,
            )
        }
    }
}
