package id.prasetyoaldo.dolo.data.download.storage

import android.content.Context
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import id.prasetyoaldo.dolo.domain.model.DownloadStatus
import id.prasetyoaldo.dolo.domain.model.DownloadTask
import id.prasetyoaldo.dolo.domain.model.MediaFormat
import id.prasetyoaldo.dolo.domain.model.MediaType
import java.io.File
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [28])
class AndroidDownloadStorageLegacyTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val storage = AndroidDownloadStorage(context)

    @Test
    fun prepareReservesFinalFileAndPartial() = runTest {
        val target = storage.prepare(task(), null)

        val destination = requireNotNull(target.destinationUri)
        val partialPath = requireNotNull(target.partialPath)
        assertTrue(destination.startsWith("content://"))
        assertTrue(partialPath.endsWith(".part"))
        assertTrue(File(partialPath).exists())
        assertNull(storage.finalizedSize(target, 64L))
    }

    @Test
    fun finalizeCopiesPartialToReservedFinalAndDeletesPartial() = runTest {
        val target = storage.prepare(task(), null)
        val partial = File(requireNotNull(target.partialPath))
        val bytes = ByteArray(64) { 1 }
        storage.openAppend(target).use { output -> output.write(bytes) }

        val stored = storage.finalize(target, task(), bytes.size.toLong())

        assertEquals(bytes.size.toLong(), stored.sizeBytes)
        assertEquals(bytes.size.toLong(), storage.finalizedSize(target, bytes.size.toLong()))
        assertFalse(partial.exists())
    }

    @Test
    fun finalizedSizeReturnsNullWhenFinalIsEmpty() = runTest {
        val target = storage.prepare(task(), null)

        assertNull(storage.finalizedSize(target, 64L))
    }

    @Test
    fun deleteRemovesReservedFinalAndPartial() = runTest {
        val target = storage.prepare(task(), null)
        val destination = Uri.parse(requireNotNull(target.destinationUri))
        val partial = File(requireNotNull(target.partialPath))
        storage.openAppend(target).use { output -> output.write(ByteArray(16)) }

        storage.delete(target)

        assertFalse(partial.exists())
        assertNull(storage.finalizedSize(target, 16L))
        assertFalse(openable(destination))
    }

    private fun openable(uri: Uri): Boolean = runCatching {
        context.contentResolver.openInputStream(uri)?.use { true } ?: false
    }.getOrDefault(false)

    private fun task() = DownloadTask(
        id = "task-legacy",
        displayName = "video.mp4",
        sourceHost = "cdn.example.com",
        mediaType = MediaType.VIDEO,
        format = MediaFormat.MP4,
        mimeType = "video/mp4",
        sourceUrl = "https://cdn.example.com/video.mp4",
        status = DownloadStatus.QUEUED,
        totalBytes = null,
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
}
