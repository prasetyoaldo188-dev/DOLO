package id.prasetyoaldo.dolo.data.media

import id.prasetyoaldo.dolo.domain.model.MediaAvailabilityStatus
import id.prasetyoaldo.dolo.domain.model.MediaCandidate
import id.prasetyoaldo.dolo.domain.model.MediaExtractionError
import id.prasetyoaldo.dolo.domain.model.MediaExtractionResult
import id.prasetyoaldo.dolo.domain.model.MediaExtractionStatus
import id.prasetyoaldo.dolo.domain.model.UrlPlatform
import okhttp3.HttpUrl
import org.jsoup.nodes.Document

class MediaExtractionEngine(
    private val genericParser: HtmlMediaMetadataParser,
    private val extractorRegistry: PlatformMediaExtractorRegistry,
    private val candidateFactory: MediaCandidateFactory,
    private val deduplicator: MediaCandidateDeduplicator,
    private val drmDetector: DrmDetector,
) {
    fun extract(
        document: Document,
        baseUrl: HttpUrl,
        platform: UrlPlatform?,
        sourceUrl: String,
    ): MediaExtractionResult {
        val drm = drmDetector.detect(document)
        val generic = try {
            genericParser.parse(document, baseUrl)
        } catch (exception: Exception) {
            return MediaExtractionResult.empty(
                status = MediaExtractionStatus.PARSE_ERROR,
                sourceUrl = sourceUrl,
                platform = platform,
                error = MediaExtractionError.PARSE_ERROR,
            )
        }
        var platformParseFailed = false
        val platformCandidates = try {
            extractorRegistry.extractorFor(platform)?.extract(document, baseUrl).orEmpty()
        } catch (exception: Exception) {
            platformParseFailed = true
            emptyList()
        }
        val rawCandidates = generic.candidates + platformCandidates
        if (rawCandidates.isEmpty()) {
            if (platformParseFailed) {
                return MediaExtractionResult.empty(
                    status = MediaExtractionStatus.PARSE_ERROR,
                    sourceUrl = sourceUrl,
                    platform = platform,
                    error = MediaExtractionError.PARSE_ERROR,
                )
            }
            return MediaExtractionResult.empty(
                status = if (generic.accessRestricted) {
                    MediaExtractionStatus.ACCESS_RESTRICTED
                } else {
                    MediaExtractionStatus.NO_MEDIA_FOUND
                },
                sourceUrl = sourceUrl,
                platform = platform,
            )
        }

        var invalidCount = 0
        var unsafeCount = 0
        var unsupportedCount = 0
        val candidates = mutableListOf<MediaCandidate>()
        for (raw in rawCandidates) {
            if (candidates.size >= MAX_CANDIDATES) {
                unsupportedCount++
                continue
            }
            when (
                val creation = candidateFactory.create(
                    raw = raw,
                    baseUrl = baseUrl,
                    platform = platform,
                    drmDetected = drm.detected,
                )
            ) {
                is MediaCandidateCreation.Valid -> candidates += creation.candidate
                is MediaCandidateCreation.Rejected -> when (creation.reason) {
                    MediaCandidateRejection.INVALID_URL -> invalidCount++
                    MediaCandidateRejection.UNSAFE_URL -> unsafeCount++
                    MediaCandidateRejection.UNSUPPORTED_MEDIA -> unsupportedCount++
                }
            }
        }

        val deduplicated = deduplicator.deduplicate(candidates)
        val hasDrmProtectedCandidate = deduplicated.candidates.any {
            it.availabilityStatus == MediaAvailabilityStatus.DRM_PROTECTED
        }
        val status = when {
            deduplicated.candidates.isEmpty() && unsafeCount > 0 -> MediaExtractionStatus.UNSAFE_MEDIA_URL
            deduplicated.candidates.isEmpty() && invalidCount > 0 -> MediaExtractionStatus.INVALID_MEDIA_URL
            deduplicated.candidates.isEmpty() -> MediaExtractionStatus.UNSUPPORTED_MEDIA
            hasDrmProtectedCandidate -> MediaExtractionStatus.DRM_PROTECTED
            deduplicated.candidates.all {
                it.isPreview || it.isManifest ||
                    it.availabilityStatus == MediaAvailabilityStatus.MANIFEST_REFERENCE
            } -> MediaExtractionStatus.PARTIAL_SUCCESS

            else -> MediaExtractionStatus.SUCCESS
        }

        return MediaExtractionResult(
            status = status,
            sourceUrl = sourceUrl,
            platform = platform,
            candidates = deduplicated.candidates,
            duplicateCount = deduplicated.duplicateCount,
            unsupportedCount = invalidCount + unsafeCount + unsupportedCount,
        )
    }

    private companion object {
        const val MAX_CANDIDATES = 50
    }
}
