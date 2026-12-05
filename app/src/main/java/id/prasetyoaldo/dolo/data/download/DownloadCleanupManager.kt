package id.prasetyoaldo.dolo.data.download

import id.prasetyoaldo.dolo.data.download.storage.DownloadStorage
import id.prasetyoaldo.dolo.data.download.storage.DownloadStorageTarget
import id.prasetyoaldo.dolo.domain.model.DownloadStatus
import id.prasetyoaldo.dolo.domain.model.DownloadTask
import id.prasetyoaldo.dolo.domain.repository.DownloadHistoryRepository
import id.prasetyoaldo.dolo.domain.repository.DownloadTaskRepository
import kotlinx.coroutines.CancellationException

class DownloadCleanupManager(
    private val repository: DownloadTaskRepository,
    private val historyRepository: DownloadHistoryRepository,
    private val storage: DownloadStorage,
    private val cleanupRepository: DownloadCleanupRepository,
    private val currentTimeMillis: () -> Long = System::currentTimeMillis,
) {
    suspend fun enqueue(
        task: DownloadTask,
        deleteTask: Boolean,
        clearSourceUrl: Boolean,
    ): Boolean {
        val now = currentTimeMillis()
        val existing = try {
            cleanupRepository.getById(task.id)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Exception) {
            return false
        }
        val entry = DownloadCleanupEntry(
            taskId = task.id,
            destinationUri = task.destinationUri ?: existing?.destinationUri,
            partialPath = task.partialPath ?: existing?.partialPath,
            deleteHistory = true,
            deleteTask = deleteTask || existing?.deleteTask == true,
            clearSourceUrl = clearSourceUrl || existing?.clearSourceUrl == true,
            createdAtEpochMillis = existing?.createdAtEpochMillis ?: now,
            updatedAtEpochMillis = now,
        )
        return try {
            cleanupRepository.enqueue(entry)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Exception) {
            false
        }
    }

    suspend fun enqueueIfAbsent(
        task: DownloadTask,
        clearSourceUrl: Boolean,
    ): Boolean {
        val existing = try {
            cleanupRepository.getById(task.id)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Exception) {
            return false
        }
        if (existing != null) return true
        return enqueue(task = task, deleteTask = false, clearSourceUrl = clearSourceUrl)
    }

    suspend fun process(taskId: String): Boolean {
        val entry = try {
            cleanupRepository.getById(taskId)
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Exception) {
            return false
        } ?: return true
        return processEntry(entry)
    }

    suspend fun processAll(): Boolean {
        val entries = try {
            cleanupRepository.getAll()
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Exception) {
            return false
        }
        var allSucceeded = true
        entries.forEach { entry ->
            if (!processEntry(entry)) allSucceeded = false
        }
        return allSucceeded
    }

    private suspend fun processEntry(entry: DownloadCleanupEntry): Boolean = try {
        val task = repository.getById(entry.taskId)
        if (task != null && isSuperseded(entry, task)) {
            return cleanupRepository.delete(entry.taskId)
        }
        val target = DownloadStorageTarget(
            destinationUri = entry.destinationUri,
            partialPath = entry.partialPath,
            displayName = entry.taskId,
            existingBytes = 0L,
        )
        val storageCleared = storage.delete(target)
        when {
            !storageCleared -> false
            entry.deleteHistory && !deleteHistory(entry.taskId) -> false
            entry.deleteTask && !deleteTask(entry.taskId) -> false
            !entry.deleteTask && !clearReferences(entry) -> false
            else -> cleanupRepository.delete(entry.taskId)
        }
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (error: Exception) {
        false
    }

    private fun isSuperseded(entry: DownloadCleanupEntry, task: DownloadTask): Boolean {
        val targetChanged = task.destinationUri != entry.destinationUri ||
            task.partialPath != entry.partialPath
        if (task.status == DownloadStatus.COMPLETED) {
            return targetChanged || !entry.deleteTask
        }
        return targetChanged && (task.destinationUri != null || task.partialPath != null)
    }

    private suspend fun deleteHistory(taskId: String): Boolean = try {
        if (historyRepository.getById(taskId) != null) {
            historyRepository.delete(taskId)
        }
        historyRepository.getById(taskId) == null
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (error: Exception) {
        false
    }

    private suspend fun deleteTask(taskId: String): Boolean = try {
        if (repository.getById(taskId) != null) {
            repository.delete(taskId)
        }
        repository.getById(taskId) == null
    } catch (cancellation: CancellationException) {
        throw cancellation
    } catch (error: Exception) {
        false
    }

    private suspend fun clearReferences(entry: DownloadCleanupEntry): Boolean {
        val task = repository.getById(entry.taskId) ?: return true
        val now = currentTimeMillis()
        val destinationCleared = try {
            repository.updateDestination(
                id = entry.taskId,
                destinationUri = null,
                partialPath = null,
                displayName = task.displayName,
                updatedAtEpochMillis = now,
            )
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Exception) {
            false
        }
        if (!destinationCleared) return false

        val progressCleared = try {
            repository.updateProgress(
                id = entry.taskId,
                downloadedBytes = 0L,
                totalBytes = null,
                etag = null,
                lastModified = null,
                contentType = null,
                updatedAtEpochMillis = now,
            )
        } catch (cancellation: CancellationException) {
            throw cancellation
        } catch (error: Exception) {
            false
        }
        if (!progressCleared) return false

        if (entry.clearSourceUrl) {
            val sourceCleared = try {
                repository.clearSourceUrl(entry.taskId, now)
            } catch (cancellation: CancellationException) {
                throw cancellation
            } catch (error: Exception) {
                false
            }
            if (!sourceCleared) return false
        }

        val latest = repository.getById(entry.taskId) ?: return true
        if (latest.destinationUri != null || latest.partialPath != null) return false
        if (latest.downloadedBytes != 0L) return false
        if (entry.clearSourceUrl && latest.sourceUrl.isNotBlank()) return false
        return true
    }
}
