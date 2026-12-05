package id.prasetyoaldo.dolo.di

import android.content.Context
import id.prasetyoaldo.dolo.BuildConfig
import id.prasetyoaldo.dolo.data.download.DownloadCoordinator
import id.prasetyoaldo.dolo.data.download.crypto.KeystoreUrlCipher
import id.prasetyoaldo.dolo.data.download.engine.DownloadEngine
import id.prasetyoaldo.dolo.data.download.http.DownloadHttpClient
import id.prasetyoaldo.dolo.data.download.http.OkHttpDownloadTransport
import id.prasetyoaldo.dolo.data.download.notification.DownloadNotificationManager
import id.prasetyoaldo.dolo.data.download.scheduler.AndroidDownloadScheduler
import id.prasetyoaldo.dolo.data.download.storage.AndroidDownloadStorage
import id.prasetyoaldo.dolo.data.download.storage.DownloadFileExporter
import id.prasetyoaldo.dolo.data.local.database.DoloDatabase
import id.prasetyoaldo.dolo.data.local.preferences.ThemePreferencesDataSource
import id.prasetyoaldo.dolo.data.media.DrmDetector
import id.prasetyoaldo.dolo.data.media.EmbeddedJsonMediaParser
import id.prasetyoaldo.dolo.data.media.HtmlMediaMetadataParser
import id.prasetyoaldo.dolo.data.media.MediaCandidateDeduplicator
import id.prasetyoaldo.dolo.data.media.MediaCandidateFactory
import id.prasetyoaldo.dolo.data.media.MediaExtractionEngine
import id.prasetyoaldo.dolo.data.media.MediaFormatDetector
import id.prasetyoaldo.dolo.data.media.MediaUrlValidator
import id.prasetyoaldo.dolo.data.media.PlatformMediaExtractorRegistry
import id.prasetyoaldo.dolo.data.network.connectivity.AndroidNetworkMonitor
import id.prasetyoaldo.dolo.data.network.http.DoloHttpClient
import id.prasetyoaldo.dolo.data.repository.DownloadCleanupRepositoryImpl
import id.prasetyoaldo.dolo.data.repository.DownloadHistoryRepositoryImpl
import id.prasetyoaldo.dolo.data.repository.DownloadTaskRepositoryImpl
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
import id.prasetyoaldo.dolo.domain.repository.DownloadTaskRepository
import id.prasetyoaldo.dolo.domain.repository.NetworkConnectivityRepository
import id.prasetyoaldo.dolo.domain.repository.ScraperRepository
import id.prasetyoaldo.dolo.domain.repository.SettingsRepository
import id.prasetyoaldo.dolo.domain.repository.UrlDetectionRepository
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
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

    val downloadTaskRepository: DownloadTaskRepository = DownloadTaskRepositoryImpl(
        dao = database.downloadTaskDao(),
        urlCipher = KeystoreUrlCipher(),
    )

    val downloadNotificationManager = DownloadNotificationManager(applicationContext)
    private val downloadStorage = AndroidDownloadStorage(applicationContext)
    val downloadFileExporter = DownloadFileExporter(applicationContext)
    private val downloadScheduler = AndroidDownloadScheduler(applicationContext)
    val downloadCleanupRepository = DownloadCleanupRepositoryImpl(database.downloadCleanupDao())

    private val downloadEngine = DownloadEngine(
        repository = downloadTaskRepository,
        historyRepository = downloadHistoryRepository,
        storage = downloadStorage,
        transport = OkHttpDownloadTransport(DownloadHttpClient.create()),
        notifier = downloadNotificationManager,
        userAgent = "DOLO/${BuildConfig.VERSION_NAME} (+https://github.com/prasetyoaldo188-dev/DOLO)",
        cleanupRepository = downloadCleanupRepository,
    )

    val downloadCoordinator = DownloadCoordinator(
        repository = downloadTaskRepository,
        historyRepository = downloadHistoryRepository,
        storage = downloadStorage,
        scheduler = downloadScheduler,
        notifier = downloadNotificationManager,
        executor = downloadEngine,
        cleanupRepository = downloadCleanupRepository,
    )

    fun recoverDownloads() {
        applicationScope.launch {
            runCatching { downloadCoordinator.recoverInterrupted() }
        }
    }

    val settingsRepository: SettingsRepository = SettingsRepositoryImpl(themePreferences)

    val networkConnectivityRepository: NetworkConnectivityRepository =
        NetworkConnectivityRepositoryImpl(networkMonitor, applicationScope)

    val urlDetectionRepository: UrlDetectionRepository = UrlDetectionRepositoryImpl()

    val httpClient: OkHttpClient = DoloHttpClient.create()

    private val scraperHttpClient = ScraperHttpClient.create()
    private val htmlMetadataParser = HtmlMetadataParser()
    private val mediaExtractionEngine = MediaExtractionEngine(
        genericParser = HtmlMediaMetadataParser(htmlMetadataParser),
        extractorRegistry = PlatformMediaExtractorRegistry(EmbeddedJsonMediaParser()),
        candidateFactory = MediaCandidateFactory(
            urlValidator = MediaUrlValidator(),
            formatDetector = MediaFormatDetector(),
        ),
        deduplicator = MediaCandidateDeduplicator(),
        drmDetector = DrmDetector(),
    )

    val scraperRepository: ScraperRepository = ScraperRepositoryImpl(
        urlDetectionRepository = urlDetectionRepository,
        pageFetcher = SafeHttpFetcher(
            transport = OkHttpScraperTransport(scraperHttpClient),
        ),
        scraperRegistry = PlatformScraperRegistry(htmlMetadataParser),
        htmlMetadataParser = htmlMetadataParser,
        mediaExtractionEngine = mediaExtractionEngine,
    )
}
