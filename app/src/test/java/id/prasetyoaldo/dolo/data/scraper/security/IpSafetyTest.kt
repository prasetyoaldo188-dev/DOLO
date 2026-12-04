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
            address(192, 31, 196, 1),
            address(192, 52, 193, 1),
            address(192, 88, 99, 1),
            address(192, 168, 1, 1),
            address(192, 175, 48, 1),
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
    fun acceptsAllocatedIpv6Prefixes() {
        listOf(
            "2001:200::1",
            "2001:400::1",
            "2001:600::1",
            "2001:800::1",
            "2001:c00::1",
            "2001:e00::1",
            "2001:1200::1",
            "2001:1400::1",
            "2001:1800::1",
            "2001:1a00::1",
            "2001:1c00::1",
            "2001:2000::1",
            "2001:4000::1",
            "2001:4200::1",
            "2001:4400::1",
            "2001:4600::1",
            "2001:4800::1",
            "2001:4a00::1",
            "2001:4c00::1",
            "2001:5000::1",
            "2001:8000::1",
            "2001:a000::1",
            "2001:b000::1",
            "2003::1",
            "2400::1",
            "2410::1",
            "2600::1",
            "2610::1",
            "2620::1",
            "2630::1",
            "2800::1",
            "2a00::1",
            "2a10::1",
            "2c00::1",
        ).forEach { raw ->
            assertTrue(raw, IpSafety.isPublic(InetAddress.getByName(raw)))
        }
    }

    @Test
    fun acceptsAllocatedIpv6PrefixBoundaries() {
        listOf(
            "2001:200::1",
            "2001:3ff:ffff:ffff:ffff:ffff:ffff:ffff",
            "2001:2000::1",
            "2001:3fff:ffff:ffff:ffff:ffff:ffff:ffff",
            "2003::1",
            "2003:3fff:ffff:ffff:ffff:ffff:ffff:ffff",
            "2400::1",
            "240f:ffff:ffff:ffff:ffff:ffff:ffff:ffff",
            "2a10::1",
            "2a1f:ffff:ffff:ffff:ffff:ffff:ffff:ffff",
            "2c00::1",
            "2c0f:ffff:ffff:ffff:ffff:ffff:ffff:ffff",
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
    fun rejectsReservedIpv6Ranges() {
        listOf(
            "2d00::1",
            "2e00::1",
            "2fff::1",
            "3000::1",
            "37ff::1",
            "3800::1",
            "3bff::1",
            "3c00::1",
            "3dff::1",
            "3e00::1",
            "3eff::1",
            "3f00::1",
            "3f7f::1",
            "3f80::1",
            "3fbf::1",
            "3fc0::1",
            "3fdf::1",
            "3fe0::1",
            "3fef::1",
            "3ff0::1",
            "3ff7::1",
            "3ff8::1",
            "3ffb::1",
            "3ffc::1",
            "3ffd::1",
            "3ffe::1",
            "3fff::1",
            "3fff:1000::1",
        ).forEach { raw ->
            assertFalse(raw, IpSafety.isPublic(InetAddress.getByName(raw)))
        }
    }

    @Test
    fun rejectsUnallocatedIpv6Gaps() {
        listOf(
            "2003:4000::1",
            "2500::1",
            "2700::1",
            "2b00::1",
            "2d00::1",
            "3000::1",
            "2001:1000::1",
            "2001:c000::1",
            "2001:6000::1",
            "2420::1",
            "2612::1",
            "2620:200::1",
            "2a20::1",
            "2c10::1",
        ).forEach { raw ->
            assertFalse(raw, IpSafety.isPublic(InetAddress.getByName(raw)))
        }
    }

    @Test
    fun rejectsAddressesOutsideAllocatedPrefixBoundaries() {
        listOf(
            "2001:1ff:ffff:ffff:ffff:ffff:ffff:ffff",
            "2001:1000::1",
            "2003:4000::1",
            "2420::1",
            "2610:200::1",
            "2620:200::1",
            "2a20::1",
            "2c10::1",
        ).forEach { raw ->
            assertFalse(raw, IpSafety.isPublic(InetAddress.getByName(raw)))
        }
    }

    @Test
    fun acceptsNat64AddressesThatMapToPublicIpv4() {
        listOf(
            "64:ff9b::808:808",
            "64:ff9b::17db:b8b0",
            "64:ff9b::1727:ad22",
        ).forEach { raw ->
            assertTrue(raw, IpSafety.isPublic(InetAddress.getByName(raw)))
        }
    }

    @Test
    fun rejectsNat64AddressesThatMapToUnsafeIpv4() {
        listOf(
            "64:ff9b::a00:1",
            "64:ff9b::c0a8:101",
            "64:ff9b::7f00:1",
            "64:ff9b::a9fe:a9fe",
            "64:ff9b::c000:201",
            "64:ff9b::6440:1",
            "64:ff9b::e000:1",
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
