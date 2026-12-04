package id.prasetyoaldo.dolo.data.download.notification

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import id.prasetyoaldo.dolo.DoloApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class DownloadActionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val taskId = intent.getStringExtra(DownloadNotificationManager.EXTRA_TASK_ID)
            ?.takeIf { it.isNotBlank() }
            ?: return
        val application = context.applicationContext as? DoloApplication ?: return
        val pendingResult = goAsync()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                val coordinator = application.container.downloadCoordinator
                when (intent.action) {
                    DownloadNotificationManager.ACTION_PAUSE -> coordinator.pause(taskId)
                    DownloadNotificationManager.ACTION_RESUME -> coordinator.resume(taskId)
                    DownloadNotificationManager.ACTION_RETRY -> coordinator.retry(taskId)
                    DownloadNotificationManager.ACTION_CANCEL -> coordinator.cancel(taskId)
                }
            } catch (_: Throwable) {
            } finally {
                pendingResult.finish()
            }
        }
    }
}
