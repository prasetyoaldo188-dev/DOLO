package id.my.mediaro.data.download.scheduler

import id.my.mediaro.domain.model.DownloadTask

interface DownloadScheduler {
    fun schedule(task: DownloadTask): Boolean

    fun cancel(taskId: String)
}
