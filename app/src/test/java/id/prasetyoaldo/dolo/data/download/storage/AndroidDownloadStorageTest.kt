package id.prasetyoaldo.dolo.data.download.storage

import android.content.ContentValues
import android.content.Context
import android.net.Uri
import android.provider.MediaStore
import androidx.test.core.app.ApplicationProvider
import id.prasetyoaldo.dolo.domain.model.DownloadStatus
import id.prasetyoaldo.dolo.domain.model.DownloadTask
import id.prasetyoaldo.dolo.domain.model.MediaFormat
import id.prasetyoaldo.dolo.domain.model.MediaType
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.IOException
import java.io.InputStream
import java.io.OutputStream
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
@Config(sdk = [34])
class AndroidDownloadStorageTest {
    private val context: Context = ApplicationProvider.getApplicationContext()
    private val uri = Uri.parse("content://media/external/downloads/1")

    @Test
    fun prepareMediaStoreWritesPendingMetadata() = runTest {
        val gateway = FakeMediaStoreGateway()
        val storage = AndroidDownloadStorage(context, gateway)

        val target = storage.prepare(task(), null)

        assertEquals(uri.toString(), target.destinationUri)
        assertEquals("video.mp4", target.displayName)
        val values = requireNotNull(gateway.insertedValues)
        assertEquals(1, values.getAsInteger(MediaStore.Downloads.IS_PENDING) ?: 0)
        assertEquals("video/mp4", values.getAsString(MediaStore.Downloads.MIME_TYPE))
        assertEquals("video.mp4", values.getAsString(MediaStore.Downloads.DISPLAY_NAME))
        assertEquals("Download/DOLO/", values.getAsString(MediaStore.Downloads.RELATIVE_PATH))
    }

    @Test
    fun finalizeMediaStoreSucceedsWhenDescriptorSizeMatches() = runTest {
        val gateway = FakeMediaStoreGateway(
            descriptorSize = 64L,
            metadataSize = 64L,
        )
        val storage = AndroidDownloadStorage(context, gateway)

        val stored = storage.finalize(target(), task(), 64L)

        assertEquals(uri.toString(), stored.contentUri)
        assertEquals("video.mp4", stored.displayName)
        assertEquals(64L, stored.sizeBytes)
        assertTrue(gateway.published)
        assertFalse(gateway.deleted)
    }

    @Test
    fun finalizeMediaStoreFailsWhenActualSizeIsSmaller() = runTest {
        val gateway = FakeMediaStoreGateway(descriptorSize = 32L, metadataSize = 32L)
        val storage = AndroidDownloadStorage(context, gateway)

        assertFinalizeFails(storage, 64L)

        assertTrue(gateway.deleted)
        assertFalse(gateway.published)
    }

    @Test
    fun finalizeMediaStoreFailsWhenActualSizeIsLarger() = runTest {
        val gateway = FakeMediaStoreGateway(descriptorSize = 128L, metadataSize = 128L)
        val storage = AndroidDownloadStorage(context, gateway)

        assertFinalizeFails(storage, 64L)

        assertTrue(gateway.deleted)
        assertFalse(gateway.published)
    }

    @Test
    fun finalizeMediaStoreUsesMetadataWhenDescriptorIsUnavailable() = runTest {
        val gateway = FakeMediaStoreGateway(descriptorSize = null, metadataSize = 64L)
        val storage = AndroidDownloadStorage(context, gateway)

        val stored = storage.finalize(target(), task(), 64L)

        assertEquals(64L, stored.sizeBytes)
        assertTrue(gateway.published)
    }

    @Test
    fun finalizeMediaStoreFallsBackToStreamWhenMetadataIsUnavailable() = runTest {
        val gateway = FakeMediaStoreGateway(
            descriptorSize = null,
            metadataSize = null,
            streamBytes = ByteArray(64),
        )
        val storage = AndroidDownloadStorage(context, gateway)

        val stored = storage.finalize(target(), task(), 64L)

        assertEquals(64L, stored.sizeBytes)
        assertTrue(gateway.published)
    }

    @Test
    fun finalizeMediaStoreFailsWhenOnlyMetadataIsZero() = runTest {
        val gateway = FakeMediaStoreGateway(
            descriptorSize = null,
            metadataSize = 0L,
            streamBytes = ByteArray(0),
        )
        val storage = AndroidDownloadStorage(context, gateway)

        assertFinalizeFails(storage, 64L)

        assertTrue(gateway.deleted)
        assertFalse(gateway.published)
    }

    @Test
    fun finalizeMediaStoreFailsWhenMetadataDisagreesWithDescriptor() = runTest {
        val gateway = FakeMediaStoreGateway(descriptorSize = 64L, metadataSize = 0L)
        val storage = AndroidDownloadStorage(context, gateway)

        assertFinalizeFails(storage, 64L)

        assertTrue(gateway.deleted)
        assertFalse(gateway.published)
    }

    @Test
    fun finalizeMediaStoreFailsWhenSizeCannotBeVerified() = runTest {
        val gateway = FakeMediaStoreGateway(
            descriptorSize = null,
            metadataSize = null,
            streamBytes = null,
        )
        val storage = AndroidDownloadStorage(context, gateway)

        assertFinalizeFails(storage, 64L)

        assertTrue(gateway.deleted)
        assertFalse(gateway.published)
    }

    @Test
    fun finalizeMediaStoreFailsWhenSizeReadThrows() = runTest {
        val gateway = FakeMediaStoreGateway(
            descriptorError = IOException("fd gagal"),
            metadataError = IOException("metadata gagal"),
            streamError = IOException("stream gagal"),
        )
        val storage = AndroidDownloadStorage(context, gateway)

        assertFinalizeFails(storage, 64L)

        assertTrue(gateway.deleted)
        assertFalse(gateway.published)
    }

    @Test
    fun finalizeMediaStoreDeletesItemWhenPublishFails() = runTest {
        val gateway = FakeMediaStoreGateway(
            descriptorSize = 64L,
            metadataSize = 64L,
            updateResult = 0,
        )
        val storage = AndroidDownloadStorage(context, gateway)

        assertFinalizeFails(storage, 64L)

        assertTrue(gateway.deleted)
        assertFalse(gateway.published)
    }

    @Test
    fun finalizedSizeReturnsNullWhileItemIsPending() = runTest {
        val gateway = FakeMediaStoreGateway(metadataSize = 64L, pending = true)
        val storage = AndroidDownloadStorage(context, gateway)

        assertNull(storage.finalizedSize(target(), 64L))
    }

    @Test
    fun finalizedSizeReturnsPublishedSize() = runTest {
        val gateway = FakeMediaStoreGateway(
            descriptorSize = 64L,
            metadataSize = 64L,
            pending = false,
        )
        val storage = AndroidDownloadStorage(context, gateway)

        assertEquals(64L, storage.finalizedSize(target(), 64L))
    }

    @Test
    fun finalizedSizeReturnsNullWhenPublicationStateIsUnknown() = runTest {
        val gateway = FakeMediaStoreGateway(
            descriptorSize = 64L,
            metadataSize = 64L,
            pending = null,
        )
        val storage = AndroidDownloadStorage(context, gateway)

        assertNull(storage.finalizedSize(target(), 64L))
    }

    @Test
    fun finalizeMediaStoreDeletesItemWhenExpectedSizeIsInvalid() = runTest {
        val gateway = FakeMediaStoreGateway(descriptorSize = 64L, metadataSize = 64L)
        val storage = AndroidDownloadStorage(context, gateway)

        assertFinalizeFails(storage, 0L)

        assertTrue(gateway.deleted)
        assertFalse(gateway.published)
    }

    private suspend fun assertFinalizeFails(
        storage: AndroidDownloadStorage,
        expectedSize: Long,
    ) {
        val error = runCatching {
            storage.finalize(target(), task(), expectedSize)
        }.exceptionOrNull()
        assertTrue("Expected IOException but got $error", error is IOException)
    }

    private fun target() = DownloadStorageTarget(
        destinationUri = uri.toString(),
        partialPath = null,
        displayName = "video.mp4",
        existingBytes = 0L,
    )

    private fun task() = DownloadTask(
        id = "task-1",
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

    private class FakeMediaStoreGateway(
        private val descriptorSize: Long? = null,
        private val metadataSize: Long? = null,
        private val streamBytes: ByteArray? = null,
        private val descriptorError: Exception? = null,
        private val metadataError: Exception? = null,
        private val streamError: Exception? = null,
        private val updateResult: Int = 1,
        private val pending: Boolean? = null,
    ) : MediaStoreGateway {
        var insertedValues: ContentValues? = null
        var published = false
        var deleted = false

        override fun insert(values: ContentValues): Uri? {
            insertedValues = ContentValues(values)
            return Uri.parse("content://media/external/downloads/1")
        }

        override fun update(uri: Uri, values: ContentValues): Int {
            if (updateResult > 0 && values.containsKey(MediaStore.Downloads.IS_PENDING)) {
                published = values.getAsInteger(MediaStore.Downloads.IS_PENDING) == 0
            }
            return updateResult
        }

        override fun delete(uri: Uri): Int {
            deleted = true
            return 1
        }

        override fun querySize(uri: Uri): Long? {
            metadataError?.let { throw it }
            return metadataSize
        }

        override fun isPending(uri: Uri): Boolean? = pending

        override fun nameExists(name: String, relativePath: String): Boolean = false

        override fun openOutputStream(uri: Uri, mode: String): OutputStream =
            ByteArrayOutputStream()

        override fun openInputStream(uri: Uri): InputStream? {
            streamError?.let { throw it }
            val bytes = streamBytes ?: return null
            return ByteArrayInputStream(bytes)
        }

        override fun openFileDescriptorSize(uri: Uri): Long? {
            descriptorError?.let { throw it }
            return descriptorSize
        }
    }
}
