package id.prasetyoaldo.dolo.ui.screens.files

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

private enum class FileFilter(@StringRes val labelRes: Int) {
    ALL(R.string.files_filter_all),
    VIDEO(R.string.files_filter_video),
    AUDIO(R.string.files_filter_audio),
    IMAGE(R.string.files_filter_image),
}

@Composable
fun FilesScreen(
    onOpenHome: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var filterName by rememberSaveable { mutableStateOf(FileFilter.ALL.name) }
    val filter = FileFilter.valueOf(filterName)
    val emptyTitle = when (filter) {
        FileFilter.ALL -> R.string.files_empty_all_title
        FileFilter.VIDEO -> R.string.files_empty_video_title
        FileFilter.AUDIO -> R.string.files_empty_audio_title
        FileFilter.IMAGE -> R.string.files_empty_image_title
    }
    val emptyDescription = when (filter) {
        FileFilter.ALL -> R.string.files_empty_all_body
        FileFilter.VIDEO -> R.string.files_empty_video_body
        FileFilter.AUDIO -> R.string.files_empty_audio_body
        FileFilter.IMAGE -> R.string.files_empty_image_body
    }
    val emptyIcon = when (filter) {
        FileFilter.ALL -> R.drawable.ic_folder
        FileFilter.VIDEO -> R.drawable.ic_video
        FileFilter.AUDIO -> R.drawable.ic_audio
        FileFilter.IMAGE -> R.drawable.ic_image
    }

    DoloScreen(modifier = modifier) {
        Text(
            text = stringResource(R.string.files_title),
            style = MaterialTheme.typography.headlineLarge,
            color = MaterialTheme.colorScheme.onBackground,
            modifier = Modifier.semantics { heading() },
        )
        Spacer(modifier = Modifier.size(8.dp))
        Text(
            text = stringResource(R.string.files_subtitle),
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        Spacer(modifier = Modifier.size(20.dp))

        DoloFilterRow {
            FileFilter.entries.forEach { item ->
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
                iconRes = R.drawable.ic_folder,
                title = stringResource(R.string.files_info_title),
                description = stringResource(R.string.files_info_body),
            )
        }
        Spacer(modifier = Modifier.size(8.dp))

        DoloEmptyState(
            iconRes = emptyIcon,
            title = stringResource(emptyTitle),
            description = stringResource(emptyDescription),
            actionLabel = stringResource(
                if (filter == FileFilter.ALL) {
                    R.string.action_open_home
                } else {
                    R.string.action_show_all
                },
            ),
            onAction = {
                if (filter == FileFilter.ALL) {
                    onOpenHome()
                } else {
                    filterName = FileFilter.ALL.name
                }
            },
        )
        Spacer(modifier = Modifier.size(8.dp))
    }
}

@Preview(name = "File Saya Terang", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun FilesScreenLightPreview() {
    DoloTheme(themeMode = ThemeMode.LIGHT) {
        FilesScreen(onOpenHome = {})
    }
}

@Preview(name = "File Saya Gelap", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun FilesScreenDarkPreview() {
    DoloTheme(themeMode = ThemeMode.DARK) {
        FilesScreen(onOpenHome = {})
    }
}
