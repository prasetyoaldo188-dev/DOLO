package id.prasetyoaldo.dolo.ui

import android.Manifest
import android.content.ActivityNotFoundException
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.core.content.ContextCompat
import id.prasetyoaldo.dolo.R
import id.prasetyoaldo.dolo.data.download.DownloadCoordinator
import id.prasetyoaldo.dolo.data.download.storage.DownloadFileExporter
import id.prasetyoaldo.dolo.domain.model.DownloadEligibility
import id.prasetyoaldo.dolo.domain.model.DownloadedMedia
import id.prasetyoaldo.dolo.domain.model.MediaCandidate
import id.prasetyoaldo.dolo.domain.model.ThemeMode
import id.prasetyoaldo.dolo.domain.repository.DownloadHistoryRepository
import id.prasetyoaldo.dolo.domain.repository.DownloadTaskRepository
import id.prasetyoaldo.dolo.domain.repository.NetworkConnectivityRepository
import id.prasetyoaldo.dolo.domain.repository.ScraperRepository
import id.prasetyoaldo.dolo.domain.repository.SettingsRepository
import id.prasetyoaldo.dolo.domain.repository.UrlDetectionRepository
import id.prasetyoaldo.dolo.ui.components.DoloBottomBar
import id.prasetyoaldo.dolo.ui.components.DoloTopBar
import id.prasetyoaldo.dolo.ui.navigation.DoloDestination
import id.prasetyoaldo.dolo.ui.screens.downloads.DownloadsScreen
import id.prasetyoaldo.dolo.ui.screens.files.FilesScreen
import id.prasetyoaldo.dolo.ui.screens.home.HomeScreen
import id.prasetyoaldo.dolo.ui.screens.settings.SettingsScreen
import id.prasetyoaldo.dolo.ui.theme.DoloTheme
import kotlinx.coroutines.launch

@Composable
fun DoloApp(
    settingsRepository: SettingsRepository,
    networkConnectivityRepository: NetworkConnectivityRepository,
    urlDetectionRepository: UrlDetectionRepository,
    scraperRepository: ScraperRepository,
    downloadTaskRepository: DownloadTaskRepository,
    downloadHistoryRepository: DownloadHistoryRepository,
    downloadCoordinator: DownloadCoordinator,
    downloadFileExporter: DownloadFileExporter,
    sharedUrlText: String? = null,
    onSharedUrlConsumed: () -> Unit = {},
    requestedDestination: String? = null,
    requestedDownloadTaskId: String? = null,
    onDestinationConsumed: () -> Unit = {},
) {
    var destinationName by rememberSaveable { mutableStateOf(DoloDestination.HOME.name) }
    val themeModeFlow = remember(settingsRepository) {
        settingsRepository.observeThemeMode()
    }
    val themeMode by themeModeFlow.collectAsState(initial = ThemeMode.SYSTEM)
    val networkStatus by networkConnectivityRepository.status.collectAsState()
    val destination = remember(destinationName) {
        DoloDestination.entries.firstOrNull { it.name == destinationName }
            ?: DoloDestination.HOME
    }
    val stateHolder = rememberSaveableStateHolder()
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val openChooserLabel = stringResource(R.string.files_open_chooser)
    var pendingDownload by remember { mutableStateOf<MediaCandidate?>(null) }

    fun openContent(uriValue: String?, mimeType: String?) {
        val uri = uriValue?.takeIf { it.isNotBlank() }?.let { value -> Uri.parse(value) } ?: return
        val resolvedMimeType = mimeType?.takeIf { it.isNotBlank() } ?: "*/*"
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, resolvedMimeType)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try {
            context.startActivity(Intent.createChooser(intent, openChooserLabel))
        } catch (error: ActivityNotFoundException) {
            Toast.makeText(context, R.string.files_open_failed, Toast.LENGTH_SHORT).show()
        } catch (error: SecurityException) {
            Toast.makeText(context, R.string.files_open_failed, Toast.LENGTH_SHORT).show()
        }
    }

    fun startDownload(candidate: MediaCandidate) {
        val request = DownloadEligibility.requestFor(candidate)
        if (request == null) {
            Toast.makeText(context, R.string.download_not_eligible, Toast.LENGTH_SHORT).show()
            return
        }
        scope.launch {
            runCatching { downloadCoordinator.start(request) }
                .onSuccess {
                    Toast.makeText(context, R.string.download_started, Toast.LENGTH_SHORT).show()
                    destinationName = DoloDestination.DOWNLOADS.name
                }
                .onFailure {
                    Toast.makeText(context, R.string.download_start_failed, Toast.LENGTH_LONG).show()
                }
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        val candidate = pendingDownload
        pendingDownload = null
        if (!granted) {
            Toast.makeText(
                context,
                R.string.download_notification_denied,
                Toast.LENGTH_LONG,
            ).show()
        }
        candidate?.let(::startDownload)
    }

    fun requestDownload(candidate: MediaCandidate) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS,
            ) != PackageManager.PERMISSION_GRANTED
        ) {
            pendingDownload = candidate
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            startDownload(candidate)
        }
    }

    LaunchedEffect(sharedUrlText) {
        if (!sharedUrlText.isNullOrBlank()) {
            destinationName = DoloDestination.HOME.name
        }
    }

    LaunchedEffect(requestedDestination, requestedDownloadTaskId) {
        val requested = requestedDestination
            ?.let { name -> DoloDestination.entries.firstOrNull { it.name == name } }
        when {
            requested != null -> destinationName = requested.name
            !requestedDownloadTaskId.isNullOrBlank() ->
                destinationName = DoloDestination.DOWNLOADS.name
        }
        if (requested != null || !requestedDownloadTaskId.isNullOrBlank()) {
            onDestinationConsumed()
        }
    }

    DoloTheme(themeMode = themeMode) {
        BackHandler(enabled = destination != DoloDestination.HOME) {
            destinationName = DoloDestination.HOME.name
        }

        Scaffold(
            topBar = { DoloTopBar() },
            bottomBar = {
                DoloBottomBar(
                    selected = destination,
                    onSelect = { destinationName = it.name },
                )
            },
            containerColor = MaterialTheme.colorScheme.background,
        ) { innerPadding ->
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                stateHolder.SaveableStateProvider(destination.name) {
                    when (destination) {
                        DoloDestination.HOME -> HomeScreen(
                            networkStatus = networkStatus,
                            urlDetectionRepository = urlDetectionRepository,
                            scraperRepository = scraperRepository,
                            sharedUrlText = sharedUrlText,
                            onSharedUrlConsumed = onSharedUrlConsumed,
                            onDownloadCandidate = ::requestDownload,
                        )

                        DoloDestination.DOWNLOADS -> DownloadsScreen(
                            repository = downloadTaskRepository,
                            coordinator = downloadCoordinator,
                            onOpenHome = { destinationName = DoloDestination.HOME.name },
                            onOpenTask = { task ->
                                openContent(
                                    task.destinationUri,
                                    task.contentType?.takeIf { it.isNotBlank() } ?: task.mimeType,
                                )
                            },
                        )

                        DoloDestination.FILES -> FilesScreen(
                            historyRepository = downloadHistoryRepository,
                            fileExporter = downloadFileExporter,
                            onOpenHome = { destinationName = DoloDestination.HOME.name },
                            onOpenFile = { media: DownloadedMedia ->
                                openContent(media.contentUri, media.mimeType)
                            },
                            onFileDeleted = { taskId ->
                                scope.launch {
                                    runCatching { downloadCoordinator.delete(taskId) }
                                }
                            },
                        )

                        DoloDestination.SETTINGS -> SettingsScreen(
                            themeMode = themeMode,
                            onThemeModeChange = { requestedMode ->
                                scope.launch {
                                    settingsRepository.setThemeMode(requestedMode)
                                }
                            },
                        )
                    }
                }
            }
        }
    }
}
