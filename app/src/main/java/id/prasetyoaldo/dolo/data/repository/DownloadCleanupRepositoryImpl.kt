package id.prasetyoaldo.dolo.data.repository

import id.prasetyoaldo.dolo.data.download.DownloadCleanupEntry
import id.prasetyoaldo.dolo.data.download.DownloadCleanupRepository
import id.prasetyoaldo.dolo.data.local.database.DownloadCleanupDao
import id.prasetyoaldo.dolo.data.local.database.DownloadCleanupEntity

class DownloadCleanupRepositoryImpl(
    private val dao: DownloadCleanupDao,
) : DownloadCleanupRepository {
    override suspend fun getAll(): List<DownloadCleanupEntry> =
        dao.getAll().map { entity -> entity.toDomain() }

    override suspend fun getById(taskId: String): DownloadCleanupEntry? {
        require(taskId.isNotBlank()) { "ID pembersihan tidak boleh kosong." }
        return dao.getById(taskId)?.toDomain()
    }

    override suspend fun enqueue(entry: DownloadCleanupEntry): Boolean {
        require(entry.taskId.isNotBlank()) { "ID pembersihan tidak boleh kosong." }
        return runCatching {
            dao.upsert(entry.toEntity())
            dao.getById(entry.taskId) != null
        }.getOrDefault(false)
    }

    override suspend fun delete(taskId: String): Boolean {
        require(taskId.isNotBlank()) { "ID pembersihan tidak boleh kosong." }
        return dao.deleteById(taskId) > 0
    }
}

private fun DownloadCleanupEntity.toDomain() = DownloadCleanupEntry(
    taskId = taskId,
    destinationUri = destinationUri,
    partialPath = partialPath,
    deleteHistory = deleteHistory,
    deleteTask = deleteTask,
    clearSourceUrl = clearSourceUrl,
    createdAtEpochMillis = createdAtEpochMillis,
    updatedAtEpochMillis = updatedAtEpochMillis,
)

private fun DownloadCleanupEntry.toEntity() = DownloadCleanupEntity(
    taskId = taskId,
    destinationUri = destinationUri,
    partialPath = partialPath,
    deleteHistory = deleteHistory,
    deleteTask = deleteTask,
    clearSourceUrl = clearSourceUrl,
    createdAtEpochMillis = createdAtEpochMillis,
    updatedAtEpochMillis = updatedAtEpochMillis,
)
