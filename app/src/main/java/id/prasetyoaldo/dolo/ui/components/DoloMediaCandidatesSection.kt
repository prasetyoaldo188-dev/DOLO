package id.prasetyoaldo.dolo.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.TextButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.prasetyoaldo.dolo.R
import id.prasetyoaldo.dolo.domain.model.DownloadEligibility
import id.prasetyoaldo.dolo.domain.model.MediaAvailabilityStatus
import id.prasetyoaldo.dolo.domain.model.MediaCandidate
import id.prasetyoaldo.dolo.domain.model.MediaExtractionResult
import id.prasetyoaldo.dolo.domain.model.MediaExtractionSource
import id.prasetyoaldo.dolo.domain.model.MediaExtractionStatus
import id.prasetyoaldo.dolo.domain.model.MediaFormat
import id.prasetyoaldo.dolo.domain.model.MediaType
import java.util.Locale
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

@Composable
fun DoloMediaCandidatesSection(
    result: MediaExtractionResult,
    modifier: Modifier = Modifier,
    onDownload: (MediaCandidate) -> Unit = {},
) {
    val copy = mediaStatusCopy(result.status)
    Column(modifier = modifier.fillMaxWidth()) {
        Text(
            text = stringResource(copy.titleRes),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.SemiBold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Spacer(modifier = Modifier.size(4.dp))
        Text(
            text = stringResource(copy.bodyRes),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )

        if (result.candidates.isNotEmpty()) {
            Spacer(modifier = Modifier.size(8.dp))
            Text(
                text = stringResource(R.string.media_section_unverified),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(modifier = Modifier.size(4.dp))
            MediaGroups(result.candidates, onDownload)
        }
    }
}

@Composable
private fun MediaGroups(
    candidates: List<MediaCandidate>,
    onDownload: (MediaCandidate) -> Unit,
) {
    val videos = candidates.filter {
        it.mediaType == MediaType.VIDEO && !it.isManifest && !it.isPreview
    }
    val audios = candidates.filter {
        it.mediaType == MediaType.AUDIO && !it.isManifest && !it.isPreview
    }
    val images = candidates.filter {
        it.mediaType == MediaType.IMAGE && !it.isManifest && !it.isPreview
    }
    val previews = candidates.filter { it.isPreview && !it.isManifest }
    val manifests = candidates.filter { it.isManifest }

    MediaGroup(R.string.media_section_video, videos, onDownload)
    MediaGroup(R.string.media_section_audio, audios, onDownload)
    MediaGroup(R.string.media_section_image, images, onDownload)
    MediaGroup(R.string.media_section_preview, previews, onDownload)
    MediaGroup(R.string.media_section_manifest, manifests, onDownload)
}

@Composable
private fun MediaGroup(
    @StringRes labelRes: Int,
    candidates: List<MediaCandidate>,
    onDownload: (MediaCandidate) -> Unit,
) {
    if (candidates.isEmpty()) return
    Spacer(modifier = Modifier.size(8.dp))
    Text(
        text = "${stringResource(labelRes)} (${candidates.size})",
        style = MaterialTheme.typography.labelMedium,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
    )
    candidates.take(MAX_CANDIDATES_PER_GROUP).forEach { candidate ->
        MediaCandidateRow(candidate, onDownload)
    }
    if (candidates.size > MAX_CANDIDATES_PER_GROUP) {
        Text(
            text = stringResource(
                R.string.media_section_more,
                candidates.size - MAX_CANDIDATES_PER_GROUP,
            ),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 2.dp),
        )
    }
}

@Composable
private fun MediaCandidateRow(
    candidate: MediaCandidate,
    onDownload: (MediaCandidate) -> Unit,
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = candidate.title
                    ?: stringResource(mediaTypeLabelRes(candidate.mediaType)),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            candidateTagRes(candidate)?.let { tagRes ->
                Spacer(modifier = Modifier.width(8.dp))
                DoloStatusTag(text = stringResource(tagRes))
            }
        }
        if (DownloadEligibility.isEligible(candidate)) {
            TextButton(
                onClick = { onDownload(candidate) },
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("media-download-${candidate.id}"),
            ) {
                Text(stringResource(R.string.media_section_download))
            }
        }
        val host = candidate.url.toHttpUrlOrNull()?.host
        val details = candidateDetails(candidate)
        if (host != null || details.isNotEmpty()) {
            Spacer(modifier = Modifier.size(2.dp))
            Text(
                text = listOfNotNull(host, details.takeIf { it.isNotEmpty() }).joinToString(" | "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun candidateDetails(candidate: MediaCandidate): String {
    val parts = mutableListOf<String>()
    parts += formatLabel(candidate.format)
    candidate.qualityLabel?.let(parts::add)
    if (candidate.width != null && candidate.height != null) {
        parts += "${candidate.width}x${candidate.height}"
    }
    candidate.durationSeconds?.let { seconds ->
        parts += formatDuration(seconds)
    }
    candidate.bitrateKbps?.let { parts += "$it kbps" }
    candidate.fileSizeBytes?.let { bytes -> parts += formatFileSize(bytes) }
    parts += stringResource(sourceLabelRes(candidate.source))
    return parts.joinToString(" | ")
}

@Composable
private fun formatLabel(format: MediaFormat): String = when (format) {
    MediaFormat.UNKNOWN -> stringResource(R.string.media_format_unknown)
    MediaFormat.HLS -> "HLS"
    MediaFormat.DASH -> "DASH"
    else -> format.storageValue.uppercase(Locale.ROOT)
}

private fun formatDuration(seconds: Long): String {
    val hours = seconds / 3_600
    val minutes = (seconds % 3_600) / 60
    val remaining = seconds % 60
    return if (hours > 0) {
        "%d:%02d:%02d".format(Locale.ROOT, hours, minutes, remaining)
    } else {
        "%d:%02d".format(Locale.ROOT, minutes, remaining)
    }
}

private fun formatFileSize(bytes: Long): String = when {
    bytes >= 1_073_741_824 -> String.format(Locale.ROOT, "%.1f GB", bytes / 1_073_741_824.0)
    bytes >= 1_048_576 -> String.format(Locale.ROOT, "%.1f MB", bytes / 1_048_576.0)
    bytes >= 1_024 -> String.format(Locale.ROOT, "%.0f KB", bytes / 1_024.0)
    else -> "$bytes B"
}

@StringRes
private fun mediaTypeLabelRes(mediaType: MediaType): Int = when (mediaType) {
    MediaType.VIDEO -> R.string.media_section_video
    MediaType.AUDIO -> R.string.media_section_audio
    MediaType.IMAGE -> R.string.media_section_image
    MediaType.UNKNOWN,
    MediaType.OTHER -> R.string.media_section_unknown
}

@StringRes
private fun candidateTagRes(candidate: MediaCandidate): Int? = when {
    candidate.availabilityStatus == MediaAvailabilityStatus.DRM_PROTECTED ->
        R.string.media_section_drm_tag

    candidate.isManifest -> R.string.media_section_manifest_tag
    candidate.isPreview -> R.string.media_section_preview_tag
    else -> null
}

@StringRes
private fun sourceLabelRes(source: MediaExtractionSource): Int = when (source) {
    MediaExtractionSource.OPEN_GRAPH -> R.string.media_source_open_graph
    MediaExtractionSource.TWITTER_CARD -> R.string.media_source_twitter_card
    MediaExtractionSource.HTML_VIDEO -> R.string.media_source_html_video
    MediaExtractionSource.HTML_AUDIO -> R.string.media_source_html_audio
    MediaExtractionSource.JSON_LD -> R.string.media_source_json_ld
    MediaExtractionSource.EMBEDDED_JSON -> R.string.media_source_embedded_json
    MediaExtractionSource.PLATFORM_METADATA -> R.string.media_source_platform_metadata
    MediaExtractionSource.GENERIC_METADATA -> R.string.media_source_generic_metadata
}

private data class MediaStatusCopy(
    @StringRes val titleRes: Int,
    @StringRes val bodyRes: Int,
)

private fun mediaStatusCopy(status: MediaExtractionStatus): MediaStatusCopy = when (status) {
    MediaExtractionStatus.SUCCESS -> MediaStatusCopy(
        titleRes = R.string.media_section_title_found,
        bodyRes = R.string.media_section_body_found,
    )

    MediaExtractionStatus.PARTIAL_SUCCESS -> MediaStatusCopy(
        titleRes = R.string.media_section_title_partial,
        bodyRes = R.string.media_section_body_partial,
    )

    MediaExtractionStatus.DRM_PROTECTED -> MediaStatusCopy(
        titleRes = R.string.media_section_title_drm,
        bodyRes = R.string.media_section_body_drm,
    )

    MediaExtractionStatus.UNSAFE_MEDIA_URL -> MediaStatusCopy(
        titleRes = R.string.media_section_title_unsafe,
        bodyRes = R.string.media_section_body_unsafe,
    )

    MediaExtractionStatus.INVALID_MEDIA_URL -> MediaStatusCopy(
        titleRes = R.string.media_section_title_invalid,
        bodyRes = R.string.media_section_body_invalid,
    )

    MediaExtractionStatus.UNSUPPORTED_MEDIA -> MediaStatusCopy(
        titleRes = R.string.media_section_title_unsupported,
        bodyRes = R.string.media_section_body_unsupported,
    )

    MediaExtractionStatus.UNSUPPORTED_PLATFORM -> MediaStatusCopy(
        titleRes = R.string.media_section_title_platform,
        bodyRes = R.string.media_section_body_platform,
    )

    MediaExtractionStatus.ACCESS_RESTRICTED -> MediaStatusCopy(
        titleRes = R.string.media_section_title_access,
        bodyRes = R.string.media_section_body_access,
    )

    MediaExtractionStatus.SOURCE_METADATA_UNAVAILABLE -> MediaStatusCopy(
        titleRes = R.string.media_section_title_source,
        bodyRes = R.string.media_section_body_source,
    )

    MediaExtractionStatus.PARSE_ERROR -> MediaStatusCopy(
        titleRes = R.string.media_section_title_parse,
        bodyRes = R.string.media_section_body_parse,
    )

    MediaExtractionStatus.CANCELLED -> MediaStatusCopy(
        titleRes = R.string.media_section_title_cancelled,
        bodyRes = R.string.media_section_body_cancelled,
    )

    MediaExtractionStatus.NO_MEDIA_FOUND -> MediaStatusCopy(
        titleRes = R.string.media_section_title_none,
        bodyRes = R.string.media_section_body_none,
    )

    MediaExtractionStatus.IDLE,
    MediaExtractionStatus.EXTRACTING -> MediaStatusCopy(
        titleRes = R.string.media_section_title_none,
        bodyRes = R.string.media_section_body_none,
    )
}

private const val MAX_CANDIDATES_PER_GROUP = 4
