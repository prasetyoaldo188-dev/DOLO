package id.prasetyoaldo.dolo.data.local.database

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "download_cleanup",
    indices = [Index(value = ["createdAtEpochMillis"])],
)
data class DownloadCleanupEntity(
    @PrimaryKey
    @ColumnInfo(name = "taskId")
    val taskId: String,
    @ColumnInfo(name = "destinationUri")
    val destinationUri: String?,
    @ColumnInfo(name = "partialPath")
    val partialPath: String?,
    @ColumnInfo(name = "deleteHistory")
    val deleteHistory: Boolean,
    @ColumnInfo(name = "deleteTask")
    val deleteTask: Boolean,
    @ColumnInfo(name = "clearSourceUrl")
    val clearSourceUrl: Boolean,
    @ColumnInfo(name = "createdAtEpochMillis")
    val createdAtEpochMillis: Long,
    @ColumnInfo(name = "updatedAtEpochMillis")
    val updatedAtEpochMillis: Long,
)
