package com.gardeningapp.online

import android.app.job.JobInfo
import android.app.job.JobParameters
import android.app.job.JobScheduler
import android.app.job.JobService
import android.content.ComponentName
import android.content.Context
import com.gardeningapp.GardenApplication
import java.util.concurrent.TimeUnit
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch

/** Saves online once there is a connection, for changes the app couldn't send while it was open. */
class SaveJobService : JobService() {
    private var saving: Job? = null

    override fun onStartJob(params: JobParameters): Boolean {
        val app = application as GardenApplication
        val saver = app.container.accounts?.saver ?: return false
        saving = app.scope.launch {
            // Refreshing, so a phone that is behind catches up, which can change its reminders.
            val isDone = saver.refresh()
            app.notifications.sync()
            jobFinished(params, !isDone)
        }
        return true
    }

    override fun onStopJob(params: JobParameters): Boolean {
        saving?.cancel()
        return true
    }

    companion object {
        private const val JOB_ID = 1
        private val DELAY_MILLIS = TimeUnit.MINUTES.toMillis(1)

        /** Asks for one save later, unless one is already waiting. It survives a restart. */
        fun schedule(context: Context) {
            val scheduler = context.getSystemService(JobScheduler::class.java)
            if (scheduler.getPendingJob(JOB_ID) != null) return
            scheduler.schedule(
                JobInfo.Builder(JOB_ID, ComponentName(context, SaveJobService::class.java))
                    .setRequiredNetworkType(JobInfo.NETWORK_TYPE_ANY)
                    .setMinimumLatency(DELAY_MILLIS)
                    .setPersisted(true)
                    .build(),
            )
        }
    }
}
