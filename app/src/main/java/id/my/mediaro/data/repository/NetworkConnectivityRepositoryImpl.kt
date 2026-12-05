package id.my.mediaro.data.repository

import id.my.mediaro.data.network.connectivity.NetworkMonitor
import id.my.mediaro.domain.model.NetworkStatus
import id.my.mediaro.domain.repository.NetworkConnectivityRepository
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
