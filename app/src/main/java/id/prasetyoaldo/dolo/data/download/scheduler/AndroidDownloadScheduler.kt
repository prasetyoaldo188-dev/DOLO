package id.prasetyoaldo.dolo.data.download.scheduler

import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import androidx.annotation.RequiresApi
import androidx.core.content.ContextCompat
import id.prasetyoaldo.dolo.domain.model.DownloadTask

class AndroidDownloadScheduler(
    private val context: Context,
) : DownloadScheduler {
    private val jobScheduler = context.getSystemService(JobScheduler::class.java)

    override fun schedule(task: DownloadTask): Boolean {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            if (runCatching { scheduleUserInitiated(task) }.getOrDefault(false)) return true
        }
        return startForegroundService(task.id)
    }

    override fun cancel(taskId: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            jobScheduler?.cancel(jobIdFor(taskId))
        }
        runCatching {
            context.startService(
                Intent(context, DownloadForegroundService::class.java).apply {
                    action = DownloadForegroundService.ACTION_STOP_TASK
                    putExtra(DownloadForegroundService.EXTRA_TASK_ID, taskId)
                },
            )
        }
    }

    @RequiresApi(Build.VERSION_CODES.UPSIDE_DOWN_CAKE)
    private fun scheduleUserInitiated(task: DownloadTask): Boolean {
        val scheduler = jobScheduler ?: return false
        val extras = Bundle().apply {
            putString(DownloadJobService.EXTRA_TASK_ID, task.id)
        }
        val estimatedBytes: Long = task.totalBytes
            ?.takeIf { it > 0L }
            ?: JobInfo.NETWORK_BYTES_UNKNOWN.toLong()
        val builder = JobInfo.Builder(
            jobIdFor(task.id),
            ComponentName(context, DownloadJobService::class.java),
        )
            .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
            .setUserInitiated(true)
            .setEstimatedNetworkBytes(estimatedBytes, 0L)
            .setTransferredNetworkBytes(task.downloadedBytes.coerceAtLeast(0L), 0L)
            .setBackoffCriteria(JobInfo.BACKOFF_POLICY_EXPONENTIAL, 30_000L)
            .setExtras(extras)
            .setPersisted(false)
        return scheduler.schedule(builder.build()) == JobScheduler.RESULT_SUCCESS
    }

    private fun startForegroundService(taskId: String): Boolean {
        val intent = Intent(context, DownloadForegroundService::class.java).apply {
            action = DownloadForegroundService.ACTION_RUN_TASK
            putExtra(DownloadForegroundService.EXTRA_TASK_ID, taskId)
        }
        return runCatching {
            ContextCompat.startForegroundService(context, intent)
        }.isSuccess
    }

    private fun jobIdFor(taskId: String): Int {
        val value = taskId.hashCode() and 0x7FFFFFFF
        return if (value == 0) 1 else value
    }
}
