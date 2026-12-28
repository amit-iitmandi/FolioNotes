package com.folionotes.app.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Alarm
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.folionotes.app.data.local.NoteWithDetails
import com.folionotes.app.ui.theme.noteContainerColor
import com.folionotes.app.util.DateTimeUtils
import com.folionotes.app.util.MarkdownParser

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun NoteCard(
    item: NoteWithDetails,
    isGrid: Boolean,
    onClick: () -> Unit,
    onToggleChecklistItem: (Long, Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    val note = item.note
    val bgColor = noteContainerColor(note.colorKey)
    val isDefault = note.colorKey == "default"
    val borderStroke = BorderStroke(
        width = 1.dp,
        color = if (isDefault) {
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
        } else {
            MaterialTheme.colorScheme.onSurface.copy(alpha = 0.08f)
        }
    )

    val previewText = remember(note.content) {
        MarkdownParser.toPlainPreview(note.content)
    }
    val checklist = item.sortedChecklist
    val completedCount = checklist.count { it.isChecked }
    val now = remember { System.currentTimeMillis() }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = bgColor,
        border = borderStroke,
        tonalElevation = 0.dp
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            if (note.title.isNotBlank() || note.isPinned) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.Top
                ) {
                    Text(
                        text = note.title.ifBlank { "Untitled" },
                        style = MaterialTheme.typography.titleMedium,
                        color = if (note.title.isNotBlank()) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        },
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (note.isPinned && !note.isTrashed && !note.isArchived) {
                        Spacer(modifier = Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = "Pinned",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(16.dp)
                        )
                    }
                }
            }

            if (previewText.isNotBlank()) {
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = previewText,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurface.copy(alpha = 0.82f),
                    maxLines = if (isGrid) 6 else 3,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (checklist.isNotEmpty()) {
                Spacer(modifier = Modifier.height(8.dp))
                val maxPreviewItems = if (isGrid) 5 else 3
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    checklist.take(maxPreviewItems).forEach { entry ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .clickable { onToggleChecklistItem(entry.id, !entry.isChecked) }
                                .padding(vertical = 1.dp)
                        ) {
                            Icon(
                                imageVector = if (entry.isChecked) {
                                    Icons.Outlined.CheckBox
                                } else {
                                    Icons.Outlined.CheckBoxOutlineBlank
                                },
                                contentDescription = null,
                                tint = if (entry.isChecked) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                },
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = entry.text,
                                style = MaterialTheme.typography.bodySmall.copy(
                                    textDecoration = if (entry.isChecked) {
                                        TextDecoration.LineThrough
                                    } else {
                                        TextDecoration.None
                                    }
                                ),
                                color = if (entry.isChecked) {
                                    MaterialTheme.colorScheme.onSurfaceVariant
                                } else {
                                    MaterialTheme.colorScheme.onSurface.copy(alpha = 0.88f)
                                },
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                    if (checklist.size > maxPreviewItems) {
                        Text(
                            text = "+${checklist.size - maxPreviewItems} more items",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            val hasMeta = note.reminderAt != null || item.folder != null ||
                item.tags.isNotEmpty() || checklist.isNotEmpty()
            if (hasMeta) {
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    note.reminderAt?.let { reminderTime ->
                        val isOverdue = reminderTime < now
                        MetaPill(
                            text = DateTimeUtils.formatReminder(reminderTime),
                            isHighlighted = isOverdue,
                            icon = {
                                Icon(
                                    imageVector = Icons.Outlined.Alarm,
                                    contentDescription = null,
                                    tint = if (isOverdue) {
                                        MaterialTheme.colorScheme.error
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    },
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        )
                    }
                    item.folder?.let { folder ->
                        MetaPill(
                            text = folder.name,
                            icon = {
                                Icon(
                                    imageVector = Icons.Outlined.Folder,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(12.dp)
                                )
                            }
                        )
                    }
                    if (checklist.isNotEmpty()) {
                        MetaPill(text = "$completedCount/${checklist.size}")
                    }
                    item.tags.take(2).forEach { tag ->
                        MetaPill(text = "#${tag.name}")
                    }
                    if (item.tags.size > 2) {
                        MetaPill(text = "+${item.tags.size - 2}")
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = DateTimeUtils.formatRelative(note.updatedAt),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.8f),
                fontWeight = FontWeight.Normal
            )
        }
    }
}

@Composable
private fun MetaPill(
    text: String,
    isHighlighted: Boolean = false,
    icon: (@Composable () -> Unit)? = null
) {
    val bg = if (isHighlighted) {
        MaterialTheme.colorScheme.error.copy(alpha = 0.14f)
    } else {
        MaterialTheme.colorScheme.onSurface.copy(alpha = 0.07f)
    }
    val fg = if (isHighlighted) {
        MaterialTheme.colorScheme.error
    } else {
        MaterialTheme.colorScheme.onSurfaceVariant
    }

    Row(
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .padding(horizontal = 7.dp, vertical = 3.dp)
    ) {
        if (icon != null) {
            icon()
            Spacer(modifier = Modifier.width(4.dp))
        }
        Text(
            text = text,
            style = MaterialTheme.typography.labelSmall,
            color = fg,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}
