package id.prasetyoaldo.dolo.data.download.network

import id.prasetyoaldo.dolo.data.scraper.security.IpSafety
import id.prasetyoaldo.dolo.data.url.UrlSafety
import java.net.InetAddress
import java.net.UnknownHostException
import okhttp3.Dns

class DownloadDns(
    private val delegate: Dns = Dns.SYSTEM,
) : Dns {
    override fun lookup(hostname: String): List<InetAddress> {
        if (UrlSafety.isUnsafeHost(hostname)) {
            throw UnsafeDownloadHostException("Alamat tujuan unduhan ditolak.")
        }

        val addresses = try {
            delegate.lookup(hostname)
        } catch (exception: UnknownHostException) {
            throw exception
        }

        if (addresses.isEmpty() || addresses.any { !IpSafety.isPublic(it) }) {
            throw UnsafeDownloadHostException("Alamat tujuan unduhan ditolak.")
        }
        return addresses
    }
}
