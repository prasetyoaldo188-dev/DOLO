package id.prasetyoaldo.dolo.data.network.connectivity

import android.content.Context
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import id.prasetyoaldo.dolo.domain.model.NetworkStatus
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow

class AndroidNetworkMonitor(
    context: Context,
) : NetworkMonitor {
    private val applicationContext = context.applicationContext

    override fun observe(): Flow<NetworkStatus> = callbackFlow {
        val connectivityManager =
            applicationContext.getSystemService(ConnectivityManager::class.java)
        if (connectivityManager == null) {
            trySend(NetworkStatus.unknown())
            awaitClose()
            return@callbackFlow
        }

        val callback = object : ConnectivityManager.NetworkCallback() {
            override fun onAvailable(network: Network) {
                trySend(currentStatus(connectivityManager))
            }

            override fun onCapabilitiesChanged(
                network: Network,
                networkCapabilities: NetworkCapabilities,
            ) {
                trySend(NetworkStatusMapper.fromCapabilities(networkCapabilities))
            }

            override fun onLost(network: Network) {
                trySend(currentStatus(connectivityManager))
            }
        }

        val registered = try {
            connectivityManager.registerDefaultNetworkCallback(callback)
            true
        } catch (_: SecurityException) {
            false
        }

        trySend(
            if (registered) {
                currentStatus(connectivityManager)
            } else {
                NetworkStatus.unknown()
            },
        )

        awaitClose {
            if (registered) {
                runCatching { connectivityManager.unregisterNetworkCallback(callback) }
            }
        }
    }

    private fun currentStatus(connectivityManager: ConnectivityManager): NetworkStatus {
        val network = connectivityManager.activeNetwork ?: return NetworkStatus.offline()
        val capabilities = connectivityManager.getNetworkCapabilities(network)
            ?: return NetworkStatus.unknown()
        return NetworkStatusMapper.fromCapabilities(capabilities)
    }
}
