package id.prasetyoaldo.dolo.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.saveable.rememberSaveableStateHolder
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import id.prasetyoaldo.dolo.ui.components.DoloBottomBar
import id.prasetyoaldo.dolo.ui.components.DoloTopBar
import id.prasetyoaldo.dolo.ui.navigation.DoloDestination
import id.prasetyoaldo.dolo.ui.screens.downloads.DownloadsScreen
import id.prasetyoaldo.dolo.ui.screens.files.FilesScreen
import id.prasetyoaldo.dolo.ui.screens.home.HomeScreen
import id.prasetyoaldo.dolo.ui.screens.settings.SettingsScreen
import id.prasetyoaldo.dolo.ui.theme.DoloTheme
import id.prasetyoaldo.dolo.ui.theme.ThemeMode

@Composable
fun DoloApp() {
    var destinationName by rememberSaveable { mutableStateOf(DoloDestination.HOME.name) }
    var themeModeName by rememberSaveable { mutableStateOf(ThemeMode.SYSTEM.name) }
    val destination = remember(destinationName) { DoloDestination.valueOf(destinationName) }
    val themeMode = remember(themeModeName) { ThemeMode.valueOf(themeModeName) }
    val stateHolder = rememberSaveableStateHolder()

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
                        DoloDestination.HOME -> HomeScreen()

                        DoloDestination.DOWNLOADS -> DownloadsScreen(
                            onOpenHome = { destinationName = DoloDestination.HOME.name },
                        )

                        DoloDestination.FILES -> FilesScreen(
                            onOpenHome = { destinationName = DoloDestination.HOME.name },
                        )

                        DoloDestination.SETTINGS -> SettingsScreen(
                            themeMode = themeMode,
                            onThemeModeChange = { themeModeName = it.name },
                        )
                    }
                }
            }
        }
    }
}
