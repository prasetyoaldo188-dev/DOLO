package id.prasetyoaldo.dolo.data.local.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query

@Dao
interface DownloadCleanupDao {
    @Query("SELECT * FROM download_cleanup ORDER BY createdAtEpochMillis ASC")
    suspend fun getAll(): List<DownloadCleanupEntity>

    @Query("SELECT * FROM download_cleanup WHERE taskId = :taskId LIMIT 1")
    suspend fun getById(taskId: String): DownloadCleanupEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(entity: DownloadCleanupEntity)

    @Query("DELETE FROM download_cleanup WHERE taskId = :taskId")
    suspend fun deleteById(taskId: String): Int
}
