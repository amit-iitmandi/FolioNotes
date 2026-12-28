package com.folionotes.app.data.model

enum class NoteColor(
    val key: String,
    val label: String,
    val lightBgHex: Long,
    val darkBgHex: Long,
    val swatchHex: Long
) {
    DEFAULT("default", "Default", 0xFFFFFFFF, 0xFF1F2421, 0xFFD8DFDB),
    SAGE("sage", "Sage", 0xFFE6F0EA, 0xFF213028, 0xFF7FA994),
    SKY("sky", "Sky", 0xFFE4EEF6, 0xFF1E2B38, 0xFF6B9AC4),
    SAND("sand", "Sand", 0xFFF7EFE0, 0xFF332B1E, 0xFFD4AC6A),
    CORAL("coral", "Coral", 0xFFFAE8E3, 0xFF382420, 0xFFE07A5F),
    LAVENDER("lavender", "Lavender", 0xFFECE8F7, 0xFF292438, 0xFF9381C9),
    MINT("mint", "Mint", 0xFFE2F3F0, 0xFF1D302D, 0xFF5FA8A0),
    ROSE("rose", "Rose", 0xFFF8E7EE, 0xFF36222B, 0xFFC97B97);

    companion object {
        fun fromKey(key: String?): NoteColor =
            entries.firstOrNull { it.key == key } ?: DEFAULT
    }
}

enum class ReminderRepeat(val key: String, val label: String) {
    NONE("NONE", "Does not repeat"),
    DAILY("DAILY", "Daily"),
    WEEKLY("WEEKLY", "Weekly"),
    MONTHLY("MONTHLY", "Monthly");

    companion object {
        fun fromKey(key: String?): ReminderRepeat =
            entries.firstOrNull { it.key == key } ?: NONE
    }
}

enum class ThemeMode(val key: String, val label: String) {
    SYSTEM("SYSTEM", "Follow system"),
    LIGHT("LIGHT", "Light"),
    DARK("DARK", "Dark");

    companion object {
        fun fromKey(key: String?): ThemeMode =
            entries.firstOrNull { it.key == key } ?: SYSTEM
    }
}

enum class SortOrder(val key: String, val label: String) {
    UPDATED_DESC("UPDATED_DESC", "Last edited"),
    CREATED_DESC("CREATED_DESC", "Newest created"),
    TITLE_ASC("TITLE_ASC", "Title (A–Z)");

    companion object {
        fun fromKey(key: String?): SortOrder =
            entries.firstOrNull { it.key == key } ?: UPDATED_DESC
    }
}

enum class NoteFilter {
    ALL,
    CHECKLISTS,
    REMINDERS,
    ARCHIVE,
    TRASH
}
