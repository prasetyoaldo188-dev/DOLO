package id.prasetyoaldo.dolo.data.scraper.security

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
    fun rejectsPrivateAndSpecialIpv6Addresses() {
        listOf(
            "::",
            "::1",
            "fe80::1",
            "fec0::1",
            "fc00::1",
            "ff02::1",
            "2001:db8::1",
            "2001::1",
            "64:ff9b::1",
            "::ffff:192.168.1.1",
        ).forEach { raw ->
            assertFalse(raw, IpSafety.isPublic(InetAddress.getByName(raw)))
        }
    }

    @Test
    fun acceptsPublicIpv6Address() {
        assertTrue(IpSafety.isPublic(InetAddress.getByName("2001:4860:4860::8888")))
        assertTrue(IpSafety.isPublic(InetAddress.getByName("::ffff:8.8.8.8")))
    }

    private fun address(a: Int, b: Int, c: Int, d: Int): InetAddress =
        InetAddress.getByAddress(byteArrayOf(a.toByte(), b.toByte(), c.toByte(), d.toByte()))
}
