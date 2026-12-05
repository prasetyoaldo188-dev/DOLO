package id.prasetyoaldo.dolo.data.local.database

import android.content.Context
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import id.prasetyoaldo.dolo.data.repository.DownloadHistoryRepositoryImpl
import id.prasetyoaldo.dolo.domain.model.DownloadedMedia
import id.prasetyoaldo.dolo.domain.model.MediaType
import java.util.UUID
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DoloDatabaseTest {

    @Test
    fun metadataSurvivesDatabaseReopen() = runTest {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val databaseName = "dolo-test-${UUID.randomUUID()}.db"
        val media = DownloadedMedia(
            id = "persisted",
            displayName = "Media tetap",
            sourceHost = "example.com",
            mediaType = MediaType.AUDIO,
            mimeType = "audio/mpeg",
            contentUri = "content://media/external/audio/media/1",
            sizeBytes = 4096L,
            createdAtEpochMillis = 42L,
        )

        try {
            var database = openDatabase(context, databaseName)
            DownloadHistoryRepositoryImpl(database.downloadHistoryDao()).insert(media)
            database.close()

            database = openDatabase(context, databaseName)
            val restored = DownloadHistoryRepositoryImpl(
                database.downloadHistoryDao(),
            ).getById(media.id)
            database.close()

            assertEquals(media, restored)
        } finally {
            context.deleteDatabase(databaseName)
        }
    }

    @Test
    fun migratesVersionTwoTasksAndNormalizesLegacyRunningStatus() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val databaseName = "dolo-migration-${UUID.randomUUID()}.db"
        val databaseFile = context.getDatabasePath(databaseName)
        databaseFile.parentFile?.mkdirs()

        try {
            createVersionTwoDatabase(databaseFile)

            val database = Room.databaseBuilder(context, DoloDatabase::class.java, databaseName)
                .addMigrations(
                    DoloDatabase.MIGRATION_1_2,
                    DoloDatabase.MIGRATION_2_3,
                    DoloDatabase.MIGRATION_3_4,
                )
                .build()
            val task = kotlinx.coroutines.runBlocking {
                database.downloadTaskDao().getById("legacy-running")
            }
            database.close()

            assertEquals("DOWNLOADING", task?.status)
            assertEquals(null, task?.dedupKey)
        } finally {
            context.deleteDatabase(databaseName)
        }
    }

    private fun createVersionTwoDatabase(file: java.io.File) {
        SQLiteDatabase.openOrCreateDatabase(file, null).use { database ->
            database.execSQL(
                "CREATE TABLE IF NOT EXISTS `download_history` (" +
                    "`id` TEXT NOT NULL, " +
                    "`displayName` TEXT NOT NULL, " +
                    "`sourceHost` TEXT, " +
                    "`mediaType` TEXT NOT NULL, " +
                    "`mimeType` TEXT, " +
                    "`contentUri` TEXT NOT NULL, " +
                    "`sizeBytes` INTEGER, " +
                    "`createdAtEpochMillis` INTEGER NOT NULL, " +
                    "PRIMARY KEY(`id`))",
            )
            database.execSQL(
                "CREATE INDEX IF NOT EXISTS `index_download_history_createdAtEpochMillis` " +
                    "ON `download_history` (`createdAtEpochMillis`)",
            )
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
            database.execSQL(
                "INSERT INTO `download_tasks` (" +
                    "id, displayName, sourceHost, mediaType, format, mimeType, " +
                    "encryptedSourceUrl, urlIv, encryptionVersion, status, totalBytes, " +
                    "downloadedBytes, destinationUri, partialPath, etag, lastModified, " +
                    "contentType, error, retryCount, createdAtEpochMillis, " +
                    "updatedAtEpochMillis, completedAtEpochMillis" +
                    ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)",
                arrayOf<Any?>(
                    "legacy-running",
                    "video.mp4",
                    "example.com",
                    "VIDEO",
                    "MP4",
                    "video/mp4",
                    "cipher",
                    "iv",
                    1,
                    "RUNNING",
                    null,
                    10L,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    0,
                    1L,
                    2L,
                    null,
                ),
            )
            database.version = 2
        }
    }

    private fun openDatabase(context: Context, name: String): DoloDatabase =
        Room.databaseBuilder(context, DoloDatabase::class.java, name).build()
}
