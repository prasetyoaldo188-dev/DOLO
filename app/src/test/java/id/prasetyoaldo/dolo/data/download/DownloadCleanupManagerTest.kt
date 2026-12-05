package id.prasetyoaldo.dolo.data.download

import id.prasetyoaldo.dolo.data.download.storage.DownloadStorage
import id.prasetyoaldo.dolo.data.download.storage.DownloadStorageTarget
import id.prasetyoaldo.dolo.data.download.storage.StoredDownload
import id.prasetyoaldo.dolo.domain.model.DownloadError
import id.prasetyoaldo.dolo.domain.model.DownloadRequest
import id.prasetyoaldo.dolo.domain.model.DownloadStatus
import id.prasetyoaldo.dolo.domain.model.DownloadTask
import id.prasetyoaldo.dolo.domain.model.DownloadedMedia
import id.prasetyoaldo.dolo.domain.model.MediaFormat
import id.prasetyoaldo.dolo.domain.model.MediaType
import id.prasetyoaldo.dolo.domain.repository.DownloadCreateResult
import id.prasetyoaldo.dolo.domain.repository.DownloadHistoryRepository
import id.prasetyoaldo.dolo.domain.repository.DownloadTaskRepository
import java.io.IOException
import java.io.OutputStream
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class DownloadCleanupManagerTest {
    @Test
    fun processFailsWhenOutboxReadFails() = runTest {
        val cleanup = FakeCleanupRepository().apply { failGetById = true }
        val manager = manager(cleanup = cleanup)

        assertFalse(manager.process(TASK_ID))
    }

    @Test
    fun enqueueFailsWithoutOverwritingWhenOldEntryCannotBeRead() = runTest {
        val existing = cleanupEntry(deleteTask = false, clearSourceUrl = true)
        val cleanup = FakeCleanupRepository(existing).apply { failGetById = true }
        val manager = manager(cleanup = cleanup)

        val queued = manager.enqueue(
            task = task(destinationUri = "content://download/new"),
            deleteTask = true,
            clearSourceUrl = true,
        )

        assertFalse(queued)
        assertEquals(existing, cleanup.entries[TASK_ID])
    }

    @Test
    fun enqueueIfAbsentFailsWhenOutboxReadFails() = runTest {
        val cleanup = FakeCleanupRepository().apply { failGetById = true }
        val manager = manager(cleanup = cleanup)

        assertFalse(manager.enqueueIfAbsent(task(), clearSourceUrl = true))
        assertTrue(cleanup.entries.isEmpty())
    }

    @Test
    fun processAllFailsAndKeepsEntriesWhenOutboxListFails() = runTest {
        val cleanup = FakeCleanupRepository(cleanupEntry()).apply { failGetAll = true }
        val manager = manager(cleanup = cleanup)

        assertFalse(manager.processAll())
        assertEquals(1, cleanup.entries.size)
    }

    @Test
    fun taskReadFailureKeepsOutboxEntry() = runTest {
        val repository = FakeTaskRepository(task()).apply { failRead = true }
        val cleanup = FakeCleanupRepository(cleanupEntry(deleteTask = true))
        val manager = manager(repository = repository, cleanup = cleanup)

        assertFalse(manager.process(TASK_ID))
        assertEquals(1, cleanup.entries.size)
    }

    @Test
    fun historyDeleteFailureKeepsOutboxEntry() = runTest {
        val history = FakeHistoryRepository(historyItem()).apply { failDelete = true }
        val cleanup = FakeCleanupRepository(cleanupEntry())
        val manager = manager(history = history, cleanup = cleanup)

        assertFalse(manager.process(TASK_ID))
        assertEquals(1, cleanup.entries.size)
        assertEquals(1, history.items.size)
    }

    @Test
    fun storageDeleteFailureKeepsReferencesAndOutboxEntry() = runTest {
        val task = task(destinationUri = "content://download/$TASK_ID")
        val repository = FakeTaskRepository(task)
        val storage = FakeStorage(deleteSucceeds = false)
        val cleanup = FakeCleanupRepository(cleanupEntry(destinationUri = task.destinationUri))
        val manager = manager(repository = repository, storage = storage, cleanup = cleanup)

        assertFalse(manager.process(TASK_ID))
        assertEquals(1, cleanup.entries.size)
        assertEquals("content://download/$TASK_ID", repository.tasks.getValue(TASK_ID).destinationUri)
    }

    @Test
    fun cancellationFromOutboxReadIsPropagated() = runTest {
        val cleanup = FakeCleanupRepository().apply {
            throwOnGetById = CancellationException("dibatalkan")
        }
        val manager = manager(cleanup = cleanup)

        val error = runCatching { manager.process(TASK_ID) }.exceptionOrNull()
        assertTrue(error is CancellationException)
    }

    @Test
    fun cancellationFromStorageDeleteIsPropagated() = runTest {
        val storage = FakeStorage().apply {
            throwOnDelete = CancellationException("dibatalkan")
        }
        val cleanup = FakeCleanupRepository(cleanupEntry())
        val manager = manager(storage = storage, cleanup = cleanup)

        val error = runCatching { manager.process(TASK_ID) }.exceptionOrNull()
        assertTrue(error is CancellationException)
        assertEquals(1, cleanup.entries.size)
    }

    @Test
    fun repeatedCleanupIsIdempotent() = runTest {
        val task = task(destinationUri = "content://download/$TASK_ID")
        val repository = FakeTaskRepository(task)
        val history = FakeHistoryRepository(historyItem())
        val storage = FakeStorage()
        val cleanup = FakeCleanupRepository(cleanupEntry(destinationUri = task.destinationUri))
        val manager = manager(
            repository = repository,
            history = history,
            storage = storage,
            cleanup = cleanup,
        )

        assertTrue(manager.process(TASK_ID))
        assertTrue(manager.process(TASK_ID))
        assertTrue(cleanup.entries.isEmpty())
        assertTrue(history.items.isEmpty())
        assertNull(repository.tasks.getValue(TASK_ID).destinationUri)
        assertEquals(1, storage.deletedTargets.size)
    }

    @Test
    fun alreadyDeletedOutboxEntryIsNotReportedAsFailure() = runTest {
        val task = task(destinationUri = "content://download/$TASK_ID")
        val repository = FakeTaskRepository(task)
        val cleanup = FakeCleanupRepository(cleanupEntry(destinationUri = task.destinationUri))
        val manager = manager(repository = repository, cleanup = cleanup)

        assertTrue(manager.process(TASK_ID))
        cleanup.entries.remove(TASK_ID)

        assertTrue(manager.process(TASK_ID))
    }

    @Test
    fun staleCleanupDoesNotDeleteCompletedRetry() = runTest {
        val task = task(destinationUri = "content://download/new").copy(
            status = DownloadStatus.COMPLETED,
            partialPath = null,
            downloadedBytes = 1_024L,
        )
        val repository = FakeTaskRepository(task)
        val history = FakeHistoryRepository(historyItem())
        val storage = FakeStorage()
        val cleanup = FakeCleanupRepository(
            cleanupEntry(destinationUri = "content://download/old", deleteTask = false),
        )
        val manager = manager(
            repository = repository,
            history = history,
            storage = storage,
            cleanup = cleanup,
        )

        assertTrue(manager.processAll())
        assertEquals("content://download/new", repository.tasks.getValue(TASK_ID).destinationUri)
        assertNull(repository.tasks.getValue(TASK_ID).partialPath)
        assertEquals(1_024L, repository.tasks.getValue(TASK_ID).downloadedBytes)
        assertEquals(1, history.items.size)
        assertTrue(cleanup.entries.isEmpty())
        assertTrue(storage.deletedTargets.isEmpty())
    }

    @Test
    fun pendingCleanupCompletesAfterEarlierFailure() = runTest {
        val task = task(destinationUri = "content://download/$TASK_ID")
        val repository = FakeTaskRepository(task)
        val history = FakeHistoryRepository(historyItem())
        val storage = FakeStorage(deleteSucceeds = false)
        val cleanup = FakeCleanupRepository(cleanupEntry(destinationUri = task.destinationUri))
        val manager = manager(
            repository = repository,
            history = history,
            storage = storage,
            cleanup = cleanup,
        )

        assertFalse(manager.process(TASK_ID))
        assertEquals(1, cleanup.entries.size)
        assertEquals("content://download/$TASK_ID", repository.tasks.getValue(TASK_ID).destinationUri)
        assertEquals(1, history.items.size)

        storage.deleteSucceeds = true
        assertTrue(manager.process(TASK_ID))
        assertTrue(cleanup.entries.isEmpty())
        assertTrue(history.items.isEmpty())
        assertNull(repository.tasks.getValue(TASK_ID).destinationUri)
        assertEquals(0L, repository.tasks.getValue(TASK_ID).downloadedBytes)
    }

    private fun manager(
        repository: FakeTaskRepository = FakeTaskRepository(),
        history: FakeHistoryRepository = FakeHistoryRepository(),
        storage: FakeStorage = FakeStorage(),
        cleanup: FakeCleanupRepository = FakeCleanupRepository(),
    ) = DownloadCleanupManager(
        repository = repository,
        historyRepository = history,
        storage = storage,
        cleanupRepository = cleanup,
        currentTimeMillis = { 1_000L },
    )

    private fun cleanupEntry(
        destinationUri: String? = null,
        deleteTask: Boolean = false,
        clearSourceUrl: Boolean = true,
    ) = DownloadCleanupEntry(
        taskId = TASK_ID,
        destinationUri = destinationUri,
        partialPath = "mem:$TASK_ID",
        deleteHistory = true,
        deleteTask = deleteTask,
        clearSourceUrl = clearSourceUrl,
        createdAtEpochMillis = 10L,
        updatedAtEpochMillis = 20L,
    )

    private fun task(destinationUri: String? = null) = DownloadTask(
        id = TASK_ID,
        displayName = "video.mp4",
        sourceHost = "cdn.example.com",
        mediaType = MediaType.VIDEO,
        format = MediaFormat.MP4,
        mimeType = "video/mp4",
        sourceUrl = "https://cdn.example.com/video.mp4",
        status = DownloadStatus.CANCELLED,
        totalBytes = 1_024L,
        downloadedBytes = 1_024L,
        destinationUri = destinationUri,
        partialPath = "mem:$TASK_ID",
        etag = null,
        lastModified = null,
        contentType = null,
        error = null,
        retryCount = 0,
        createdAtEpochMillis = 1L,
        updatedAtEpochMillis = 1L,
        completedAtEpochMillis = null,
    )

    private fun historyItem() = DownloadedMedia(
        id = TASK_ID,
        displayName = "video.mp4",
        sourceHost = "cdn.example.com",
        mediaType = MediaType.VIDEO,
        mimeType = "video/mp4",
        contentUri = "content://download/$TASK_ID",
        sizeBytes = 1_024L,
        createdAtEpochMillis = 1L,
    )

    private class FakeCleanupRepository(
        vararg initial: DownloadCleanupEntry,
    ) : DownloadCleanupRepository {
        val entries = initial.associateByTo(linkedMapOf()) { it.taskId }
        var failGetById = false
        var failGetAll = false
        var throwOnGetById: Throwable? = null

        override suspend fun getAll(): List<DownloadCleanupEntry> {
            if (failGetAll) throw IOException("query outbox gagal")
            return entries.values.toList()
        }

        override suspend fun getById(taskId: String): DownloadCleanupEntry? {
            throwOnGetById?.let { throw it }
            if (failGetById) throw IOException("query outbox gagal")
            return entries[taskId]
        }

        override suspend fun enqueue(entry: DownloadCleanupEntry): Boolean {
            entries[entry.taskId] = entry
            return true
        }

        override suspend fun delete(taskId: String): Boolean {
            entries.remove(taskId)
            return true
        }
    }

    private class FakeHistoryRepository(
        vararg initial: DownloadedMedia,
    ) : DownloadHistoryRepository {
        val items = initial.toMutableList()
        var failDelete = false

        override fun observeAll(): Flow<List<DownloadedMedia>> = flowOf(items)

        override suspend fun getById(id: String): DownloadedMedia? =
            items.firstOrNull { it.id == id }

        override suspend fun insert(item: DownloadedMedia) {
            items += item
        }

        override suspend fun update(item: DownloadedMedia): Boolean {
            val index = items.indexOfFirst { it.id == item.id }
            if (index < 0) return false
            items[index] = item
            return true
        }

        override suspend fun delete(id: String): Boolean {
            if (failDelete) throw IOException("hapus riwayat gagal")
            return items.removeAll { it.id == id }
        }

        override suspend fun clear() {
            items.clear()
        }
    }

    private class FakeTaskRepository(
        vararg initial: DownloadTask,
    ) : DownloadTaskRepository {
        val tasks = initial.associateByTo(linkedMapOf()) { it.id }
        var failRead = false

        override fun observeAll(): Flow<List<DownloadTask>> = flowOf(tasks.values.toList())

        override suspend fun getById(id: String): DownloadTask? {
            if (failRead) throw IOException("baca task gagal")
            return tasks[id]
        }

        override suspend fun create(request: DownloadRequest): DownloadTask =
            error("create tidak dipakai")

        override suspend fun createIfAbsent(request: DownloadRequest): DownloadCreateResult =
            error("createIfAbsent tidak dipakai")

        override suspend fun updateProgress(
            id: String,
            downloadedBytes: Long,
            totalBytes: Long?,
            etag: String?,
            lastModified: String?,
            contentType: String?,
            updatedAtEpochMillis: Long,
        ): Boolean = update(id) {
            it.copy(
                downloadedBytes = downloadedBytes,
                totalBytes = totalBytes,
                etag = etag,
                lastModified = lastModified,
                contentType = contentType,
                updatedAtEpochMillis = updatedAtEpochMillis,
            )
        }

        override suspend fun updateStatus(
            id: String,
            status: DownloadStatus,
            error: DownloadError?,
            retryCount: Int,
            updatedAtEpochMillis: Long,
        ): Boolean = update(id) {
            it.copy(
                status = status,
                error = error,
                retryCount = retryCount,
                updatedAtEpochMillis = updatedAtEpochMillis,
            )
        }

        override suspend fun updateDestination(
            id: String,
            destinationUri: String?,
            partialPath: String?,
            displayName: String,
            updatedAtEpochMillis: Long,
        ): Boolean = update(id) {
            it.copy(
                destinationUri = destinationUri,
                partialPath = partialPath,
                displayName = displayName,
                updatedAtEpochMillis = updatedAtEpochMillis,
            )
        }

        override suspend fun complete(
            id: String,
            destinationUri: String,
            displayName: String,
            sizeBytes: Long,
            contentType: String?,
            etag: String?,
            lastModified: String?,
            completedAtEpochMillis: Long,
        ): Boolean = error("complete tidak dipakai")

        override suspend fun clearSourceUrl(id: String, updatedAtEpochMillis: Long): Boolean =
            update(id) { it.copy(sourceUrl = "", updatedAtEpochMillis = updatedAtEpochMillis) }

        override suspend fun delete(id: String): Boolean = tasks.remove(id) != null

        override suspend fun recoverInterrupted(updatedAtEpochMillis: Long): List<DownloadTask> =
            emptyList()

        override suspend fun getCancelledWithArtifacts(): List<DownloadTask> =
            tasks.values.filter { task ->
                task.status == DownloadStatus.CANCELLED &&
                    (task.destinationUri != null || task.partialPath != null)
            }

        override suspend fun clearAll() {
            tasks.clear()
        }

        private fun update(id: String, block: (DownloadTask) -> DownloadTask): Boolean {
            val current = tasks[id] ?: return false
            tasks[id] = block(current)
            return true
        }
    }

    private class FakeStorage(
        var deleteSucceeds: Boolean = true,
    ) : DownloadStorage {
        val deletedTargets = mutableListOf<DownloadStorageTarget>()
        var throwOnDelete: Throwable? = null

        override suspend fun availableBytes(): Long = Long.MAX_VALUE

        override suspend fun prepare(
            task: DownloadTask,
            proposedDisplayName: String?,
        ): DownloadStorageTarget = error("prepare tidak dipakai")

        override suspend fun openAppend(target: DownloadStorageTarget): OutputStream =
            error("openAppend tidak dipakai")

        override suspend fun readPrefix(target: DownloadStorageTarget, maxBytes: Int): ByteArray =
            error("readPrefix tidak dipakai")

        override suspend fun size(target: DownloadStorageTarget): Long =
            error("size tidak dipakai")

        override suspend fun finalize(
            target: DownloadStorageTarget,
            task: DownloadTask,
            sizeBytes: Long,
        ): StoredDownload = error("finalize tidak dipakai")

        override suspend fun finalizedSize(
            target: DownloadStorageTarget,
            expectedSize: Long,
        ): Long? = null

        override suspend fun delete(target: DownloadStorageTarget): Boolean {
            throwOnDelete?.let { throw it }
            deletedTargets += target
            return deleteSucceeds
        }
    }

    private companion object {
        const val TASK_ID = "task-cleanup"
    }
}
