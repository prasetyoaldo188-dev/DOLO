package id.my.mediaro.data.download.scheduler

import android.app.job.JobParameters
import android.app.job.JobService
import android.os.Build
import androidx.annotation.RequiresApi
import id.my.mediaro.MediaRoApplication
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

@RequiresApi(Build.VERSION_CODES.LOLLIPOP)
class DownloadJobService : JobService() {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onStartJob(params: JobParameters): Boolean {
        val taskId = params.extras.getString(EXTRA_TASK_ID)
            ?.takeIf { it.isNotBlank() }
            ?: return false
        val application = application as? MediaRoApplication ?: return false
        val job = application.container.downloadCoordinator.startJob(taskId, scope)
        scope.launch {
            try {
                job.join()
            } finally {
                jobFinished(params, false)
            }
        }
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean {
        val taskId = params.extras.getString(EXTRA_TASK_ID)
            ?.takeIf { it.isNotBlank() }
        if (taskId != null) {
            val application = application as? MediaRoApplication
            application?.let { app ->
                CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
                    app.container.downloadCoordinator.pause(taskId)
                }
            }
        }
        return false
    }

    override fun onDestroy() {
        scope.cancel()
        super.onDestroy()
    }

    companion object {
        const val EXTRA_TASK_ID = "mediaro.extra.download_task_id"
    }
}
