package id.prasetyoaldo.dolo.data.scraper.security

import java.net.Inet6Address
import java.net.InetAddress
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class IpSafetyTest {
    @Test
    fun acceptsPublicIpv4Addresses() {
        assertTrue(IpSafety.isPublic(address(8, 8, 8, 8)))
        assertTrue(IpSafety.isPublic(address(1, 1, 1, 1)))
    }

    @Test
    fun rejectsPrivateAndSpecialIpv4Addresses() {
        listOf(
            address(0, 0, 0, 0),
            address(10, 0, 0, 1),
            address(100, 64, 0, 1),
            address(127, 0, 0, 1),
            address(169, 254, 1, 1),
            address(172, 16, 0, 1),
            address(192, 0, 0, 1),
            address(192, 0, 2, 1),
            address(192, 88, 99, 1),
            address(192, 168, 1, 1),
            address(198, 18, 0, 1),
            address(198, 51, 100, 1),
            address(203, 0, 113, 1),
            address(224, 0, 0, 1),
            address(255, 255, 255, 255),
        ).forEach { address ->
            assertFalse(address.toString(), IpSafety.isPublic(address))
        }
    }

    @Test
    fun acceptsGlobalUnicastIpv6Addresses() {
        listOf(
            "2001:4860:4860::8888",
            "2606:4700:4700::1111",
            "2404:6800:4003::1",
        ).forEach { raw ->
            assertTrue(raw, IpSafety.isPublic(InetAddress.getByName(raw)))
        }
    }

    @Test
    fun rejectsIpv6OutsideGlobalUnicast() {
        listOf(
            "::",
            "::1",
            "100::1",
            "4000::1",
            "5f00::1",
            "fc00::1",
            "fe80::1",
            "fec0::1",
            "ff02::1",
        ).forEach { raw ->
            assertFalse(raw, IpSafety.isPublic(InetAddress.getByName(raw)))
        }
    }

    @Test
    fun rejectsSpecialPurposeIpv6Prefixes() {
        listOf(
            "2001::1",
            "2001:2::1",
            "2001:db8::1",
            "2002::1",
            "3fff::1",
            "2620:4f:8000::1",
        ).forEach { raw ->
            assertFalse(raw, IpSafety.isPublic(InetAddress.getByName(raw)))
        }
    }

    @Test
    fun rejectsIpv4MappedIpv6Addresses() {
        listOf(
            mappedIpv4(192, 168, 1, 1),
            mappedIpv4(8, 8, 8, 8),
        ).forEach { bytes ->
            assertFalse(IpSafety.isPublicIpv6(bytes))
            assertFalse(IpSafety.isPublic(Inet6Address.getByAddress(null, bytes, 0)))
        }
    }

    @Test
    fun rejectsMalformedIpv6BytesWithoutCrashing() {
        listOf(
            ByteArray(0),
            ByteArray(15),
            ByteArray(17),
        ).forEach { bytes ->
            assertFalse(IpSafety.isPublicIpv6(bytes))
        }
    }

    private fun address(a: Int, b: Int, c: Int, d: Int): InetAddress =
        InetAddress.getByAddress(byteArrayOf(a.toByte(), b.toByte(), c.toByte(), d.toByte()))

    private fun mappedIpv4(a: Int, b: Int, c: Int, d: Int): ByteArray =
        ByteArray(16).also { bytes ->
            bytes[10] = 0xFF.toByte()
            bytes[11] = 0xFF.toByte()
            bytes[12] = a.toByte()
            bytes[13] = b.toByte()
            bytes[14] = c.toByte()
            bytes[15] = d.toByte()
        }
}
