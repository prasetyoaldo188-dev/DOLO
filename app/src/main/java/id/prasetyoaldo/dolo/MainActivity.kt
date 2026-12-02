package id.prasetyoaldo.dolo

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import id.prasetyoaldo.dolo.ui.home.HomeScreen
import id.prasetyoaldo.dolo.ui.theme.DoloTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            DoloTheme {
                HomeScreen()
            }
        }
    }
}
