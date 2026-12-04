package id.prasetyoaldo.dolo.data.download.notification

import android.Manifest
import android.app.NotificationManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.SystemClock
import androidx.core.content.ContextCompat
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import id.prasetyoaldo.dolo.R
import id.prasetyoaldo.dolo.domain.model.DownloadStatus
import id.prasetyoaldo.dolo.domain.model.DownloadTask
import id.prasetyoaldo.dolo.domain.model.MediaFormat
import id.prasetyoaldo.dolo.domain.model.MediaType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DownloadNotificationInstrumentedTest {
    private val context = ApplicationProvider.getApplicationContext<Context>()
    private val manager = DownloadNotificationManager(context)

    @Before
    fun grantNotificationPermission() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            InstrumentationRegistry.getInstrumentation().uiAutomation.grantRuntimePermission(
                context.packageName,
                Manifest.permission.POST_NOTIFICATIONS,
            )
        }
    }

    @Test
    fun createsChannelAndPostsAndCancelsProgressNotification() {
        val systemManager = context.getSystemService(NotificationManager::class.java)
        assertNotNull(systemManager.getNotificationChannel(manager.channelId()))
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            assertEquals(
                PackageManager.PERMISSION_GRANTED,
                ContextCompat.checkSelfPermission(
                    context,
                    Manifest.permission.POST_NOTIFICATIONS,
                ),
            )
        }

        val task = task(DownloadStatus.DOWNLOADING)
        manager.notifyProgress(task)

        val notificationId = manager.notificationId(task.id)
        awaitNotification(systemManager, notificationId, present = true)

        manager.cancel(task.id)
        awaitNotification(systemManager, notificationId, present = false)
    }

    @Test
    fun exposesActionsForTheCurrentStatus() {
        val downloading = manager.foregroundNotification(task(DownloadStatus.DOWNLOADING))
        assertEquals(
            listOf(
                context.getString(R.string.download_action_pause),
                context.getString(R.string.download_action_cancel),
            ),
            downloading.actions.map { it.title.toString() },
        )
        assertNotNull(downloading.contentIntent)

        val paused = manager.foregroundNotification(task(DownloadStatus.PAUSED))
        assertEquals(
            listOf(
                context.getString(R.string.download_action_resume),
                context.getString(R.string.download_action_cancel),
            ),
            paused.actions.map { it.title.toString() },
        )

        val failed = manager.foregroundNotification(task(DownloadStatus.FAILED))
        assertEquals(
            listOf(
                context.getString(R.string.download_action_retry),
                context.getString(R.string.download_action_cancel),
            ),
            failed.actions.map { it.title.toString() },
        )

        val completed = manager.foregroundNotification(task(DownloadStatus.COMPLETED))
        assertTrue(completed.actions.isNullOrEmpty())
    }

    @Test
    fun actionReceiverIgnoresUnknownTaskWithoutCrashing() {
        val intent = Intent(context, DownloadActionReceiver::class.java).apply {
            action = DownloadNotificationManager.ACTION_CANCEL
            putExtra(DownloadNotificationManager.EXTRA_TASK_ID, "missing-task")
        }

        context.sendBroadcast(intent)
    }

    private fun awaitNotification(
        systemManager: NotificationManager,
        notificationId: Int,
        present: Boolean,
    ) {
        repeat(40) {
            if (systemManager.activeNotifications.any { it.id == notificationId } == present) {
                return
            }
            SystemClock.sleep(50)
        }
        assertEquals(
            present,
            systemManager.activeNotifications.any { it.id == notificationId },
        )
    }

    private fun task(status: DownloadStatus) = DownloadTask(
        id = "notification-test",
        displayName = "video.mp4",
        sourceHost = "cdn.example.com",
        mediaType = MediaType.VIDEO,
        format = MediaFormat.MP4,
        mimeType = "video/mp4",
        sourceUrl = "https://cdn.example.com/video.mp4",
        status = status,
        totalBytes = 1_024L,
        downloadedBytes = 512L,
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
