package id.prasetyoaldo.dolo.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DownloadTaskTest {
    @Test
    fun computesProgressWhenTotalIsKnown() {
        assertEquals(0.5f, task(downloadedBytes = 50L, totalBytes = 100L).progressFraction ?: -1f, 0.0001f)
    }

    @Test
    fun clampsProgressToValidRange() {
        assertEquals(1f, task(downloadedBytes = 150L, totalBytes = 100L).progressFraction ?: -1f, 0.0001f)
        assertEquals(0f, task(downloadedBytes = 0L, totalBytes = 100L).progressFraction ?: -1f, 0.0001f)
    }

    @Test
    fun returnsNullProgressWhenTotalIsUnknownOrZero() {
        assertNull(task(downloadedBytes = 50L, totalBytes = null).progressFraction)
        assertNull(task(downloadedBytes = 50L, totalBytes = 0L).progressFraction)
    }

    @Test
    fun reportsSourceUrlAvailability() {
        assertTrue(task(sourceUrl = "https://example.com/video.mp4").isSourceUrlAvailable)
        assertFalse(task(sourceUrl = "").isSourceUrlAvailable)
    }

    @Test
    fun terminalAndControlStatesAreDistinct() {
        assertTrue(DownloadStatus.COMPLETED.isTerminal)
        assertTrue(DownloadStatus.FAILED.isTerminal)
        assertTrue(DownloadStatus.CANCELLED.isTerminal)
        assertFalse(DownloadStatus.DOWNLOADING.isTerminal)
        assertTrue(DownloadStatus.DOWNLOADING.canPause)
        assertTrue(DownloadStatus.PAUSED.canResume)
        assertTrue(DownloadStatus.FAILED.canRetry)
    }

    private fun task(
        sourceUrl: String = "https://example.com/video.mp4",
        downloadedBytes: Long = 0L,
        totalBytes: Long? = null,
    ) = DownloadTask(
        id = "task",
        displayName = "video.mp4",
        sourceHost = "example.com",
        mediaType = MediaType.VIDEO,
        format = MediaFormat.MP4,
        mimeType = "video/mp4",
        sourceUrl = sourceUrl,
        status = DownloadStatus.DOWNLOADING,
        totalBytes = totalBytes,
        downloadedBytes = downloadedBytes,
        destinationUri = null,
        partialPath = null,
        etag = null,
        lastModified = null,
        contentType = null,
        error = null,
        retryCount = 0,
        createdAtEpochMillis = 1L,
        updatedAtEpochMillis = 1L,
        completedAtEpochMillis = null,
    )
}
