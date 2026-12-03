package id.prasetyoaldo.dolo.data.repository

import id.prasetyoaldo.dolo.data.local.preferences.ThemePreferencesDataSource
import id.prasetyoaldo.dolo.domain.model.ThemeMode
import id.prasetyoaldo.dolo.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow

class SettingsRepositoryImpl(
    private val themePreferences: ThemePreferencesDataSource,
) : SettingsRepository {
    override fun observeThemeMode(): Flow<ThemeMode> = themePreferences.themeMode

    override suspend fun setThemeMode(themeMode: ThemeMode) {
        themePreferences.setThemeMode(themeMode)
    }
}
