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
