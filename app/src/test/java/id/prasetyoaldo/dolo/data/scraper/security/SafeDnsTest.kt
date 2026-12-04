package id.prasetyoaldo.dolo.data.scraper.security

import java.net.InetAddress
import java.net.UnknownHostException
import okhttp3.Dns
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class SafeDnsTest {
    @Test
    fun returnsPublicAddressesForCatalogHosts() {
        val addresses = listOf(InetAddress.getByName("8.8.8.8"))
        val dns = SafeDns(FakeDns(addresses))

        assertEquals(addresses, dns.lookup("www.tiktok.com"))
    }

    @Test
    fun rejectsHostsOutsideTheCatalog() {
        val dns = SafeDns(FakeDns(listOf(InetAddress.getByName("8.8.8.8"))))

        assertThrows(UnsafeDnsException::class.java) {
            dns.lookup("example.com")
        }
    }

    @Test
    fun rejectsPrivateAndEmptyResolutions() {
        val privateDns = SafeDns(FakeDns(listOf(InetAddress.getByName("192.168.1.10"))))
        val emptyDns = SafeDns(FakeDns(emptyList()))

        assertThrows(UnsafeDnsException::class.java) {
            privateDns.lookup("www.youtube.com")
        }
        assertThrows(UnsafeDnsException::class.java) {
            emptyDns.lookup("www.youtube.com")
        }
    }

    @Test
    fun acceptsAllocatedIpv6Resolutions() {
        val addresses = listOf(InetAddress.getByName("2606:4700:4700::1111"))
        val dns = SafeDns(FakeDns(addresses))

        assertEquals(addresses, dns.lookup("www.tiktok.com"))
    }

    @Test
    fun acceptsNat64ResolutionsForCatalogHosts() {
        val addresses = listOf(
            InetAddress.getByName("64:ff9b::17db:b8b0"),
            InetAddress.getByName("64:ff9b::1727:ad22"),
        )
        val dns = SafeDns(FakeDns(addresses))

        assertEquals(addresses, dns.lookup("www.tiktok.com"))
    }

    @Test
    fun rejectsNat64ResolutionsThatMapToPrivateIpv4() {
        val addresses = listOf(InetAddress.getByName("64:ff9b::c0a8:101"))
        val dns = SafeDns(FakeDns(addresses))

        assertThrows(UnsafeDnsException::class.java) {
            dns.lookup("www.tiktok.com")
        }
    }

    @Test
    fun rejectsReservedAndUnallocatedIpv6Resolutions() {
        listOf(
            "2001:db8::1",
            "2001::1",
            "2620:4f:8000::1",
            "2d00::1",
            "3000::1",
            "3fff:1000::1",
        ).forEach { raw ->
            val dns = SafeDns(FakeDns(listOf(InetAddress.getByName(raw))))

            assertThrows(raw, UnsafeDnsException::class.java) {
                dns.lookup("www.tiktok.com")
            }
        }
    }

    @Test
    fun rejectsMixedPublicAndUnsafeIpv6Resolutions() {
        val addresses = listOf(
            InetAddress.getByName("2606:4700:4700::1111"),
            InetAddress.getByName("2d00::1"),
        )
        val dns = SafeDns(FakeDns(addresses))

        assertThrows(UnsafeDnsException::class.java) {
            dns.lookup("www.tiktok.com")
        }
    }

    @Test
    fun preservesUnknownHostFailure() {
        val dns = SafeDns(FakeDns(listOf(InetAddress.getByName("8.8.8.8")), fail = true))

        assertThrows(UnknownHostException::class.java) {
            dns.lookup("www.tiktok.com")
        }
    }

    private class FakeDns(
        private val addresses: List<InetAddress>,
        private val fail: Boolean = false,
    ) : Dns {
        override fun lookup(hostname: String): List<InetAddress> {
            if (fail) throw UnknownHostException(hostname)
            return addresses
        }
    }
}
