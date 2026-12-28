package com.folionotes.app.ui.screens.settings

import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Backup
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Fingerprint
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PrivacyTip
import androidx.compose.material.icons.outlined.Restore
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.folionotes.app.BuildConfig
import com.folionotes.app.data.backup.BackupManager
import com.folionotes.app.data.model.ThemeMode
import com.folionotes.app.data.prefs.PreferencesManager
import com.folionotes.app.data.prefs.UserPreferences
import com.folionotes.app.security.BiometricHelper
import com.folionotes.app.security.PinHasher
import com.folionotes.app.util.DateTimeUtils
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SettingsScreen(
    preferences: PreferencesManager,
    backupManager: BackupManager,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }
    val prefs by preferences.preferencesFlow.collectAsState(initial = UserPreferences())
    val biometricAvailable = remember { BiometricHelper.canAuthenticate(context) }

    var showThemeDialog by remember { mutableStateOf(false) }
    var showPinDialog by remember { mutableStateOf(false) }
    var showDisableLockDialog by remember { mutableStateOf(false) }
    var showPrivacyDialog by remember { mutableStateOf(false) }
    var pendingRestoreJson by remember { mutableStateOf<String?>(null) }

    val exportBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val result = runCatching {
                    val json = withContext(Dispatchers.IO) { backupManager.exportToJson() }
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openOutputStream(uri)?.use { out ->
                            out.write(json.toByteArray(Charsets.UTF_8))
                        } ?: error("Could not open output file")
                    }
                }
                result.onSuccess {
                    snackbarHostState.showSnackbar("Backup exported successfully")
                }.onFailure { err ->
                    snackbarHostState.showSnackbar("Export failed: ${err.message ?: "unknown error"}")
                }
            }
        }
    }

    val importBackupLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val result = runCatching {
                    withContext(Dispatchers.IO) {
                        context.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
                            ?: error("Could not read file")
                    }
                }
                result.onSuccess { raw ->
                    runCatching { backupManager.parseBackup(raw) }
                        .onSuccess { pendingRestoreJson = raw }
                        .onFailure { snackbarHostState.showSnackbar("Invalid backup file format") }
                }.onFailure {
                    snackbarHostState.showSnackbar("Failed to open backup file")
                }
            }
        }
    }

    if (showThemeDialog) {
        AlertDialog(
            onDismissRequest = { showThemeDialog = false },
            title = { Text("Appearance") },
            text = {
                Column {
                    ThemeMode.entries.forEach { mode ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    scope.launch { preferences.setThemeMode(mode) }
                                    showThemeDialog = false
                                }
                                .padding(vertical = 8.dp)
                        ) {
                            RadioButton(selected = prefs.themeMode == mode, onClick = null)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(mode.label, style = MaterialTheme.typography.bodyLarge)
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = { showThemeDialog = false }) { Text("Close") }
            }
        )
    }

    if (showPinDialog) {
        var pin by remember { mutableStateOf("") }
        var confirmPin by remember { mutableStateOf("") }
        var error by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showPinDialog = false },
            title = { Text(if (prefs.hasPin) "Change PIN" else "Set App Lock PIN") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        "Enter a 4–6 digit PIN to lock Folio Notes.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    OutlinedTextField(
                        value = pin,
                        onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) pin = it; error = null },
                        label = { Text("PIN") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                    )
                    OutlinedTextField(
                        value = confirmPin,
                        onValueChange = { if (it.length <= 6 && it.all(Char::isDigit)) confirmPin = it; error = null },
                        label = { Text("Confirm PIN") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword)
                    )
                    error?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    when {
                        !PinHasher.isValidPin(pin) -> error = "PIN must be 4 to 6 digits"
                        pin != confirmPin -> error = "PINs do not match"
                        else -> {
                            scope.launch {
                                preferences.setPin(pin)
                                snackbarHostState.showSnackbar("App lock PIN saved")
                            }
                            showPinDialog = false
                        }
                    }
                }) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { showPinDialog = false }) { Text("Cancel") }
            }
        )
    }

    if (showDisableLockDialog) {
        AlertDialog(
            onDismissRequest = { showDisableLockDialog = false },
            title = { Text("Disable App Lock?") },
            text = { Text("Your PIN will be removed and anyone with access to your unlocked phone can open Folio Notes.") },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch {
                        preferences.disableAppLock()
                        snackbarHostState.showSnackbar("App lock disabled")
                    }
                    showDisableLockDialog = false
                }) { Text("Disable", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { showDisableLockDialog = false }) { Text("Cancel") }
            }
        )
    }

    pendingRestoreJson?.let { rawJson ->
        AlertDialog(
            onDismissRequest = { pendingRestoreJson = null },
            title = { Text("Restore backup") },
            text = { Text("Would you like to merge imported notes with your existing notes, or replace everything currently in Folio Notes?") },
            confirmButton = {
                TextButton(onClick = {
                    pendingRestoreJson = null
                    scope.launch {
                        val res = runCatching {
                            withContext(Dispatchers.IO) { backupManager.importFromJson(rawJson, replaceExisting = false) }
                        }
                        res.onSuccess {
                            snackbarHostState.showSnackbar("Merged ${it.notesImported} notes, ${it.foldersImported} folders, ${it.tagsImported} tags")
                        }.onFailure {
                            snackbarHostState.showSnackbar("Restore failed: ${it.message}")
                        }
                    }
                }) { Text("Merge") }
            },
            dismissButton = {
                Row {
                    TextButton(onClick = {
                        pendingRestoreJson = null
                        scope.launch {
                            val res = runCatching {
                                withContext(Dispatchers.IO) { backupManager.importFromJson(rawJson, replaceExisting = true) }
                            }
                            res.onSuccess {
                                snackbarHostState.showSnackbar("Restored ${it.notesImported} notes")
                            }.onFailure {
                                snackbarHostState.showSnackbar("Restore failed: ${it.message}")
                            }
                        }
                    }) { Text("Replace all", color = MaterialTheme.colorScheme.error) }
                    TextButton(onClick = { pendingRestoreJson = null }) { Text("Cancel") }
                }
            }
        )
    }

    if (showPrivacyDialog) {
        AlertDialog(
            onDismissRequest = { showPrivacyDialog = false },
            title = { Text("Privacy Policy") },
            text = {
                Column(
                    modifier = Modifier.verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Text("Folio Notes is designed to be 100% offline-first and private.", fontWeight = FontWeight.SemiBold)
                    Text("• All notes, checklists, folders, tags, and reminders are stored strictly on your device.")
                    Text("• We do not collect, transmit, or sell any personal data.")
                    Text("• No account, analytics, or advertising SDKs are included.")
                    Text("• Your App Lock PIN is stored locally as a salted SHA-256 hash.")
                    Text("• Backups are only created when you explicitly choose to export them to a location of your choice.")
                }
            },
            confirmButton = {
                TextButton(onClick = { showPrivacyDialog = false }) { Text("Close") }
            }
        )
    }

    Scaffold(
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                title = { Text("Settings") },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back")
                    }
                }
            )
        }
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            SectionTitle("Appearance")
            SettingsCard {
                SettingsRow(
                    icon = Icons.Outlined.DarkMode,
                    title = "Theme",
                    subtitle = prefs.themeMode.label,
                    onClick = { showThemeDialog = true }
                )
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    SettingsSwitchRow(
                        icon = Icons.Outlined.Palette,
                        title = "Material You colors",
                        subtitle = "Match app accents to your wallpaper",
                        checked = prefs.useDynamicColor,
                        onCheckedChange = { scope.launch { preferences.setDynamicColor(it) } }
                    )
                }
            }

            SectionTitle("Security")
            SettingsCard {
                SettingsSwitchRow(
                    icon = Icons.Outlined.Lock,
                    title = "App lock",
                    subtitle = if (prefs.appLockEnabled) "Require PIN when opening Folio Notes" else "Protect notes with a PIN",
                    checked = prefs.appLockEnabled,
                    onCheckedChange = { enabled ->
                        if (enabled) showPinDialog = true else showDisableLockDialog = true
                    }
                )
                if (prefs.appLockEnabled) {
                    SettingsRow(
                        icon = Icons.Outlined.Lock,
                        title = "Change PIN",
                        subtitle = "Update your 4–6 digit lock PIN",
                        onClick = { showPinDialog = true }
                    )
                    if (biometricAvailable) {
                        SettingsSwitchRow(
                            icon = Icons.Outlined.Fingerprint,
                            title = "Biometric unlock",
                            subtitle = "Use fingerprint or face unlock",
                            checked = prefs.biometricEnabled,
                            onCheckedChange = { scope.launch { preferences.setBiometricEnabled(it) } }
                        )
                    }
                }
            }

            SectionTitle("Backup & Restore")
            SettingsCard {
                SettingsRow(
                    icon = Icons.Outlined.Backup,
                    title = "Export JSON backup",
                    subtitle = "Save all notes, checklists, folders & tags",
                    onClick = {
                        val stamp = DateTimeUtils.formatFileStamp()
                        exportBackupLauncher.launch("folio_notes_backup_$stamp.json")
                    }
                )
                SettingsRow(
                    icon = Icons.Outlined.Restore,
                    title = "Restore from backup",
                    subtitle = "Merge or replace from a JSON backup file",
                    onClick = { importBackupLauncher.launch(arrayOf("application/json", "*/*")) }
                )
            }

            SectionTitle("About")
            SettingsCard {
                SettingsRow(
                    icon = Icons.Outlined.PrivacyTip,
                    title = "Privacy policy",
                    subtitle = "Offline-first — zero data collected",
                    onClick = { showPrivacyDialog = true }
                )
                SettingsRow(
                    icon = Icons.Outlined.Info,
                    title = "Version",
                    subtitle = "${BuildConfig.VERSION_NAME} (build ${BuildConfig.VERSION_CODE})",
                    onClick = {}
                )
            }
            Spacer(modifier = Modifier.height(16.dp))
        }
    }
}

@Composable
private fun SectionTitle(title: String) {
    Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 6.dp, top = 6.dp)
    )
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(vertical = 4.dp)) {
            content()
        }
    }
}

@Composable
private fun SettingsRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
    }
}

@Composable
private fun SettingsSwitchRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.bodyLarge)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}
