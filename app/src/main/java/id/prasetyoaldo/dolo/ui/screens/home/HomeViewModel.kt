package id.prasetyoaldo.dolo.ui.screens.home

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import id.prasetyoaldo.dolo.domain.model.ScraperResult
import id.prasetyoaldo.dolo.domain.model.UrlPlatform
import id.prasetyoaldo.dolo.domain.repository.ScraperRepository
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

class HomeViewModel(
    private val scraperRepository: ScraperRepository,
) : ViewModel() {
    private val _uiState = MutableStateFlow(ScraperUiState())
    val uiState: StateFlow<ScraperUiState> = _uiState.asStateFlow()

    private var activeJob: Job? = null
    private var lastRequestUrl: String? = null
    private var lastPlatform: UrlPlatform? = null

    fun scrape(url: String, platform: UrlPlatform? = null) {
        val requestUrl = url.trim()
        if (requestUrl.isEmpty()) return

        lastRequestUrl = requestUrl
        lastPlatform = platform
        activeJob?.cancel()
        _uiState.value = ScraperUiState(isLoading = true)
        activeJob = viewModelScope.launch {
            val result = scraperRepository.scrape(requestUrl)
            _uiState.value = ScraperUiState(result = result)
        }
    }

    fun cancel() {
        val requestUrl = lastRequestUrl ?: return
        activeJob?.cancel()
        activeJob = null
        _uiState.value = ScraperUiState(
            result = ScraperResult.cancelled(
                requestUrl = requestUrl,
                platform = lastPlatform,
            ),
        )
    }

    fun retry() {
        lastRequestUrl?.let { url -> scrape(url, lastPlatform) }
    }

    fun reset() {
        activeJob?.cancel()
        activeJob = null
        lastRequestUrl = null
        lastPlatform = null
        _uiState.value = ScraperUiState()
    }

    override fun onCleared() {
        activeJob?.cancel()
        super.onCleared()
    }

    companion object {
        fun factory(scraperRepository: ScraperRepository): ViewModelProvider.Factory =
            viewModelFactory {
                initializer { HomeViewModel(scraperRepository) }
            }
    }
}
