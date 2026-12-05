package id.prasetyoaldo.dolo.data.download

data class DownloadCleanupEntry(
    val taskId: String,
    val destinationUri: String?,
    val partialPath: String?,
    val deleteHistory: Boolean,
    val deleteTask: Boolean,
    val clearSourceUrl: Boolean,
    val createdAtEpochMillis: Long,
    val updatedAtEpochMillis: Long,
)

interface DownloadCleanupRepository {
    suspend fun getAll(): List<DownloadCleanupEntry>

    suspend fun getById(taskId: String): DownloadCleanupEntry?

    suspend fun enqueue(entry: DownloadCleanupEntry): Boolean

    suspend fun delete(taskId: String): Boolean
}
