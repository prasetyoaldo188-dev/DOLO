package id.prasetyoaldo.dolo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import id.prasetyoaldo.dolo.ui.DoloApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val settingsRepository =
            (application as DoloApplication).container.settingsRepository
        setContent {
            DoloApp(settingsRepository = settingsRepository)
        }
    }
}
