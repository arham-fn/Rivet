package com.future.life.ui.notes

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.future.life.data.db.EventEntity
import com.future.life.data.db.GoalEntity
import com.future.life.data.db.HabitEntity
import com.future.life.data.db.NoteEntity
import com.future.life.data.db.TaskEntity
import com.future.life.domain.DateUtils
import com.future.life.domain.LinkType
import com.future.life.domain.Presets
import com.future.life.domain.toLocalDate
import com.future.life.ui.FutureViewModel
import com.future.life.ui.Routes
import com.future.life.ui.components.CategoryChip
import com.future.life.ui.components.ChipRow
import com.future.life.ui.components.EmptyState
import com.future.life.ui.components.FutureCard
import com.future.life.ui.components.FutureIconButton
import com.future.life.ui.components.FutureTextField
import com.future.life.ui.components.FutureTopBar
import com.future.life.ui.components.PillChip
import androidx.compose.ui.graphics.Color

fun noteLinkedLabel(
    note: NoteEntity,
    tasks: List<TaskEntity>,
    habits: List<HabitEntity>,
    events: List<EventEntity>,
    goals: List<GoalEntity>
): String? {
    val id = note.linkedId ?: return null
    return when (note.linkedType) {
        LinkType.TASK -> tasks.firstOrNull { it.id == id }?.let { "Task · ${it.title}" }
        LinkType.HABIT -> habits.firstOrNull { it.id == id }?.let { "Habit · ${it.name}" }
        LinkType.EVENT -> events.firstOrNull { it.id == id }?.let { "Event · ${it.title}" }
        LinkType.GOAL -> goals.firstOrNull { it.id == id }?.let { "Goal · ${it.title}" }
        null -> null
    }
}

@Composable
fun NotesScreen(vm: FutureViewModel, onBack: () -> Unit) {
    val notes by vm.notes.collectAsStateWithLifecycle()
    val tasks by vm.tasks.collectAsStateWithLifecycle()
    val habits by vm.habits.collectAsStateWithLifecycle()
    val events by vm.events.collectAsStateWithLifecycle()
    val goals by vm.goals.collectAsStateWithLifecycle()

    var query by remember { mutableStateOf("") }
    var categoryFilter by remember { mutableStateOf<String?>(null) }

    val filtered = notes.filter { note ->
        val matchesQuery = query.isBlank() ||
            note.title.contains(query.trim(), ignoreCase = true) ||
            note.content.contains(query.trim(), ignoreCase = true)
        val matchesCategory = categoryFilter == null || note.category == categoryFilter
        matchesQuery && matchesCategory
    }.sortedWith(compareByDescending<NoteEntity> { it.pinned }.thenByDescending { it.updatedAt })

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 96.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "top") {
            FutureTopBar(
                title = "Notes",
                subtitle = when {
                    notes.isEmpty() -> "A quiet place for thoughts"
                    notes.size == 1 -> "1 note"
                    else -> "${notes.size} notes"
                },
                onBack = onBack,
                actions = {
                    FutureIconButton(Icons.Rounded.Add, "New note", onClick = { vm.openRoute(Routes.noteEdit(0L)) })
                }
            )
        }

        if (notes.isNotEmpty()) {
            item(key = "search") {
                Column {
                    FutureTextField(value = query, onValueChange = { query = it }, label = "Search notes", placeholder = "Title or content")
                    Spacer(Modifier.height(8.dp))
                    ChipRow {
                        PillChip(text = "All", selected = categoryFilter == null, onClick = { categoryFilter = null })
                        Presets.noteCategories.forEach { cat ->
                            PillChip(text = cat, selected = categoryFilter == cat, onClick = { categoryFilter = if (categoryFilter == cat) null else cat })
                        }
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            item(key = "empty") {
                if (notes.isEmpty()) {
                    EmptyState(
                        icon = Icons.Rounded.EditNote,
                        title = "No notes yet",
                        message = "Capture an idea, a reflection, or a reminder. Link a note to a task, habit, event, or goal to keep context close.",
                        actionLabel = "Write a note",
                        onAction = { vm.openRoute(Routes.noteEdit(0L)) }
                    )
                } else {
                    EmptyState(
                        icon = Icons.Rounded.EditNote,
                        title = "No matching notes",
                        message = "Try a different search or clear the category filter."
                    )
                }
            }
        } else {
            items(filtered.size, key = { "note_${filtered[it].id}" }) { index ->
                val note = filtered[index]
                val linked = noteLinkedLabel(note, tasks, habits, events, goals)
                FutureCard(onClick = { vm.openRoute(Routes.noteEdit(note.id)) }) {
                    Row(verticalAlignment = Alignment.Top) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                note.title.ifBlank { "Untitled note" },
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            if (note.content.isNotBlank()) {
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    note.content,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 3,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                        FutureIconButton(
                            icon = Icons.Rounded.PushPin,
                            contentDescription = if (note.pinned) "Unpin note" else "Pin note",
                            onClick = { vm.toggleNotePin(note) },
                            tint = if (note.pinned) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        CategoryChip(text = note.category, color = Color(Presets.colorForCategory(note.category)))
                        Spacer(Modifier.width(8.dp))
                        Text(
                            DateUtils.formatMediumDate(note.updatedAt.toLocalDate()),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (note.pinned) {
                            Spacer(Modifier.width(8.dp))
                            Text("Pinned", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                    if (linked != null) {
                        Spacer(Modifier.height(8.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(
                                Icons.Rounded.PushPin,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(12.dp)
                            )
                            Spacer(Modifier.width(4.dp))
                            Text(linked, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}
