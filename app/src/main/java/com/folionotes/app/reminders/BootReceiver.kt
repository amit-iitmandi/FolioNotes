package com.folionotes.app.reminders

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import com.folionotes.app.FolioApplication
import com.folionotes.app.util.MarkdownParser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != Intent.ACTION_BOOT_COMPLETED &&
            intent.action != Intent.ACTION_MY_PACKAGE_REPLACED
        ) return

        val pendingResult = goAsync()
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val app = context.applicationContext as? FolioApplication ?: return@launch
                val scheduler = app.container.reminderScheduler
                val repo = app.container.repository
                val now = System.currentTimeMillis()
                repo.getNotesWithReminders().forEach { note ->
                    val trigger = note.reminderAt ?: return@forEach
                    if (trigger > now) {
                        scheduler.schedule(
                            noteId = note.id,
                            title = note.title,
                            preview = MarkdownParser.toPlainPreview(note.content).take(120),
                            triggerAtMillis = trigger,
                            repeat = note.reminderRepeat
                        )
                    }
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
