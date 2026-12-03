package id.prasetyoaldo.dolo.domain.repository

import id.prasetyoaldo.dolo.domain.model.ScraperResult

interface ScraperRepository {
    suspend fun scrape(url: String): ScraperResult
}
