package id.prasetyoaldo.dolo.ui.screens.files

import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.StringRes
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import id.prasetyoaldo.dolo.R
import id.prasetyoaldo.dolo.data.download.storage.DownloadFileExporter
import id.prasetyoaldo.dolo.domain.model.DownloadedMedia
import id.prasetyoaldo.dolo.domain.model.MediaType
import id.prasetyoaldo.dolo.domain.model.ThemeMode
import id.prasetyoaldo.dolo.domain.repository.DownloadHistoryRepository
import id.prasetyoaldo.dolo.ui.components.DoloCard
import id.prasetyoaldo.dolo.ui.components.DoloEmptyState
import id.prasetyoaldo.dolo.ui.components.DoloFilterChip
import id.prasetyoaldo.dolo.ui.components.DoloFilterRow
import id.prasetyoaldo.dolo.ui.components.DoloIconTile
import id.prasetyoaldo.dolo.ui.components.DoloInfoRow
import id.prasetyoaldo.dolo.ui.components.DoloScreen
import id.prasetyoaldo.dolo.ui.components.DoloStatusTag
import id.prasetyoaldo.dolo.ui.theme.DoloTheme
import java.util.Locale
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private enum class FileFilter(@StringRes val labelRes: Int) {
    ALL(R.string.files_filter_all),
    VIDEO(R.string.files_filter_video),
    AUDIO(R.string.files_filter_audio),
    IMAGE(R.string.files_filter_image),
}

@Composable
fun FilesScreen(
    historyRepository: DownloadHistoryRepository,
    fileExporter: DownloadFileExporter,
    onOpenHome: () -> Unit,
    onOpenFile: (DownloadedMedia) -> Unit,
    onFileDeleted: (String) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val filesFlow = remember(historyRepository) { historyRepository.observeAll() }
    val files by filesFlow.collectAsState(initial = emptyList())
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var deleteTarget by remember { mutableStateOf<DownloadedMedia?>(null) }
    var exportTarget by remember { mutableStateOf<DownloadedMedia?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/octet-stream"),
    ) { targetUri: Uri? ->
        val media = exportTarget
        exportTarget = null
        if (targetUri != null && media != null) {
            scope.launch {
                val success = withContext(Dispatchers.IO) {
                    fileExporter.export(Uri.parse(media.contentUri), targetUri)
                }
                Toast.makeText(
                    context,
                    if (success) R.string.files_export_success else R.string.files_export_failed,
                    Toast.LENGTH_SHORT,
                ).show()
            }
        }
    }

    deleteTarget?.let { media ->
        AlertDialog(
            onDismissRequest = { deleteTarget = null },
            title = { Text(stringResource(R.string.files_delete_title)) },
            text = { Text(stringResource(R.string.files_delete_body, media.displayName)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        deleteTarget = null
                        scope.launch {
                            val deleted = withContext(Dispatchers.IO) {
                                fileExporter.delete(Uri.parse(media.contentUri))
                            }
                            if (deleted) {
                                val historyDeleted = runCatching {
                                    withContext(Dispatchers.IO) {
                                        historyRepository.delete(media.id)
                                    }
                                }.isSuccess
                                if (historyDeleted) {
                                    onFileDeleted(media.id)
                                    Toast.makeText(
                                        context,
                                        R.string.files_delete_success,
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                } else {
                                    Toast.makeText(
                                        context,
                                        R.string.files_delete_failed,
                                        Toast.LENGTH_SHORT,
                                    ).show()
                                }
                            } else {
                                Toast.makeText(
                                    context,
                                    R.string.files_delete_failed,
                                    Toast.LENGTH_SHORT,
                                ).show()
                            }
                        }
                    },
                ) {
                    Text(stringResource(R.string.files_delete_confirm))
                }
            },
            dismissButton = {
                TextButton(onClick = { deleteTarget = null }) {
                    Text(stringResource(R.string.dialog_close))
                }
            },
        )
    }

    FilesScreenContent(
        files = files,
        onOpenHome = onOpenHome,
        onOpenFile = onOpenFile,
        onExport = { media ->
            exportTarget = media
            exportLauncher.launch(media.displayName)
        },
        onDelete = { media -> deleteTarget = media },
        modifier = modifier,
    )
}

@Composable
private fun FilesScreenContent(
    files: List<DownloadedMedia>,
    onOpenHome: () -> Unit,
    onOpenFile: (DownloadedMedia) -> Unit,
    onExport: (DownloadedMedia) -> Unit,
    onDelete: (DownloadedMedia) -> Unit,
    modifier: Modifier = Modifier,
) {
    var filterName by rememberSaveable { mutableStateOf(FileFilter.ALL.name) }
    val filter = FileFilter.entries.firstOrNull { it.name == filterName }
        ?: FileFilter.ALL
    val filtered = files.filter { media -> filter.matches(media.mediaType) }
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

        if (filtered.isEmpty()) {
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
        } else {
            Spacer(modifier = Modifier.size(12.dp))
            filtered.forEach { media ->
                FileCard(
                    media = media,
                    onOpen = { onOpenFile(media) },
                    onExport = { onExport(media) },
                    onDelete = { onDelete(media) },
                )
                Spacer(modifier = Modifier.size(10.dp))
            }
        }
        Spacer(modifier = Modifier.size(8.dp))
    }
}

@Composable
private fun FileCard(
    media: DownloadedMedia,
    onOpen: () -> Unit,
    onExport: () -> Unit,
    onDelete: () -> Unit,
) {
    DoloCard(modifier = Modifier.testTag("file-${media.id}")) {
        Row(verticalAlignment = Alignment.Top) {
            DoloIconTile(iconRes = mediaIcon(media.mediaType))
            Spacer(modifier = Modifier.width(12.dp))
            androidx.compose.foundation.layout.Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = media.displayName,
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    DoloStatusTag(text = stringResource(typeLabelRes(media.mediaType)))
                }
                Spacer(modifier = Modifier.size(4.dp))
                Text(
                    text = fileDetails(media),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        }
        Spacer(modifier = Modifier.size(8.dp))
        Row(modifier = Modifier.fillMaxWidth()) {
            FileAction(textRes = R.string.files_action_open, onClick = onOpen)
            FileAction(textRes = R.string.files_action_export, onClick = onExport)
            FileAction(textRes = R.string.files_action_delete, onClick = onDelete)
        }
    }
}

@Composable
private fun FileAction(@StringRes textRes: Int, onClick: () -> Unit) {
    TextButton(
        onClick = onClick,
        modifier = Modifier.heightIn(min = 48.dp),
    ) {
        Text(stringResource(textRes))
    }
}

private fun FileFilter.matches(mediaType: MediaType): Boolean = when (this) {
    FileFilter.ALL -> true
    FileFilter.VIDEO -> mediaType == MediaType.VIDEO
    FileFilter.AUDIO -> mediaType == MediaType.AUDIO
    FileFilter.IMAGE -> mediaType == MediaType.IMAGE
}

@StringRes
private fun typeLabelRes(mediaType: MediaType): Int = when (mediaType) {
    MediaType.VIDEO -> R.string.media_section_video
    MediaType.AUDIO -> R.string.media_section_audio
    MediaType.IMAGE -> R.string.media_section_image
    else -> R.string.media_section_unknown
}

private fun mediaIcon(mediaType: MediaType): Int = when (mediaType) {
    MediaType.VIDEO -> R.drawable.ic_video
    MediaType.AUDIO -> R.drawable.ic_audio
    MediaType.IMAGE -> R.drawable.ic_image
    else -> R.drawable.ic_folder
}

private fun fileDetails(media: DownloadedMedia): String {
    val parts = mutableListOf<String>()
    media.mimeType?.let(parts::add)
    media.sizeBytes?.let { parts += formatBytes(it) }
    media.sourceHost?.let(parts::add)
    return parts.joinToString(" | ")
}

private fun formatBytes(bytes: Long): String = when {
    bytes >= 1_073_741_824L -> String.format(Locale.ROOT, "%.1f GB", bytes / 1_073_741_824.0)
    bytes >= 1_048_576L -> String.format(Locale.ROOT, "%.1f MB", bytes / 1_048_576.0)
    bytes >= 1_024L -> String.format(Locale.ROOT, "%.0f KB", bytes / 1_024.0)
    else -> "$bytes B"
}

@Preview(name = "File Saya Terang", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun FilesScreenLightPreview() {
    DoloTheme(themeMode = ThemeMode.LIGHT) {
        FilesScreenContent(
            files = previewFiles(),
            onOpenHome = {},
            onOpenFile = {},
            onExport = {},
            onDelete = {},
        )
    }
}

@Preview(name = "File Saya Gelap", showBackground = true, widthDp = 390, heightDp = 844)
@Composable
private fun FilesScreenDarkPreview() {
    DoloTheme(themeMode = ThemeMode.DARK) {
        FilesScreenContent(
            files = previewFiles(),
            onOpenHome = {},
            onOpenFile = {},
            onExport = {},
            onDelete = {},
        )
    }
}

private fun previewFiles(): List<DownloadedMedia> = listOf(
    DownloadedMedia(
        id = "preview-file",
        displayName = "Video Contoh.mp4",
        sourceHost = "cdn.example.com",
        mediaType = MediaType.VIDEO,
        mimeType = "video/mp4",
        contentUri = "content://media/external/downloads/1",
        sizeBytes = 12_582_912L,
        createdAtEpochMillis = 1L,
    ),
)
