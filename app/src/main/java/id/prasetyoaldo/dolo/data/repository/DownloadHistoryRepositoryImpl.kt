package id.prasetyoaldo.dolo.data.repository

import id.prasetyoaldo.dolo.data.local.database.DownloadHistoryDao
import id.prasetyoaldo.dolo.data.local.database.DownloadHistoryEntity
import id.prasetyoaldo.dolo.domain.model.DownloadedMedia
import id.prasetyoaldo.dolo.domain.repository.DownloadHistoryRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

class DownloadHistoryRepositoryImpl(
    private val dao: DownloadHistoryDao,
) : DownloadHistoryRepository {
    override fun observeAll(): Flow<List<DownloadedMedia>> =
        dao.observeAll().map { entities -> entities.map(DownloadHistoryEntity::toDomain) }

    override suspend fun getById(id: String): DownloadedMedia? {
        require(id.isNotBlank()) { "ID media tidak boleh kosong." }
        return dao.getById(id)?.toDomain()
    }

    override suspend fun insert(item: DownloadedMedia) {
        dao.insert(item.toEntity())
    }

    override suspend fun update(item: DownloadedMedia): Boolean =
        dao.update(item.toEntity()) > 0

    override suspend fun delete(id: String): Boolean {
        require(id.isNotBlank()) { "ID media tidak boleh kosong." }
        return dao.deleteById(id) > 0
    }

    override suspend fun clear() {
        dao.clear()
    }
}

private fun DownloadHistoryEntity.toDomain(): DownloadedMedia = DownloadedMedia(
    id = id,
    displayName = displayName,
    sourceHost = sourceHost,
    mediaType = mediaType,
    mimeType = mimeType,
    contentUri = contentUri,
    sizeBytes = sizeBytes,
    createdAtEpochMillis = createdAtEpochMillis,
)

private fun DownloadedMedia.toEntity(): DownloadHistoryEntity = DownloadHistoryEntity(
    id = id,
    displayName = displayName,
    sourceHost = sourceHost,
    mediaType = mediaType,
    mimeType = mimeType,
    contentUri = contentUri,
    sizeBytes = sizeBytes,
    createdAtEpochMillis = createdAtEpochMillis,
)
