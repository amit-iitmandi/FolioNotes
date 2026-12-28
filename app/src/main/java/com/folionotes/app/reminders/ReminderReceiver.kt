package com.folionotes.app.reminders

import android.Manifest
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.core.content.ContextCompat
import com.folionotes.app.FolioApplication
import com.folionotes.app.MainActivity
import com.folionotes.app.R
import com.folionotes.app.util.DateTimeUtils
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val noteId = intent.getLongExtra(ReminderScheduler.EXTRA_NOTE_ID, -1L)
        if (noteId <= 0L) return

        val title = intent.getStringExtra(ReminderScheduler.EXTRA_TITLE) ?: "Note reminder"
        val preview = intent.getStringExtra(ReminderScheduler.EXTRA_PREVIEW).orEmpty()
        val repeat = intent.getStringExtra(ReminderScheduler.EXTRA_REPEAT) ?: "NONE"

        val scheduler = ReminderScheduler(context)
        scheduler.createNotificationChannel()

        val canNotify = Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU ||
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED

        if (canNotify) {
            val openIntent = Intent(context, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
                putExtra(ReminderScheduler.EXTRA_NOTE_ID, noteId)
            }
            val contentPendingIntent = PendingIntent.getActivity(
                context,
                noteId.toInt(),
                openIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )

            val notification = NotificationCompat.Builder(context, ReminderScheduler.CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_notification)
                .setContentTitle(title)
                .setContentText(preview.ifBlank { "Tap to open note" })
                .setStyle(NotificationCompat.BigTextStyle().bigText(preview.ifBlank { "Tap to open note" }))
                .setPriority(NotificationCompat.PRIORITY_HIGH)
                .setAutoCancel(true)
                .setContentIntent(contentPendingIntent)
                .build()

            NotificationManagerCompat.from(context).notify(noteId.toInt(), notification)
        }

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as? FolioApplication
                val repo = app?.container?.repository
                val next = DateTimeUtils.computeNextOccurrence(System.currentTimeMillis(), repeat)
                if (next != null) {
                    repo?.updateReminder(noteId, next, repeat)
                    scheduler.schedule(noteId, title, preview, next, repeat)
                } else {
                    repo?.updateReminder(noteId, null, "NONE")
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
