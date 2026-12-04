package id.prasetyoaldo.dolo.data.download.engine

import id.prasetyoaldo.dolo.domain.model.DownloadError
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DownloadRetryPolicyTest {
    private val policy = DownloadRetryPolicy()

    @Test
    fun retriesTransientNetworkErrors() {
        assertTrue(policy.shouldRetry(DownloadError.NETWORK_UNAVAILABLE, null, 0))
        assertTrue(policy.shouldRetry(DownloadError.TIMEOUT, null, 0))
        assertTrue(policy.shouldRetry(DownloadError.HTTP_ERROR, 500, 0))
        assertTrue(policy.shouldRetry(DownloadError.HTTP_ERROR, 503, 0))
        assertTrue(policy.shouldRetry(DownloadError.HTTP_ERROR, 429, 0))
        assertTrue(policy.shouldRetry(DownloadError.HTTP_ERROR, 416, 0))
    }

    @Test
    fun doesNotRetryPermanentFailures() {
        assertFalse(policy.shouldRetry(DownloadError.HTTP_ERROR, 401, 0))
        assertFalse(policy.shouldRetry(DownloadError.HTTP_ERROR, 403, 0))
        assertFalse(policy.shouldRetry(DownloadError.HTTP_ERROR, 404, 0))
        assertFalse(policy.shouldRetry(DownloadError.HTTP_ERROR, 400, 0))
        assertFalse(policy.shouldRetry(DownloadError.CONTENT_SIGNATURE_MISMATCH, null, 0))
        assertFalse(policy.shouldRetry(DownloadError.UNSAFE_URL, null, 0))
        assertFalse(policy.shouldRetry(DownloadError.ACCESS_RESTRICTED, null, 0))
        assertFalse(policy.shouldRetry(DownloadError.EXPIRED_LINK, 410, 0))
        assertFalse(policy.shouldRetry(DownloadError.INSUFFICIENT_STORAGE, null, 0))
    }

    @Test
    fun stopsAtMaximumRetries() {
        assertFalse(policy.shouldRetry(DownloadError.NETWORK_UNAVAILABLE, null, 3))
    }

    @Test
    fun usesExponentialBackoff() {
        assertEquals(1_000L, policy.delayMillis(0, null))
        assertEquals(2_000L, policy.delayMillis(1, null))
        assertEquals(4_000L, policy.delayMillis(2, null))
        assertEquals(30_000L, policy.delayMillis(10, null))
    }

    @Test
    fun honorsRetryAfterSeconds() {
        assertEquals(2_000L, policy.delayMillis(0, "2"))
        assertEquals(60_000L, policy.delayMillis(0, "120"))
        assertEquals(1_000L, policy.delayMillis(0, "not-a-date"))
    }
}
