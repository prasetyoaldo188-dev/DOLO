package id.prasetyoaldo.dolo.ui.screens.downloads

import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import id.prasetyoaldo.dolo.R
import id.prasetyoaldo.dolo.ui.components.DoloCard
import id.prasetyoaldo.dolo.ui.components.DoloEmptyState
import id.prasetyoaldo.dolo.ui.components.DoloFilterChip
import id.prasetyoaldo.dolo.ui.components.DoloFilterRow
import id.prasetyoaldo.dolo.ui.components.DoloInfoRow
import id.prasetyoaldo.dolo.ui.components.DoloScreen
import id.prasetyoaldo.dolo.ui.theme.DoloTheme
import id.prasetyoaldo.dolo.domain.model.ThemeMode

private enum class DownloadFilter(@StringRes val labelRes: Int) {
    ALL(R.string.downloads_filter_all),
    ACTIVE(R.string.downloads_filter_active),
    COMPLETED(R.string.downloads_filter_completed),
    FAILED(R.string.downloads_filter_failed),
}

@Composable
fun DownloadsScreen(
    onOpenHome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var filterName by rememberSaveable { mutableStateOf(DownloadFilter.ALL.name) }
    val filter = DownloadFilter.valueOf(filterName)
    val emptyTitle = when (filter) {
        DownloadFilter.ALL -> R.string.downloads_empty_all_title
        DownloadFilter.ACTIVE -> R.string.downloads_empty_active_title
        DownloadFilter.COMPLETED -> R.string.downloads_empty_completed_title
        DownloadFilter.FAILED -> R.string.downloads_empty_failed_title
    }
    val emptyDescription = when (filter) {
        DownloadFilter.ALL -> R.string.downloads_empty_all_body
        DownloadFilter.ACTIVE -> R.string.downloads_empty_active_body
        DownloadFilter.COMPLETED -> R.string.downloads_empty_completed_body
        DownloadFilter.FAILED -> R.string.downloads_empty_failed_body
    }

    DoloScreen(modifier = modifier) {
        Text(
            text = stringResource(R.string.downloads_title),
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(modifier = Modifier.size(8.dp))
        Text(
            text = stringResource(R.string.downloads_subtitle),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.size(20.dp))

        DoloFilterRow {
            DownloadFilter.entries.forEach { item ->
                DoloFilterChip(
                    selected = filter == item,
                    label = stringResource(item.labelRes),
                    onClick = { filterName = item.name },
                )
            }
        }

        Spacer(modifier = Modifier.size(16.dp))
        DoloCard {
            DoloInfoRow(
                iconRes = R.drawable.ic_shield,
                title = stringResource(R.string.downloads_info_title),
                description = stringResource(R.string.downloads_info_body),
            )
        }
        Spacer(modifier = Modifier.size(8.dp))

        DoloEmptyState(
            iconRes = R.drawable.ic_download,
            title = stringResource(emptyTitle),
            description = stringResource(emptyDescription),
            actionLabel = stringResource(
                if (filter == DownloadFilter.ALL) {
                    R.string.action_open_home
                } else {
                    R.string.action_show_all
                },
            ),
            onAction = {
                if (filter == DownloadFilter.ALL) {
                    onOpenHome()
                } else {
                    filterName = DownloadFilter.ALL.name
                }
            },
        )
        Spacer(modifier = Modifier.size(8.dp))
    }
}

@Preview(name = "Unduhan Terang", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun DownloadsScreenLightPreview() {
    DoloTheme(themeMode = ThemeMode.LIGHT) {
        DownloadsScreen(onOpenHome = {})
    }
}

@Preview(name = "Unduhan Gelap", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun DownloadsScreenDarkPreview() {
    DoloTheme(themeMode = ThemeMode.DARK) {
        DownloadsScreen(onOpenHome = {})
    }
}
