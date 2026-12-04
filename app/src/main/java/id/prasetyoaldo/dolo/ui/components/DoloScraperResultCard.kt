package id.prasetyoaldo.dolo.ui.components

import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import id.prasetyoaldo.dolo.R
import id.prasetyoaldo.dolo.domain.model.MediaCandidate
import id.prasetyoaldo.dolo.domain.model.ScraperMetadata
import id.prasetyoaldo.dolo.domain.model.ScraperResult
import id.prasetyoaldo.dolo.domain.model.ScraperStatus
import id.prasetyoaldo.dolo.ui.screens.home.ScraperUiState
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull

@Composable
fun DoloScraperResultCard(
    state: ScraperUiState,
    onCancel: () -> Unit,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    onDownloadCandidate: (MediaCandidate) -> Unit = {},
) {
    if (state.isLoading) {
        ScraperLoadingCard(onCancel = onCancel, modifier = modifier)
        return
    }

    state.result?.let { result ->
        ScraperResultCard(
            result = result,
            onRetry = onRetry,
            modifier = modifier,
            onDownloadCandidate = onDownloadCandidate,
        )
    }
}

@Composable
private fun ScraperLoadingCard(
    onCancel: () -> Unit,
    modifier: Modifier,
) {
    val loadingTitle = stringResource(R.string.scraper_loading_title)
    DoloCard(modifier = modifier.testTag("scraper-loading")) {
        Row(verticalAlignment = Alignment.Top) {
            DoloIconTile(iconRes = R.drawable.ic_link)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = loadingTitle,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Spacer(modifier = Modifier.size(4.dp))
                Text(
                    text = stringResource(R.string.scraper_loading_body),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(modifier = Modifier.size(14.dp))
        LinearProgressIndicator(
            modifier = Modifier
                .fillMaxWidth()
                .semantics { contentDescription = loadingTitle },
        )
        Spacer(modifier = Modifier.size(8.dp))
        TextButton(
            onClick = onCancel,
            modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("scraper-cancel"),
        ) {
            Text(stringResource(R.string.scraper_cancel))
        }
    }
}

@Composable
private fun ScraperResultCard(
    result: ScraperResult,
    onRetry: () -> Unit,
    modifier: Modifier,
    onDownloadCandidate: (MediaCandidate) -> Unit,
) {
    val copy = scraperStatusCopy(result.status)
    val metadata = result.metadata

    DoloCard(modifier = modifier.testTag("scraper-result")) {
        Row(verticalAlignment = Alignment.Top) {
            DoloIconTile(iconRes = copy.iconRes)
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = stringResource(copy.titleRes),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    DoloStatusTag(text = stringResource(scraperTagRes(result.status)))
                }
                Spacer(modifier = Modifier.size(4.dp))
                Text(
                    text = stringResource(copy.bodyRes),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }

        if (result.status == ScraperStatus.SUCCESS || result.status == ScraperStatus.PARTIAL_SUCCESS) {
            Spacer(modifier = Modifier.size(14.dp))
            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
            Spacer(modifier = Modifier.size(12.dp))
            ScraperDetail(
                label = stringResource(R.string.scraper_result_platform),
                value = stringResource(urlPlatformLabelRes(result.platform)),
            )
            ScraperDetail(
                label = stringResource(R.string.scraper_result_kind),
                value = stringResource(urlContentKindLabelRes(result.contentKind)),
            )
            result.resolvedUrl?.toHttpUrlOrNull()?.host?.let { host ->
                ScraperDetail(
                    label = stringResource(R.string.scraper_result_domain),
                    value = host,
                )
            }
            if (result.isShortLink) {
                ScraperDetail(
                    label = stringResource(R.string.scraper_result_short_link),
                    value = stringResource(R.string.scraper_result_short_link_value),
                )
            }
            if (!metadata.hasAnyMetadata) {
                Spacer(modifier = Modifier.size(4.dp))
                Text(
                    text = stringResource(R.string.scraper_result_empty_metadata),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
            MetadataRows(metadata = metadata)
            result.mediaExtraction?.let { media ->
                Spacer(modifier = Modifier.size(10.dp))
                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                Spacer(modifier = Modifier.size(10.dp))
                DoloMediaCandidatesSection(
                    result = media,
                    onDownload = onDownloadCandidate,
                )
            }
            Spacer(modifier = Modifier.size(10.dp))
            Text(
                text = stringResource(
                    if ((result.mediaExtraction?.candidateCount ?: 0) > 0) {
                        R.string.scraper_result_media_available
                    } else {
                        R.string.scraper_result_metadata_only
                    },
                ),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }

        if (result.canRetry) {
            Spacer(modifier = Modifier.size(10.dp))
            TextButton(
                onClick = onRetry,
                modifier = Modifier
                    .heightIn(min = 48.dp)
                    .testTag("scraper-retry"),
            ) {
                Text(stringResource(R.string.scraper_retry))
            }
        }
    }
}

@Composable
private fun MetadataRows(metadata: ScraperMetadata) {
    metadata.title?.let { value ->
        ScraperDetail(
            label = stringResource(R.string.scraper_result_title),
            value = value,
            maxLines = 4,
        )
    }
    metadata.description?.let { value ->
        ScraperDetail(
            label = stringResource(R.string.scraper_result_description),
            value = value,
            maxLines = 6,
        )
    }
    metadata.siteName?.let { value ->
        ScraperDetail(
            label = stringResource(R.string.scraper_result_site),
            value = value,
        )
    }
    metadata.author?.let { value ->
        ScraperDetail(
            label = stringResource(R.string.scraper_result_author),
            value = value,
        )
    }
    metadata.canonicalUrl?.toHttpUrlOrNull()?.host?.let { host ->
        ScraperDetail(
            label = stringResource(R.string.scraper_result_canonical),
            value = host,
        )
    }
    metadata.previewImageUrl?.toHttpUrlOrNull()?.host?.let { host ->
        ScraperDetail(
            label = stringResource(R.string.scraper_result_preview),
            value = host,
        )
    }
}

@Composable
private fun ScraperDetail(
    label: String,
    value: String,
    maxLines: Int = 2,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 6.dp),
        verticalAlignment = Alignment.Top,
    ) {
        Text(
            text = label,
            modifier = Modifier.width(96.dp),
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Text(
            text = value,
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = maxLines,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

private data class ScraperCopy(
    @StringRes val titleRes: Int,
    @StringRes val bodyRes: Int,
    @DrawableRes val iconRes: Int,
)

private fun scraperStatusCopy(status: ScraperStatus): ScraperCopy = when (status) {
    ScraperStatus.IDLE -> ScraperCopy(
        titleRes = R.string.scraper_idle_title,
        bodyRes = R.string.scraper_idle_body,
        iconRes = R.drawable.ic_link,
    )

    ScraperStatus.FETCHING -> ScraperCopy(
        titleRes = R.string.scraper_loading_title,
        bodyRes = R.string.scraper_loading_body,
        iconRes = R.drawable.ic_link,
    )

    ScraperStatus.SUCCESS -> ScraperCopy(
        titleRes = R.string.scraper_success_title,
        bodyRes = R.string.scraper_success_body,
        iconRes = R.drawable.ic_check,
    )

    ScraperStatus.PARTIAL_SUCCESS -> ScraperCopy(
        titleRes = R.string.scraper_partial_title,
        bodyRes = R.string.scraper_partial_body,
        iconRes = R.drawable.ic_info,
    )

    ScraperStatus.UNSUPPORTED_PLATFORM -> ScraperCopy(
        titleRes = R.string.scraper_unsupported_platform_title,
        bodyRes = R.string.scraper_unsupported_platform_body,
        iconRes = R.drawable.ic_info,
    )

    ScraperStatus.UNSUPPORTED_DOMAIN -> ScraperCopy(
        titleRes = R.string.scraper_unsupported_domain_title,
        bodyRes = R.string.scraper_unsupported_domain_body,
        iconRes = R.drawable.ic_info,
    )

    ScraperStatus.UNSUPPORTED_CONTENT_TYPE -> ScraperCopy(
        titleRes = R.string.scraper_content_type_title,
        bodyRes = R.string.scraper_content_type_body,
        iconRes = R.drawable.ic_info,
    )

    ScraperStatus.INVALID_URL -> ScraperCopy(
        titleRes = R.string.scraper_invalid_url_title,
        bodyRes = R.string.scraper_invalid_url_body,
        iconRes = R.drawable.ic_info,
    )

    ScraperStatus.UNSAFE_URL -> ScraperCopy(
        titleRes = R.string.scraper_unsafe_url_title,
        bodyRes = R.string.scraper_unsafe_url_body,
        iconRes = R.drawable.ic_shield,
    )

    ScraperStatus.DNS_REJECTED -> ScraperCopy(
        titleRes = R.string.scraper_dns_title,
        bodyRes = R.string.scraper_dns_body,
        iconRes = R.drawable.ic_shield,
    )

    ScraperStatus.REDIRECT_REJECTED -> ScraperCopy(
        titleRes = R.string.scraper_redirect_title,
        bodyRes = R.string.scraper_redirect_body,
        iconRes = R.drawable.ic_shield,
    )

    ScraperStatus.HTTP_ERROR -> ScraperCopy(
        titleRes = R.string.scraper_http_title,
        bodyRes = R.string.scraper_http_body,
        iconRes = R.drawable.ic_info,
    )

    ScraperStatus.NETWORK_ERROR -> ScraperCopy(
        titleRes = R.string.scraper_network_title,
        bodyRes = R.string.scraper_network_body,
        iconRes = R.drawable.ic_info,
    )

    ScraperStatus.TIMEOUT -> ScraperCopy(
        titleRes = R.string.scraper_timeout_title,
        bodyRes = R.string.scraper_timeout_body,
        iconRes = R.drawable.ic_info,
    )

    ScraperStatus.RESPONSE_TOO_LARGE -> ScraperCopy(
        titleRes = R.string.scraper_too_large_title,
        bodyRes = R.string.scraper_too_large_body,
        iconRes = R.drawable.ic_info,
    )

    ScraperStatus.ACCESS_RESTRICTED -> ScraperCopy(
        titleRes = R.string.scraper_restricted_title,
        bodyRes = R.string.scraper_restricted_body,
        iconRes = R.drawable.ic_shield,
    )

    ScraperStatus.PARSE_ERROR -> ScraperCopy(
        titleRes = R.string.scraper_parse_title,
        bodyRes = R.string.scraper_parse_body,
        iconRes = R.drawable.ic_info,
    )

    ScraperStatus.CANCELLED -> ScraperCopy(
        titleRes = R.string.scraper_cancelled_title,
        bodyRes = R.string.scraper_cancelled_body,
        iconRes = R.drawable.ic_info,
    )
}

@StringRes
private fun scraperTagRes(status: ScraperStatus): Int = when (status) {
    ScraperStatus.SUCCESS -> R.string.scraper_tag_success
    ScraperStatus.PARTIAL_SUCCESS -> R.string.scraper_tag_partial
    ScraperStatus.FETCHING -> R.string.scraper_tag_processing
    ScraperStatus.CANCELLED -> R.string.scraper_tag_cancelled
    ScraperStatus.IDLE -> R.string.scraper_tag_idle
    else -> R.string.scraper_tag_failed
}
