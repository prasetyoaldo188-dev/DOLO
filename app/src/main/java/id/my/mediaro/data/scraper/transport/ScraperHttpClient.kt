package id.my.mediaro.data.scraper.transport

import id.my.mediaro.data.network.http.MediaRoHttpClient
import id.my.mediaro.data.scraper.security.SafeDns
import java.net.Proxy
import okhttp3.Dns
import okhttp3.OkHttpClient

object ScraperHttpClient {
    fun create(dns: Dns = SafeDns()): OkHttpClient =
        MediaRoHttpClient.create()
            .newBuilder()
            .followRedirects(false)
            .followSslRedirects(false)
            .proxy(Proxy.NO_PROXY)
            .dns(dns)
            .build()
}
