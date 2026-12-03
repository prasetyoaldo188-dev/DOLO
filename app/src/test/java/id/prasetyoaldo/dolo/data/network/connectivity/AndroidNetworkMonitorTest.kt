package id.prasetyoaldo.dolo.data.network.connectivity

import android.content.Context
import android.net.ConnectivityManager
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows

@OptIn(ExperimentalCoroutinesApi::class)
@RunWith(AndroidJUnit4::class)
class AndroidNetworkMonitorTest {

    @Test
    fun registersAndUnregistersOneDefaultNetworkCallback() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val connectivityManager = requireNotNull(
            context.getSystemService(ConnectivityManager::class.java),
        )
        val shadow = Shadows.shadowOf(connectivityManager)
        val monitor = AndroidNetworkMonitor(context)

        val job = launch(UnconfinedTestDispatcher(testScheduler)) {
            monitor.observe().collect {}
        }
        runCurrent()
        assertEquals(1, shadow.networkCallbacks.size)

        job.cancelAndJoin()

        assertEquals(0, shadow.networkCallbacks.size)
    }
}
