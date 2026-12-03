package id.prasetyoaldo.dolo.ui

import androidx.activity.compose.BackHandler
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
import id.prasetyoaldo.dolo.domain.model.ThemeMode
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
    sharedUrlText: String? = null,
    onSharedUrlConsumed: () -> Unit = {},
) {
    var destinationName by rememberSaveable { mutableStateOf(DoloDestination.HOME.name) }
    val themeModeFlow = remember(settingsRepository) {
        settingsRepository.observeThemeMode()
    }
    val themeMode by themeModeFlow.collectAsState(initial = ThemeMode.SYSTEM)
    val networkStatus by networkConnectivityRepository.status.collectAsState()
    val destination = remember(destinationName) { DoloDestination.valueOf(destinationName) }
    val stateHolder = rememberSaveableStateHolder()
    val scope = rememberCoroutineScope()

    LaunchedEffect(sharedUrlText) {
        if (!sharedUrlText.isNullOrBlank()) {
            destinationName = DoloDestination.HOME.name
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
                        )

                        DoloDestination.DOWNLOADS -> DownloadsScreen(
                            onOpenHome = { destinationName = DoloDestination.HOME.name },
                        )

                        DoloDestination.FILES -> FilesScreen(
                            onOpenHome = { destinationName = DoloDestination.HOME.name },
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
