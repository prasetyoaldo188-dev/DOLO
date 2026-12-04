package id.prasetyoaldo.dolo.data.download.scheduler

import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import id.prasetyoaldo.dolo.domain.model.DownloadStatus
import id.prasetyoaldo.dolo.domain.model.DownloadTask
import id.prasetyoaldo.dolo.domain.model.MediaFormat
import id.prasetyoaldo.dolo.domain.model.MediaType
import java.util.UUID
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DownloadSchedulerInstrumentedTest {
    @Test
    fun schedulesAndCancelsWithoutCrashing() {
        val scheduler = AndroidDownloadScheduler(ApplicationProvider.getApplicationContext())
        val taskId = "instrumented-${UUID.randomUUID()}"
        val task = DownloadTask(
            id = taskId,
            displayName = "video.mp4",
            sourceHost = "cdn.example.com",
            mediaType = MediaType.VIDEO,
            format = MediaFormat.MP4,
            mimeType = "video/mp4",
            sourceUrl = "https://cdn.example.com/video.mp4",
            status = DownloadStatus.QUEUED,
            totalBytes = 1_024L,
            downloadedBytes = 0L,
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

        assertTrue(scheduler.schedule(task))
        scheduler.cancel(taskId)
    }
}
