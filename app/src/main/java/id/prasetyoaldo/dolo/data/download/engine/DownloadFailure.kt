package id.prasetyoaldo.dolo.data.download.engine

import id.prasetyoaldo.dolo.domain.model.DownloadError
import java.io.IOException

class DownloadFailure(
    val error: DownloadError,
    message: String,
    val httpStatus: Int? = null,
    val retryAfter: String? = null,
) : IOException(message)
