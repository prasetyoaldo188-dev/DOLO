package id.prasetyoaldo.dolo.domain.repository

import id.prasetyoaldo.dolo.domain.model.DownloadError
import id.prasetyoaldo.dolo.domain.model.DownloadRequest
import id.prasetyoaldo.dolo.domain.model.DownloadStatus
import id.prasetyoaldo.dolo.domain.model.DownloadTask
import kotlinx.coroutines.flow.Flow

data class DownloadCreateResult(
    val task: DownloadTask,
    val created: Boolean,
)

interface DownloadTaskRepository {
    fun observeAll(): Flow<List<DownloadTask>>

    suspend fun getById(id: String): DownloadTask?

    suspend fun create(request: DownloadRequest): DownloadTask

    suspend fun createIfAbsent(request: DownloadRequest): DownloadCreateResult

    suspend fun updateProgress(
        id: String,
        downloadedBytes: Long,
        totalBytes: Long?,
        etag: String?,
        lastModified: String?,
        contentType: String?,
        updatedAtEpochMillis: Long,
    ): Boolean

    suspend fun updateStatus(
        id: String,
        status: DownloadStatus,
        error: DownloadError?,
        retryCount: Int,
        updatedAtEpochMillis: Long,
    ): Boolean

    suspend fun updateDestination(
        id: String,
        destinationUri: String?,
        partialPath: String?,
        displayName: String,
        updatedAtEpochMillis: Long,
    ): Boolean

    suspend fun complete(
        id: String,
        destinationUri: String,
        displayName: String,
        sizeBytes: Long,
        contentType: String?,
        etag: String?,
        lastModified: String?,
        completedAtEpochMillis: Long,
    ): Boolean

    suspend fun clearSourceUrl(id: String, updatedAtEpochMillis: Long): Boolean

    suspend fun delete(id: String): Boolean

    suspend fun recoverInterrupted(updatedAtEpochMillis: Long): List<DownloadTask>

    suspend fun getCancelledWithArtifacts(): List<DownloadTask>

    suspend fun clearAll()
}
