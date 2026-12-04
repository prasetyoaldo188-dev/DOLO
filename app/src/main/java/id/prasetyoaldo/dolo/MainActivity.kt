package id.prasetyoaldo.dolo

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.mutableStateOf
import id.prasetyoaldo.dolo.data.url.SharedTextExtractor
import id.prasetyoaldo.dolo.ui.DoloApp

class MainActivity : ComponentActivity() {
    private val sharedUrlText = mutableStateOf<String?>(null)
    private val requestedDestination = mutableStateOf<String?>(null)
    private val requestedDownloadTaskId = mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as DoloApplication).container
        sharedUrlText.value = SharedTextExtractor.extractText(this, intent)
        requestedDestination.value = intent.getStringExtra(EXTRA_DESTINATION)
        requestedDownloadTaskId.value = intent.getStringExtra(EXTRA_DOWNLOAD_TASK_ID)
        setContent {
            DoloApp(
                settingsRepository = container.settingsRepository,
                networkConnectivityRepository = container.networkConnectivityRepository,
                urlDetectionRepository = container.urlDetectionRepository,
                scraperRepository = container.scraperRepository,
                downloadTaskRepository = container.downloadTaskRepository,
                downloadHistoryRepository = container.downloadHistoryRepository,
                downloadCoordinator = container.downloadCoordinator,
                downloadFileExporter = container.downloadFileExporter,
                sharedUrlText = sharedUrlText.value,
                onSharedUrlConsumed = {
                    sharedUrlText.value = null
                    SharedTextExtractor.consume(intent)
                },
                requestedDestination = requestedDestination.value,
                requestedDownloadTaskId = requestedDownloadTaskId.value,
                onDestinationConsumed = {
                    requestedDestination.value = null
                    requestedDownloadTaskId.value = null
                },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        sharedUrlText.value = SharedTextExtractor.extractText(this, intent)
        requestedDestination.value = intent.getStringExtra(EXTRA_DESTINATION)
        requestedDownloadTaskId.value = intent.getStringExtra(EXTRA_DOWNLOAD_TASK_ID)
    }

    companion object {
        const val EXTRA_DESTINATION = "dolo.extra.destination"
        const val EXTRA_DOWNLOAD_TASK_ID = "dolo.extra.download_task_id"
    }
}
