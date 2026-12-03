package id.prasetyoaldo.dolo.data.media

import id.prasetyoaldo.dolo.domain.model.MediaExtractionConfidence
import id.prasetyoaldo.dolo.domain.model.MediaExtractionSource
import id.prasetyoaldo.dolo.domain.model.MediaType
import id.prasetyoaldo.dolo.domain.model.UrlPlatform
import okhttp3.HttpUrl
import org.json.JSONArray
import org.json.JSONObject
import org.jsoup.nodes.Document

class RedditMediaExtractor(
    private val embedded: EmbeddedJsonMediaParser,
) : PlatformMediaExtractor {
    override val platform: UrlPlatform = UrlPlatform.REDDIT

    override fun extract(document: Document, baseUrl: HttpUrl): List<RawMediaCandidate> {
        val output = mutableListOf<RawMediaCandidate>()
        for (element in document.select("[packaged-media-json]")) {
            val raw = element.attr("packaged-media-json").takeIf { it.isNotBlank() } ?: continue
            embedded.parseJsonValue(raw)?.let {
                addPackagedMedia(it, output)
                addRedditVideos(it, output)
            }
        }
        for (root in embedded.parseJsonScripts(document)) {
            addPackagedMedia(root, output)
            addRedditVideos(root, output)
        }
        return output
    }

    private fun addRedditVideos(
        root: Any?,
        output: MutableList<RawMediaCandidate>,
    ) {
        embedded.walk(root) { value ->
            val video = value.optJSONObject("reddit_video") ?: return@walk
            val duration = embedded.long(video.opt("duration"))
            val width = embedded.int(video.opt("width"))
            val height = embedded.int(video.opt("height"))
            addRedditVideo(
                url = embedded.string(video.opt("fallback_url")),
                duration = duration,
                width = width,
                height = height,
                isManifest = false,
                output = output,
            )
            addRedditVideo(
                url = embedded.string(video.opt("hls_url")),
                duration = duration,
                width = width,
                height = height,
                isManifest = true,
                output = output,
            )
            addRedditVideo(
                url = embedded.string(video.opt("dash_url")),
                duration = duration,
                width = width,
                height = height,
                isManifest = true,
                output = output,
            )
        }
    }

    private fun addRedditVideo(
        url: String?,
        duration: Long?,
        width: Int?,
        height: Int?,
        isManifest: Boolean,
        output: MutableList<RawMediaCandidate>,
    ) {
        if (url == null) return
        output += RawMediaCandidate(
            url = url,
            mediaTypeHint = MediaType.VIDEO,
            source = MediaExtractionSource.EMBEDDED_JSON,
            durationSeconds = duration,
            width = width,
            height = height,
            isManifest = isManifest,
            confidence = MediaExtractionConfidence.MEDIUM,
        )
    }

    private fun addPackagedMedia(
        root: Any?,
        output: MutableList<RawMediaCandidate>,
    ) {
        val packaged = embedded.findObjectWithKey(root, "playbackMp4s") ?: return
        val playback = packaged.optJSONObject("playbackMp4s") ?: return
        val duration = embedded.long(playback.opt("duration"))
        val posterUrl = embedded.string(playback.opt("posterUrl"))
        val permutations = playback.optJSONArray("permutations")
        if (permutations != null) {
            addPermutations(permutations, duration, output)
        }
        if (posterUrl != null) {
            output += RawMediaCandidate(
                url = posterUrl,
                mediaTypeHint = MediaType.IMAGE,
                source = MediaExtractionSource.PLATFORM_METADATA,
                durationSeconds = duration,
                isPreview = true,
                confidence = MediaExtractionConfidence.MEDIUM,
            )
        }
    }

    private fun addPermutations(
        permutations: JSONArray,
        duration: Long?,
        output: MutableList<RawMediaCandidate>,
    ) {
        for (index in 0 until permutations.length()) {
            val permutation = permutations.optJSONObject(index) ?: continue
            val source = permutation.optJSONObject("source") ?: continue
            val url = embedded.string(source.opt("url")) ?: continue
            val dimensions = source.optJSONObject("dimensions")
            output += RawMediaCandidate(
                url = url,
                mediaTypeHint = MediaType.VIDEO,
                source = MediaExtractionSource.PLATFORM_METADATA,
                durationSeconds = duration,
                width = embedded.int(dimensions?.opt("width")),
                height = embedded.int(dimensions?.opt("height")),
                confidence = MediaExtractionConfidence.HIGH,
            )
        }
    }
}
