package id.prasetyoaldo.dolo.ui.components

import androidx.annotation.StringRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import id.prasetyoaldo.dolo.R
import id.prasetyoaldo.dolo.domain.model.NetworkState
import id.prasetyoaldo.dolo.domain.model.NetworkStatus
import id.prasetyoaldo.dolo.domain.model.NetworkTransport

@Composable
fun DoloConnectivityStatus(
    status: NetworkStatus,
    modifier: Modifier = Modifier,
) {
    val appearance = statusAppearance(status.state)
    val detail = connectivityDetail(status)

    Column(modifier = modifier) {
        Surface(
            shape = CircleShape,
            color = appearance.containerColor,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        ) {
            Row(
                modifier = Modifier
                    .heightIn(min = 32.dp)
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Box(
                    modifier = Modifier
                        .size(8.dp)
                        .background(appearance.indicatorColor, CircleShape),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(appearance.labelRes),
                    style = MaterialTheme.typography.labelMedium,
                    color = appearance.contentColor,
                )
            }
        }

        if (detail != null) {
            Spacer(modifier = Modifier.size(6.dp))
            Text(
                text = detail,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun connectivityDetail(status: NetworkStatus): String? {
    val parts = mutableListOf<String>()
    for (transport in status.transports.sortedBy { it.ordinal }) {
        parts += stringResource(transportLabelRes(transport))
    }
    when (status.isMetered) {
        true -> parts += stringResource(R.string.network_metered)
        false -> parts += stringResource(R.string.network_unmetered)
        null -> Unit
    }
    return parts.takeIf { it.isNotEmpty() }?.joinToString(" · ")
}

@StringRes
private fun transportLabelRes(transport: NetworkTransport): Int = when (transport) {
    NetworkTransport.WIFI -> R.string.network_transport_wifi
    NetworkTransport.CELLULAR -> R.string.network_transport_cellular
    NetworkTransport.ETHERNET -> R.string.network_transport_ethernet
    NetworkTransport.VPN -> R.string.network_transport_vpn
    NetworkTransport.BLUETOOTH -> R.string.network_transport_bluetooth
    NetworkTransport.OTHER -> R.string.network_transport_other
    NetworkTransport.UNKNOWN -> R.string.network_transport_unknown
}

@Composable
private fun statusAppearance(state: NetworkState): ConnectivityAppearance = when (state) {
    NetworkState.UNKNOWN -> ConnectivityAppearance(
        labelRes = R.string.network_status_unknown,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        indicatorColor = MaterialTheme.colorScheme.outline,
    )

    NetworkState.OFFLINE -> ConnectivityAppearance(
        labelRes = R.string.network_status_offline,
        containerColor = MaterialTheme.colorScheme.errorContainer,
        contentColor = MaterialTheme.colorScheme.onErrorContainer,
        indicatorColor = MaterialTheme.colorScheme.error,
    )

    NetworkState.LOCAL_ONLY -> ConnectivityAppearance(
        labelRes = R.string.network_status_local_only,
        containerColor = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
        indicatorColor = MaterialTheme.colorScheme.secondary,
    )

    NetworkState.INTERNET_UNVERIFIED -> ConnectivityAppearance(
        labelRes = R.string.network_status_unverified,
        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        indicatorColor = MaterialTheme.colorScheme.tertiary,
    )

    NetworkState.CAPTIVE_PORTAL -> ConnectivityAppearance(
        labelRes = R.string.network_status_captive_portal,
        containerColor = MaterialTheme.colorScheme.tertiaryContainer,
        contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
        indicatorColor = MaterialTheme.colorScheme.tertiary,
    )

    NetworkState.ONLINE -> ConnectivityAppearance(
        labelRes = R.string.network_status_online,
        containerColor = MaterialTheme.colorScheme.primaryContainer,
        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
        indicatorColor = MaterialTheme.colorScheme.primary,
    )
}

private data class ConnectivityAppearance(
    @StringRes val labelRes: Int,
    val containerColor: Color,
    val contentColor: Color,
    val indicatorColor: Color,
)
