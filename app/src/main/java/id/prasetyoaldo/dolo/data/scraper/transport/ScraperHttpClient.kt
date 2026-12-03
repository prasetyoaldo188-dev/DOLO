package id.prasetyoaldo.dolo.data.scraper.transport

import id.prasetyoaldo.dolo.data.network.http.DoloHttpClient
import id.prasetyoaldo.dolo.data.scraper.security.SafeDns
import java.net.Proxy
import okhttp3.Dns
import okhttp3.OkHttpClient

object ScraperHttpClient {
    fun create(dns: Dns = SafeDns()): OkHttpClient =
        DoloHttpClient.create()
            .newBuilder()
            .followRedirects(false)
            .followSslRedirects(false)
            .proxy(Proxy.NO_PROXY)
            .dns(dns)
            .build()
}
