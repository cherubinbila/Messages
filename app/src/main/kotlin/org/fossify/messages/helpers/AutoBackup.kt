package org.fossify.messages.helpers

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.job.JobInfo
import android.app.job.JobScheduler
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.util.Log
import androidx.core.app.NotificationCompat
import androidx.core.net.toUri
import androidx.documentfile.provider.DocumentFile
import org.fossify.commons.extensions.getProperPrimaryColor
import org.fossify.commons.extensions.notificationManager
import org.fossify.messages.R
import org.fossify.messages.activities.SettingsActivity
import org.fossify.messages.extensions.config
import org.fossify.messages.models.writeJsonTo
import org.fossify.messages.services.AutoBackupJobService
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

private const val TAG = "AutoBackup"
private const val AUTO_BACKUP_JOB_ID = 7_301
private const val AUTO_BACKUP_CHANNEL_ID = "auto_backup"
private const val AUTO_BACKUP_NOTIFICATION_ID = 7_302
private const val AUTO_BACKUP_PREFIX = "Messages_auto_"
private const val BACKUP_MIME_TYPE = "application/json"

/**
 * Streams the messages into [outputStream] as a JSON array, one message at a time, so memory use is
 * bounded by the largest message instead of the whole history. Returns the number of messages.
 */
fun writeMessagesBackup(
    context: Context,
    outputStream: OutputStream,
    getSms: Boolean,
    getMms: Boolean,
): Int {
    var count = 0
    outputStream.write('['.code)
    MessagesReader(context).forEachMessageToExport(getSms = getSms, getMms = getMms) { message ->
        if (count > 0) {
            outputStream.write(','.code)
        }
        message.writeJsonTo(outputStream)
        count++
    }
    outputStream.write(']'.code)
    return count
}

/** Plans the next backups, or cancels them when automatic backups are off. */
fun Context.scheduleAutoBackup() {
    val jobScheduler = getSystemService(JobScheduler::class.java)
    if (!config.autoBackup || config.autoBackupTreeUri.isEmpty()) {
        jobScheduler.cancel(AUTO_BACKUP_JOB_ID)
        return
    }

    val job = JobInfo.Builder(
        AUTO_BACKUP_JOB_ID,
        ComponentName(this, AutoBackupJobService::class.java)
    )
        .setPeriodic(TimeUnit.DAYS.toMillis(config.autoBackupIntervalDays.toLong()))
        .setRequiresBatteryNotLow(true)
        .setPersisted(true)
        .build()
    jobScheduler.schedule(job)
}

/** The name of the chosen backup folder, or null when there is none or it is gone. */
fun Context.getAutoBackupFolderName(): String? {
    val uri = config.autoBackupTreeUri.ifEmpty { return null }
    return DocumentFile.fromTreeUri(this, uri.toUri())?.name
}

/**
 * Writes a new backup of every SMS and MMS to the chosen folder, then deletes the oldest automatic
 * backups beyond the number to keep. Returns false and notifies when the backup failed.
 */
@Suppress("TooGenericExceptionCaught") // Any failure must reach the user, not crash the job
fun Context.runAutoBackup(): Boolean {
    val folder = config.autoBackupTreeUri.ifEmpty { null }
        ?.let { DocumentFile.fromTreeUri(this, it.toUri()) }
    if (folder == null || !folder.canWrite()) {
        showAutoBackupFailedNotification(getString(R.string.auto_backup_folder_unavailable))
        return false
    }

    val timestamp = SimpleDateFormat("yyyy-MM-dd_HH-mm-ss", Locale.US).format(Date())
    val file = folder.createFile(BACKUP_MIME_TYPE, AUTO_BACKUP_PREFIX + timestamp)
    if (file == null) {
        showAutoBackupFailedNotification(getString(R.string.auto_backup_folder_unavailable))
        return false
    }

    return try {
        contentResolver.openOutputStream(file.uri)!!.buffered().use {
            writeMessagesBackup(this, it, getSms = true, getMms = true)
        }
        config.lastAutoBackupTime = System.currentTimeMillis()
        deleteOldAutoBackups(folder)
        notificationManager.cancel(AUTO_BACKUP_NOTIFICATION_ID)
        true
    } catch (e: Exception) {
        Log.e(TAG, "Automatic backup failed", e)
        file.delete()
        showAutoBackupFailedNotification(e.localizedMessage ?: e.toString())
        false
    }
}

private fun Context.deleteOldAutoBackups(folder: DocumentFile) {
    folder.listFiles()
        .filter { it.isFile && it.name?.startsWith(AUTO_BACKUP_PREFIX) == true }
        .sortedByDescending { it.name }
        .drop(config.autoBackupKeepCount)
        .forEach { it.delete() }
}

private fun Context.showAutoBackupFailedNotification(reason: String) {
    val channel = NotificationChannel(
        AUTO_BACKUP_CHANNEL_ID,
        getString(R.string.auto_backup),
        NotificationManager.IMPORTANCE_DEFAULT
    )
    notificationManager.createNotificationChannel(channel)

    val intent = Intent(this, SettingsActivity::class.java)
        .putExtra(SettingsCategory.EXTRA_CATEGORY, SettingsCategory.BACKUP.name)
    val pendingIntent = PendingIntent.getActivity(
        this,
        AUTO_BACKUP_NOTIFICATION_ID,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    val notification = NotificationCompat.Builder(this, AUTO_BACKUP_CHANNEL_ID)
        .setContentTitle(getString(R.string.auto_backup_failed))
        .setContentText(reason)
        .setStyle(NotificationCompat.BigTextStyle().bigText(reason))
        .setSmallIcon(R.drawable.ic_messenger)
        .setColor(getProperPrimaryColor())
        .setContentIntent(pendingIntent)
        .setAutoCancel(true)
        .build()
    notificationManager.notify(AUTO_BACKUP_NOTIFICATION_ID, notification)
}
