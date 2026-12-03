package id.prasetyoaldo.dolo.data.repository

import android.database.sqlite.SQLiteConstraintException
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import id.prasetyoaldo.dolo.data.local.database.DoloDatabase
import id.prasetyoaldo.dolo.domain.model.DownloadedMedia
import id.prasetyoaldo.dolo.domain.model.MediaType
import id.prasetyoaldo.dolo.domain.repository.DownloadHistoryRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class DownloadHistoryRepositoryTest {

    private lateinit var database: DoloDatabase
    private lateinit var repository: DownloadHistoryRepository

    @Before
    fun setUp() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            DoloDatabase::class.java,
        ).build()
        repository = DownloadHistoryRepositoryImpl(database.downloadHistoryDao())
    }

    @After
    fun tearDown() {
        database.close()
    }

    @Test
    fun insertAndGetByIdRoundTripsMetadata() = runTest {
        val media = media(id = "one", createdAtEpochMillis = 10L)

        repository.insert(media)

        assertEquals(media, repository.getById(media.id))
    }

    @Test
    fun observeAllReturnsNewestFirst() = runTest {
        repository.insert(media(id = "older", createdAtEpochMillis = 10L))
        repository.insert(media(id = "newer", createdAtEpochMillis = 20L))

        val observed = repository.observeAll().first()

        assertEquals(listOf("newer", "older"), observed.map(DownloadedMedia::id))
    }

    @Test
    fun updateChangesExistingRow() = runTest {
        val original = media(id = "one", displayName = "Lama")
        repository.insert(original)

        val updated = original.copy(displayName = "Baru", sizeBytes = 2048L)
        val didUpdate = repository.update(updated)

        assertTrue(didUpdate)
        assertEquals(updated, repository.getById(original.id))
    }

    @Test
    fun updateMissingRowReturnsFalse() = runTest {
        assertFalse(repository.update(media(id = "missing")))
    }

    @Test
    fun deleteOnlyRemovesRequestedRow() = runTest {
        repository.insert(media(id = "one"))
        repository.insert(media(id = "two"))

        val didDelete = repository.delete("one")

        assertTrue(didDelete)
        assertNull(repository.getById("one"))
        assertNotNull(repository.getById("two"))
    }

    @Test
    fun deleteMissingRowReturnsFalse() = runTest {
        assertFalse(repository.delete("missing"))
    }

    @Test
    fun clearRemovesEveryRow() = runTest {
        repository.insert(media(id = "one"))
        repository.insert(media(id = "two"))

        repository.clear()

        assertTrue(repository.observeAll().first().isEmpty())
    }

    @Test
    fun duplicatePrimaryKeyIsRejected() = runTest {
        val media = media(id = "duplicate")
        repository.insert(media)

        val error = runCatching { repository.insert(media) }.exceptionOrNull()

        assertTrue(
            error is SQLiteConstraintException ||
                error?.message?.contains("UNIQUE", ignoreCase = true) == true,
        )
    }

    @Test(expected = IllegalArgumentException::class)
    fun blankLookupIdIsRejected() = runTest {
        repository.getById(" ")
    }

    @Test(expected = IllegalArgumentException::class)
    fun blankDeleteIdIsRejected() = runTest {
        repository.delete("")
    }

    private fun media(
        id: String,
        displayName: String = "Video contoh",
        createdAtEpochMillis: Long = 1L,
    ) = DownloadedMedia(
        id = id,
        displayName = displayName,
        sourceHost = "example.com",
        mediaType = MediaType.VIDEO,
        mimeType = "video/mp4",
        contentUri = "content://media/external/video/media/$id",
        sizeBytes = 1024L,
        createdAtEpochMillis = createdAtEpochMillis,
    )
}
