package com.folionotes.app.ui.screens.editor

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.FormatListBulleted
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.AlarmAdd
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FormatBold
import androidx.compose.material.icons.outlined.FormatItalic
import androidx.compose.material.icons.outlined.FormatQuote
import androidx.compose.material.icons.outlined.FormatStrikethrough
import androidx.compose.material.icons.outlined.Label
import androidx.compose.material.icons.outlined.Link
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Palette
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.RestoreFromTrash
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Title
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DatePicker
import androidx.compose.material3.DatePickerDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.InputChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TimePicker
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberDatePickerState
import androidx.compose.material3.rememberTimePickerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.folionotes.app.data.backup.BackupManager
import com.folionotes.app.data.local.ChecklistItemEntity
import com.folionotes.app.data.local.NoteEntity
import com.folionotes.app.data.local.NoteWithDetails
import com.folionotes.app.data.model.NoteColor
import com.folionotes.app.data.model.ReminderRepeat
import com.folionotes.app.data.repository.NoteRepository
import com.folionotes.app.reminders.ReminderScheduler
import com.folionotes.app.ui.components.MarkdownView
import com.folionotes.app.ui.theme.LocalIsDarkTheme
import com.folionotes.app.ui.theme.noteContainerColor
import com.folionotes.app.util.DateTimeUtils
import com.folionotes.app.util.MarkdownParser
import kotlinx.coroutines.launch
import java.util.Calendar
import java.util.UUID

private data class EditableCheckItem(
    val key: String = UUID.randomUUID().toString(),
    val text: String,
    val isChecked: Boolean = false
)

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun NoteEditorScreen(
    noteId: Long,
    initialChecklistMode: Boolean,
    repository: NoteRepository,
    reminderScheduler: ReminderScheduler,
    onNavigateBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val folders by repository.observeFolders().collectAsState(initial = emptyList())
    val allTags by repository.observeTags().collectAsState(initial = emptyList())

    var loaded by remember { mutableStateOf(noteId == 0L) }
    var currentNoteId by remember { mutableLongStateOf(noteId) }
    var createdAt by remember { mutableLongStateOf(System.currentTimeMillis()) }

    var title by remember { mutableStateOf("") }
    var bodyField by remember { mutableStateOf(TextFieldValue("")) }
    var isChecklistMode by remember { mutableStateOf(initialChecklistMode) }
    var colorKey by remember { mutableStateOf("default") }
    var isPinned by remember { mutableStateOf(false) }
    var isArchived by remember { mutableStateOf(false) }
    var isTrashed by remember { mutableStateOf(false) }
    var folderId by remember { mutableStateOf<Long?>(null) }
    var reminderAt by remember { mutableStateOf<Long?>(null) }
    var reminderRepeat by remember { mutableStateOf(ReminderRepeat.NONE.key) }

    val checklist = remember { mutableStateListOf<EditableCheckItem>() }
    val selectedTagIds = remember { mutableStateListOf<Long>() }

    var isPreviewMode by remember { mutableStateOf(false) }
    var showColorSheet by remember { mutableStateOf(false) }
    var showFolderSheet by remember { mutableStateOf(false) }
    var showTagSheet by remember { mutableStateOf(false) }
    var showReminderSheet by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }
    var showDeleteConfirm by remember { mutableStateOf(false) }
    var newTagName by remember { mutableStateOf("") }
    var hasSavedDeleted by remember { mutableStateOf(false) }

    LaunchedEffect(noteId) {
        if (noteId > 0L) {
            val details = repository.getNoteById(noteId)
            if (details != null) {
                currentNoteId = details.note.id
                createdAt = details.note.createdAt
                title = details.note.title
                bodyField = TextFieldValue(details.note.content)
                isChecklistMode = details.note.isChecklistMode
                colorKey = details.note.colorKey
                isPinned = details.note.isPinned
                isArchived = details.note.isArchived
                isTrashed = details.note.isTrashed
                folderId = details.note.folderId
                reminderAt = details.note.reminderAt
                reminderRepeat = details.note.reminderRepeat
                checklist.clear()
                checklist.addAll(
                    details.sortedChecklist.map {
                        EditableCheckItem(text = it.text, isChecked = it.isChecked)
                    }
                )
                selectedTagIds.clear()
                selectedTagIds.addAll(details.tags.map { it.id })
            }
            loaded = true
        } else if (initialChecklistMode && checklist.isEmpty()) {
            checklist.add(EditableCheckItem(text = ""))
        }
    }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            scope.launch {
                snackbarHostState.showSnackbar("Enable notifications to receive reminder alerts")
            }
        }
    }

    val exportMarkdownLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("text/markdown")
    ) { uri ->
        if (uri != null) {
            scope.launch {
                val md = BackupManager.formatNoteAsMarkdown(
                    NoteWithDetails(
                        note = NoteEntity(
                            id = currentNoteId,
                            title = title,
                            content = bodyField.text,
                            isChecklistMode = isChecklistMode
                        ),
                        folder = folders.firstOrNull { it.id == folderId },
                        tags = allTags.filter { it.id in selectedTagIds },
                        checklistItems = checklist.mapIndexed { idx, it ->
                            ChecklistItemEntity(noteId = currentNoteId, text = it.text, isChecked = it.isChecked, position = idx)
                        }
                    )
                )
                runCatching {
                    context.contentResolver.openOutputStream(uri)?.use { out ->
                        out.write(md.toByteArray(Charsets.UTF_8))
                    }
                }.onSuccess {
                    snackbarHostState.showSnackbar("Exported as Markdown")
                }.onFailure {
                    snackbarHostState.showSnackbar("Export failed")
                }
            }
        }
    }

    suspend fun persistNote(): Long {
        if (hasSavedDeleted) return currentNoteId
        val nonEmptyChecklist = checklist.filter { it.text.isNotBlank() }
        val isCompletelyEmpty = title.isBlank() &&
            bodyField.text.isBlank() &&
            nonEmptyChecklist.isEmpty() &&
            reminderAt == null
        if (isCompletelyEmpty && currentNoteId == 0L) return 0L

        val now = System.currentTimeMillis()
        val entity = NoteEntity(
            id = currentNoteId,
            title = title.trim(),
            content = bodyField.text,
            isChecklistMode = isChecklistMode || nonEmptyChecklist.isNotEmpty(),
            colorKey = colorKey,
            isPinned = isPinned,
            isArchived = isArchived,
            isTrashed = isTrashed,
            trashedAt = if (isTrashed) now else null,
            folderId = folderId,
            reminderAt = reminderAt,
            reminderRepeat = reminderRepeat,
            createdAt = createdAt,
            updatedAt = now
        )
        val savedId = repository.saveNote(
            note = entity,
            checklist = nonEmptyChecklist.mapIndexed { index, item ->
                ChecklistItemEntity(
                    noteId = currentNoteId,
                    text = item.text.trim(),
                    isChecked = item.isChecked,
                    position = index
                )
            },
            tagIds = selectedTagIds.toList()
        )
        currentNoteId = savedId

        if (reminderAt != null && !isTrashed && reminderAt!! > now) {
            reminderScheduler.schedule(
                noteId = savedId,
                title = title.trim(),
                preview = MarkdownParser.toPlainPreview(bodyField.text).take(120),
                triggerAtMillis = reminderAt!!,
                repeat = reminderRepeat
            )
        } else if (savedId > 0L) {
            reminderScheduler.cancel(savedId)
        }
        return savedId
    }

    fun saveAndExit() {
        scope.launch {
            persistNote()
            onNavigateBack()
        }
    }

    BackHandler { saveAndExit() }

    val canvasColor = noteContainerColor(colorKey)
    val isDark = LocalIsDarkTheme.current

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Delete permanently?") },
            text = { Text("This note will be removed forever.") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteConfirm = false
                    hasSavedDeleted = true
                    scope.launch {
                        if (currentNoteId > 0L) {
                            reminderScheduler.cancel(currentNoteId)
                            repository.deletePermanently(currentNoteId)
                        }
                        onNavigateBack()
                    }
                }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) { Text("Cancel") }
            }
        )
    }

    Scaffold(
        containerColor = canvasColor,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(containerColor = canvasColor),
                navigationIcon = {
                    IconButton(onClick = ::saveAndExit) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Save and go back")
                    }
                },
                title = {},
                actions = {
                    if (!isTrashed) {
                        IconButton(onClick = { isPreviewMode = !isPreviewMode }) {
                            Icon(
                                imageVector = if (isPreviewMode) Icons.Outlined.Edit else Icons.Outlined.Visibility,
                                contentDescription = if (isPreviewMode) "Edit mode" else "Preview Markdown"
                            )
                        }
                        IconButton(onClick = { isPinned = !isPinned }) {
                            Icon(
                                imageVector = if (isPinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                                contentDescription = if (isPinned) "Unpin" else "Pin",
                                tint = if (isPinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        IconButton(onClick = {
                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                                ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.POST_NOTIFICATIONS
                                ) != PackageManager.PERMISSION_GRANTED
                            ) {
                                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                            }
                            showReminderSheet = true
                        }) {
                            Icon(
                                imageVector = if (reminderAt != null) Icons.Outlined.Alarm else Icons.Outlined.AlarmAdd,
                                contentDescription = "Set reminder",
                                tint = if (reminderAt != null) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                        }
                    } else {
                        IconButton(onClick = {
                            isTrashed = false
                            scope.launch {
                                if (currentNoteId > 0L) repository.restoreFromTrash(currentNoteId)
                                snackbarHostState.showSnackbar("Note restored")
                            }
                        }) {
                            Icon(Icons.Outlined.RestoreFromTrash, contentDescription = "Restore note")
                        }
                    }

                    Box {
                        IconButton(onClick = { showMoreMenu = true }) {
                            Icon(Icons.Outlined.MoreVert, contentDescription = "More options")
                        }
                        DropdownMenu(
                            expanded = showMoreMenu,
                            onDismissRequest = { showMoreMenu = false }
                        ) {
                            if (!isTrashed) {
                                DropdownMenuItem(
                                    text = { Text(if (isArchived) "Unarchive" else "Archive") },
                                    leadingIcon = {
                                        Icon(
                                            if (isArchived) Icons.Outlined.Unarchive else Icons.Outlined.Archive,
                                            null
                                        )
                                    },
                                    onClick = {
                                        showMoreMenu = false
                                        isArchived = !isArchived
                                        if (isArchived) isPinned = false
                                        scope.launch {
                                            snackbarHostState.showSnackbar(
                                                if (isArchived) "Note archived" else "Moved out of archive"
                                            )
                                        }
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Share as text") },
                                    leadingIcon = { Icon(Icons.Outlined.Share, null) },
                                    onClick = {
                                        showMoreMenu = false
                                        val shareText = BackupManager.formatNoteAsMarkdown(
                                            NoteWithDetails(
                                                note = NoteEntity(title = title, content = bodyField.text),
                                                folder = folders.firstOrNull { it.id == folderId },
                                                tags = allTags.filter { it.id in selectedTagIds },
                                                checklistItems = checklist.mapIndexed { idx, it ->
                                                    ChecklistItemEntity(noteId = 0, text = it.text, isChecked = it.isChecked, position = idx)
                                                }
                                            )
                                        )
                                        val intent = Intent(Intent.ACTION_SEND).apply {
                                            type = "text/plain"
                                            putExtra(Intent.EXTRA_SUBJECT, title.ifBlank { "Folio Note" })
                                            putExtra(Intent.EXTRA_TEXT, shareText)
                                        }
                                        context.startActivity(Intent.createChooser(intent, "Share note"))
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Export as .md") },
                                    leadingIcon = { Icon(Icons.Outlined.Download, null) },
                                    onClick = {
                                        showMoreMenu = false
                                        val slug = title.ifBlank { "note" }
                                            .lowercase()
                                            .replace(Regex("[^a-z0-9]+"), "_")
                                            .trim('_')
                                            .ifBlank { "note" }
                                        exportMarkdownLauncher.launch("${slug}.md")
                                    }
                                )
                                DropdownMenuItem(
                                    text = { Text("Move to Trash", color = MaterialTheme.colorScheme.error) },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Outlined.DeleteOutline,
                                            null,
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    },
                                    onClick = {
                                        showMoreMenu = false
                                        scope.launch {
                                            val savedId = persistNote()
                                            if (savedId > 0L) {
                                                reminderScheduler.cancel(savedId)
                                                repository.moveToTrash(savedId)
                                            }
                                            hasSavedDeleted = true
                                            onNavigateBack()
                                        }
                                    }
                                )
                            } else {
                                DropdownMenuItem(
                                    text = { Text("Delete permanently", color = MaterialTheme.colorScheme.error) },
                                    leadingIcon = {
                                        Icon(
                                            Icons.Outlined.DeleteOutline,
                                            null,
                                            tint = MaterialTheme.colorScheme.error
                                        )
                                    },
                                    onClick = {
                                        showMoreMenu = false
                                        showDeleteConfirm = true
                                    }
                                )
                            }
                        }
                    }
                }
            )
        },
        bottomBar = {
            if (!isTrashed) {
                Surface(
                    color = canvasColor,
                    tonalElevation = 2.dp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .imePadding()
                        .navigationBarsPadding()
                ) {
                    Column {
                        HorizontalDivider(color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState())
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            IconButton(onClick = { showColorSheet = true }) {
                                Icon(Icons.Outlined.Palette, contentDescription = "Note color")
                            }
                            IconButton(onClick = { showFolderSheet = true }) {
                                Icon(Icons.Outlined.Folder, contentDescription = "Folder")
                            }
                            IconButton(onClick = { showTagSheet = true }) {
                                Icon(Icons.Outlined.Label, contentDescription = "Tags")
                            }
                            IconButton(onClick = {
                                isChecklistMode = true
                                checklist.add(EditableCheckItem(text = ""))
                            }) {
                                Icon(Icons.Outlined.CheckBox, contentDescription = "Add checklist item")
                            }

                            if (!isPreviewMode) {
                                Box(
                                    modifier = Modifier
                                        .padding(horizontal = 4.dp)
                                        .width(1.dp)
                                        .height(22.dp)
                                        .background(MaterialTheme.colorScheme.onSurface.copy(alpha = 0.16f))
                                )
                                IconButton(onClick = {
                                    val (text, s, e) = MarkdownParser.applyInlineWrap(
                                        bodyField.text, bodyField.selection.start, bodyField.selection.end, "**"
                                    )
                                    bodyField = TextFieldValue(text, TextRange(s, e))
                                }) {
                                    Icon(Icons.Outlined.FormatBold, contentDescription = "Bold")
                                }
                                IconButton(onClick = {
                                    val (text, s, e) = MarkdownParser.applyInlineWrap(
                                        bodyField.text, bodyField.selection.start, bodyField.selection.end, "*"
                                    )
                                    bodyField = TextFieldValue(text, TextRange(s, e))
                                }) {
                                    Icon(Icons.Outlined.FormatItalic, contentDescription = "Italic")
                                }
                                IconButton(onClick = {
                                    val (text, s, e) = MarkdownParser.applyInlineWrap(
                                        bodyField.text, bodyField.selection.start, bodyField.selection.end, "~~"
                                    )
                                    bodyField = TextFieldValue(text, TextRange(s, e))
                                }) {
                                    Icon(Icons.Outlined.FormatStrikethrough, contentDescription = "Strikethrough")
                                }
                                IconButton(onClick = {
                                    val (text, c) = MarkdownParser.applyLinePrefix(
                                        bodyField.text, bodyField.selection.start, "## "
                                    )
                                    bodyField = TextFieldValue(text, TextRange(c))
                                }) {
                                    Icon(Icons.Outlined.Title, contentDescription = "Heading")
                                }
                                IconButton(onClick = {
                                    val (text, c) = MarkdownParser.applyLinePrefix(
                                        bodyField.text, bodyField.selection.start, "- "
                                    )
                                    bodyField = TextFieldValue(text, TextRange(c))
                                }) {
                                    Icon(Icons.AutoMirrored.Outlined.FormatListBulleted, contentDescription = "Bullet list")
                                }
                                IconButton(onClick = {
                                    val (text, c) = MarkdownParser.applyLinePrefix(
                                        bodyField.text, bodyField.selection.start, "> "
                                    )
                                    bodyField = TextFieldValue(text, TextRange(c))
                                }) {
                                    Icon(Icons.Outlined.FormatQuote, contentDescription = "Quote")
                                }
                                IconButton(onClick = {
                                    val (text, s, e) = MarkdownParser.applyInlineWrap(
                                        bodyField.text, bodyField.selection.start, bodyField.selection.end, "`"
                                    )
                                    bodyField = TextFieldValue(text, TextRange(s, e))
                                }) {
                                    Icon(Icons.Outlined.Code, contentDescription = "Inline code")
                                }
                                IconButton(onClick = {
                                    val (text, s, e) = MarkdownParser.applyInlineWrap(
                                        bodyField.text, bodyField.selection.start, bodyField.selection.end, "[", "](https://)"
                                    )
                                    bodyField = TextFieldValue(text, TextRange(s, e))
                                }) {
                                    Icon(Icons.Outlined.Link, contentDescription = "Link")
                                }
                            }
                        }
                    }
                }
            }
        }
    ) { innerPadding ->
        if (!loaded) return@Scaffold

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp, vertical = 8.dp)
        ) {
            if (isTrashed) {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(bottom = 12.dp)
                ) {
                    Text(
                        text = "This note is in Trash. Restore it to continue editing.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            }

            // Metadata chips
            val activeFolder = folders.firstOrNull { it.id == folderId }
            val activeTags = allTags.filter { it.id in selectedTagIds }
            if (activeFolder != null || activeTags.isNotEmpty() || reminderAt != null) {
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier.padding(bottom = 10.dp)
                ) {
                    reminderAt?.let { time ->
                        val repeatLabel = ReminderRepeat.fromKey(reminderRepeat)
                        InputChip(
                            selected = true,
                            onClick = { showReminderSheet = true },
                            label = {
                                Text(
                                    DateTimeUtils.formatReminder(time) +
                                        if (repeatLabel != ReminderRepeat.NONE) " · ${repeatLabel.label}" else ""
                                )
                            },
                            leadingIcon = { Icon(Icons.Outlined.Alarm, null, modifier = Modifier.size(16.dp)) },
                            trailingIcon = {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = "Clear reminder",
                                    modifier = Modifier
                                        .size(16.dp)
                                        .clickable {
                                            reminderAt = null
                                            reminderRepeat = ReminderRepeat.NONE.key
                                        }
                                )
                            }
                        )
                    }
                    activeFolder?.let { folder ->
                        InputChip(
                            selected = false,
                            onClick = { showFolderSheet = true },
                            label = { Text(folder.name) },
                            leadingIcon = { Icon(Icons.Outlined.Folder, null, modifier = Modifier.size(16.dp)) }
                        )
                    }
                    activeTags.forEach { tag ->
                        InputChip(
                            selected = false,
                            onClick = { showTagSheet = true },
                            label = { Text("#${tag.name}") }
                        )
                    }
                }
            }

            // Title input
            BasicTextField(
                value = title,
                onValueChange = { if (!isTrashed) title = it },
                enabled = !isTrashed,
                textStyle = MaterialTheme.typography.headlineMedium.copy(
                    color = MaterialTheme.colorScheme.onSurface,
                    fontWeight = FontWeight.SemiBold
                ),
                cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                decorationBox = { inner ->
                    if (title.isEmpty()) {
                        Text(
                            text = "Title",
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.55f)
                        )
                    }
                    inner()
                },
                modifier = Modifier.fillMaxWidth()
            )

            Spacer(modifier = Modifier.height(14.dp))

            // Checklist section
            if (isChecklistMode || checklist.isNotEmpty()) {
                checklist.forEachIndexed { index, item ->
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 2.dp)
                    ) {
                        Checkbox(
                            checked = item.isChecked,
                            onCheckedChange = { checked ->
                                if (!isTrashed) checklist[index] = item.copy(isChecked = checked)
                            },
                            enabled = !isTrashed
                        )
                        BasicTextField(
                            value = item.text,
                            onValueChange = { newText ->
                                if (!isTrashed) checklist[index] = item.copy(text = newText)
                            },
                            enabled = !isTrashed,
                            textStyle = MaterialTheme.typography.bodyLarge.copy(
                                color = if (item.isChecked) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                textDecoration = if (item.isChecked) {
                                    TextDecoration.LineThrough
                                } else {
                                    TextDecoration.None
                                }
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            decorationBox = { inner ->
                                if (item.text.isEmpty()) {
                                    Text(
                                        text = "List item",
                                        style = MaterialTheme.typography.bodyLarge,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                    )
                                }
                                inner()
                            },
                            modifier = Modifier.weight(1f)
                        )
                        if (!isTrashed) {
                            IconButton(
                                onClick = { checklist.removeAt(index) },
                                modifier = Modifier.size(34.dp)
                            ) {
                                Icon(
                                    Icons.Rounded.Close,
                                    contentDescription = "Remove item",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    }
                }
                if (!isTrashed) {
                    TextButton(
                        onClick = { checklist.add(EditableCheckItem(text = "")) }
                    ) {
                        Icon(Icons.Rounded.Add, null, modifier = Modifier.size(18.dp))
                        Spacer(modifier = Modifier.width(6.dp))
                        Text("Add item")
                    }
                }
                Spacer(modifier = Modifier.height(10.dp))
            }

            // Body Markdown Editor / Preview
            if (isPreviewMode) {
                MarkdownView(
                    markdown = bodyField.text,
                    modifier = Modifier.fillMaxWidth()
                )
            } else {
                BasicTextField(
                    value = bodyField,
                    onValueChange = { if (!isTrashed) bodyField = it },
                    enabled = !isTrashed,
                    textStyle = MaterialTheme.typography.bodyLarge.copy(
                        color = MaterialTheme.colorScheme.onSurface
                    ),
                    cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                    decorationBox = { inner ->
                        if (bodyField.text.isEmpty()) {
                            Text(
                                text = "Write a note… Markdown supported (**bold**, *italic*, ## heading, - list)",
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                            )
                        }
                        inner()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(320.dp)
                )
            }
        }
    }

    // Color picker sheet
    if (showColorSheet) {
        ModalBottomSheet(onDismissRequest = { showColorSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .padding(bottom = 24.dp)
            ) {
                Text("Note color", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(16.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    NoteColor.entries.forEach { swatch ->
                        val selected = colorKey == swatch.key
                        val fill = Color(if (isDark) swatch.darkBgHex else swatch.lightBgHex)
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Box(
                                modifier = Modifier
                                    .size(48.dp)
                                    .clip(CircleShape)
                                    .background(fill)
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.outlineVariant
                                        },
                                        shape = CircleShape
                                    )
                                    .clickable {
                                        colorKey = swatch.key
                                        showColorSheet = false
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                if (selected) {
                                    Icon(
                                        Icons.Outlined.Check,
                                        contentDescription = swatch.label,
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }
                            }
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(swatch.label, style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }
        }
    }

    // Folder selector sheet
    if (showFolderSheet) {
        ModalBottomSheet(onDismissRequest = { showFolderSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .padding(bottom = 24.dp)
            ) {
                Text("Move to folder", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(10.dp))
                FolderSelectRow(
                    label = "No folder",
                    selected = folderId == null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    onClick = {
                        folderId = null
                        showFolderSheet = false
                    }
                )
                folders.forEach { folder ->
                    FolderSelectRow(
                        label = folder.name,
                        selected = folderId == folder.id,
                        tint = Color(NoteColor.fromKey(folder.colorKey).swatchHex),
                        onClick = {
                            folderId = folder.id
                            showFolderSheet = false
                        }
                    )
                }
            }
        }
    }

    // Tag selector sheet
    if (showTagSheet) {
        ModalBottomSheet(onDismissRequest = { showTagSheet = false }) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 20.dp, vertical = 12.dp)
                    .padding(bottom = 24.dp)
            ) {
                Text("Tags", style = MaterialTheme.typography.titleMedium)
                Spacer(modifier = Modifier.height(10.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedTextField(
                        value = newTagName,
                        onValueChange = { newTagName = it },
                        placeholder = { Text("New tag name") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(
                        enabled = newTagName.isNotBlank(),
                        onClick = {
                            val name = newTagName.trim()
                            newTagName = ""
                            scope.launch {
                                val id = repository.addTag(name)
                                if (id > 0L && id !in selectedTagIds) selectedTagIds.add(id)
                            }
                        }
                    ) {
                        Text("Add")
                    }
                }
                Spacer(modifier = Modifier.height(12.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    allTags.forEach { tag ->
                        val isSelected = tag.id in selectedTagIds
                        FilterChip(
                            selected = isSelected,
                            onClick = {
                                if (isSelected) selectedTagIds.remove(tag.id) else selectedTagIds.add(tag.id)
                            },
                            label = { Text("#${tag.name}") }
                        )
                    }
                }
            }
        }
    }

    // Reminder picker sheet
    if (showReminderSheet) {
        ReminderPickerSheet(
            initialMillis = reminderAt,
            initialRepeat = reminderRepeat,
            onDismiss = { showReminderSheet = false },
            onSave = { millis, repeat ->
                reminderAt = millis
                reminderRepeat = repeat
                showReminderSheet = false
            },
            onClear = {
                reminderAt = null
                reminderRepeat = ReminderRepeat.NONE.key
                showReminderSheet = false
            }
        )
    }
}

@Composable
private fun FolderSelectRow(
    label: String,
    selected: Boolean,
    tint: Color,
    onClick: () -> Unit
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f) else Color.Transparent,
        border = if (selected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)) else null,
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp)
            .clickable(onClick = onClick)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp)
        ) {
            Icon(Icons.Outlined.Folder, null, tint = tint)
            Spacer(modifier = Modifier.width(12.dp))
            Text(label, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
            if (selected) {
                Icon(Icons.Outlined.Check, null, tint = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun ReminderPickerSheet(
    initialMillis: Long?,
    initialRepeat: String,
    onDismiss: () -> Unit,
    onSave: (Long, String) -> Unit,
    onClear: () -> Unit
) {
    val calendar = remember(initialMillis) {
        Calendar.getInstance().apply {
            if (initialMillis != null && initialMillis > System.currentTimeMillis()) {
                timeInMillis = initialMillis
            } else {
                add(Calendar.HOUR_OF_DAY, 1)
                set(Calendar.MINUTE, 0)
                set(Calendar.SECOND, 0)
                set(Calendar.MILLISECOND, 0)
            }
        }
    }

    var selectedMillis by remember { mutableLongStateOf(calendar.timeInMillis) }
    var repeatKey by remember { mutableStateOf(initialRepeat) }
    var showDatePicker by remember { mutableStateOf(false) }
    var showTimePicker by remember { mutableStateOf(false) }

    if (showDatePicker) {
        val state = rememberDatePickerState(initialSelectedDateMillis = selectedMillis)
        DatePickerDialog(
            onDismissRequest = { showDatePicker = false },
            confirmButton = {
                TextButton(onClick = {
                    val picked = state.selectedDateMillis
                    if (picked != null) {
                        val utc = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC")).apply {
                            timeInMillis = picked
                        }
                        val local = Calendar.getInstance().apply {
                            timeInMillis = selectedMillis
                            set(Calendar.YEAR, utc.get(Calendar.YEAR))
                            set(Calendar.MONTH, utc.get(Calendar.MONTH))
                            set(Calendar.DAY_OF_MONTH, utc.get(Calendar.DAY_OF_MONTH))
                        }
                        selectedMillis = local.timeInMillis
                    }
                    showDatePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showDatePicker = false }) { Text("Cancel") }
            }
        ) {
            DatePicker(state = state)
        }
    }

    if (showTimePicker) {
        val currentCal = Calendar.getInstance().apply { timeInMillis = selectedMillis }
        val timeState = rememberTimePickerState(
            initialHour = currentCal.get(Calendar.HOUR_OF_DAY),
            initialMinute = currentCal.get(Calendar.MINUTE)
        )
        AlertDialog(
            onDismissRequest = { showTimePicker = false },
            title = { Text("Select time") },
            text = { TimePicker(state = timeState) },
            confirmButton = {
                TextButton(onClick = {
                    val local = Calendar.getInstance().apply {
                        timeInMillis = selectedMillis
                        set(Calendar.HOUR_OF_DAY, timeState.hour)
                        set(Calendar.MINUTE, timeState.minute)
                        set(Calendar.SECOND, 0)
                    }
                    selectedMillis = local.timeInMillis
                    showTimePicker = false
                }) { Text("OK") }
            },
            dismissButton = {
                TextButton(onClick = { showTimePicker = false }) { Text("Cancel") }
            }
        )
    }

    ModalBottomSheet(onDismissRequest = onDismiss) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp, vertical = 12.dp)
                .padding(bottom = 24.dp)
        ) {
            Text("Reminder", style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(12.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                FilterChip(
                    selected = false,
                    onClick = { showDatePicker = true },
                    label = { Text(DateTimeUtils.formatReminder(selectedMillis).substringBefore(",")) }
                )
                FilterChip(
                    selected = false,
                    onClick = { showTimePicker = true },
                    label = { Text(DateTimeUtils.formatReminder(selectedMillis).substringAfter(", ").trim()) }
                )
            }
            Spacer(modifier = Modifier.height(12.dp))
            Text("Repeat", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(modifier = Modifier.height(6.dp))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                ReminderRepeat.entries.forEach { repeat ->
                    FilterChip(
                        selected = repeatKey == repeat.key,
                        onClick = { repeatKey = repeat.key },
                        label = { Text(repeat.label) }
                    )
                }
            }
            Spacer(modifier = Modifier.height(18.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                if (initialMillis != null) {
                    TextButton(onClick = onClear) {
                        Text("Remove", color = MaterialTheme.colorScheme.error)
                    }
                } else {
                    Spacer(modifier = Modifier.width(1.dp))
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TextButton(onClick = onDismiss) { Text("Cancel") }
                    TextButton(onClick = { onSave(selectedMillis, repeatKey) }) {
                        Text("Save", fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
