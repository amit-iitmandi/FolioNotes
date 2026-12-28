package com.folionotes.app

import android.content.Intent
import android.os.Bundle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.folionotes.app.data.prefs.UserPreferences
import com.folionotes.app.reminders.ReminderScheduler
import com.folionotes.app.security.BiometricHelper
import com.folionotes.app.ui.screens.editor.NoteEditorScreen
import com.folionotes.app.ui.screens.home.HomeScreen
import com.folionotes.app.ui.screens.lock.LockScreen
import com.folionotes.app.ui.screens.manage.ManageLabelsScreen
import com.folionotes.app.ui.screens.settings.SettingsScreen
import com.folionotes.app.ui.theme.FolioTheme

class MainActivity : FragmentActivity() {

    private var deepLinkNoteId = mutableLongStateOf(-1L)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleIntent(intent)

        val container = (application as FolioApplication).container

        setContent {
            val prefs by container.preferences.preferencesFlow.collectAsState(initial = UserPreferences())
            var isLocked by remember { mutableStateOf(false) }
            var initializedLock by remember { mutableStateOf(false) }
            var lastStopMillis by remember { mutableLongStateOf(0L) }

            LaunchedEffect(prefs.appLockEnabled, prefs.hasPin) {
                if (!initializedLock && (prefs.appLockEnabled || prefs.hasSeeded)) {
                    isLocked = prefs.appLockEnabled && prefs.hasPin
                    initializedLock = true
                }
            }

            val lifecycleOwner = LocalLifecycleOwner.current
            DisposableEffect(lifecycleOwner, prefs.appLockEnabled, prefs.hasPin) {
                val observer = LifecycleEventObserver { _, event ->
                    when (event) {
                        Lifecycle.Event.ON_STOP -> lastStopMillis = System.currentTimeMillis()
                        Lifecycle.Event.ON_START -> {
                            val elapsed = System.currentTimeMillis() - lastStopMillis
                            if (lastStopMillis > 0L && elapsed > 15_000L && prefs.appLockEnabled && prefs.hasPin) {
                                isLocked = true
                            }
                        }
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose {
                    lifecycleOwner.lifecycle.removeObserver(observer)
                }
            }

            FolioTheme(
                themeMode = prefs.themeMode,
                dynamicColor = prefs.useDynamicColor
            ) {
                if (isLocked) {
                    LockScreen(
                        biometricEnabled = prefs.biometricEnabled && BiometricHelper.canAuthenticate(this),
                        onVerifyPin = { pin -> container.preferences.verifyPin(pin) },
                        onTriggerBiometric = {
                            BiometricHelper.showPrompt(
                                activity = this,
                                onSuccess = { isLocked = false },
                                onError = {}
                            )
                        },
                        onUnlocked = { isLocked = false }
                    )
                } else {
                    val navController = rememberNavController()
                    val pendingNoteId by deepLinkNoteId

                    LaunchedEffect(pendingNoteId) {
                        if (pendingNoteId > 0L) {
                            navController.navigate("editor/$pendingNoteId/false")
                            deepLinkNoteId.longValue = -1L
                        }
                    }

                    NavHost(
                        navController = navController,
                        startDestination = "home"
                    ) {
                        composable("home") {
                            HomeScreen(
                                repository = container.repository,
                                preferences = container.preferences,
                                onOpenNote = { id -> navController.navigate("editor/$id/false") },
                                onCreateNote = { checklistMode ->
                                    navController.navigate("editor/0/$checklistMode")
                                },
                                onOpenManage = { navController.navigate("manage") },
                                onOpenSettings = { navController.navigate("settings") }
                            )
                        }
                        composable(
                            route = "editor/{noteId}/{checklistMode}",
                            arguments = listOf(
                                navArgument("noteId") { type = NavType.LongType },
                                navArgument("checklistMode") { type = NavType.BoolType }
                            )
                        ) { entry ->
                            val id = entry.arguments?.getLong("noteId") ?: 0L
                            val checklistMode = entry.arguments?.getBoolean("checklistMode") ?: false
                            NoteEditorScreen(
                                noteId = id,
                                initialChecklistMode = checklistMode,
                                repository = container.repository,
                                reminderScheduler = container.reminderScheduler,
                                onNavigateBack = { navController.popBackStack() }
                            )
                        }
                        composable("manage") {
                            ManageLabelsScreen(
                                repository = container.repository,
                                onNavigateBack = { navController.popBackStack() }
                            )
                        }
                        composable("settings") {
                            SettingsScreen(
                                preferences = container.preferences,
                                backupManager = container.backupManager,
                                onNavigateBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleIntent(intent)
    }

    private fun handleIntent(intent: Intent?) {
        val noteId = intent?.getLongExtra(ReminderScheduler.EXTRA_NOTE_ID, -1L) ?: -1L
        if (noteId > 0L) {
            deepLinkNoteId.longValue = noteId
            intent?.removeExtra(ReminderScheduler.EXTRA_NOTE_ID)
        }
    }
}
