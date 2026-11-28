package com.example.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.ShikshaCatalog
import com.example.data.model.StudyNote
import com.example.ui.components.EmptyStateCard
import com.example.ui.theme.NoteAccentColorsDark
import com.example.ui.theme.NoteAccentColorsLight
import com.example.ui.theme.Purple600
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun SmartNotesScreen(
    notes: List<StudyNote>,
    isDarkTheme: Boolean,
    onSaveNote: suspend (noteId: String?, title: String, content: String, subject: String, pinned: Boolean, colorIndex: Long) -> Result<String>,
    onTogglePin: (StudyNote) -> Unit,
    onDeleteNote: (String) -> Unit
) {
    var searchQuery by remember { mutableStateOf("") }
    var selectedSubject by remember { mutableStateOf("All") }
    var editingNote by remember { mutableStateOf<StudyNote?>(null) }
    var showEditor by remember { mutableStateOf(false) }

    val subjectsFilter = remember { listOf("All") + ShikshaCatalog.subjects }
    val filteredNotes = remember(notes, searchQuery, selectedSubject) {
        notes.filter { note ->
            val matchesSubject = selectedSubject == "All" || note.subject.equals(selectedSubject, ignoreCase = true)
            val q = searchQuery.trim()
            val matchesQuery = q.isEmpty() ||
                note.title.contains(q, ignoreCase = true) ||
                note.content.contains(q, ignoreCase = true) ||
                note.subject.contains(q, ignoreCase = true)
            matchesSubject && matchesQuery
        }
    }

    val cardPalette = if (isDarkTheme) NoteAccentColorsDark else NoteAccentColorsLight

    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.TopCenter) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 860.dp)
                .padding(horizontal = 16.dp)
        ) {
            Spacer(modifier = Modifier.height(12.dp))
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Search notes by title, keyword or subject...") },
                leadingIcon = { Icon(Icons.Rounded.Search, contentDescription = "Search notes") },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("notes_search_input")
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                subjectsFilter.forEach { subj ->
                    FilterChip(
                        selected = selectedSubject == subj,
                        onClick = { selectedSubject = subj },
                        label = { Text(subj) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (filteredNotes.isEmpty()) {
                EmptyStateCard(
                    icon = Icons.Rounded.EditNote,
                    title = if (notes.isEmpty()) "No study notes yet" else "No matching notes",
                    message = "Tap + to create a subject note. Notes auto-save while you type!"
                )
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                    contentPadding = PaddingValues(bottom = 88.dp)
                ) {
                    items(filteredNotes, key = { it.id }) { note ->
                        val bg = cardPalette.getOrElse(note.colorIndex.toInt()) { cardPalette.first() }
                        val updatedStr = (note.updatedAt ?: note.createdAt)?.toDate()?.let {
                            SimpleDateFormat("MMM d, h:mm a", Locale.US).format(it)
                        } ?: "Just now"

                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(containerColor = bg),
                            elevation = CardDefaults.cardElevation(defaultElevation = 2.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    editingNote = note
                                    showEditor = true
                                }
                                .testTag("note_card_${note.id}")
                        ) {
                            Column(modifier = Modifier.padding(16.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(10.dp),
                                        color = MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                                    ) {
                                        Text(
                                            text = note.subject,
                                            style = MaterialTheme.typography.labelSmall,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                        )
                                    }
                                    Row {
                                        IconButton(
                                            onClick = { onTogglePin(note) },
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Icon(
                                                imageVector = if (note.pinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                                                contentDescription = if (note.pinned) "Unpin note" else "Pin note",
                                                tint = if (note.pinned) Purple600 else MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                        IconButton(
                                            onClick = { onDeleteNote(note.id) },
                                            modifier = Modifier.size(36.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Delete,
                                                contentDescription = "Delete note",
                                                tint = MaterialTheme.colorScheme.error
                                            )
                                        }
                                    }
                                }
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = note.title,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                if (note.content.isNotBlank()) {
                                    Spacer(modifier = Modifier.height(4.dp))
                                    Text(
                                        text = note.content,
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 4,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "Updated $updatedStr",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }
            }
        }

        FloatingActionButton(
            onClick = {
                editingNote = null
                showEditor = true
            },
            containerColor = Purple600,
            contentColor = androidx.compose.ui.graphics.Color.White,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(20.dp)
                .testTag("add_note_fab")
        ) {
            Icon(Icons.Rounded.Add, contentDescription = "Create Note")
        }
    }

    if (showEditor) {
        NoteEditorDialog(
            initialNote = editingNote,
            isDarkTheme = isDarkTheme,
            onSaveNote = onSaveNote,
            onDismiss = { showEditor = false }
        )
    }
}

@Composable
private fun NoteEditorDialog(
    initialNote: StudyNote?,
    isDarkTheme: Boolean,
    onSaveNote: suspend (noteId: String?, title: String, content: String, subject: String, pinned: Boolean, colorIndex: Long) -> Result<String>,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var activeNoteId by remember { mutableStateOf(initialNote?.id) }
    var title by remember { mutableStateOf(initialNote?.title ?: "") }
    var content by remember { mutableStateOf(initialNote?.content ?: "") }
    var subject by remember { mutableStateOf(initialNote?.subject ?: "Mathematics") }
    var pinned by remember { mutableStateOf(initialNote?.pinned ?: false) }
    var colorIndex by remember { mutableLongStateOf(initialNote?.colorIndex ?: 1L) }
    var saveStatus by remember { mutableStateOf(if (initialNote == null) "Draft" else "Saved") }

    // Automatic debounced save while typing
    LaunchedEffect(title, content, subject, pinned, colorIndex) {
        if (title.isBlank() && content.isBlank()) return@LaunchedEffect
        saveStatus = "Saving..."
        delay(900L)
        val safeTitle = title.ifBlank { "Quick Note" }
        onSaveNote(activeNoteId, safeTitle, content, subject, pinned, colorIndex)
            .onSuccess { newId ->
                activeNoteId = newId
                saveStatus = "Auto-saved"
            }
            .onFailure {
                saveStatus = "Save pending"
            }
    }

    val palette = if (isDarkTheme) NoteAccentColorsDark else NoteAccentColorsLight

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (activeNoteId == null) "New Note" else "Edit Note",
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = saveStatus,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.secondary
                )
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    ShikshaCatalog.subjects.forEach { subj ->
                        FilterChip(
                            selected = subject == subj,
                            onClick = { subject = subj },
                            label = { Text(subj) }
                        )
                    }
                }
                OutlinedTextField(
                    value = title,
                    onValueChange = { if (it.length <= 120) title = it },
                    label = { Text("Note Title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth().testTag("note_title_input")
                )
                OutlinedTextField(
                    value = content,
                    onValueChange = { if (it.length <= 10000) content = it },
                    label = { Text("Write formulas, key concepts, summaries...") },
                    minLines = 5,
                    maxLines = 8,
                    modifier = Modifier.fillMaxWidth().testTag("note_content_input")
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        palette.forEachIndexed { idx, color ->
                            val selected = colorIndex == idx.toLong()
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(color)
                                    .border(
                                        width = if (selected) 2.5.dp else 1.dp,
                                        color = if (selected) Purple600 else MaterialTheme.colorScheme.outline,
                                        shape = CircleShape
                                    )
                                    .clickable { colorIndex = idx.toLong() }
                            )
                        }
                    }
                    FilterChip(
                        selected = pinned,
                        onClick = { pinned = !pinned },
                        label = { Text(if (pinned) "Pinned" else "Pin") }
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    scope.launch {
                        val safeTitle = title.ifBlank { "Quick Note" }
                        onSaveNote(activeNoteId, safeTitle, content, subject, pinned, colorIndex)
                        onDismiss()
                    }
                },
                modifier = Modifier.testTag("note_save_btn")
            ) {
                Text("Done")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}
