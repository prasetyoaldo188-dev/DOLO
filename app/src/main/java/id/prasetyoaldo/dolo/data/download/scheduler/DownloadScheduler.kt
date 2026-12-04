package id.prasetyoaldo.dolo.data.download.scheduler

import id.prasetyoaldo.dolo.domain.model.DownloadTask

interface DownloadScheduler {
    fun schedule(task: DownloadTask): Boolean

    fun cancel(taskId: String)
}
