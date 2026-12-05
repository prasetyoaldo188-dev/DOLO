package id.my.mediaro.data.scraper

import id.my.mediaro.domain.model.ScraperStatus
import java.io.IOException

class ScraperException(
    message: String,
    val status: ScraperStatus,
    val httpStatus: Int? = null,
    cause: Throwable? = null,
) : IOException(message, cause)
