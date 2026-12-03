package id.prasetyoaldo.dolo.data.repository

import id.prasetyoaldo.dolo.data.network.connectivity.NetworkMonitor
import id.prasetyoaldo.dolo.domain.model.NetworkStatus
import id.prasetyoaldo.dolo.domain.repository.NetworkConnectivityRepository
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.stateIn

class NetworkConnectivityRepositoryImpl(
    monitor: NetworkMonitor,
    scope: CoroutineScope,
) : NetworkConnectivityRepository {
    override val status: StateFlow<NetworkStatus> = monitor.observe()
        .catch { throwable ->
            if (throwable is CancellationException) {
                throw throwable
            }
            emit(NetworkStatus.unknown())
        }
        .stateIn(
            scope = scope,
            started = SharingStarted.WhileSubscribed(stopTimeoutMillis = 5_000),
            initialValue = NetworkStatus.unknown(),
        )
}
