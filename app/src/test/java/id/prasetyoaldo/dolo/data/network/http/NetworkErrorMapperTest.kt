package id.prasetyoaldo.dolo.data.network.http

import id.prasetyoaldo.dolo.domain.model.NetworkError
import java.io.IOException
import java.net.SocketException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import javax.net.ssl.SSLHandshakeException
import kotlinx.coroutines.CancellationException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class NetworkErrorMapperTest {

    @Test
    fun mapsDnsFailure() {
        assertEquals(
            NetworkError.DNS_FAILURE,
            NetworkErrorMapper.fromException(UnknownHostException("example.com")),
        )
    }

    @Test
    fun mapsConnectAndReadTimeouts() {
        assertEquals(
            NetworkError.CONNECTION_TIMEOUT,
            NetworkErrorMapper.fromException(SocketTimeoutException("connect timed out")),
        )
        assertEquals(
            NetworkError.READ_TIMEOUT,
            NetworkErrorMapper.fromException(SocketTimeoutException("Read timed out")),
        )
    }

    @Test
    fun mapsSslFailure() {
        assertEquals(
            NetworkError.SSL_FAILURE,
            NetworkErrorMapper.fromException(SSLHandshakeException("handshake failed")),
        )
    }

    @Test
    fun mapsConnectionReset() {
        assertEquals(
            NetworkError.CONNECTION_RESET,
            NetworkErrorMapper.fromException(SocketException("Connection reset by peer")),
        )
    }

    @Test
    fun mapsUnknownIoAndUnexpectedErrors() {
        assertEquals(
            NetworkError.UNKNOWN,
            NetworkErrorMapper.fromException(IOException("unexpected")),
        )
        assertEquals(
            NetworkError.UNKNOWN,
            NetworkErrorMapper.fromException(IllegalStateException("unexpected")),
        )
    }

    @Test
    fun reportsNoConnectionBeforeInspectingFailure() {
        assertEquals(
            NetworkError.NO_CONNECTION,
            NetworkErrorMapper.fromException(IOException("offline"), hasInternet = false),
        )
    }

    @Test
    fun mapsOnlyNonSuccessfulHttpStatuses() {
        assertNull(NetworkErrorMapper.fromHttpStatus(200))
        assertNull(NetworkErrorMapper.fromHttpStatus(204))
        assertEquals(NetworkError.HTTP_ERROR, NetworkErrorMapper.fromHttpStatus(302))
        assertEquals(NetworkError.HTTP_ERROR, NetworkErrorMapper.fromHttpStatus(500))
    }

    @Test(expected = CancellationException::class)
    fun rethrowsCancellation() {
        NetworkErrorMapper.fromException(CancellationException("cancelled"))
    }
}
