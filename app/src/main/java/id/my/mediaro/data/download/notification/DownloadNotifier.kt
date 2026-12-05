package id.my.mediaro.data.download.notification

import id.my.mediaro.domain.model.DownloadTask

interface DownloadNotifier {
    fun notifyProgress(task: DownloadTask)

    fun notifyCompleted(task: DownloadTask)

    fun notifyFailed(task: DownloadTask)

    fun cancel(taskId: String)
}
