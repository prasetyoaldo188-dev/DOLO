package id.prasetyoaldo.dolo.data.local.database

import android.content.Context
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

    private fun openDatabase(context: Context, name: String): DoloDatabase =
        Room.databaseBuilder(context, DoloDatabase::class.java, name).build()
}
