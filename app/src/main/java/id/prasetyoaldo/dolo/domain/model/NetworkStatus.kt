package id.prasetyoaldo.dolo.domain.model

enum class NetworkState {
    UNKNOWN,
    OFFLINE,
    LOCAL_ONLY,
    INTERNET_UNVERIFIED,
    CAPTIVE_PORTAL,
    ONLINE,
}

enum class NetworkTransport {
    WIFI,
    CELLULAR,
    ETHERNET,
    VPN,
    BLUETOOTH,
    OTHER,
    UNKNOWN,
}

data class NetworkStatus(
    val state: NetworkState,
    val transports: Set<NetworkTransport> = emptySet(),
    val isMetered: Boolean? = null,
) {
    companion object {
        fun unknown() = NetworkStatus(state = NetworkState.UNKNOWN)

        fun offline() = NetworkStatus(state = NetworkState.OFFLINE)
    }
}
