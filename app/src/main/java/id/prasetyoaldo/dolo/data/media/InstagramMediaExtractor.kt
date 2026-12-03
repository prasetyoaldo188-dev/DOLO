package id.prasetyoaldo.dolo.data.media

import id.prasetyoaldo.dolo.domain.model.MediaExtractionConfidence
import id.prasetyoaldo.dolo.domain.model.MediaExtractionSource
import id.prasetyoaldo.dolo.domain.model.MediaType
import id.prasetyoaldo.dolo.domain.model.UrlPlatform
import okhttp3.HttpUrl
import org.json.JSONArray
import org.json.JSONObject
import org.jsoup.nodes.Document

class InstagramMediaExtractor(
    private val embedded: EmbeddedJsonMediaParser,
) : PlatformMediaExtractor {
    override val platform: UrlPlatform = UrlPlatform.INSTAGRAM

    override fun extract(document: Document, baseUrl: HttpUrl): List<RawMediaCandidate> {
        val output = mutableListOf<RawMediaCandidate>()
        for (root in embedded.parseJsonScripts(document)) {
            embedded.walk(root) { value ->
                addInstagramObject(value, output)
            }
        }
        return output
    }

    private fun addInstagramObject(
        value: JSONObject,
        output: MutableList<RawMediaCandidate>,
    ) {
        val isVideo = value.optBoolean("is_video", false)
        val title = caption(value)
        val dimensions = value.optJSONObject("dimensions")
        val width = embedded.int(dimensions?.opt("width")) ?: embedded.int(value.opt("width"))
        val height = embedded.int(dimensions?.opt("height")) ?: embedded.int(value.opt("height"))
        val duration = embedded.long(value.opt("video_duration"))

        embedded.string(value.opt("video_url"))?.let { url ->
            output += RawMediaCandidate(
                url = url,
                mediaTypeHint = MediaType.VIDEO,
                source = MediaExtractionSource.EMBEDDED_JSON,
                title = title,
                width = width,
                height = height,
                durationSeconds = duration,
                confidence = MediaExtractionConfidence.MEDIUM,
            )
        }

        val videoVersions = value.optJSONArray("video_versions")
        if (videoVersions != null) {
            addVersions(videoVersions, title, width, height, duration, output)
        }

        embedded.string(value.opt("display_url"))?.let { url ->
            output += RawMediaCandidate(
                url = url,
                mediaTypeHint = MediaType.IMAGE,
                source = MediaExtractionSource.EMBEDDED_JSON,
                title = title,
                width = width,
                height = height,
                isPreview = isVideo,
                confidence = MediaExtractionConfidence.MEDIUM,
            )
        }

        val imageCandidates = value
            .optJSONObject("image_versions2")
            ?.optJSONArray("candidates")
        if (imageCandidates != null) {
            for (index in 0 until imageCandidates.length()) {
                val image = imageCandidates.optJSONObject(index) ?: continue
                val url = embedded.string(image.opt("url")) ?: continue
                output += RawMediaCandidate(
                    url = url,
                    mediaTypeHint = MediaType.IMAGE,
                    source = MediaExtractionSource.EMBEDDED_JSON,
                    title = title,
                    width = embedded.int(image.opt("width")) ?: width,
                    height = embedded.int(image.opt("height")) ?: height,
                    isPreview = isVideo,
                    confidence = MediaExtractionConfidence.MEDIUM,
                )
            }
        }
    }

    private fun addVersions(
        versions: JSONArray,
        title: String?,
        width: Int?,
        height: Int?,
        duration: Long?,
        output: MutableList<RawMediaCandidate>,
    ) {
        for (index in 0 until versions.length()) {
            val version = versions.optJSONObject(index) ?: continue
            val url = embedded.string(version.opt("url")) ?: continue
            output += RawMediaCandidate(
                url = url,
                mediaTypeHint = MediaType.VIDEO,
                formatHint = embedded.string(version.opt("type")),
                source = MediaExtractionSource.EMBEDDED_JSON,
                title = title,
                width = embedded.int(version.opt("width")) ?: width,
                height = embedded.int(version.opt("height")) ?: height,
                durationSeconds = duration,
                confidence = MediaExtractionConfidence.MEDIUM,
            )
        }
    }

    private fun caption(value: JSONObject): String? {
        val edge = value
            .optJSONObject("edge_media_to_caption")
            ?.optJSONArray("edges")
            ?.optJSONObject(0)
            ?.optJSONObject("node")
        return embedded.firstNonBlank(
            embedded.string(edge?.opt("text")),
            embedded.string(value.opt("caption")),
            embedded.string(value.opt("title")),
        )
    }
}
