package id.my.mediaro.data.network.connectivity

import id.my.mediaro.domain.model.NetworkStatus
import kotlinx.coroutines.flow.Flow

interface NetworkMonitor {
    fun observe(): Flow<NetworkStatus>
}
