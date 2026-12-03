package id.prasetyoaldo.dolo.domain.repository

import id.prasetyoaldo.dolo.domain.model.NetworkStatus
import kotlinx.coroutines.flow.StateFlow

interface NetworkConnectivityRepository {
    val status: StateFlow<NetworkStatus>
}
