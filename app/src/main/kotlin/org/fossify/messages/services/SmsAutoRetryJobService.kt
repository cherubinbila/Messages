package org.fossify.messages.services

import android.app.job.JobParameters
import android.app.job.JobService
import org.fossify.commons.helpers.ensureBackgroundThread
import org.fossify.messages.helpers.runSmsAutoRetries

/** Sends again the SMS that failed for lack of network, as planned by queueSmsAutoRetry. */
class SmsAutoRetryJobService : JobService() {
    override fun onStartJob(params: JobParameters): Boolean {
        ensureBackgroundThread {
            runSmsAutoRetries()
            jobFinished(params, false)
        }
        return true
    }

    // Every run plans the next one, so a stopped run loses nothing
    override fun onStopJob(params: JobParameters) = false
}
