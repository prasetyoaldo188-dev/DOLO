package id.prasetyoaldo.dolo.data.download.http

import java.io.Closeable
import okhttp3.HttpUrl
import okhttp3.Response

interface DownloadHttpTransport {
    suspend fun execute(
        url: HttpUrl,
        rangeStart: Long?,
        userAgent: String,
    ): DownloadHttpResponse
}

class DownloadHttpResponse(
    val requestUrl: HttpUrl,
    val response: Response,
) : Closeable {
    val code: Int
        get() = response.code

    val body: okhttp3.ResponseBody
        get() = response.body

    fun header(name: String): String? = response.header(name)

    override fun close() {
        response.close()
    }
}
