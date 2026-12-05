package id.my.mediaro.data.download.engine

import id.my.mediaro.domain.model.DownloadError
import java.io.IOException

class DownloadFailure(
    val error: DownloadError,
    message: String,
    val httpStatus: Int? = null,
    val retryAfter: String? = null,
) : IOException(message)
