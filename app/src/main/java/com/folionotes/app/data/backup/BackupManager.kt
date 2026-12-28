package com.folionotes.app.data.backup

import com.folionotes.app.data.local.ChecklistItemEntity
import com.folionotes.app.data.local.FolderDao
import com.folionotes.app.data.local.FolderEntity
import com.folionotes.app.data.local.NoteDao
import com.folionotes.app.data.local.NoteEntity
import com.folionotes.app.data.local.NoteWithDetails
import com.folionotes.app.data.local.TagDao
import com.folionotes.app.data.local.TagEntity
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

class BackupManager(
    private val noteDao: NoteDao,
    private val folderDao: FolderDao,
    private val tagDao: TagDao
) {
    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
    }

    suspend fun exportToJson(): String {
        val folders = folderDao.getAllFoldersOnce()
        val tags = tagDao.getAllTagsOnce()
        val notes = noteDao.getAllNotesOnce()

        val backup = FolioBackup(
            version = 1,
            exportedAt = System.currentTimeMillis(),
            folders = folders.map { BackupFolder(it.name, it.colorKey, it.createdAt) },
            tags = tags.map { BackupTag(it.name) },
            notes = notes.map { details ->
                BackupNote(
                    title = details.note.title,
                    content = details.note.content,
                    isChecklistMode = details.note.isChecklistMode,
                    colorKey = details.note.colorKey,
                    isPinned = details.note.isPinned,
                    isArchived = details.note.isArchived,
                    isTrashed = details.note.isTrashed,
                    trashedAt = details.note.trashedAt,
                    folderName = details.folder?.name,
                    tagNames = details.tags.map { it.name },
                    checklistItems = details.sortedChecklist.map {
                        BackupChecklistItem(it.text, it.isChecked, it.position)
                    },
                    reminderAt = details.note.reminderAt,
                    reminderRepeat = details.note.reminderRepeat,
                    createdAt = details.note.createdAt,
                    updatedAt = details.note.updatedAt
                )
            }
        )
        return json.encodeToString(backup)
    }

    fun parseBackup(rawJson: String): FolioBackup {
        val backup = json.decodeFromString<FolioBackup>(rawJson)
        require(backup.app == "FolioNotes" || backup.notes.isNotEmpty() || backup.folders.isNotEmpty()) {
            "Unrecognized backup file format"
        }
        return backup
    }

    suspend fun importFromJson(rawJson: String, replaceExisting: Boolean): RestoreResult {
        val backup = parseBackup(rawJson)

        if (replaceExisting) {
            noteDao.deleteAllNotes()
            folderDao.deleteAllFolders()
            tagDao.deleteAllTags()
        }

        val folderMap = folderDao.getAllFoldersOnce()
            .associateBy { it.name.lowercase() }
            .toMutableMap()
        var foldersAdded = 0
        for (bf in backup.folders) {
            val key = bf.name.trim().lowercase()
            if (key.isEmpty()) continue
            if (key !in folderMap) {
                val id = folderDao.insertFolder(
                    FolderEntity(name = bf.name.trim(), colorKey = bf.colorKey, createdAt = bf.createdAt)
                )
                folderMap[key] = FolderEntity(id = id, name = bf.name.trim(), colorKey = bf.colorKey, createdAt = bf.createdAt)
                foldersAdded++
            }
        }

        val tagMap = tagDao.getAllTagsOnce()
            .associateBy { it.name.lowercase() }
            .toMutableMap()
        var tagsAdded = 0
        for (bt in backup.tags) {
            val key = bt.name.trim().lowercase()
            if (key.isEmpty()) continue
            if (key !in tagMap) {
                val id = tagDao.insertTag(TagEntity(name = bt.name.trim()))
                if (id > 0) {
                    tagMap[key] = TagEntity(id = id, name = bt.name.trim())
                    tagsAdded++
                }
            }
        }

        val existingKeys = if (replaceExisting) {
            emptySet()
        } else {
            noteDao.getAllNotesOnce().map { "${it.note.createdAt}|${it.note.title}" }.toSet()
        }

        var notesAdded = 0
        for (bn in backup.notes) {
            if (!replaceExisting && "${bn.createdAt}|${bn.title}" in existingKeys) continue

            val folderId = bn.folderName?.trim()?.lowercase()?.let { folderMap[it]?.id }
            val tagIds = bn.tagNames.mapNotNull { rawName ->
                val clean = rawName.trim()
                if (clean.isEmpty()) null else {
                    val key = clean.lowercase()
                    tagMap[key]?.id ?: run {
                        val id = tagDao.insertTag(TagEntity(name = clean))
                        if (id > 0) {
                            tagMap[key] = TagEntity(id = id, name = clean)
                            tagsAdded++
                            id
                        } else {
                            tagDao.findByName(clean)?.id
                        }
                    }
                }
            }

            val noteEntity = NoteEntity(
                title = bn.title,
                content = bn.content,
                isChecklistMode = bn.isChecklistMode,
                colorKey = bn.colorKey,
                isPinned = bn.isPinned,
                isArchived = bn.isArchived,
                isTrashed = bn.isTrashed,
                trashedAt = bn.trashedAt,
                folderId = folderId,
                reminderAt = bn.reminderAt,
                reminderRepeat = bn.reminderRepeat,
                createdAt = bn.createdAt,
                updatedAt = bn.updatedAt
            )
            val checklist = bn.checklistItems.map {
                ChecklistItemEntity(noteId = 0, text = it.text, isChecked = it.isChecked, position = it.position)
            }
            noteDao.saveNoteComplete(noteEntity, checklist, tagIds)
            notesAdded++
        }

        return RestoreResult(notesAdded, foldersAdded, tagsAdded)
    }

    companion object {
        fun formatNoteAsMarkdown(details: NoteWithDetails): String = buildString {
            if (details.note.title.isNotBlank()) {
                appendLine("# ${details.note.title}")
                appendLine()
            }
            if (details.folder != null || details.tags.isNotEmpty()) {
                details.folder?.let { append("Folder: ${it.name}  ") }
                if (details.tags.isNotEmpty()) {
                    append("Tags: ${details.tags.joinToString(", ") { "#${it.name}" }}")
                }
                appendLine()
                appendLine()
            }
            if (details.note.content.isNotBlank()) {
                appendLine(details.note.content)
                if (details.checklistItems.isNotEmpty()) appendLine()
            }
            details.sortedChecklist.forEach { item ->
                val box = if (item.isChecked) "[x]" else "[ ]"
                appendLine("- $box ${item.text}")
            }
        }.trimEnd()
    }
}
