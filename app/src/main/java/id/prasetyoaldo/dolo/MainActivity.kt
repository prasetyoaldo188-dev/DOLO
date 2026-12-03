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

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val container = (application as DoloApplication).container
        sharedUrlText.value = SharedTextExtractor.extractText(this, intent)
        setContent {
            DoloApp(
                settingsRepository = container.settingsRepository,
                networkConnectivityRepository = container.networkConnectivityRepository,
                urlDetectionRepository = container.urlDetectionRepository,
                scraperRepository = container.scraperRepository,
                sharedUrlText = sharedUrlText.value,
                onSharedUrlConsumed = {
                    sharedUrlText.value = null
                    SharedTextExtractor.consume(intent)
                },
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        sharedUrlText.value = SharedTextExtractor.extractText(this, intent)
    }
}
