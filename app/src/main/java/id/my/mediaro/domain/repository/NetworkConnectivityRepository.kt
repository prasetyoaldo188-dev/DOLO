package id.my.mediaro.domain.repository

import id.my.mediaro.domain.model.NetworkStatus
import kotlinx.coroutines.flow.StateFlow

interface NetworkConnectivityRepository {
    val status: StateFlow<NetworkStatus>
}
