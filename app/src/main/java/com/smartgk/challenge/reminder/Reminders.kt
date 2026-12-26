package com.smartgk.challenge.reminder

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import androidx.work.ListenableWorker
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.Worker
import androidx.work.WorkerParameters
import com.smartgk.challenge.MainActivity
import com.smartgk.challenge.R
import com.smartgk.challenge.data.Prefs
import com.smartgk.challenge.logic.DailyReminder
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

/** Schedules the one daily reminder with WorkManager. No server is involved. */
object Reminders {
    private const val TAG = "daily_reminder"
    private const val CHANNEL = "daily_reminder"
    private const val NOTIFICATION_ID = 7001

    /** Replaces any pending reminder with the next one for the saved time, or removes it when off. */
    fun schedule(context: Context, prefs: Prefs) {
        val wm = WorkManager.getInstance(context)
        wm.cancelAllWorkByTag(TAG)
        if (!prefs.reminderOn) return
        val delay = DailyReminder.delayMillis(LocalDateTime.now(), prefs.reminderHour, prefs.reminderMinute)
        wm.enqueue(
            OneTimeWorkRequestBuilder<ReminderWorker>()
                .setInitialDelay(delay, TimeUnit.MILLISECONDS)
                .addTag(TAG)
                .build()
        )
    }

    fun cancel(context: Context) {
        WorkManager.getInstance(context).cancelAllWorkByTag(TAG)
    }

    fun canNotify(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) return true
        return ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) ==
            PackageManager.PERMISSION_GRANTED
    }

    internal fun show(context: Context) {
        if (!canNotify(context)) return
        val manager = context.getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL,
                context.getString(R.string.reminder_channel),
                NotificationManager.IMPORTANCE_DEFAULT
            )
        )
        val open = PendingIntent.getActivity(
            context,
            0,
            Intent(context, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP),
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val note = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_quiz)
            .setContentTitle(context.getString(R.string.app_name))
            .setContentText(context.getString(R.string.reminder_body))
            .setContentIntent(open)
            .setAutoCancel(true)
            .build()
        NotificationManagerCompat.from(context).notify(NOTIFICATION_ID, note)
    }
}

/** Runs at the reminder time, shows the note, then books the next day's reminder. */
class ReminderWorker(context: Context, params: WorkerParameters) : Worker(context, params) {
    override fun doWork(): ListenableWorker.Result {
        val prefs = Prefs(applicationContext)
        if (prefs.reminderOn) {
            Reminders.show(applicationContext)
            Reminders.schedule(applicationContext, prefs)
        }
        return ListenableWorker.Result.success()
    }
}
