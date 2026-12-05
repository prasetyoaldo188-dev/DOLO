package id.my.mediaro.data.media

import id.my.mediaro.domain.model.MediaExtractionConfidence
import id.my.mediaro.domain.model.MediaExtractionSource
import id.my.mediaro.domain.model.MediaType

data class RawMediaCandidate(
    val url: String?,
    val mediaTypeHint: MediaType? = null,
    val formatHint: String? = null,
    val mimeType: String? = null,
    val source: MediaExtractionSource,
    val title: String? = null,
    val width: Int? = null,
    val height: Int? = null,
    val durationSeconds: Long? = null,
    val bitrateKbps: Int? = null,
    val fileSizeBytes: Long? = null,
    val qualityLabel: String? = null,
    val isPreview: Boolean = false,
    val isManifest: Boolean = false,
    val confidence: MediaExtractionConfidence = MediaExtractionConfidence.MEDIUM,
)

data class ParsedMediaMetadata(
    val candidates: List<RawMediaCandidate> = emptyList(),
    val accessRestricted: Boolean = false,
)
