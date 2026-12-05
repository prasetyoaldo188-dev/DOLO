package id.my.mediaro.domain.repository

import id.my.mediaro.domain.model.ScraperResult

interface ScraperRepository {
    suspend fun scrape(url: String): ScraperResult
}
