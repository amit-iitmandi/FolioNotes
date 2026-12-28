package com.folionotes.app.data.backup

import kotlinx.serialization.Serializable

@Serializable
data class FolioBackup(
    val version: Int = 1,
    val app: String = "FolioNotes",
    val exportedAt: Long = System.currentTimeMillis(),
    val folders: List<BackupFolder> = emptyList(),
    val tags: List<BackupTag> = emptyList(),
    val notes: List<BackupNote> = emptyList()
)

@Serializable
data class BackupFolder(
    val name: String,
    val colorKey: String = "sage",
    val createdAt: Long = System.currentTimeMillis()
)

@Serializable
data class BackupTag(
    val name: String
)

@Serializable
data class BackupChecklistItem(
    val text: String,
    val isChecked: Boolean = false,
    val position: Int = 0
)

@Serializable
data class BackupNote(
    val title: String = "",
    val content: String = "",
    val isChecklistMode: Boolean = false,
    val colorKey: String = "default",
    val isPinned: Boolean = false,
    val isArchived: Boolean = false,
    val isTrashed: Boolean = false,
    val trashedAt: Long? = null,
    val folderName: String? = null,
    val tagNames: List<String> = emptyList(),
    val checklistItems: List<BackupChecklistItem> = emptyList(),
    val reminderAt: Long? = null,
    val reminderRepeat: String = "NONE",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

data class RestoreResult(
    val notesImported: Int,
    val foldersImported: Int,
    val tagsImported: Int
)
