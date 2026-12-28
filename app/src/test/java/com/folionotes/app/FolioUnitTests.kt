package com.folionotes.app

import com.folionotes.app.data.backup.BackupChecklistItem
import com.folionotes.app.data.backup.BackupFolder
import com.folionotes.app.data.backup.BackupNote
import com.folionotes.app.data.backup.BackupTag
import com.folionotes.app.data.backup.FolioBackup
import com.folionotes.app.data.local.ChecklistItemEntity
import com.folionotes.app.data.local.FolderEntity
import com.folionotes.app.data.local.NoteEntity
import com.folionotes.app.data.local.NoteWithDetails
import com.folionotes.app.data.local.TagEntity
import com.folionotes.app.data.model.NoteFilter
import com.folionotes.app.data.model.SortOrder
import com.folionotes.app.data.repository.NoteRepository
import com.folionotes.app.security.PinHasher
import com.folionotes.app.util.DateTimeUtils
import com.folionotes.app.util.MarkdownBlock
import com.folionotes.app.util.MarkdownParser
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.util.Calendar

class FolioUnitTests {

    @Test
    fun pinHasher_verifiesCorrectAndRejectsWrongPin() {
        val salt = PinHasher.generateSalt()
        val hash = PinHasher.hashPin("4829", salt)

        assertTrue(PinHasher.verifyPin("4829", salt, hash))
        assertFalse(PinHasher.verifyPin("4820", salt, hash))
        assertFalse(PinHasher.verifyPin("", salt, hash))
        assertTrue(PinHasher.isValidPin("1234"))
        assertTrue(PinHasher.isValidPin("123456"))
        assertFalse(PinHasher.isValidPin("123"))
        assertFalse(PinHasher.isValidPin("12a4"))
    }

    @Test
    fun markdownParser_parsesCoreBlockTypes() {
        val input = """
            # Title
            Intro **bold** and *italic*
            - Item one
            2. Item two
            > A quote
            ```
            val x = 1
            ```
            ---
        """.trimIndent()

        val blocks = MarkdownParser.parseBlocks(input)
        assertTrue(blocks[0] is MarkdownBlock.Heading)
        assertEquals(1, (blocks[0] as MarkdownBlock.Heading).level)
        assertTrue(blocks[1] is MarkdownBlock.Paragraph)
        assertTrue(blocks[2] is MarkdownBlock.BulletItem)
        assertTrue(blocks[3] is MarkdownBlock.NumberedItem)
        assertTrue(blocks[4] is MarkdownBlock.BlockQuote)
        assertTrue(blocks[5] is MarkdownBlock.CodeBlock)
        assertTrue(blocks[6] is MarkdownBlock.Divider)
    }

    @Test
    fun markdownParser_plainPreviewStripsFormatting() {
        val raw = "## Plan\n- **Buy** *fresh* ~~old~~ `beans` [shop](https://example.com)"
        val preview = MarkdownParser.toPlainPreview(raw)
        assertEquals("Plan\n• Buy fresh old beans shop", preview)
    }

    @Test
    fun markdownParser_toolbarWrapAndPrefixWork() {
        val (wrapped, start, end) = MarkdownParser.applyInlineWrap("hello world", 6, 11, "**")
        assertEquals("hello **world**", wrapped)
        assertEquals(8, start)
        assertEquals(13, end)

        val (prefixed, cursor) = MarkdownParser.applyLinePrefix("line1\nline2", 8, "- ")
        assertEquals("line1\n- line2", prefixed)
        assertEquals(10, cursor)
    }

    @Test
    fun noteFilterAndSort_handlesPinArchiveTrashAndSearch() {
        val folder = FolderEntity(id = 1, name = "Work")
        val tag = TagEntity(id = 10, name = "urgent")
        val n1 = NoteWithDetails(
            note = NoteEntity(id = 1, title = "Alpha", content = "normal", folderId = 1L, updatedAt = 100),
            folder = folder
        )
        val n2 = NoteWithDetails(
            note = NoteEntity(id = 2, title = "Beta", content = "secret milk", isPinned = true, updatedAt = 50),
            tags = listOf(tag)
        )
        val n3 = NoteWithDetails(
            note = NoteEntity(id = 3, title = "Archived", isArchived = true, updatedAt = 500)
        )
        val n4 = NoteWithDetails(
            note = NoteEntity(id = 4, title = "Trashed", isTrashed = true, updatedAt = 900)
        )
        val n5 = NoteWithDetails(
            note = NoteEntity(id = 5, title = "Groceries", isChecklistMode = true, updatedAt = 200),
            checklistItems = listOf(ChecklistItemEntity(noteId = 5, text = "Oat milk", isChecked = false))
        )

        val all = listOf(n1, n2, n3, n4, n5)

        val home = NoteRepository.filterAndSort(all, NoteFilter.ALL, null, null, "", SortOrder.UPDATED_DESC)
        assertEquals(listOf(2L, 5L, 1L), home.map { it.note.id })

        val searchMilk = NoteRepository.filterAndSort(all, NoteFilter.ALL, null, null, "milk", SortOrder.UPDATED_DESC)
        assertEquals(listOf(2L, 5L), searchMilk.map { it.note.id })

        val archived = NoteRepository.filterAndSort(all, NoteFilter.ARCHIVE, null, null, "", SortOrder.UPDATED_DESC)
        assertEquals(listOf(3L), archived.map { it.note.id })

        val trashed = NoteRepository.filterAndSort(all, NoteFilter.TRASH, null, null, "", SortOrder.UPDATED_DESC)
        assertEquals(listOf(4L), trashed.map { it.note.id })

        val byFolder = NoteRepository.filterAndSort(all, NoteFilter.ALL, 1L, null, "", SortOrder.TITLE_ASC)
        assertEquals(listOf(1L), byFolder.map { it.note.id })

        val byTag = NoteRepository.filterAndSort(all, NoteFilter.ALL, null, 10L, "", SortOrder.TITLE_ASC)
        assertEquals(listOf(2L), byTag.map { it.note.id })
    }

    @Test
    fun backupJson_roundTripsProperly() {
        val json = Json { prettyPrint = true; ignoreUnknownKeys = true; encodeDefaults = true }
        val backup = FolioBackup(
            version = 1,
            exportedAt = 1700000000000L,
            folders = listOf(BackupFolder("Personal", "sage", 100L)),
            tags = listOf(BackupTag("ideas")),
            notes = listOf(
                BackupNote(
                    title = "Test Note",
                    content = "**Hello**",
                    isChecklistMode = true,
                    colorKey = "sand",
                    isPinned = true,
                    folderName = "Personal",
                    tagNames = listOf("ideas"),
                    checklistItems = listOf(BackupChecklistItem("Step 1", true, 0)),
                    createdAt = 1000L,
                    updatedAt = 2000L
                )
            )
        )
        val encoded = json.encodeToString(backup)
        val decoded = json.decodeFromString<FolioBackup>(encoded)

        assertEquals(backup.notes.size, decoded.notes.size)
        assertEquals("Test Note", decoded.notes.first().title)
        assertEquals(true, decoded.notes.first().checklistItems.first().isChecked)
        assertEquals("Personal", decoded.notes.first().folderName)
    }

    @Test
    fun dateTimeUtils_computesRecurringReminders() {
        val base = Calendar.getInstance().apply {
            set(2026, Calendar.DECEMBER, 1, 9, 0, 0)
            set(Calendar.MILLISECOND, 0)
        }.timeInMillis

        assertNull(DateTimeUtils.computeNextOccurrence(base, "NONE"))

        val daily = DateTimeUtils.computeNextOccurrence(base, "DAILY")
        assertNotNull(daily)
        val dailyCal = Calendar.getInstance().apply { timeInMillis = daily!! }
        assertEquals(2, dailyCal.get(Calendar.DAY_OF_MONTH))

        val weekly = DateTimeUtils.computeNextOccurrence(base, "WEEKLY")
        val weeklyCal = Calendar.getInstance().apply { timeInMillis = weekly!! }
        assertEquals(8, weeklyCal.get(Calendar.DAY_OF_MONTH))

        val monthly = DateTimeUtils.computeNextOccurrence(base, "MONTHLY")
        val monthlyCal = Calendar.getInstance().apply { timeInMillis = monthly!! }
        assertEquals(Calendar.JANUARY, monthlyCal.get(Calendar.MONTH))
        assertEquals(2027, monthlyCal.get(Calendar.YEAR))
    }
}
