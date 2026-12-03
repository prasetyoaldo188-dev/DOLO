package id.prasetyoaldo.dolo.data.scraper

import id.prasetyoaldo.dolo.domain.model.ScraperStatus
import java.io.IOException

class ScraperException(
    message: String,
    val status: ScraperStatus,
    val httpStatus: Int? = null,
    cause: Throwable? = null,
) : IOException(message, cause)
