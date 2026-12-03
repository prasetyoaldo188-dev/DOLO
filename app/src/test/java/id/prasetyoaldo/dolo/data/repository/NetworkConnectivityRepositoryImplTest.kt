package id.prasetyoaldo.dolo.data.repository

import id.prasetyoaldo.dolo.data.network.connectivity.NetworkMonitor
import id.prasetyoaldo.dolo.domain.model.NetworkState
import id.prasetyoaldo.dolo.domain.model.NetworkStatus
import id.prasetyoaldo.dolo.domain.model.NetworkTransport
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class NetworkConnectivityRepositoryImplTest {

    @Test
    fun exposesInitialUnknownAndThenMonitorStatus() = runTest {
        val monitor = FakeNetworkMonitor()
        val repository = NetworkConnectivityRepositoryImpl(monitor, backgroundScope)
        val job = launch(UnconfinedTestDispatcher(testScheduler)) {
            repository.status.collect {}
        }
        runCurrent()
        assertEquals(NetworkState.UNKNOWN, repository.status.value.state)

        val online = NetworkStatus(
            state = NetworkState.ONLINE,
            transports = setOf(NetworkTransport.WIFI),
            isMetered = false,
        )
        monitor.statuses.emit(online)
        runCurrent()

        assertEquals(online, repository.status.value)
        job.cancelAndJoin()
    }

    private class FakeNetworkMonitor : NetworkMonitor {
        val statuses = MutableSharedFlow<NetworkStatus>(replay = 1)

        override fun observe(): Flow<NetworkStatus> = statuses
    }
}
