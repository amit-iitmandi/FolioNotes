package com.folionotes.app.data.repository

import com.folionotes.app.data.local.ChecklistItemEntity
import com.folionotes.app.data.local.FolderDao
import com.folionotes.app.data.local.FolderEntity
import com.folionotes.app.data.local.NoteDao
import com.folionotes.app.data.local.NoteEntity
import com.folionotes.app.data.local.NoteWithDetails
import com.folionotes.app.data.local.TagDao
import com.folionotes.app.data.local.TagEntity
import com.folionotes.app.data.model.NoteFilter
import com.folionotes.app.data.model.SortOrder
import kotlinx.coroutines.flow.Flow

class NoteRepository(
    private val noteDao: NoteDao,
    private val folderDao: FolderDao,
    private val tagDao: TagDao
) {
    fun observeAllNotes(): Flow<List<NoteWithDetails>> = noteDao.observeAllNotes()
    fun observeNoteById(noteId: Long): Flow<NoteWithDetails?> = noteDao.observeNoteById(noteId)
    fun observeFolders(): Flow<List<FolderEntity>> = folderDao.observeAllFolders()
    fun observeTags(): Flow<List<TagEntity>> = tagDao.observeAllTags()

    suspend fun getNoteById(noteId: Long): NoteWithDetails? = noteDao.getNoteById(noteId)
    suspend fun getNotesWithReminders(): List<NoteEntity> = noteDao.getNotesWithReminders()

    suspend fun saveNote(
        note: NoteEntity,
        checklist: List<ChecklistItemEntity>,
        tagIds: List<Long>
    ): Long = noteDao.saveNoteComplete(note, checklist, tagIds)

    suspend fun setPinned(noteId: Long, pinned: Boolean) = noteDao.setPinned(noteId, pinned)
    suspend fun setArchived(noteId: Long, archived: Boolean) = noteDao.setArchived(noteId, archived)
    suspend fun moveToTrash(noteId: Long) = noteDao.moveToTrash(noteId)
    suspend fun restoreFromTrash(noteId: Long) = noteDao.restoreFromTrash(noteId)
    suspend fun deletePermanently(noteId: Long) = noteDao.deleteNoteById(noteId)
    suspend fun emptyTrash() = noteDao.emptyTrash()
    suspend fun setChecklistItemChecked(itemId: Long, checked: Boolean) =
        noteDao.setChecklistItemChecked(itemId, checked)

    suspend fun updateReminder(noteId: Long, reminderAt: Long?, repeat: String) =
        noteDao.updateReminder(noteId, reminderAt, repeat)

    // Folders
    suspend fun addFolder(name: String, colorKey: String): Long =
        folderDao.insertFolder(FolderEntity(name = name.trim(), colorKey = colorKey))

    suspend fun updateFolder(folder: FolderEntity) = folderDao.updateFolder(folder)
    suspend fun deleteFolder(folder: FolderEntity) = folderDao.deleteFolder(folder)

    // Tags
    suspend fun addTag(name: String): Long {
        val clean = name.trim().removePrefix("#")
        if (clean.isEmpty()) return -1L
        val existing = tagDao.findByName(clean)
        if (existing != null) return existing.id
        return tagDao.insertTag(TagEntity(name = clean))
    }

    suspend fun updateTag(tag: TagEntity) = tagDao.updateTag(tag)
    suspend fun deleteTag(tag: TagEntity) = tagDao.deleteTag(tag)

    suspend fun seedSampleDataIfEmpty() {
        val existing = noteDao.getAllNotesOnce()
        if (existing.isNotEmpty()) return

        val personalFolderId = folderDao.insertFolder(FolderEntity(name = "Personal", colorKey = "sage"))
        val ideasFolderId = folderDao.insertFolder(FolderEntity(name = "Ideas", colorKey = "sky"))

        val welcomeTag = addTag("welcome")
        val tasksTag = addTag("tasks")
        val guideTag = addTag("markdown")

        val now = System.currentTimeMillis()
        noteDao.saveNoteComplete(
            note = NoteEntity(
                title = "Welcome to Folio Notes",
                content = """
                    Your **private, offline-first** notebook. Everything stays on your device — zero accounts, zero tracking.

                    ## Highlights
                    - Write in **bold**, *italic*, ~~strikethrough~~, or `inline code`
                    - Switch between **Edit** and **Preview** in the editor
                    - Organize with folders, tags, pinning, and soft colors
                    - Protect your notes with **PIN or Biometric App Lock** in Settings

                    > Tip: Back up your notes anytime as JSON from **Settings → Backup & Restore**.
                """.trimIndent(),
                isChecklistMode = false,
                colorKey = "sage",
                isPinned = true,
                folderId = personalFolderId,
                createdAt = now - 3600_000L,
                updatedAt = now - 3600_000L
            ),
            checklist = emptyList(),
            tagIds = listOf(welcomeTag, guideTag).filter { it > 0 }
        )

        noteDao.saveNoteComplete(
            note = NoteEntity(
                title = "Weekly Checklist",
                content = "",
                isChecklistMode = true,
                colorKey = "sand",
                isPinned = false,
                folderId = personalFolderId,
                createdAt = now - 7200_000L,
                updatedAt = now - 7200_000L
            ),
            checklist = listOf(
                ChecklistItemEntity(noteId = 0, text = "Pick up coffee beans", isChecked = true, position = 0),
                ChecklistItemEntity(noteId = 0, text = "Organize project folders", isChecked = false, position = 1),
                ChecklistItemEntity(noteId = 0, text = "Try setting a reminder", isChecked = false, position = 2),
                ChecklistItemEntity(noteId = 0, text = "Export a JSON backup", isChecked = false, position = 3)
            ),
            tagIds = listOf(tasksTag).filter { it > 0 }
        )

        noteDao.saveNoteComplete(
            note = NoteEntity(
                title = "App Launch Brainstorm",
                content = """
                    Ideas for the next project:
                    - Keep onboarding to **one simple screen**
                    - Focus on fast search and smooth animations
                    - Test dark mode contrast on real hardware
                """.trimIndent(),
                isChecklistMode = false,
                colorKey = "sky",
                isPinned = false,
                folderId = ideasFolderId,
                createdAt = now - 10_800_000L,
                updatedAt = now - 10_800_000L
            ),
            checklist = emptyList(),
            tagIds = emptyList()
        )
    }

    companion object {
        fun filterAndSort(
            notes: List<NoteWithDetails>,
            filter: NoteFilter,
            folderId: Long?,
            tagId: Long?,
            query: String,
            sortOrder: SortOrder
        ): List<NoteWithDetails> {
            val trimmed = query.trim().lowercase()
            val filtered = notes.filter { item ->
                val n = item.note
                val matchesFilter = when (filter) {
                    NoteFilter.ALL -> !n.isTrashed && !n.isArchived
                    NoteFilter.CHECKLISTS -> !n.isTrashed && !n.isArchived && (n.isChecklistMode || item.checklistItems.isNotEmpty())
                    NoteFilter.REMINDERS -> !n.isTrashed && !n.isArchived && n.reminderAt != null
                    NoteFilter.ARCHIVE -> !n.isTrashed && n.isArchived
                    NoteFilter.TRASH -> n.isTrashed
                }
                val matchesFolder = folderId == null || filter == NoteFilter.TRASH || n.folderId == folderId
                val matchesTag = tagId == null || item.tags.any { it.id == tagId }
                val matchesQuery = if (trimmed.isEmpty()) true else {
                    n.title.lowercase().contains(trimmed) ||
                        n.content.lowercase().contains(trimmed) ||
                        item.checklistItems.any { it.text.lowercase().contains(trimmed) } ||
                        item.tags.any { it.name.lowercase().contains(trimmed) } ||
                        (item.folder?.name?.lowercase()?.contains(trimmed) == true)
                }
                matchesFilter && matchesFolder && matchesTag && matchesQuery
            }

            return filtered.sortedWith(
                compareByDescending<NoteWithDetails> {
                    if (filter == NoteFilter.TRASH || filter == NoteFilter.ARCHIVE) false else it.note.isPinned
                }.then(
                    when (sortOrder) {
                        SortOrder.UPDATED_DESC -> compareByDescending { it.note.updatedAt }
                        SortOrder.CREATED_DESC -> compareByDescending { it.note.createdAt }
                        SortOrder.TITLE_ASC -> compareBy { it.note.title.lowercase().ifBlank { "zzz" } }
                    }
                )
            )
        }
    }
}
