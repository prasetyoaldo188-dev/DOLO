package id.prasetyoaldo.dolo.data.download

import id.prasetyoaldo.dolo.data.download.storage.DownloadStorage
import id.prasetyoaldo.dolo.data.download.storage.DownloadStorageTarget
import id.prasetyoaldo.dolo.domain.model.DownloadTask
import id.prasetyoaldo.dolo.domain.repository.DownloadHistoryRepository
import id.prasetyoaldo.dolo.domain.repository.DownloadTaskRepository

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
        val existing = runCatching { cleanupRepository.getById(task.id) }.getOrNull()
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
        return runCatching { cleanupRepository.enqueue(entry) }.getOrDefault(false)
    }

    suspend fun enqueueIfAbsent(
        task: DownloadTask,
        clearSourceUrl: Boolean,
    ): Boolean {
        val existing = runCatching { cleanupRepository.getById(task.id) }.getOrNull()
        if (existing != null) return true
        return enqueue(task = task, deleteTask = false, clearSourceUrl = clearSourceUrl)
    }

    suspend fun process(taskId: String): Boolean {
        val entry = runCatching { cleanupRepository.getById(taskId) }.getOrNull()
            ?: return true
        return processEntry(entry)
    }

    suspend fun processAll(): Boolean {
        val entries = runCatching { cleanupRepository.getAll() }.getOrElse { return false }
        var allSucceeded = true
        entries.forEach { entry ->
            if (!processEntry(entry)) allSucceeded = false
        }
        return allSucceeded
    }

    private suspend fun processEntry(entry: DownloadCleanupEntry): Boolean {
        val target = DownloadStorageTarget(
            destinationUri = entry.destinationUri,
            partialPath = entry.partialPath,
            displayName = entry.taskId,
            existingBytes = 0L,
        )
        val storageCleared = runCatching { storage.delete(target) }.getOrDefault(false)
        if (!storageCleared) return false

        if (entry.deleteHistory) {
            if (!deleteHistory(entry.taskId)) return false
        }
        if (entry.deleteTask) {
            if (!deleteTask(entry.taskId)) return false
        } else {
            if (!clearReferences(entry)) return false
        }

        return runCatching { cleanupRepository.delete(entry.taskId) }.getOrDefault(false)
    }

    private suspend fun deleteHistory(taskId: String): Boolean = runCatching {
        if (historyRepository.getById(taskId) != null) {
            historyRepository.delete(taskId)
        }
        historyRepository.getById(taskId) == null
    }.getOrDefault(false)

    private suspend fun deleteTask(taskId: String): Boolean = runCatching {
        if (repository.getById(taskId) != null) {
            repository.delete(taskId)
        }
        repository.getById(taskId) == null
    }.getOrDefault(false)

    private suspend fun clearReferences(entry: DownloadCleanupEntry): Boolean {
        val task = repository.getById(entry.taskId) ?: return true
        val now = currentTimeMillis()
        val destinationCleared = runCatching {
            repository.updateDestination(
                id = entry.taskId,
                destinationUri = null,
                partialPath = null,
                displayName = task.displayName,
                updatedAtEpochMillis = now,
            )
        }.getOrDefault(false)
        if (!destinationCleared) return false

        val progressCleared = runCatching {
            repository.updateProgress(
                id = entry.taskId,
                downloadedBytes = 0L,
                totalBytes = null,
                etag = null,
                lastModified = null,
                contentType = null,
                updatedAtEpochMillis = now,
            )
        }.getOrDefault(false)
        if (!progressCleared) return false

        if (entry.clearSourceUrl) {
            val sourceCleared = runCatching {
                repository.clearSourceUrl(entry.taskId, now)
            }.getOrDefault(false)
            if (!sourceCleared) return false
        }

        val latest = repository.getById(entry.taskId) ?: return true
        if (latest.destinationUri != null || latest.partialPath != null) return false
        if (latest.downloadedBytes != 0L) return false
        if (entry.clearSourceUrl && latest.sourceUrl.isNotBlank()) return false
        return true
    }
}
