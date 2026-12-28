package com.folionotes.app

import android.app.Application
import com.folionotes.app.data.backup.BackupManager
import com.folionotes.app.data.local.FolioDatabase
import com.folionotes.app.data.prefs.PreferencesManager
import com.folionotes.app.data.repository.NoteRepository
import com.folionotes.app.reminders.ReminderScheduler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class AppContainer(application: Application) {
    val database: FolioDatabase = FolioDatabase.getInstance(application)
    val preferences: PreferencesManager = PreferencesManager(application)
    val repository: NoteRepository = NoteRepository(
        noteDao = database.noteDao(),
        folderDao = database.folderDao(),
        tagDao = database.tagDao()
    )
    val backupManager: BackupManager = BackupManager(
        noteDao = database.noteDao(),
        folderDao = database.folderDao(),
        tagDao = database.tagDao()
    )
    val reminderScheduler: ReminderScheduler = ReminderScheduler(application)
}

class FolioApplication : Application() {
    lateinit var container: AppContainer
        private set

    private val appScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        container.reminderScheduler.createNotificationChannel()

        appScope.launch {
            val prefs = container.preferences.preferencesFlow.first()
            if (!prefs.hasSeeded) {
                container.repository.seedSampleDataIfEmpty()
                container.preferences.setHasSeeded(true)
            }
        }
    }
}
