package id.prasetyoaldo.dolo.ui.screens.home

import id.prasetyoaldo.dolo.domain.model.ScraperResult
import id.prasetyoaldo.dolo.domain.model.ScraperStatus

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
