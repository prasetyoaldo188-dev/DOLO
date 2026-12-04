package id.prasetyoaldo.dolo.domain.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class DownloadStateMachineTest {
    @Test
    fun allowsExpectedForwardTransitions() {
        assertTrue(
            DownloadStateMachine.canTransition(
                DownloadStatus.QUEUED,
                DownloadStatus.VALIDATING,
            ),
        )
        assertTrue(
            DownloadStateMachine.canTransition(
                DownloadStatus.VALIDATING,
                DownloadStatus.DOWNLOADING,
            ),
        )
        assertTrue(
            DownloadStateMachine.canTransition(
                DownloadStatus.DOWNLOADING,
                DownloadStatus.RETRY_WAIT,
            ),
        )
        assertTrue(
            DownloadStateMachine.canTransition(
                DownloadStatus.RETRY_WAIT,
                DownloadStatus.DOWNLOADING,
            ),
        )
        assertTrue(
            DownloadStateMachine.canTransition(
                DownloadStatus.DOWNLOADING,
                DownloadStatus.COMPLETED,
            ),
        )
    }

    @Test
    fun allowsRecoveryAndUserTransitions() {
        listOf(
            DownloadStatus.DOWNLOADING,
            DownloadStatus.VALIDATING,
            DownloadStatus.WAITING_FOR_NETWORK,
            DownloadStatus.RETRY_WAIT,
        ).forEach { status ->
            assertTrue(
                "$status harus dapat dipulihkan ke QUEUED",
                DownloadStateMachine.canTransition(status, DownloadStatus.QUEUED),
            )
        }
        assertTrue(
            DownloadStateMachine.canTransition(DownloadStatus.PAUSED, DownloadStatus.QUEUED),
        )
        assertTrue(
            DownloadStateMachine.canTransition(DownloadStatus.FAILED, DownloadStatus.QUEUED),
        )
        assertTrue(
            DownloadStateMachine.canTransition(
                DownloadStatus.NEEDS_USER_ACTION,
                DownloadStatus.QUEUED,
            ),
        )
        assertTrue(
            DownloadStateMachine.canTransition(
                DownloadStatus.INSUFFICIENT_STORAGE,
                DownloadStatus.QUEUED,
            ),
        )
    }

    @Test
    fun rejectsIllegalTransitions() {
        listOf(
            DownloadStatus.COMPLETED to DownloadStatus.QUEUED,
            DownloadStatus.CANCELLED to DownloadStatus.DOWNLOADING,
            DownloadStatus.QUEUED to DownloadStatus.COMPLETED,
            DownloadStatus.PAUSED to DownloadStatus.DOWNLOADING,
            DownloadStatus.FAILED to DownloadStatus.COMPLETED,
        ).forEach { (from, to) ->
            assertFalse("$from -> $to seharusnya ditolak", DownloadStateMachine.canTransition(from, to))
        }
    }

    @Test
    fun requireTransitionThrowsForIllegalTransition() {
        val error = assertThrows(IllegalDownloadTransitionException::class.java) {
            DownloadStateMachine.requireTransition(
                DownloadStatus.COMPLETED,
                DownloadStatus.QUEUED,
            )
        }

        assertEquals(DownloadStatus.COMPLETED, error.from)
        assertEquals(DownloadStatus.QUEUED, error.to)
    }

    @Test
    fun mapsLegacyRunningStatusToDownloading() {
        assertEquals(DownloadStatus.DOWNLOADING, DownloadStatus.fromStorageValue("RUNNING"))
        assertEquals(DownloadStatus.DOWNLOADING, DownloadStatus.fromStorageValue("DOWNLOADING"))
        assertEquals(DownloadStatus.FAILED, DownloadStatus.fromStorageValue("TIDAK_DIKENAL"))
        assertEquals(DownloadStatus.FAILED, DownloadStatus.fromStorageValue(null))
    }

    @Test
    fun exposesStatusCapabilities() {
        assertTrue(DownloadStatus.DOWNLOADING.isActive)
        assertTrue(DownloadStatus.DOWNLOADING.canPause)
        assertFalse(DownloadStatus.DOWNLOADING.isTerminal)
        assertTrue(DownloadStatus.PAUSED.canResume)
        assertTrue(DownloadStatus.FAILED.canRetry)
        assertTrue(DownloadStatus.NEEDS_USER_ACTION.requiresUserAction)
        assertTrue(DownloadStatus.NEEDS_USER_ACTION.canRetry)
        assertTrue(DownloadStatus.INSUFFICIENT_STORAGE.canRetry)
        assertTrue(DownloadStatus.COMPLETED.isTerminal)
        assertTrue(DownloadStatus.CANCELLED.isTerminal)
    }
}
