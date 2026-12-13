package org.fossify.messages.services

import android.app.job.JobParameters
import android.app.job.JobService
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.messages.helpers.runAutoBackup

/** Runs the periodic automatic backup planned by scheduleAutoBackup. */
class AutoBackupJobService : JobService() {
    override fun onStartJob(params: JobParameters): Boolean {
        ensureBackgroundThread {
            runAutoBackup()
            jobFinished(params, false)
        }
        return true
    }

    // The next period runs a new backup anyway
    override fun onStopJob(params: JobParameters) = false
}
