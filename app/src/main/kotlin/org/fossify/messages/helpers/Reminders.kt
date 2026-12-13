package org.fossify.messages.helpers

import android.app.AlarmManager
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.AlarmManagerCompat
import androidx.core.app.NotificationCompat
import org.fossify.commons.extensions.getProperPrimaryColor
import org.fossify.commons.extensions.getSharedPrefs
import org.fossify.commons.extensions.notificationManager
import org.fossify.messages.R
import org.fossify.messages.activities.ThreadActivity
import org.fossify.messages.extensions.config
import org.fossify.messages.receivers.ReminderReceiver
import org.json.JSONArray
import org.json.JSONObject
import kotlin.random.Random

private const val REMINDERS_CHANNEL_ID = "reminders"
private const val EXTRA_REMINDER_ID = "reminder_id"

/** A message the user asked to be reminded of at [time], in milliseconds. */
data class Reminder(
    val id: Int,
    val threadId: Long,
    val sender: String,
    val body: String,
    val time: Long,
) {
    fun toJson(): JSONObject = JSONObject()
        .put("id", id)
        .put("threadId", threadId)
        .put("sender", sender)
        .put("body", body)
        .put("time", time)

    companion object {
        fun fromJson(json: JSONObject) = Reminder(
            id = json.getInt("id"),
            threadId = json.getLong("threadId"),
            sender = json.getString("sender"),
            body = json.getString("body"),
            time = json.getLong("time"),
        )
    }
}

private fun Context.getReminders(): List<Reminder> {
    val array = JSONArray(getSharedPrefs().getString(REMINDERS, null) ?: "[]")
    return List(array.length()) { Reminder.fromJson(array.getJSONObject(it)) }
}

private fun Context.saveReminders(reminders: List<Reminder>) {
    val array = JSONArray()
    reminders.forEach { array.put(it.toJson()) }
    getSharedPrefs().edit().putString(REMINDERS, array.toString()).apply()
}

/** Reminds of the message [body] of [sender] in conversation [threadId] at [time]. */
fun Context.addReminder(threadId: Long, sender: String, body: String, time: Long) {
    val reminder = Reminder(Random.nextInt(1, Int.MAX_VALUE), threadId, sender, body, time)
    saveReminders(getReminders() + reminder)
    scheduleReminder(reminder)
}

/** Plans the alarms again, after a reboot or an app update cleared them. */
fun Context.rescheduleReminders() {
    getReminders().forEach { scheduleReminder(it) }
}

/** Shows the reminder [reminderId] has come, and forgets it. */
fun Context.showReminder(reminderId: Int) {
    val reminders = getReminders()
    val reminder = reminders.firstOrNull { it.id == reminderId } ?: return
    saveReminders(reminders - reminder)

    val channel = NotificationChannel(
        REMINDERS_CHANNEL_ID,
        getString(R.string.reminders),
        NotificationManager.IMPORTANCE_HIGH
    )
    notificationManager.createNotificationChannel(channel)

    val intent = Intent(this, ThreadActivity::class.java).putExtra(THREAD_ID, reminder.threadId)
    val pendingIntent = PendingIntent.getActivity(
        this,
        reminder.id,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    // Same privacy as message notifications: the lock screen setting decides what is shown
    val builder = NotificationCompat.Builder(this, REMINDERS_CHANNEL_ID)
    when (config.lockScreenVisibilitySetting) {
        LOCK_SCREEN_SENDER_MESSAGE -> builder
            .setContentTitle(getString(R.string.reminder_title, reminder.sender))
            .setContentText(reminder.body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(reminder.body))

        LOCK_SCREEN_SENDER -> builder.setContentTitle(getString(R.string.reminder_title, reminder.sender))
        else -> builder.setContentTitle(getString(R.string.reminders))
    }
    val notification = builder
        .setSmallIcon(R.drawable.ic_messenger)
        .setColor(getProperPrimaryColor())
        .setCategory(NotificationCompat.CATEGORY_REMINDER)
        .setContentIntent(pendingIntent)
        .setAutoCancel(true)
        .build()
    notificationManager.notify("reminder_${reminder.id}".hashCode(), notification)
}

fun getReminderId(intent: Intent) = intent.getIntExtra(EXTRA_REMINDER_ID, 0)

private fun Context.scheduleReminder(reminder: Reminder) {
    val intent = Intent(this, ReminderReceiver::class.java).putExtra(EXTRA_REMINDER_ID, reminder.id)
    val pendingIntent = PendingIntent.getBroadcast(
        this,
        reminder.id,
        intent,
        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
    )
    val alarmManager = getSystemService(AlarmManager::class.java)
    val canBeExact = Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
    if (canBeExact) {
        AlarmManagerCompat.setExactAndAllowWhileIdle(
            alarmManager, AlarmManager.RTC_WAKEUP, reminder.time, pendingIntent
        )
    } else {
        // Without the exact alarm permission, Android may deliver it a few minutes late
        AlarmManagerCompat.setAndAllowWhileIdle(
            alarmManager, AlarmManager.RTC_WAKEUP, reminder.time, pendingIntent
        )
    }
}
