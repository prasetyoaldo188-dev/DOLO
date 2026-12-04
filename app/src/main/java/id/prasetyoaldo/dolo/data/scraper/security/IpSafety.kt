package id.prasetyoaldo.dolo.data.scraper.security

import java.net.Inet4Address
import java.net.Inet6Address
import java.net.InetAddress

object IpSafety {
    fun isPublic(address: InetAddress): Boolean {
        if (address.isAnyLocalAddress ||
            address.isLoopbackAddress ||
            address.isLinkLocalAddress ||
            address.isSiteLocalAddress ||
            address.isMulticastAddress
        ) {
            return false
        }

        return when (address) {
            is Inet4Address -> isPublicIpv4(address.address)
            is Inet6Address -> isPublicIpv6(address.address)
            else -> false
        }
    }

    fun isPublicIpv4(bytes: ByteArray): Boolean {
        if (bytes.size != 4) return false
        val first = bytes[0].toInt() and 0xFF
        val second = bytes[1].toInt() and 0xFF
        val third = bytes[2].toInt() and 0xFF

        return when {
            first == 0 -> false
            first == 10 -> false
            first == 127 -> false
            first == 169 && second == 254 -> false
            first == 172 && second in 16..31 -> false
            first == 192 && second == 0 && third == 0 -> false
            first == 192 && second == 0 && third == 2 -> false
            first == 192 && second == 31 && third == 196 -> false
            first == 192 && second == 52 && third == 193 -> false
            first == 192 && second == 88 && third == 99 -> false
            first == 192 && second == 168 -> false
            first == 192 && second == 175 && third == 48 -> false
            first == 198 && second in 18..19 -> false
            first == 198 && second == 51 && third == 100 -> false
            first == 203 && second == 0 && third == 113 -> false
            first == 100 && second in 64..127 -> false
            first >= 224 -> false
            else -> true
        }
    }

    fun isPublicIpv6(bytes: ByteArray): Boolean {
        if (bytes.size != 16) return false
        if (isIpv4Mapped(bytes)) return false
        nat64Ipv4(bytes)?.let { return isPublicIpv4(it) }
        if (!isGlobalUnicast(bytes)) return false
        return Ipv6AllocationPolicy.isAllowed(bytes)
    }

    private fun isGlobalUnicast(bytes: ByteArray): Boolean =
        (bytes[0].toInt() and 0xE0) == 0x20

    private fun isIpv4Mapped(bytes: ByteArray): Boolean =
        bytes.take(10).all { it == 0.toByte() } &&
            bytes[10] == 0xFF.toByte() &&
            bytes[11] == 0xFF.toByte()

    private fun nat64Ipv4(bytes: ByteArray): ByteArray? {
        if (bytes.size != 16) return null
        if (!bytes.copyOfRange(0, 4).contentEquals(NAT64_WELL_KNOWN_PREFIX)) return null
        if (bytes.copyOfRange(4, 12).any { it != 0.toByte() }) return null
        return bytes.copyOfRange(12, 16)
    }

    private val NAT64_WELL_KNOWN_PREFIX = byteArrayOf(
        0x00,
        0x64,
        0xFF.toByte(),
        0x9B.toByte(),
    )
}
