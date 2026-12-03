package id.prasetyoaldo.dolo.data.scraper.security

internal class Ipv6Prefix(
    private val prefixBits: Int,
    vararg prefixBytes: Int,
) {
    private val prefix: ByteArray

    init {
        require(prefixBits in 1..128)
        val requiredBytes = (prefixBits + 7) / 8
        require(prefixBytes.size == requiredBytes)
        require(prefixBytes.all { it in 0..0xFF })
        prefix = ByteArray(prefixBytes.size) { prefixBytes[it].toByte() }
    }

    fun matches(address: ByteArray): Boolean {
        if (address.size != 16) return false

        val fullBytes = prefixBits / 8
        for (index in 0 until fullBytes) {
            if (address[index] != prefix[index]) return false
        }

        val remainingBits = prefixBits % 8
        if (remainingBits == 0) return true

        val mask = (0xFF shl (8 - remainingBits)) and 0xFF
        val actual = address[fullBytes].toInt() and 0xFF
        val expected = prefix[fullBytes].toInt() and 0xFF
        return (actual and mask) == (expected and mask)
    }
}

internal object Ipv6AllocationPolicy {
    private val allowedPrefixes = listOf(
        Ipv6Prefix(23, 0x20, 0x01, 0x02),
        Ipv6Prefix(23, 0x20, 0x01, 0x04),
        Ipv6Prefix(23, 0x20, 0x01, 0x06),
        Ipv6Prefix(22, 0x20, 0x01, 0x08),
        Ipv6Prefix(23, 0x20, 0x01, 0x0C),
        Ipv6Prefix(23, 0x20, 0x01, 0x0E),
        Ipv6Prefix(23, 0x20, 0x01, 0x12),
        Ipv6Prefix(22, 0x20, 0x01, 0x14),
        Ipv6Prefix(23, 0x20, 0x01, 0x18),
        Ipv6Prefix(23, 0x20, 0x01, 0x1A),
        Ipv6Prefix(22, 0x20, 0x01, 0x1C),
        Ipv6Prefix(19, 0x20, 0x01, 0x20),
        Ipv6Prefix(23, 0x20, 0x01, 0x40),
        Ipv6Prefix(23, 0x20, 0x01, 0x42),
        Ipv6Prefix(23, 0x20, 0x01, 0x44),
        Ipv6Prefix(23, 0x20, 0x01, 0x46),
        Ipv6Prefix(23, 0x20, 0x01, 0x48),
        Ipv6Prefix(23, 0x20, 0x01, 0x4A),
        Ipv6Prefix(23, 0x20, 0x01, 0x4C),
        Ipv6Prefix(20, 0x20, 0x01, 0x50),
        Ipv6Prefix(19, 0x20, 0x01, 0x80),
        Ipv6Prefix(20, 0x20, 0x01, 0xA0),
        Ipv6Prefix(20, 0x20, 0x01, 0xB0),
        Ipv6Prefix(18, 0x20, 0x03, 0x00),
        Ipv6Prefix(12, 0x24, 0x00),
        Ipv6Prefix(12, 0x24, 0x10),
        Ipv6Prefix(12, 0x26, 0x00),
        Ipv6Prefix(23, 0x26, 0x10, 0x00),
        Ipv6Prefix(23, 0x26, 0x20, 0x00),
        Ipv6Prefix(12, 0x26, 0x30),
        Ipv6Prefix(12, 0x28, 0x00),
        Ipv6Prefix(12, 0x2A, 0x00),
        Ipv6Prefix(12, 0x2A, 0x10),
        Ipv6Prefix(12, 0x2C, 0x00),
    )

    private val deniedPrefixes = listOf(
        Ipv6Prefix(23, 0x20, 0x01, 0x00),
        Ipv6Prefix(32, 0x20, 0x01, 0x0D, 0xB8),
        Ipv6Prefix(16, 0x20, 0x02),
        Ipv6Prefix(20, 0x3F, 0xFF, 0x00),
        Ipv6Prefix(48, 0x26, 0x20, 0x00, 0x4F, 0x80, 0x00),
        Ipv6Prefix(96, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0x00, 0xFF, 0xFF),
    )

    fun isAllowed(bytes: ByteArray): Boolean {
        if (bytes.size != 16) return false
        if (deniedPrefixes.any { it.matches(bytes) }) return false
        return allowedPrefixes.any { it.matches(bytes) }
    }
}
