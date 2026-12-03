package id.prasetyoaldo.dolo.di

import android.content.Context
import id.prasetyoaldo.dolo.data.local.database.DoloDatabase
import id.prasetyoaldo.dolo.data.local.preferences.ThemePreferencesDataSource
import id.prasetyoaldo.dolo.data.network.connectivity.AndroidNetworkMonitor
import id.prasetyoaldo.dolo.data.network.http.DoloHttpClient
import id.prasetyoaldo.dolo.data.repository.DownloadHistoryRepositoryImpl
import id.prasetyoaldo.dolo.data.repository.NetworkConnectivityRepositoryImpl
import id.prasetyoaldo.dolo.data.repository.SettingsRepositoryImpl
import id.prasetyoaldo.dolo.data.scraper.ScraperRepositoryImpl
import id.prasetyoaldo.dolo.data.scraper.adapter.PlatformScraperRegistry
import id.prasetyoaldo.dolo.data.scraper.fetch.SafeHttpFetcher
import id.prasetyoaldo.dolo.data.scraper.parser.HtmlMetadataParser
import id.prasetyoaldo.dolo.data.scraper.transport.OkHttpScraperTransport
import id.prasetyoaldo.dolo.data.scraper.transport.ScraperHttpClient
import id.prasetyoaldo.dolo.data.url.UrlDetectionRepositoryImpl
import id.prasetyoaldo.dolo.domain.repository.DownloadHistoryRepository
import id.prasetyoaldo.dolo.domain.repository.NetworkConnectivityRepository
import id.prasetyoaldo.dolo.domain.repository.ScraperRepository
import id.prasetyoaldo.dolo.domain.repository.SettingsRepository
import id.prasetyoaldo.dolo.domain.repository.UrlDetectionRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import okhttp3.OkHttpClient

class AppContainer(context: Context) {
    private val applicationContext = context.applicationContext
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val database = DoloDatabase.create(applicationContext)
    private val themePreferences = ThemePreferencesDataSource(
        ThemePreferencesDataSource.createDataStore(applicationContext, applicationScope),
    )
    private val networkMonitor = AndroidNetworkMonitor(applicationContext)

    val downloadHistoryRepository: DownloadHistoryRepository =
        DownloadHistoryRepositoryImpl(database.downloadHistoryDao())

    val settingsRepository: SettingsRepository = SettingsRepositoryImpl(themePreferences)

    val networkConnectivityRepository: NetworkConnectivityRepository =
        NetworkConnectivityRepositoryImpl(networkMonitor, applicationScope)

    val urlDetectionRepository: UrlDetectionRepository = UrlDetectionRepositoryImpl()

    val httpClient: OkHttpClient = DoloHttpClient.create()

    private val scraperHttpClient = ScraperHttpClient.create()
    private val htmlMetadataParser = HtmlMetadataParser()

    val scraperRepository: ScraperRepository = ScraperRepositoryImpl(
        urlDetectionRepository = urlDetectionRepository,
        pageFetcher = SafeHttpFetcher(
            transport = OkHttpScraperTransport(scraperHttpClient),
        ),
        scraperRegistry = PlatformScraperRegistry(htmlMetadataParser),
    )
}
