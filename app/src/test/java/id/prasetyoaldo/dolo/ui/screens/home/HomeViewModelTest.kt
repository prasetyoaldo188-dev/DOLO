package id.prasetyoaldo.dolo.ui.screens.home

import id.prasetyoaldo.dolo.domain.model.ScraperResult
import id.prasetyoaldo.dolo.domain.model.ScraperStatus
import id.prasetyoaldo.dolo.domain.model.UrlPlatform
import id.prasetyoaldo.dolo.domain.repository.ScraperRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.awaitCancellation
import kotlinx.coroutines.test.StandardTestDispatcher
import kotlinx.coroutines.test.advanceUntilIdle
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

@OptIn(ExperimentalCoroutinesApi::class)
class HomeViewModelTest {
    private val dispatcher = StandardTestDispatcher()

    @Before
    fun setUp() {
        Dispatchers.setMain(dispatcher)
    }

    @After
    fun tearDown() {
        Dispatchers.resetMain()
    }

    @Test
    fun exposesLoadingThenResult() = runTest(dispatcher) {
        val viewModel = HomeViewModel(FakeScraperRepository { url ->
            success(url)
        })

        viewModel.scrape("https://www.tiktok.com/@dolo/video/1")
        assertTrue(viewModel.uiState.value.isLoading)

        advanceUntilIdle()

        assertFalse(viewModel.uiState.value.isLoading)
        assertEquals(ScraperStatus.SUCCESS, viewModel.uiState.value.status)
    }

    @Test
    fun cancelStopsFetchAndReportsCancellation() = runTest(dispatcher) {
        val viewModel = HomeViewModel(FakeScraperRepository {
            awaitCancellation()
        })

        viewModel.scrape(
            url = "https://www.tiktok.com/@dolo/video/1",
            platform = UrlPlatform.TIKTOK,
        )
        viewModel.cancel()

        assertFalse(viewModel.uiState.value.isLoading)
        assertEquals(ScraperStatus.CANCELLED, viewModel.uiState.value.status)
        assertEquals(UrlPlatform.TIKTOK, viewModel.uiState.value.result?.platform)
    }

    @Test
    fun retryUsesTheLastRequest() = runTest(dispatcher) {
        val repository = FakeScraperRepository { url ->
            ScraperResult.failure(ScraperStatus.NETWORK_ERROR, requestUrl = url)
        }
        val viewModel = HomeViewModel(repository)

        viewModel.scrape("https://www.tiktok.com/@dolo/video/1")
        advanceUntilIdle()
        viewModel.retry()
        advanceUntilIdle()

        assertEquals(2, repository.requests.size)
        assertEquals(repository.requests.first(), repository.requests.last())
    }

    @Test
    fun resetClearsResultAndCancelsWork() = runTest(dispatcher) {
        val repository = FakeScraperRepository { url ->
            success(url)
        }
        val viewModel = HomeViewModel(repository)

        viewModel.scrape("https://www.tiktok.com/@dolo/video/1")
        advanceUntilIdle()
        viewModel.reset()

        assertEquals(ScraperStatus.IDLE, viewModel.uiState.value.status)
        assertEquals(null, viewModel.uiState.value.result)
    }

    private fun success(url: String) = ScraperResult(
        status = ScraperStatus.SUCCESS,
        requestUrl = url,
        platform = UrlPlatform.TIKTOK,
    )

    private class FakeScraperRepository(
        private val block: suspend (String) -> ScraperResult,
    ) : ScraperRepository {
        val requests = mutableListOf<String>()

        override suspend fun scrape(url: String): ScraperResult {
            requests += url
            return block(url)
        }
    }
}
