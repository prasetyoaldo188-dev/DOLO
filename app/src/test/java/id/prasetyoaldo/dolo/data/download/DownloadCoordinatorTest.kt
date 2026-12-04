package id.prasetyoaldo.dolo.data.download

import id.prasetyoaldo.dolo.data.download.notification.DownloadNotifier
import id.prasetyoaldo.dolo.data.download.scheduler.DownloadScheduler
import id.prasetyoaldo.dolo.data.download.storage.DownloadStorage
import id.prasetyoaldo.dolo.data.download.storage.DownloadStorageTarget
import id.prasetyoaldo.dolo.data.download.storage.StoredDownload
import id.prasetyoaldo.dolo.domain.model.DownloadError
import id.prasetyoaldo.dolo.domain.model.DownloadRequest
import id.prasetyoaldo.dolo.domain.model.DownloadStateMachine
import id.prasetyoaldo.dolo.domain.model.DownloadStatus
import id.prasetyoaldo.dolo.domain.model.DownloadTask
import id.prasetyoaldo.dolo.domain.model.DownloadedMedia
import id.prasetyoaldo.dolo.domain.model.MediaFormat
import id.prasetyoaldo.dolo.domain.model.MediaType
import id.prasetyoaldo.dolo.domain.repository.DownloadCreateResult
import id.prasetyoaldo.dolo.domain.repository.DownloadHistoryRepository
import id.prasetyoaldo.dolo.domain.repository.DownloadTaskRepository
import java.io.OutputStream
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.runCurrent
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class DownloadCoordinatorTest {
    @Test
    fun boundsConcurrentExecutionsAndQueuesTheRest() = runTest {
        val executor = GatedExecutor()
        val coordinator = coordinator(executor = executor)

        coordinator.startJob("task-1", this)
        coordinator.startJob("task-2", this)
        coordinator.startJob("task-3", this)
        runCurrent()

        assertEquals(2, executor.started.size)
        assertEquals(2, executor.maxActive)

        executor.release.complete(Unit)
        advanceUntilIdle()

        assertEquals(3, executor.started.size)
        assertEquals(0, executor.active)
    }

    @Test
    fun pauseCancelsRunningJobAndKeepsTaskPaused() = runTest {
        val task = task("task-1", DownloadStatus.DOWNLOADING)
        val repository = FakeTaskRepository(task)
        val scheduler = FakeScheduler()
        val notifier = FakeNotifier()
        val executor = GatedExecutor()
        val coordinator = coordinator(
            repository = repository,
            scheduler = scheduler,
            notifier = notifier,
            executor = executor,
        )

        coordinator.startJob(task.id, this)
        runCurrent()
        coordinator.pause(task.id)

        assertEquals(DownloadStatus.PAUSED, repository.tasks.getValue(task.id).status)
        assertTrue(scheduler.cancelled.contains(task.id))
        assertEquals(DownloadStatus.PAUSED, notifier.progressTasks.last().status)
    }

    @Test
    fun cancelFailedTaskClearsSourceAndCancelsScheduling() = runTest {
        val task = task("task-failed", DownloadStatus.FAILED)
        val repository = FakeTaskRepository(task)
        val scheduler = FakeScheduler()
        val coordinator = coordinator(
            repository = repository,
            scheduler = scheduler,
            executor = GatedExecutor(),
        )

        coordinator.cancel(task.id)

        assertEquals(DownloadStatus.CANCELLED, repository.tasks.getValue(task.id).status)
        assertEquals("", repository.tasks.getValue(task.id).sourceUrl)
        assertTrue(scheduler.cancelled.contains(task.id))
    }

    @Test
    fun cancelCompletedTaskIsIgnored() = runTest {
        val task = task("task-completed", DownloadStatus.COMPLETED)
        val repository = FakeTaskRepository(task)
        val scheduler = FakeScheduler()
        val coordinator = coordinator(
            repository = repository,
            scheduler = scheduler,
            executor = GatedExecutor(),
        )

        coordinator.cancel(task.id)

        assertEquals(DownloadStatus.COMPLETED, repository.tasks.getValue(task.id).status)
        assertTrue(scheduler.cancelled.isEmpty())
    }

    @Test
    fun recoveryReschedulesValidTaskAndFailsMissingSource() = runTest {
        val valid = task("task-valid", DownloadStatus.DOWNLOADING)
        val missing = task("task-missing", DownloadStatus.QUEUED).copy(sourceUrl = "")
        val repository = FakeTaskRepository(valid, missing)
        repository.interrupted = listOf(valid, missing)
        val scheduler = FakeScheduler()
        val notifier = FakeNotifier()
        val coordinator = coordinator(
            repository = repository,
            scheduler = scheduler,
            notifier = notifier,
            executor = GatedExecutor(),
        )

        coordinator.recoverInterrupted()

        assertEquals(DownloadStatus.QUEUED, repository.tasks.getValue(valid.id).status)
        assertEquals(DownloadStatus.FAILED, repository.tasks.getValue(missing.id).status)
        assertEquals(DownloadError.ENCRYPTION_ERROR, repository.tasks.getValue(missing.id).error)
        assertEquals(listOf(valid.id), scheduler.scheduled)
        assertNotNull(notifier.failedTasks.firstOrNull { it.id == missing.id })
    }

    private fun coordinator(
        repository: FakeTaskRepository = FakeTaskRepository(),
        scheduler: FakeScheduler = FakeScheduler(),
        notifier: FakeNotifier = FakeNotifier(),
        executor: DownloadTaskExecutor,
    ) = DownloadCoordinator(
        repository = repository,
        historyRepository = FakeHistoryRepository(),
        storage = FakeStorage(),
        scheduler = scheduler,
        notifier = notifier,
        executor = executor,
        currentTimeMillis = { 1_000L },
    )

    private fun task(id: String, status: DownloadStatus) = DownloadTask(
        id = id,
        displayName = "video.mp4",
        sourceHost = "cdn.example.com",
        mediaType = MediaType.VIDEO,
        format = MediaFormat.MP4,
        mimeType = "video/mp4",
        sourceUrl = "https://cdn.example.com/video.mp4",
        status = status,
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

    private class GatedExecutor : DownloadTaskExecutor {
        val started = mutableListOf<String>()
        val release = CompletableDeferred<Unit>()
        var active = 0
        var maxActive = 0

        override suspend fun execute(taskId: String) {
            started += taskId
            active += 1
            maxActive = maxOf(maxActive, active)
            try {
                release.await()
            } finally {
                active -= 1
            }
        }
    }

    private class FakeScheduler : DownloadScheduler {
        val scheduled = mutableListOf<String>()
        val cancelled = mutableListOf<String>()
        var accepts = true

        override fun schedule(task: DownloadTask): Boolean {
            if (!accepts) return false
            scheduled += task.id
            return true
        }

        override fun cancel(taskId: String) {
            cancelled += taskId
        }
    }

    private class FakeNotifier : DownloadNotifier {
        val progressTasks = mutableListOf<DownloadTask>()
        val failedTasks = mutableListOf<DownloadTask>()

        override fun notifyProgress(task: DownloadTask) {
            progressTasks += task
        }

        override fun notifyCompleted(task: DownloadTask) = Unit

        override fun notifyFailed(task: DownloadTask) {
            failedTasks += task
        }

        override fun cancel(taskId: String) = Unit
    }

    private class FakeTaskRepository(vararg initial: DownloadTask) : DownloadTaskRepository {
        val tasks = initial.associateByTo(linkedMapOf()) { it.id }
        var interrupted = emptyList<DownloadTask>()

        override fun observeAll(): Flow<List<DownloadTask>> = flowOf(tasks.values.toList())

        override suspend fun getById(id: String): DownloadTask? = tasks[id]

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
        ): Boolean {
            val current = tasks[id] ?: return false
            if (!DownloadStateMachine.canTransition(current.status, status)) return false
            tasks[id] = current.copy(
                status = status,
                error = error,
                retryCount = retryCount,
                updatedAtEpochMillis = updatedAtEpochMillis,
            )
            return true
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
            interrupted

        override suspend fun clearAll() {
            tasks.clear()
        }

        private fun update(id: String, block: (DownloadTask) -> DownloadTask): Boolean {
            val current = tasks[id] ?: return false
            tasks[id] = block(current)
            return true
        }
    }

    private class FakeHistoryRepository : DownloadHistoryRepository {
        override fun observeAll(): Flow<List<DownloadedMedia>> = flowOf(emptyList())

        override suspend fun getById(id: String): DownloadedMedia? = null

        override suspend fun insert(item: DownloadedMedia) = Unit

        override suspend fun update(item: DownloadedMedia): Boolean = false

        override suspend fun delete(id: String): Boolean = false

        override suspend fun clear() = Unit
    }

    private class FakeStorage : DownloadStorage {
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

        override suspend fun delete(target: DownloadStorageTarget) = Unit
    }
}
