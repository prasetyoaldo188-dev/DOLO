package id.prasetyoaldo.dolo.data.local.database

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [
        DownloadHistoryEntity::class,
        DownloadTaskEntity::class,
    ],
    version = 2,
    exportSchema = true,
)
@TypeConverters(MediaTypeConverter::class)
abstract class DoloDatabase : RoomDatabase() {
    abstract fun downloadHistoryDao(): DownloadHistoryDao

    abstract fun downloadTaskDao(): DownloadTaskDao

    companion object {
        const val DATABASE_NAME = "dolo_local.db"

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(database: SupportSQLiteDatabase) {
                database.execSQL(
                    "CREATE TABLE IF NOT EXISTS `download_tasks` (" +
                        "`id` TEXT NOT NULL, " +
                        "`displayName` TEXT NOT NULL, " +
                        "`sourceHost` TEXT, " +
                        "`mediaType` TEXT NOT NULL, " +
                        "`format` TEXT NOT NULL, " +
                        "`mimeType` TEXT, " +
                        "`encryptedSourceUrl` TEXT NOT NULL, " +
                        "`urlIv` TEXT NOT NULL, " +
                        "`encryptionVersion` INTEGER NOT NULL, " +
                        "`status` TEXT NOT NULL, " +
                        "`totalBytes` INTEGER, " +
                        "`downloadedBytes` INTEGER NOT NULL, " +
                        "`destinationUri` TEXT, " +
                        "`partialPath` TEXT, " +
                        "`etag` TEXT, " +
                        "`lastModified` TEXT, " +
                        "`contentType` TEXT, " +
                        "`error` TEXT, " +
                        "`retryCount` INTEGER NOT NULL, " +
                        "`createdAtEpochMillis` INTEGER NOT NULL, " +
                        "`updatedAtEpochMillis` INTEGER NOT NULL, " +
                        "`completedAtEpochMillis` INTEGER, " +
                        "PRIMARY KEY(`id`))",
                )
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_download_tasks_status` " +
                        "ON `download_tasks` (`status`)",
                )
                database.execSQL(
                    "CREATE INDEX IF NOT EXISTS `index_download_tasks_createdAtEpochMillis` " +
                        "ON `download_tasks` (`createdAtEpochMillis`)",
                )
            }
        }

        fun create(
            context: Context,
            name: String = DATABASE_NAME,
        ): DoloDatabase = Room.databaseBuilder(
            context.applicationContext,
            DoloDatabase::class.java,
            name,
        )
            .addMigrations(MIGRATION_1_2)
            .build()
    }
}
