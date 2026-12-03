package id.prasetyoaldo.dolo.data.network.http

import id.prasetyoaldo.dolo.domain.model.NetworkError
import java.io.IOException
import java.io.InterruptedIOException
import java.net.SocketException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLException
import kotlinx.coroutines.CancellationException

object NetworkErrorMapper {
    fun fromException(
        throwable: Throwable,
        hasInternet: Boolean = true,
    ): NetworkError {
        if (throwable is CancellationException) {
            throw throwable
        }
        if (!hasInternet) {
            return NetworkError.NO_CONNECTION
        }

        return when (throwable) {
            is UnknownHostException -> NetworkError.DNS_FAILURE
            is SocketTimeoutException -> timeoutError(throwable)
            is SSLException -> NetworkError.SSL_FAILURE
            is SocketException -> connectionError(throwable)
            is InterruptedIOException -> timeoutError(throwable)
            is IOException -> NetworkError.UNKNOWN
            else -> NetworkError.UNKNOWN
        }
    }

    fun fromHttpStatus(statusCode: Int): NetworkError? =
        if (statusCode in 200..299) null else NetworkError.HTTP_ERROR

    private fun timeoutError(throwable: IOException): NetworkError {
        val message = throwable.message.orEmpty()
        return if (message.contains("connect", ignoreCase = true)) {
            NetworkError.CONNECTION_TIMEOUT
        } else {
            NetworkError.READ_TIMEOUT
        }
    }

    private fun connectionError(throwable: SocketException): NetworkError {
        val message = throwable.message.orEmpty()
        val isReset = message.contains("reset", ignoreCase = true) ||
            message.contains("broken pipe", ignoreCase = true) ||
            message.contains("abort", ignoreCase = true)
        return if (isReset) NetworkError.CONNECTION_RESET else NetworkError.UNKNOWN
    }
}
