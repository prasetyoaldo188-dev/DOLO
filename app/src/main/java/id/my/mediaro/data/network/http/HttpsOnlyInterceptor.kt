package id.my.mediaro.data.network.http

import java.io.IOException
import okhttp3.Interceptor
import okhttp3.Response

class HttpsOnlyInterceptor : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        if (!chain.request().url.isHttps) {
            throw IOException("MediaRo hanya mengizinkan koneksi HTTPS.")
        }
        return chain.proceed(chain.request())
    }
}
