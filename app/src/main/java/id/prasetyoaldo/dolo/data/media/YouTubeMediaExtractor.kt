package id.prasetyoaldo.dolo.data.media

import id.prasetyoaldo.dolo.domain.model.MediaExtractionConfidence
import id.prasetyoaldo.dolo.domain.model.MediaExtractionSource
import id.prasetyoaldo.dolo.domain.model.MediaType
import id.prasetyoaldo.dolo.domain.model.UrlPlatform
import java.util.Locale
import okhttp3.HttpUrl
import org.json.JSONArray
import org.json.JSONObject
import org.jsoup.nodes.Document

class YouTubeMediaExtractor(
    private val embedded: EmbeddedJsonMediaParser,
) : PlatformMediaExtractor {
    override val platform: UrlPlatform = UrlPlatform.YOUTUBE

    override fun extract(document: Document, baseUrl: HttpUrl): List<RawMediaCandidate> {
        val output = mutableListOf<RawMediaCandidate>()
        val roots = mutableListOf<Any>()
        roots.addAll(embedded.parseJsonScripts(document))
        for (text in embedded.scriptTexts(document)) {
            embedded.extractObjectAfter(text, "\"ytInitialPlayerResponse\"")?.let(roots::add)
            embedded.extractObjectAfter(text, "ytInitialPlayerResponse")?.let(roots::add)
        }

        val player = roots.asSequence()
            .mapNotNull { embedded.findObjectWithKey(it, "streamingData") }
            .firstOrNull()
        val streamingData = player?.optJSONObject("streamingData")
        val videoDetails = player?.optJSONObject("videoDetails")
        val title = embedded.string(videoDetails?.opt("title"))
        val duration = embedded.long(videoDetails?.opt("lengthSeconds"))

        addFormats(streamingData?.optJSONArray("formats"), title, duration, output)
        addFormats(streamingData?.optJSONArray("adaptiveFormats"), title, duration, output)

        addManifest(
            url = embedded.string(streamingData?.opt("hlsManifestUrl")),
            title = title,
            output = output,
        )
        addManifest(
            url = embedded.string(streamingData?.opt("dashManifestUrl")),
            title = title,
            output = output,
        )

        val thumbnails = videoDetails
            ?.optJSONObject("thumbnail")
            ?.optJSONArray("thumbnails")
        if (thumbnails != null) {
            for (index in 0 until thumbnails.length()) {
                val thumbnail = thumbnails.optJSONObject(index) ?: continue
                val url = embedded.string(thumbnail.opt("url")) ?: continue
                output += RawMediaCandidate(
                    url = url,
                    mediaTypeHint = MediaType.IMAGE,
                    source = MediaExtractionSource.PLATFORM_METADATA,
                    title = title,
                    width = embedded.int(thumbnail.opt("width")),
                    height = embedded.int(thumbnail.opt("height")),
                    isPreview = true,
                    confidence = MediaExtractionConfidence.MEDIUM,
                )
            }
        }

        return output
    }

    private fun addFormats(
        formats: JSONArray?,
        title: String?,
        duration: Long?,
        output: MutableList<RawMediaCandidate>,
    ) {
        if (formats == null) return
        for (index in 0 until formats.length()) {
            val format = formats.optJSONObject(index) ?: continue
            val url = embedded.string(format.opt("url")) ?: continue
            val mime = embedded.string(format.opt("mimeType"))
            val width = embedded.int(format.opt("width"))
            val height = embedded.int(format.opt("height"))
            val audioQuality = embedded.string(format.opt("audioQuality"))
            val mediaType = mediaTypeFor(mime, width, height, audioQuality)
            if (mediaType == MediaType.UNKNOWN) continue
            output += RawMediaCandidate(
                url = url,
                mediaTypeHint = mediaType,
                formatHint = mime,
                mimeType = mime,
                source = MediaExtractionSource.PLATFORM_METADATA,
                title = title,
                width = width,
                height = height,
                durationSeconds = duration,
                bitrateKbps = embedded.int(format.opt("bitrate"))?.let { it / 1_000 },
                fileSizeBytes = embedded.long(format.opt("contentLength")),
                qualityLabel = embedded.firstNonBlank(
                    embedded.string(format.opt("qualityLabel")),
                    embedded.string(format.opt("quality")),
                    audioQuality,
                ),
                isManifest = embedded.isManifestMime(mime),
                confidence = MediaExtractionConfidence.HIGH,
            )
        }
    }

    private fun addManifest(
        url: String?,
        title: String?,
        output: MutableList<RawMediaCandidate>,
    ) {
        if (url == null) return
        output += RawMediaCandidate(
            url = url,
            mediaTypeHint = MediaType.VIDEO,
            formatHint = if (url.contains(".mpd", ignoreCase = true)) "mpd" else "m3u8",
            source = MediaExtractionSource.PLATFORM_METADATA,
            title = title,
            isManifest = true,
            confidence = MediaExtractionConfidence.HIGH,
        )
    }

    private fun mediaTypeFor(
        mime: String?,
        width: Int?,
        height: Int?,
        audioQuality: String?,
    ): MediaType {
        val value = mime?.substringBefore(';')?.trim()?.lowercase(Locale.ROOT).orEmpty()
        return when {
            value.startsWith("video/") -> MediaType.VIDEO
            value.startsWith("audio/") -> MediaType.AUDIO
            width != null || height != null -> MediaType.VIDEO
            audioQuality != null -> MediaType.AUDIO
            else -> MediaType.UNKNOWN
        }
    }
}
