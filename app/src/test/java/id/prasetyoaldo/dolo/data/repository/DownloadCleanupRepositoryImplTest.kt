package id.prasetyoaldo.dolo.data.repository

import id.prasetyoaldo.dolo.data.download.DownloadCleanupEntry
import id.prasetyoaldo.dolo.data.local.database.DownloadCleanupDao
import id.prasetyoaldo.dolo.data.local.database.DownloadCleanupEntity
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class DownloadCleanupRepositoryImplTest {
    @Test
    fun deleteIsIdempotentWhenAnotherProcessAlreadyRemovedEntry() = runTest {
        val dao = FakeCleanupDao()
        val repository = DownloadCleanupRepositoryImpl(dao)

        assertTrue(repository.delete("task-1"))
        assertTrue(repository.delete("task-1"))
    }

    @Test
    fun deleteReturnsTrueWhenEntryWasRemoved() = runTest {
        val entity = entity()
        val dao = FakeCleanupDao(linkedMapOf(entity.taskId to entity))
        val repository = DownloadCleanupRepositoryImpl(dao)

        assertTrue(repository.delete(entity.taskId))
        assertTrue(dao.entries.isEmpty())
    }

    @Test
    fun enqueueFailureReturnsFalse() = runTest {
        val dao = FakeCleanupDao().apply { failUpsert = true }
        val repository = DownloadCleanupRepositoryImpl(dao)

        assertFalse(repository.enqueue(entry()))
    }

    @Test
    fun enqueueCancellationIsPropagated() = runTest {
        val dao = FakeCleanupDao().apply {
            throwOnUpsert = CancellationException("dibatalkan")
        }
        val repository = DownloadCleanupRepositoryImpl(dao)

        val error = runCatching { repository.enqueue(entry()) }.exceptionOrNull()
        assertTrue(error is CancellationException)
    }

    private fun entry() = DownloadCleanupEntry(
        taskId = "task-1",
        destinationUri = "content://download/task-1",
        partialPath = "mem:task-1",
        deleteHistory = true,
        deleteTask = false,
        clearSourceUrl = true,
        createdAtEpochMillis = 1L,
        updatedAtEpochMillis = 2L,
    )

    private fun entity() = DownloadCleanupEntity(
        taskId = "task-1",
        destinationUri = "content://download/task-1",
        partialPath = "mem:task-1",
        deleteHistory = true,
        deleteTask = false,
        clearSourceUrl = true,
        createdAtEpochMillis = 1L,
        updatedAtEpochMillis = 2L,
    )

    private class FakeCleanupDao(
        val entries: MutableMap<String, DownloadCleanupEntity> = linkedMapOf(),
    ) : DownloadCleanupDao {
        var failUpsert = false
        var throwOnUpsert: Throwable? = null

        override suspend fun getAll(): List<DownloadCleanupEntity> = entries.values.toList()

        override suspend fun getById(taskId: String): DownloadCleanupEntity? = entries[taskId]

        override suspend fun upsert(entity: DownloadCleanupEntity) {
            throwOnUpsert?.let { throw it }
            if (failUpsert) throw IOException("upsert gagal")
            entries[entity.taskId] = entity
        }

        override suspend fun deleteById(taskId: String): Int =
            if (entries.remove(taskId) != null) 1 else 0
    }
}
