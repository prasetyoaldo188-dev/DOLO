package id.prasetyoaldo.dolo.data.download

import id.prasetyoaldo.dolo.data.download.engine.DownloadFailure
import id.prasetyoaldo.dolo.data.download.notification.DownloadNotifier
import id.prasetyoaldo.dolo.data.download.scheduler.DownloadScheduler
import id.prasetyoaldo.dolo.data.download.storage.DownloadStorage
import id.prasetyoaldo.dolo.data.download.storage.DownloadStorageTarget
import id.prasetyoaldo.dolo.domain.model.DownloadError
import id.prasetyoaldo.dolo.domain.model.DownloadRequest
import id.prasetyoaldo.dolo.domain.model.DownloadStatus
import id.prasetyoaldo.dolo.domain.model.DownloadTask
import id.prasetyoaldo.dolo.domain.repository.DownloadHistoryRepository
import id.prasetyoaldo.dolo.domain.repository.DownloadTaskRepository
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext

fun interface DownloadTaskExecutor {
    suspend fun execute(taskId: String)
}

class DownloadCoordinator(
    private val repository: DownloadTaskRepository,
    private val historyRepository: DownloadHistoryRepository,
    private val storage: DownloadStorage,
    private val scheduler: DownloadScheduler,
    private val notifier: DownloadNotifier,
    private val executor: DownloadTaskExecutor,
    private val currentTimeMillis: () -> Long = System::currentTimeMillis,
) {
    private val jobs = ConcurrentHashMap<String, Job>()
    private val taskLocks = ConcurrentHashMap<String, Mutex>()
    private val downloadSlots = Semaphore(MAX_CONCURRENT_DOWNLOADS)

    private suspend fun <T> withTaskLock(taskId: String, block: suspend () -> T): T {
        val lock = taskLocks.computeIfAbsent(taskId) { Mutex() }
        return lock.withLock { block() }
    }

    suspend fun start(request: DownloadRequest): DownloadTask {
        val creation = repository.createIfAbsent(request)
        val task = creation.task
        if (!creation.created) {
            when {
                task.status.canResume -> resume(task.id)
                task.status.canRetry -> retry(task.id)
                else -> repository.getById(task.id)?.let(notifier::notifyProgress)
            }
            return repository.getById(task.id) ?: task
        }
        if (!scheduleSafely(task)) {
            failScheduling(task)
            throw DownloadFailure(
                error = DownloadError.INTERRUPTED,
                message = "Unduhan tidak dapat dijadwalkan.",
            )
        }
        repository.getById(task.id)?.let(notifier::notifyProgress)
        return repository.getById(task.id) ?: task
    }

    fun startJob(taskId: String, scope: CoroutineScope): Job {
        synchronized(this) {
            val existing = jobs[taskId]
            if (existing != null && existing.isActive) return existing
            val job = scope.launch(start = CoroutineStart.LAZY) {
                val self = coroutineContext[Job]
                try {
                    downloadSlots.withPermit {
                        executor.execute(taskId)
                    }
                } finally {
                    synchronized(this@DownloadCoordinator) {
                        if (jobs[taskId] === self) {
                            jobs.remove(taskId)
                        }
                    }
                }
            }
            jobs[taskId] = job
            if (!job.start()) {
                jobs.remove(taskId)
            }
            return job
        }
    }

    suspend fun pause(taskId: String) {
        withTaskLock(taskId) {
            val task = repository.getById(taskId) ?: return@withTaskLock
            if (!task.status.canPause) return@withTaskLock
            jobs.remove(taskId)?.cancelAndJoin()
            val latest = repository.getById(taskId) ?: return@withTaskLock
            if (latest.status.isTerminal) return@withTaskLock
            repository.updateStatus(
                id = taskId,
                status = DownloadStatus.PAUSED,
                error = null,
                retryCount = latest.retryCount,
                updatedAtEpochMillis = currentTimeMillis(),
            )
            cancelSafely(taskId)
            repository.getById(taskId)?.let(notifier::notifyProgress)
        }
    }

    suspend fun resume(taskId: String) {
        withTaskLock(taskId) {
            val task = repository.getById(taskId) ?: return@withTaskLock
            if (task.status != DownloadStatus.PAUSED) return@withTaskLock
            jobs.remove(taskId)?.cancelAndJoin()
            val latest = repository.getById(taskId) ?: return@withTaskLock
            if (latest.status != DownloadStatus.PAUSED) return@withTaskLock
            if (latest.sourceUrl.isBlank()) {
                repository.updateStatus(
                    id = taskId,
                    status = DownloadStatus.FAILED,
                    error = DownloadError.ENCRYPTION_ERROR,
                    retryCount = latest.retryCount,
                    updatedAtEpochMillis = currentTimeMillis(),
                )
                repository.getById(taskId)?.let(notifier::notifyFailed)
                return@withTaskLock
            }
            repository.updateStatus(
                id = taskId,
                status = DownloadStatus.QUEUED,
                error = null,
                retryCount = latest.retryCount,
                updatedAtEpochMillis = currentTimeMillis(),
            )
            val queued = repository.getById(taskId) ?: return@withTaskLock
            notifier.notifyProgress(queued)
            if (!scheduleSafely(queued)) {
                failScheduling(queued)
            }
        }
    }

    suspend fun retry(taskId: String) {
        withTaskLock(taskId) {
            val task = repository.getById(taskId) ?: return@withTaskLock
            if (!task.status.canRetry) return@withTaskLock
            jobs.remove(taskId)?.cancelAndJoin()
            val latest = repository.getById(taskId) ?: return@withTaskLock
            if (!latest.status.canRetry) return@withTaskLock
            if (latest.sourceUrl.isBlank()) return@withTaskLock
            repository.updateStatus(
                id = taskId,
                status = DownloadStatus.QUEUED,
                error = null,
                retryCount = 0,
                updatedAtEpochMillis = currentTimeMillis(),
            )
            val queued = repository.getById(taskId) ?: return@withTaskLock
            notifier.notifyProgress(queued)
            if (!scheduleSafely(queued)) {
                failScheduling(queued)
            }
        }
    }

    suspend fun cancel(taskId: String) {
        withTaskLock(taskId) {
            val task = repository.getById(taskId) ?: return@withTaskLock
            if (!task.status.canCancel) return@withTaskLock
            jobs.remove(taskId)?.cancelAndJoin()
            val latest = repository.getById(taskId) ?: return@withTaskLock
            if (!latest.status.canCancel) return@withTaskLock
            repository.updateStatus(
                id = taskId,
                status = DownloadStatus.CANCELLED,
                error = null,
                retryCount = latest.retryCount,
                updatedAtEpochMillis = currentTimeMillis(),
            )
            cancelSafely(taskId)
            withContext(Dispatchers.IO) {
                runCatching { storage.delete(targetFor(latest)) }
                runCatching { historyRepository.delete(taskId) }
            }
            val now = currentTimeMillis()
            runCatching {
                repository.updateDestination(
                    id = taskId,
                    destinationUri = null,
                    partialPath = null,
                    displayName = latest.displayName,
                    updatedAtEpochMillis = now,
                )
            }
            runCatching {
                repository.updateProgress(
                    id = taskId,
                    downloadedBytes = 0L,
                    totalBytes = null,
                    etag = null,
                    lastModified = null,
                    contentType = null,
                    updatedAtEpochMillis = now,
                )
            }
            runCatching { repository.clearSourceUrl(taskId, now) }
            notifier.cancel(taskId)
        }
    }

    suspend fun delete(taskId: String) {
        withTaskLock(taskId) {
            val task = repository.getById(taskId)
            jobs.remove(taskId)?.cancelAndJoin()
            val latest = repository.getById(taskId) ?: task
            cancelSafely(taskId)
            if (latest != null) {
                withContext(Dispatchers.IO) {
                    runCatching { storage.delete(targetFor(latest)) }
                }
            }
            runCatching { historyRepository.delete(taskId) }
            runCatching { repository.delete(taskId) }
            notifier.cancel(taskId)
        }
    }

    suspend fun recoverInterrupted() {
        val interrupted = repository.recoverInterrupted(currentTimeMillis())
        interrupted.forEach { task ->
            if (activeJob(task.id)?.isActive == true) return@forEach
            if (task.sourceUrl.isBlank()) {
                repository.updateStatus(
                    id = task.id,
                    status = DownloadStatus.FAILED,
                    error = DownloadError.ENCRYPTION_ERROR,
                    retryCount = task.retryCount,
                    updatedAtEpochMillis = currentTimeMillis(),
                )
                repository.getById(task.id)?.let(notifier::notifyFailed)
            } else {
                repository.updateStatus(
                    id = task.id,
                    status = DownloadStatus.QUEUED,
                    error = null,
                    retryCount = task.retryCount,
                    updatedAtEpochMillis = currentTimeMillis(),
                )
                val queued = repository.getById(task.id) ?: return@forEach
                if (!scheduleSafely(queued)) {
                    failScheduling(queued)
                }
            }
        }
    }

    private fun scheduleSafely(task: DownloadTask): Boolean =
        runCatching { scheduler.schedule(task) }.getOrDefault(false)

    private fun cancelSafely(taskId: String) {
        runCatching { scheduler.cancel(taskId) }
    }

    private suspend fun failScheduling(task: DownloadTask): DownloadTask {
        repository.updateStatus(
            id = task.id,
            status = DownloadStatus.FAILED,
            error = DownloadError.INTERRUPTED,
            retryCount = task.retryCount,
            updatedAtEpochMillis = currentTimeMillis(),
        )
        val failed = repository.getById(task.id) ?: task
        notifier.notifyFailed(failed)
        return failed
    }

    fun activeJob(taskId: String): Job? = jobs[taskId]

    private fun targetFor(task: DownloadTask): DownloadStorageTarget =
        DownloadStorageTarget(
            destinationUri = task.destinationUri,
            partialPath = task.partialPath,
            displayName = task.displayName,
            existingBytes = task.downloadedBytes,
        )

    private companion object {
        const val MAX_CONCURRENT_DOWNLOADS = 2
    }
}
