package id.prasetyoaldo.dolo.data.network.connectivity

import android.net.NetworkCapabilities
import id.prasetyoaldo.dolo.domain.model.NetworkState
import id.prasetyoaldo.dolo.domain.model.NetworkStatus
import id.prasetyoaldo.dolo.domain.model.NetworkTransport

internal data class NetworkCapabilitiesSnapshot(
    val hasDefaultNetwork: Boolean,
    val hasInternetCapability: Boolean,
    val isValidated: Boolean,
    val isCaptivePortal: Boolean,
    val isMetered: Boolean?,
    val transports: Set<NetworkTransport>,
)

internal object NetworkStatusMapper {
    fun fromCapabilities(capabilities: NetworkCapabilities): NetworkStatus =
        map(
            NetworkCapabilitiesSnapshot(
                hasDefaultNetwork = true,
                hasInternetCapability = capabilities.hasCapability(
                    NetworkCapabilities.NET_CAPABILITY_INTERNET,
                ),
                isValidated = capabilities.hasCapability(
                    NetworkCapabilities.NET_CAPABILITY_VALIDATED,
                ),
                isCaptivePortal = capabilities.hasCapability(
                    NetworkCapabilities.NET_CAPABILITY_CAPTIVE_PORTAL,
                ),
                isMetered = !capabilities.hasCapability(
                    NetworkCapabilities.NET_CAPABILITY_NOT_METERED,
                ),
                transports = capabilities.toTransports(),
            ),
        )

    fun map(snapshot: NetworkCapabilitiesSnapshot): NetworkStatus {
        if (!snapshot.hasDefaultNetwork) {
            return NetworkStatus.offline()
        }

        val state = when {
            snapshot.isCaptivePortal -> NetworkState.CAPTIVE_PORTAL
            !snapshot.hasInternetCapability -> NetworkState.LOCAL_ONLY
            !snapshot.isValidated -> NetworkState.INTERNET_UNVERIFIED
            else -> NetworkState.ONLINE
        }

        return NetworkStatus(
            state = state,
            transports = snapshot.transports,
            isMetered = snapshot.isMetered,
        )
    }
}

private fun NetworkCapabilities.toTransports(): Set<NetworkTransport> = buildSet {
    if (hasTransport(NetworkCapabilities.TRANSPORT_WIFI)) {
        add(NetworkTransport.WIFI)
    }
    if (hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR)) {
        add(NetworkTransport.CELLULAR)
    }
    if (hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET)) {
        add(NetworkTransport.ETHERNET)
    }
    if (hasTransport(NetworkCapabilities.TRANSPORT_VPN)) {
        add(NetworkTransport.VPN)
    }
    if (hasTransport(NetworkCapabilities.TRANSPORT_BLUETOOTH)) {
        add(NetworkTransport.BLUETOOTH)
    }
    if (isEmpty()) {
        add(NetworkTransport.OTHER)
    }
}
