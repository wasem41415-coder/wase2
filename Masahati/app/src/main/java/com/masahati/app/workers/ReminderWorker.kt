package com.masahati.app.workers

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.Data
import com.masahati.app.MainActivity
import com.masahati.app.MasahatiApp
import com.masahati.app.R
import kotlinx.coroutines.launch
import java.util.concurrent.TimeUnit

/** Shows a notification when a note reminder fires. */
class ReminderWorker(context: Context, params: WorkerParameters) :
    CoroutineWorker(context, params) {

    override suspend fun doWork(): Result {
        val noteId = inputData.getString(KEY_NOTE_ID) ?: return Result.success()
        val title = inputData.getString(KEY_TITLE) ?: "تذكير"
        val body = inputData.getString(KEY_BODY) ?: "حان وقت مراجعة ملاحظتك"
        NotificationHelper.showReminder(applicationContext, noteId, title, body)
        // Mark fired + reschedule handled by repository observers.
        val app = applicationContext as? MasahatiApp
        app?.container?.notes?.markReminderFired(noteId)
        return Result.success()
    }

    companion object {
        const val KEY_NOTE_ID = "note_id"
        const val KEY_TITLE = "title"
        const val KEY_BODY = "body"
    }
}

object ReminderScheduler {
    fun schedule(context: Context, noteId: String, atMillis: Long, title: String = "تذكير مساحتي", body: String = "حان وقت مراجعة ملاحظتك") {
        val delay = (atMillis - System.currentTimeMillis()).coerceAtLeast(0)
        val req = OneTimeWorkRequestBuilder<ReminderWorker>()
            .setInitialDelay(delay, TimeUnit.MILLISECONDS)
            .setInputData(
                Data.Builder()
                    .putString(ReminderWorker.KEY_NOTE_ID, noteId)
                    .putString(ReminderWorker.KEY_TITLE, title)
                    .putString(ReminderWorker.KEY_BODY, body)
                    .build()
            )
            .addTag("reminder_$noteId")
            .build()
        WorkManager.getInstance(context)
            .enqueueUniqueWork("reminder_$noteId", ExistingWorkPolicy.REPLACE, req)
    }

    fun cancel(context: Context, noteId: String) {
        WorkManager.getInstance(context).cancelUniqueWork("reminder_$noteId")
    }
}

object NotificationHelper {
    const val CHANNEL_ID = "masahati_reminders"

    fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val mgr = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            if (mgr.getNotificationChannel(CHANNEL_ID) == null) {
                val ch = NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.reminder_channel_name),
                    NotificationManager.IMPORTANCE_DEFAULT
                ).apply { description = context.getString(R.string.reminder_channel_desc) }
                mgr.createNotificationChannel(ch)
            }
        }
    }

    fun showReminder(context: Context, noteId: String, title: String, body: String) {
        ensureChannel(context)
        val intent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            putExtra("open_note_id", noteId)
        }
        val pi = PendingIntent.getActivity(
            context, noteId.hashCode(), intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        val notif = NotificationCompat.Builder(context, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_dialog_info)
            .setContentTitle(title)
            .setContentText(body)
            .setStyle(NotificationCompat.BigTextStyle().bigText(body))
            .setPriority(NotificationCompat.PRIORITY_DEFAULT)
            .setAutoCancel(true)
            .setContentIntent(pi)
            .build()
        try {
            NotificationManagerCompat.from(context).notify(noteId.hashCode(), notif)
        } catch (e: SecurityException) {
            // POST_NOTIFICATIONS not granted — silently skip (Android 13+).
        }
    }
}

/** Reschedules all pending reminders after reboot / app update. */
class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED &&
            intent.action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) return
        val app = context.applicationContext as? MasahatiApp ?: return
        kotlinx.coroutines.CoroutineScope(kotlinx.coroutines.Dispatchers.IO).launch {
            val notes = app.container.notes.getAllNotes()
            val now = System.currentTimeMillis()
            notes.filter { it.reminderOn && it.reminderAt != null && it.reminderAt > now && !it.reminderFired }
                .forEach {
                    ReminderScheduler.schedule(
                        context, it.id, it.reminderAt!!,
                        "تذكير: ${it.title}", "حان وقت مراجعة «${it.title}»"
                    )
                }
        }
    }
}
