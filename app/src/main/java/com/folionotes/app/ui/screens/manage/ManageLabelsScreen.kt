package com.folionotes.app.ui.screens.manage

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.Label
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.folionotes.app.data.local.FolderEntity
import com.folionotes.app.data.local.TagEntity
import com.folionotes.app.data.model.NoteColor
import com.folionotes.app.data.repository.NoteRepository
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun ManageLabelsScreen(
    repository: NoteRepository,
    onNavigateBack: () -> Unit
) {
    val folders by repository.observeFolders().collectAsState(initial = emptyList())
    val tags by repository.observeTags().collectAsState(initial = emptyList())
    val scope = rememberCoroutineScope()

    var selectedTab by remember { mutableIntStateOf(0) }
    var newFolderName by remember { mutableStateOf("") }
    var newFolderColor by remember { mutableStateOf("sage") }
    var newTagName by remember { mutableStateOf("") }

    var editingFolder by remember { mutableStateOf<FolderEntity?>(null) }
    var editingTag by remember { mutableStateOf<TagEntity?>(null) }

    editingFolder?.let { folder ->
        var renamed by remember(folder) { mutableStateOf(folder.name) }
        var colorKey by remember(folder) { mutableStateOf(folder.colorKey) }
        AlertDialog(
            onDismissRequest = { editingFolder = null },
            title = { Text("Edit folder") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    OutlinedTextField(
                        value = renamed,
                        onValueChange = { renamed = it },
                        label = { Text("Folder name") },
                        singleLine = true
                    )
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        NoteColor.entries.filter { it != NoteColor.DEFAULT }.forEach { c ->
                            Box(
                                modifier = Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(Color(c.swatchHex))
                                    .border(
                                        width = if (colorKey == c.key) 2.5.dp else 0.dp,
                                        color = if (colorKey == c.key) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                        shape = CircleShape
                                    )
                                    .clickable { colorKey = c.key }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                TextButton(
                    enabled = renamed.isNotBlank(),
                    onClick = {
                        scope.launch {
                            repository.updateFolder(folder.copy(name = renamed.trim(), colorKey = colorKey))
                        }
                        editingFolder = null
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingFolder = null }) { Text("Cancel") }
            }
        )
    }

    editingTag?.let { tag ->
        var renamed by remember(tag) { mutableStateOf(tag.name) }
        AlertDialog(
            onDismissRequest = { editingTag = null },
            title = { Text("Rename tag") },
            text = {
                OutlinedTextField(
                    value = renamed,
                    onValueChange = { renamed = it },
                    label = { Text("Tag name") },
                    singleLine = true
                )
            },
            confirmButton = {
                TextButton(
                    enabled = renamed.isNotBlank(),
                    onClick = {
                        scope.launch {
                            repository.updateTag(tag.copy(name = renamed.trim().removePrefix("#")))
                        }
                        editingTag = null
                    }
                ) { Text("Save") }
            },
            dismissButton = {
                TextButton(onClick = { editingTag = null }) { Text("Cancel") }
            }
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Folders & Tags") },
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
        ) {
            TabRow(selectedTabIndex = selectedTab) {
                Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Folders (${folders.size})") })
                Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Tags (${tags.size})") })
            }

            if (selectedTab == 0) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedTextField(
                            value = newFolderName,
                            onValueChange = { newFolderName = it },
                            placeholder = { Text("New folder name") },
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(
                            enabled = newFolderName.isNotBlank(),
                            onClick = {
                                val name = newFolderName.trim()
                                newFolderName = ""
                                scope.launch { repository.addFolder(name, newFolderColor) }
                            }
                        ) {
                            Icon(Icons.Rounded.Add, contentDescription = "Add folder")
                        }
                    }
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        NoteColor.entries.filter { it != NoteColor.DEFAULT }.forEach { c ->
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(CircleShape)
                                    .background(Color(c.swatchHex))
                                    .border(
                                        width = if (newFolderColor == c.key) 2.5.dp else 0.dp,
                                        color = if (newFolderColor == c.key) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                                        shape = CircleShape
                                    )
                                    .clickable { newFolderColor = c.key }
                            )
                        }
                    }
                }

                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(folders, key = { it.id }) { folder ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Icon(
                                    Icons.Outlined.Folder,
                                    null,
                                    tint = Color(NoteColor.fromKey(folder.colorKey).swatchHex)
                                )
                                Spacer(modifier = Modifier.width(12.dp))
                                Text(folder.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                                IconButton(onClick = { editingFolder = folder }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "Rename folder")
                                }
                                IconButton(onClick = { scope.launch { repository.deleteFolder(folder) } }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete folder", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            } else {
                Row(
                    modifier = Modifier.padding(16.dp),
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
                    IconButton(
                        enabled = newTagName.isNotBlank(),
                        onClick = {
                            val name = newTagName.trim()
                            newTagName = ""
                            scope.launch { repository.addTag(name) }
                        }
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add tag")
                    }
                }

                LazyColumn(
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    items(tags, key = { it.id }) { tag ->
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = MaterialTheme.colorScheme.surfaceContainerLow,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                            ) {
                                Icon(Icons.Outlined.Label, null, tint = MaterialTheme.colorScheme.primary)
                                Spacer(modifier = Modifier.width(12.dp))
                                Text("#${tag.name}", style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                                IconButton(onClick = { editingTag = tag }) {
                                    Icon(Icons.Outlined.Edit, contentDescription = "Rename tag")
                                }
                                IconButton(onClick = { scope.launch { repository.deleteTag(tag) } }) {
                                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete tag", tint = MaterialTheme.colorScheme.error)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
