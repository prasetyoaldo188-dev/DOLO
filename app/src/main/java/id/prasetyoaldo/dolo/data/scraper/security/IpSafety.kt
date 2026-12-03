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
        if (isIpv4Mapped(bytes)) return false
        if (!isGlobalUnicast(bytes)) return false
        if (isSpecialPurposeIpv6(bytes)) return false
        return true
    }

    private fun isGlobalUnicast(bytes: ByteArray): Boolean =
        (bytes[0].toInt() and 0xE0) == 0x20

    private fun isSpecialPurposeIpv6(bytes: ByteArray): Boolean =
        hasPrefix(bytes, 23, 0x20, 0x01, 0x00) ||
            hasPrefix(bytes, 16, 0x20, 0x02) ||
            hasPrefix(bytes, 32, 0x20, 0x01, 0x0D, 0xB8) ||
            hasPrefix(bytes, 20, 0x3F, 0xFF, 0x00) ||
            hasPrefix(bytes, 48, 0x26, 0x20, 0x00, 0x4F, 0x80, 0x00)

    private fun hasPrefix(bytes: ByteArray, prefixBits: Int, vararg prefix: Int): Boolean {
        val fullBytes = prefixBits / 8
        val remainingBits = prefixBits % 8
        val requiredBytes = fullBytes + if (remainingBits == 0) 0 else 1
        if (prefix.size < requiredBytes) return false

        for (index in 0 until fullBytes) {
            if ((bytes[index].toInt() and 0xFF) != prefix[index]) return false
        }
        if (remainingBits != 0) {
            val mask = (0xFF shl (8 - remainingBits)) and 0xFF
            val actual = bytes[fullBytes].toInt() and 0xFF
            if ((actual and mask) != (prefix[fullBytes] and mask)) return false
        }
        return true
    }

    private fun isIpv4Mapped(bytes: ByteArray): Boolean =
        bytes.take(10).all { it == 0.toByte() } &&
            bytes[10] == 0xFF.toByte() &&
            bytes[11] == 0xFF.toByte()
}
