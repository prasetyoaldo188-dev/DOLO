package id.my.mediaro.ui.screens.home

import id.my.mediaro.domain.model.ScraperResult
import id.my.mediaro.domain.model.ScraperStatus

data class ScraperUiState(
    val isLoading: Boolean = false,
    val result: ScraperResult? = null,
) {
    val status: ScraperStatus
        get() = when {
            isLoading -> ScraperStatus.FETCHING
            result != null -> result.status
            else -> ScraperStatus.IDLE
        }
}
