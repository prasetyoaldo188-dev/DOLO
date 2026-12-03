package id.prasetyoaldo.dolo.data.network.connectivity

import id.prasetyoaldo.dolo.domain.model.NetworkStatus
import kotlinx.coroutines.flow.Flow

interface NetworkMonitor {
    fun observe(): Flow<NetworkStatus>
}
