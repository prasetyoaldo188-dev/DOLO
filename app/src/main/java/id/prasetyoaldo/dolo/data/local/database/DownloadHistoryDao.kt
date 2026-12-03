package id.prasetyoaldo.dolo.data.local.database

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface DownloadHistoryDao {
    @Query("SELECT * FROM download_history ORDER BY createdAtEpochMillis DESC")
    fun observeAll(): Flow<List<DownloadHistoryEntity>>

    @Query("SELECT * FROM download_history WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): DownloadHistoryEntity?

    @Insert(onConflict = OnConflictStrategy.ABORT)
    suspend fun insert(entity: DownloadHistoryEntity)

    @Update
    suspend fun update(entity: DownloadHistoryEntity): Int

    @Query("DELETE FROM download_history WHERE id = :id")
    suspend fun deleteById(id: String): Int

    @Query("DELETE FROM download_history")
    suspend fun clear()
}
