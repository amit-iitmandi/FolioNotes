package com.folionotes.app.ui.screens.home

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.staggeredgrid.LazyVerticalStaggeredGrid
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridCells
import androidx.compose.foundation.lazy.staggeredgrid.StaggeredGridItemSpan
import androidx.compose.foundation.lazy.staggeredgrid.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.EditNote
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Label
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.NoteAdd
import androidx.compose.material.icons.outlined.Notes
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Sort
import androidx.compose.material.icons.outlined.ViewAgenda
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationDrawerItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SmallFloatingActionButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.folionotes.app.data.model.NoteColor
import com.folionotes.app.data.model.NoteFilter
import com.folionotes.app.data.model.SortOrder
import com.folionotes.app.data.prefs.PreferencesManager
import com.folionotes.app.data.repository.NoteRepository
import com.folionotes.app.ui.components.NoteCard
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(
    repository: NoteRepository,
    preferences: PreferencesManager,
    onOpenNote: (Long) -> Unit,
    onCreateNote: (Boolean) -> Unit,
    onOpenManage: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val allNotes by repository.observeAllNotes().collectAsState(initial = emptyList())
    val folders by repository.observeFolders().collectAsState(initial = emptyList())
    val tags by repository.observeTags().collectAsState(initial = emptyList())
    val prefs by preferences.preferencesFlow.collectAsState(initial = com.folionotes.app.data.prefs.UserPreferences())

    var activeFilter by remember { mutableStateOf(NoteFilter.ALL) }
    var selectedFolderId by remember { mutableStateOf<Long?>(null) }
    var selectedTagId by remember { mutableStateOf<Long?>(null) }
    var searchQuery by remember { mutableStateOf("") }
    var showSortMenu by remember { mutableStateOf(false) }
    var fabExpanded by remember { mutableStateOf(false) }
    var showEmptyTrashDialog by remember { mutableStateOf(false) }

    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val scope = rememberCoroutineScope()

    val displayedNotes = remember(allNotes, activeFilter, selectedFolderId, selectedTagId, searchQuery, prefs.sortOrder) {
        NoteRepository.filterAndSort(
            notes = allNotes,
            filter = activeFilter,
            folderId = selectedFolderId,
            tagId = selectedTagId,
            query = searchQuery,
            sortOrder = prefs.sortOrder
        )
    }

    val pinnedNotes = remember(displayedNotes, activeFilter) {
        if (activeFilter == NoteFilter.ARCHIVE || activeFilter == NoteFilter.TRASH) {
            emptyList()
        } else {
            displayedNotes.filter { it.note.isPinned }
        }
    }
    val regularNotes = remember(displayedNotes, activeFilter) {
        if (activeFilter == NoteFilter.ARCHIVE || activeFilter == NoteFilter.TRASH) {
            displayedNotes
        } else {
            displayedNotes.filter { !it.note.isPinned }
        }
    }

    val currentTitle = remember(activeFilter, selectedFolderId, folders) {
        if (selectedFolderId != null && activeFilter == NoteFilter.ALL) {
            folders.firstOrNull { it.id == selectedFolderId }?.name ?: "Notes"
        } else {
            when (activeFilter) {
                NoteFilter.ALL -> "Folio Notes"
                NoteFilter.CHECKLISTS -> "Checklists"
                NoteFilter.REMINDERS -> "Reminders"
                NoteFilter.ARCHIVE -> "Archive"
                NoteFilter.TRASH -> "Trash"
            }
        }
    }

    if (showEmptyTrashDialog) {
        AlertDialog(
            onDismissRequest = { showEmptyTrashDialog = false },
            title = { Text("Empty Trash?") },
            text = { Text("All notes in Trash will be permanently deleted. This cannot be undone.") },
            confirmButton = {
                TextButton(onClick = {
                    scope.launch { repository.emptyTrash() }
                    showEmptyTrashDialog = false
                }) {
                    Text("Empty Trash", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showEmptyTrashDialog = false }) { Text("Cancel") }
            }
        )
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                modifier = Modifier.width(300.dp),
                drawerContainerColor = MaterialTheme.colorScheme.surfaceContainerLow
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp, vertical = 16.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(MaterialTheme.colorScheme.primary),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.EditNote,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onPrimary,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        Column {
                            Text(
                                text = "Folio Notes",
                                style = MaterialTheme.typography.titleLarge
                            )
                            Text(
                                text = "Private & offline",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    val navPadding = NavigationDrawerItemDefaults.ItemPadding
                    NavigationDrawerItem(
                        label = { Text("All Notes") },
                        icon = { Icon(Icons.Outlined.Notes, null) },
                        badge = {
                            val count = allNotes.count { !it.note.isTrashed && !it.note.isArchived }
                            if (count > 0) Text("$count", style = MaterialTheme.typography.labelMedium)
                        },
                        selected = activeFilter == NoteFilter.ALL && selectedFolderId == null,
                        onClick = {
                            activeFilter = NoteFilter.ALL
                            selectedFolderId = null
                            selectedTagId = null
                            scope.launch { drawerState.close() }
                        },
                        modifier = Modifier.padding(navPadding)
                    )
                    NavigationDrawerItem(
                        label = { Text("Checklists") },
                        icon = { Icon(Icons.Outlined.CheckBox, null) },
                        selected = activeFilter == NoteFilter.CHECKLISTS,
                        onClick = {
                            activeFilter = NoteFilter.CHECKLISTS
                            selectedFolderId = null
                            scope.launch { drawerState.close() }
                        },
                        modifier = Modifier.padding(navPadding)
                    )
                    NavigationDrawerItem(
                        label = { Text("Reminders") },
                        icon = { Icon(Icons.Outlined.Alarm, null) },
                        badge = {
                            val count = allNotes.count { !it.note.isTrashed && !it.note.isArchived && it.note.reminderAt != null }
                            if (count > 0) Text("$count", style = MaterialTheme.typography.labelMedium)
                        },
                        selected = activeFilter == NoteFilter.REMINDERS,
                        onClick = {
                            activeFilter = NoteFilter.REMINDERS
                            selectedFolderId = null
                            scope.launch { drawerState.close() }
                        },
                        modifier = Modifier.padding(navPadding)
                    )

                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp, horizontal = 12.dp))

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Folders",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "Manage",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .clickable {
                                    scope.launch { drawerState.close() }
                                    onOpenManage()
                                }
                                .padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }

                    if (folders.isEmpty()) {
                        Text(
                            text = "No folders yet",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
                        )
                    } else {
                        folders.forEach { folder ->
                            val dotColor = Color(NoteColor.fromKey(folder.colorKey).swatchHex)
                            val count = allNotes.count { !it.note.isTrashed && !it.note.isArchived && it.note.folderId == folder.id }
                            NavigationDrawerItem(
                                label = { Text(folder.name) },
                                icon = {
                                    Box(contentAlignment = Alignment.Center) {
                                        Icon(Icons.Outlined.Folder, null, tint = dotColor)
                                    }
                                },
                                badge = {
                                    if (count > 0) Text("$count", style = MaterialTheme.typography.labelMedium)
                                },
                                selected = activeFilter == NoteFilter.ALL && selectedFolderId == folder.id,
                                onClick = {
                                    activeFilter = NoteFilter.ALL
                                    selectedFolderId = folder.id
                                    selectedTagId = null
                                    scope.launch { drawerState.close() }
                                },
                                modifier = Modifier.padding(navPadding)
                            )
                        }
                    }

                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp, horizontal = 12.dp))

                    NavigationDrawerItem(
                        label = { Text("Folders & Tags") },
                        icon = { Icon(Icons.Outlined.Label, null) },
                        selected = false,
                        onClick = {
                            scope.launch { drawerState.close() }
                            onOpenManage()
                        },
                        modifier = Modifier.padding(navPadding)
                    )
                    NavigationDrawerItem(
                        label = { Text("Archive") },
                        icon = { Icon(Icons.Outlined.Archive, null) },
                        selected = activeFilter == NoteFilter.ARCHIVE,
                        onClick = {
                            activeFilter = NoteFilter.ARCHIVE
                            selectedFolderId = null
                            scope.launch { drawerState.close() }
                        },
                        modifier = Modifier.padding(navPadding)
                    )
                    NavigationDrawerItem(
                        label = { Text("Trash") },
                        icon = { Icon(Icons.Outlined.DeleteOutline, null) },
                        selected = activeFilter == NoteFilter.TRASH,
                        onClick = {
                            activeFilter = NoteFilter.TRASH
                            selectedFolderId = null
                            scope.launch { drawerState.close() }
                        },
                        modifier = Modifier.padding(navPadding)
                    )

                    Spacer(modifier = Modifier.weight(1f))
                    HorizontalDivider(modifier = Modifier.padding(vertical = 10.dp, horizontal = 12.dp))

                    NavigationDrawerItem(
                        label = { Text("Settings") },
                        icon = { Icon(Icons.Outlined.Settings, null) },
                        selected = false,
                        onClick = {
                            scope.launch { drawerState.close() }
                            onOpenSettings()
                        },
                        modifier = Modifier.padding(navPadding)
                    )
                }
            }
        }
    ) {
        Scaffold(
            containerColor = MaterialTheme.colorScheme.background,
            floatingActionButton = {
                if (activeFilter != NoteFilter.TRASH) {
                    Column(
                        horizontalAlignment = Alignment.End,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        AnimatedVisibility(
                            visible = fabExpanded,
                            enter = fadeIn() + scaleIn(),
                            exit = fadeOut() + scaleOut()
                        ) {
                            Column(
                                horizontalAlignment = Alignment.End,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "Checklist",
                                        style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    SmallFloatingActionButton(
                                        onClick = {
                                            fabExpanded = false
                                            onCreateNote(true)
                                        },
                                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                                    ) {
                                        Icon(Icons.Outlined.CheckBox, contentDescription = "New checklist")
                                    }
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Text(
                                        text = "Text note",
                                        style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
                                            .padding(horizontal = 10.dp, vertical = 6.dp)
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    SmallFloatingActionButton(
                                        onClick = {
                                            fabExpanded = false
                                            onCreateNote(false)
                                        },
                                        containerColor = MaterialTheme.colorScheme.secondaryContainer
                                    ) {
                                        Icon(Icons.Outlined.NoteAdd, contentDescription = "New note")
                                    }
                                }
                            }
                        }

                        if (!fabExpanded) {
                            ExtendedFloatingActionButton(
                                onClick = { fabExpanded = true },
                                icon = { Icon(Icons.Rounded.Add, contentDescription = null) },
                                text = { Text("New") },
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary
                            )
                        } else {
                            FloatingActionButton(
                                onClick = { fabExpanded = false },
                                containerColor = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ) {
                                Icon(Icons.Rounded.Close, contentDescription = "Close")
                            }
                        }
                    }
                }
            }
        ) { innerPadding ->
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                // Search & header bar
                OutlinedTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    placeholder = {
                        Text(
                            text = if (activeFilter == NoteFilter.ALL && selectedFolderId == null) {
                                "Search notes, tags, checklists…"
                            } else {
                                "Search in $currentTitle…"
                            },
                            maxLines = 1
                        )
                    },
                    leadingIcon = {
                        IconButton(onClick = { scope.launch { drawerState.open() } }) {
                            Icon(Icons.Outlined.Menu, contentDescription = "Open menu")
                        }
                    },
                    trailingIcon = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            if (searchQuery.isNotEmpty()) {
                                IconButton(onClick = { searchQuery = "" }) {
                                    Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                                }
                            } else {
                                IconButton(onClick = {
                                    scope.launch { preferences.setGridView(!prefs.isGridView) }
                                }) {
                                    Icon(
                                        imageVector = if (prefs.isGridView) Icons.Outlined.ViewAgenda else Icons.Outlined.GridView,
                                        contentDescription = "Toggle layout"
                                    )
                                }
                                Box {
                                    IconButton(onClick = { showSortMenu = true }) {
                                        Icon(Icons.Outlined.Sort, contentDescription = "Sort notes")
                                    }
                                    DropdownMenu(
                                        expanded = showSortMenu,
                                        onDismissRequest = { showSortMenu = false }
                                    ) {
                                        SortOrder.entries.forEach { order ->
                                            DropdownMenuItem(
                                                text = {
                                                    Text(
                                                        text = order.label,
                                                        fontWeight = if (order == prefs.sortOrder) FontWeight.Bold else FontWeight.Normal
                                                    )
                                                },
                                                onClick = {
                                                    scope.launch { preferences.setSortOrder(order) }
                                                    showSortMenu = false
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    },
                    singleLine = true,
                    shape = RoundedCornerShape(28.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                        focusedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.5f),
                        unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.6f)
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                )

                // Active section heading + Trash action
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 18.dp, vertical = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = currentTitle,
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    if (activeFilter == NoteFilter.TRASH && displayedNotes.isNotEmpty()) {
                        TextButton(onClick = { showEmptyTrashDialog = true }) {
                            Text("Empty trash", color = MaterialTheme.colorScheme.error)
                        }
                    }
                }

                // Tag filter chip strip
                if (tags.isNotEmpty() && activeFilter != NoteFilter.TRASH) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        item {
                            FilterChip(
                                selected = selectedTagId == null,
                                onClick = { selectedTagId = null },
                                label = { Text("All tags") }
                            )
                        }
                        items(tags, key = { it.id }) { tag ->
                            FilterChip(
                                selected = selectedTagId == tag.id,
                                onClick = {
                                    selectedTagId = if (selectedTagId == tag.id) null else tag.id
                                },
                                label = { Text("#${tag.name}") }
                            )
                        }
                    }
                }

                if (displayedNotes.isEmpty()) {
                    EmptyState(
                        filter = activeFilter,
                        hasSearch = searchQuery.isNotBlank() || selectedTagId != null
                    )
                } else {
                    val columns = if (prefs.isGridView) 2 else 1
                    LazyVerticalStaggeredGrid(
                        columns = StaggeredGridCells.Fixed(columns),
                        contentPadding = PaddingValues(
                            start = 14.dp,
                            end = 14.dp,
                            top = 8.dp,
                            bottom = 110.dp
                        ),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalItemSpacing = 10.dp,
                        modifier = Modifier.fillMaxSize()
                    ) {
                        if (pinnedNotes.isNotEmpty()) {
                            item(span = StaggeredGridItemSpan.FullLine) {
                                Text(
                                    text = "PINNED",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(start = 6.dp, top = 4.dp, bottom = 2.dp)
                                )
                            }
                            items(pinnedNotes, key = { "p_${it.note.id}" }) { noteItem ->
                                NoteCard(
                                    item = noteItem,
                                    isGrid = prefs.isGridView,
                                    onClick = { onOpenNote(noteItem.note.id) },
                                    onToggleChecklistItem = { itemId, checked ->
                                        scope.launch { repository.setChecklistItemChecked(itemId, checked) }
                                    }
                                )
                            }
                            if (regularNotes.isNotEmpty()) {
                                item(span = StaggeredGridItemSpan.FullLine) {
                                    Text(
                                        text = "OTHERS",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.padding(start = 6.dp, top = 12.dp, bottom = 2.dp)
                                    )
                                }
                            }
                        }

                        items(regularNotes, key = { "r_${it.note.id}" }) { noteItem ->
                            NoteCard(
                                item = noteItem,
                                isGrid = prefs.isGridView,
                                onClick = { onOpenNote(noteItem.note.id) },
                                onToggleChecklistItem = { itemId, checked ->
                                    scope.launch { repository.setChecklistItemChecked(itemId, checked) }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun EmptyState(filter: NoteFilter, hasSearch: Boolean) {
    val (icon, title, subtitle) = when {
        hasSearch -> Triple(Icons.Outlined.Search, "No matching notes", "Try a different keyword or clear tag filters.")
        filter == NoteFilter.CHECKLISTS -> Triple(Icons.Outlined.CheckBox, "No checklists yet", "Tap + New → Checklist to track tasks.")
        filter == NoteFilter.REMINDERS -> Triple(Icons.Outlined.Alarm, "No upcoming reminders", "Open any note and tap the bell icon to set one.")
        filter == NoteFilter.ARCHIVE -> Triple(Icons.Outlined.Archive, "Archive is empty", "Archived notes stay tucked away here.")
        filter == NoteFilter.TRASH -> Triple(Icons.Outlined.DeleteOutline, "Trash is empty", "Deleted notes will appear here until emptied.")
        else -> Triple(Icons.Outlined.Notes, "Start your first note", "Tap + New to jot down ideas or checklists.")
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .padding(32.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceContainerHigh),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(30.dp)
                )
            }
            Spacer(modifier = Modifier.height(14.dp))
            Text(text = title, style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}
