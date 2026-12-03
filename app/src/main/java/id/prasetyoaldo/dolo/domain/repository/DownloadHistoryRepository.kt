package id.prasetyoaldo.dolo.domain.repository

import id.prasetyoaldo.dolo.domain.model.DownloadedMedia
import kotlinx.coroutines.flow.Flow

interface DownloadHistoryRepository {
    fun observeAll(): Flow<List<DownloadedMedia>>

    suspend fun getById(id: String): DownloadedMedia?

    suspend fun insert(item: DownloadedMedia)

    suspend fun update(item: DownloadedMedia): Boolean

    suspend fun delete(id: String): Boolean

    suspend fun clear()
}
