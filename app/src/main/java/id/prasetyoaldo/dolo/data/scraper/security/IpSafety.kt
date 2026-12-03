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
            first == 192 && second == 88 && third == 99 -> false
            first == 192 && second == 168 -> false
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
        val first = bytes[0].toInt() and 0xFF
        val second = bytes[1].toInt() and 0xFF

        if (bytes.take(12).all { it == 0.toByte() }) return false
        if (first == 0xFE && (second and 0xC0) in setOf(0x80, 0xC0)) return false
        if ((first and 0xFE) == 0xFC) return false
        if (first == 0xFF) return false
        if (isIpv4Mapped(bytes)) return isPublicIpv4(bytes.copyOfRange(12, 16))
        if (isDocumentationIpv6(bytes)) return false
        if (isTeredo(bytes)) return false
        if (isNat64(bytes)) return false

        return true
    }

    private fun isIpv4Mapped(bytes: ByteArray): Boolean =
        bytes.take(10).all { it == 0.toByte() } &&
            bytes[10] == 0xFF.toByte() &&
            bytes[11] == 0xFF.toByte()

    private fun isDocumentationIpv6(bytes: ByteArray): Boolean =
        bytes[0] == 0x20.toByte() &&
            bytes[1] == 0x01.toByte() &&
            bytes[2] == 0x0D.toByte() &&
            bytes[3] == 0xB8.toByte()

    private fun isTeredo(bytes: ByteArray): Boolean =
        bytes[0] == 0x20.toByte() &&
            bytes[1] == 0x01.toByte() &&
            bytes[2] == 0x00.toByte() &&
            bytes[3] == 0x00.toByte()

    private fun isNat64(bytes: ByteArray): Boolean =
        bytes[0] == 0x00.toByte() &&
            bytes[1] == 0x64.toByte() &&
            bytes[2] == 0xFF.toByte() &&
            bytes[3] == 0x9B.toByte()
}
