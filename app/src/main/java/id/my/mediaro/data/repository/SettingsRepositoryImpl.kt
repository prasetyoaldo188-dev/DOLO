package id.my.mediaro.data.repository

import id.my.mediaro.data.local.preferences.ThemePreferencesDataSource
import id.my.mediaro.domain.model.ThemeMode
import id.my.mediaro.domain.repository.SettingsRepository
import kotlinx.coroutines.flow.Flow

class SettingsRepositoryImpl(
    private val themePreferences: ThemePreferencesDataSource,
) : SettingsRepository {
    override fun observeThemeMode(): Flow<ThemeMode> = themePreferences.themeMode

    override suspend fun setThemeMode(themeMode: ThemeMode) {
        themePreferences.setThemeMode(themeMode)
    }
}
