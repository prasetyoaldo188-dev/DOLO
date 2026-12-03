package id.prasetyoaldo.dolo.di

import android.content.Context
import id.prasetyoaldo.dolo.data.local.database.DoloDatabase
import id.prasetyoaldo.dolo.data.local.preferences.ThemePreferencesDataSource
import id.prasetyoaldo.dolo.data.repository.DownloadHistoryRepositoryImpl
import id.prasetyoaldo.dolo.data.repository.SettingsRepositoryImpl
import id.prasetyoaldo.dolo.domain.repository.DownloadHistoryRepository
import id.prasetyoaldo.dolo.domain.repository.SettingsRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob

class AppContainer(context: Context) {
    private val applicationContext = context.applicationContext
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val database = DoloDatabase.create(applicationContext)
    private val themePreferences = ThemePreferencesDataSource(
        ThemePreferencesDataSource.createDataStore(applicationContext, applicationScope),
    )

    val downloadHistoryRepository: DownloadHistoryRepository =
        DownloadHistoryRepositoryImpl(database.downloadHistoryDao())

    val settingsRepository: SettingsRepository = SettingsRepositoryImpl(themePreferences)
}
