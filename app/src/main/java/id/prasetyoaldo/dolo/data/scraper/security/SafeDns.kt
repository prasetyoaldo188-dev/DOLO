package id.prasetyoaldo.dolo.data.scraper.security

import id.prasetyoaldo.dolo.data.url.UrlSafety
import java.net.InetAddress
import java.net.UnknownHostException
import okhttp3.Dns

class SafeDns(
    private val delegate: Dns = Dns.SYSTEM,
) : Dns {
    override fun lookup(hostname: String): List<InetAddress> {
        if (UrlSafety.isUnsafeHost(hostname) || !UrlSafety.isCatalogHost(hostname)) {
            throw UnsafeDnsException("Alamat tujuan tidak diizinkan.")
        }

        val addresses = try {
            delegate.lookup(hostname)
        } catch (exception: UnknownHostException) {
            throw exception
        }

        if (addresses.isEmpty() || addresses.any { !IpSafety.isPublic(it) }) {
            throw UnsafeDnsException("Alamat tujuan tidak diizinkan.")
        }
        return addresses
    }
}
