package id.prasetyoaldo.dolo.data.network.connectivity

import android.net.NetworkCapabilities
import androidx.test.ext.junit.runners.AndroidJUnit4
import id.prasetyoaldo.dolo.domain.model.NetworkState
import id.prasetyoaldo.dolo.domain.model.NetworkTransport
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Shadows
import org.robolectric.shadows.ShadowNetworkCapabilities

@RunWith(AndroidJUnit4::class)
class NetworkStatusMapperTest {

    @Test
    fun missingDefaultNetworkIsOfflineWithoutDetails() {
        val status = NetworkStatusMapper.map(
            snapshot(
                hasDefaultNetwork = false,
                transports = setOf(NetworkTransport.WIFI),
                isMetered = false,
            ),
        )

        assertEquals(NetworkState.OFFLINE, status.state)
        assertTrue(status.transports.isEmpty())
        assertNull(status.isMetered)
    }

    @Test
    fun captivePortalTakesPrecedence() {
        val status = NetworkStatusMapper.map(
            snapshot(isCaptivePortal = true, isValidated = false),
        )

        assertEquals(NetworkState.CAPTIVE_PORTAL, status.state)
    }

    @Test
    fun networkWithoutInternetCapabilityIsLocalOnly() {
        val status = NetworkStatusMapper.map(
            snapshot(hasInternetCapability = false, isValidated = false),
        )

        assertEquals(NetworkState.LOCAL_ONLY, status.state)
    }

    @Test
    fun internetWithoutValidationIsUnverified() {
        val status = NetworkStatusMapper.map(
            snapshot(hasInternetCapability = true, isValidated = false),
        )

        assertEquals(NetworkState.INTERNET_UNVERIFIED, status.state)
    }

    @Test
    fun internetWithValidationIsOnline() {
        val status = NetworkStatusMapper.map(
            snapshot(hasInternetCapability = true, isValidated = true),
        )

        assertEquals(NetworkState.ONLINE, status.state)
    }

    @Test
    fun mapsTransportsAndMeteringFromCapabilities() {
        val capabilities = ShadowNetworkCapabilities.newInstance()
        val shadow = Shadows.shadowOf(capabilities)
        shadow.addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        shadow.addCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
        shadow.addCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
        shadow.addTransportType(NetworkCapabilities.TRANSPORT_WIFI)
        shadow.addTransportType(NetworkCapabilities.TRANSPORT_VPN)

        val status = NetworkStatusMapper.fromCapabilities(capabilities)

        assertEquals(NetworkState.ONLINE, status.state)
        assertEquals(
            setOf(NetworkTransport.WIFI, NetworkTransport.VPN),
            status.transports,
        )
        assertFalse(status.isMetered!!)
    }

    @Test
    fun unknownTransportFallsBackToOther() {
        val capabilities = ShadowNetworkCapabilities.newInstance()
        val shadow = Shadows.shadowOf(capabilities)
        shadow.addCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        shadow.addCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)

        val status = NetworkStatusMapper.fromCapabilities(capabilities)

        assertEquals(setOf(NetworkTransport.OTHER), status.transports)
    }

    private fun snapshot(
        hasDefaultNetwork: Boolean = true,
        hasInternetCapability: Boolean = true,
        isValidated: Boolean = true,
        isCaptivePortal: Boolean = false,
        isMetered: Boolean? = false,
        transports: Set<NetworkTransport> = setOf(NetworkTransport.WIFI),
    ) = NetworkCapabilitiesSnapshot(
        hasDefaultNetwork = hasDefaultNetwork,
        hasInternetCapability = hasInternetCapability,
        isValidated = isValidated,
        isCaptivePortal = isCaptivePortal,
        isMetered = isMetered,
        transports = transports,
    )
}
