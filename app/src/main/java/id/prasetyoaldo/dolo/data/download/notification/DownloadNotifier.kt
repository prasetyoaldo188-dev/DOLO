package id.prasetyoaldo.dolo.data.download.notification

import id.prasetyoaldo.dolo.domain.model.DownloadTask

interface DownloadNotifier {
    fun notifyProgress(task: DownloadTask)

    fun notifyCompleted(task: DownloadTask)

    fun notifyFailed(task: DownloadTask)

    fun cancel(taskId: String)
}
