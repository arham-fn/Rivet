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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.future.life.data.db.NoteEntity
import com.future.life.domain.LinkType
import com.future.life.domain.Presets
import com.future.life.ui.FutureViewModel
import com.future.life.ui.components.ChipRow
import com.future.life.ui.components.ConfirmDialog
import com.future.life.ui.components.FutureCard
import com.future.life.ui.components.FutureTextField
import com.future.life.ui.components.FutureTopBar
import com.future.life.ui.components.PillChip
import com.future.life.ui.components.PrimaryButton
import com.future.life.ui.components.SecondaryButton

@Composable
fun NoteEditorScreen(vm: FutureViewModel, noteId: Long, onBack: () -> Unit) {
    val notes by vm.notes.collectAsStateWithLifecycle()
    val tasks by vm.tasks.collectAsStateWithLifecycle()
    val habits by vm.habits.collectAsStateWithLifecycle()
    val events by vm.events.collectAsStateWithLifecycle()
    val goals by vm.goals.collectAsStateWithLifecycle()

    val existing = notes.firstOrNull { it.id == noteId }
    val isNew = noteId == 0L

    var title by remember(noteId) { mutableStateOf("") }
    var content by remember(noteId) { mutableStateOf("") }
    var category by remember(noteId) { mutableStateOf("General") }
    var pinned by remember(noteId) { mutableStateOf(false) }
    var linkType by remember(noteId) { mutableStateOf<LinkType?>(null) }
    var linkedId by remember(noteId) { mutableStateOf<Long?>(null) }
    var initialized by remember(noteId) { mutableStateOf(isNew) }
    var showDelete by remember { mutableStateOf(false) }

    LaunchedEffect(existing?.id, noteId) {
        if (!initialized && existing != null) {
            title = existing.title
            content = existing.content
            category = existing.category
            pinned = existing.pinned
            linkType = existing.linkedType
            linkedId = existing.linkedId
            initialized = true
        }
    }

    if (showDelete && existing != null) {
        ConfirmDialog(
            title = "Delete this note?",
            message = "This permanently removes the note. Linked tasks, habits, events, and goals stay untouched.",
            onConfirm = {
                vm.deleteNote(noteId)
                onBack()
            },
            onDismiss = { showDelete = false }
        )
    }

    if (!initialized) {
        Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
            FutureTopBar(title = "Edit note", onBack = onBack)
        }
        return
    }

    val valid = title.isNotBlank() || content.isNotBlank()
    val linkOptions: List<Pair<Long, String>> = when (linkType) {
        LinkType.TASK -> tasks.filter { !it.archived }.map { it.id to it.title }
        LinkType.HABIT -> habits.filter { !it.archived }.map { it.id to it.name }
        LinkType.EVENT -> events.map { it.id to it.title }
        LinkType.GOAL -> goals.filter { it.status != com.future.life.domain.GoalStatus.ARCHIVED }.map { it.id to it.title }
        null -> emptyList()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "top") {
            FutureTopBar(
                title = if (isNew) "New note" else "Edit note",
                subtitle = "Write freely, link it if it belongs to something",
                onBack = onBack
            )
        }

        item(key = "content") {
            FutureCard {
                FutureTextField(value = title, onValueChange = { title = it }, label = "Title", placeholder = "Give this thought a name")
                Spacer(Modifier.height(10.dp))
                FutureTextField(
                    value = content,
                    onValueChange = { content = it },
                    label = "Note",
                    placeholder = "Keep it simple. Notes are stored only on this device.",
                    singleLine = false,
                    minLines = 8
                )
                Spacer(Modifier.height(12.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Pin note", style = MaterialTheme.typography.titleSmall)
                        Text("Pinned notes stay at the top of your list", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = pinned, onCheckedChange = { pinned = it })
                }
            }
        }

        item(key = "category") {
            FutureCard {
                Text("CATEGORY", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                ChipRow {
                    Presets.noteCategories.forEach { option ->
                        PillChip(text = option, selected = category == option, onClick = { category = option })
                    }
                }
            }
        }

        item(key = "link") {
            FutureCard {
                Text("Link to something (optional)", style = MaterialTheme.typography.titleMedium)
                Text("Keep a note attached to a task, habit, event, or goal.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))
                ChipRow {
                    PillChip(text = "None", selected = linkType == null, onClick = {
                        linkType = null
                        linkedId = null
                    })
                    LinkType.entries.forEach { type ->
                        PillChip(text = type.label, selected = linkType == type, onClick = {
                            linkType = type
                            linkedId = null
                        })
                    }
                }
                if (linkType != null) {
                    Spacer(Modifier.height(10.dp))
                    if (linkOptions.isEmpty()) {
                        Text(
                            "You don't have any ${linkType!!.label.lowercase()} to link yet.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        ChipRow {
                            linkOptions.forEach { (id, label) ->
                                PillChip(text = label, selected = linkedId == id, onClick = { linkedId = id })
                            }
                        }
                    }
                }
            }
        }

        item(key = "save") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PrimaryButton(
                    text = if (isNew) "Save note" else "Save changes",
                    enabled = valid,
                    onClick = {
                        val base = existing ?: NoteEntity(title = "", content = "")
                        val effectiveType = if (linkType != null && linkedId != null) linkType else null
                        val effectiveId = if (linkType != null && linkedId != null) linkedId else null
                        vm.saveNote(
                            base.copy(
                                title = title.trim().ifBlank { "Untitled note" },
                                content = content.trim(),
                                category = category,
                                pinned = pinned,
                                linkedType = effectiveType,
                                linkedId = effectiveId,
                                updatedAt = System.currentTimeMillis()
                            ),
                            successMessage = if (isNew) "Note saved" else "Note updated"
                        )
                        onBack()
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                if (!valid) {
                    Spacer(Modifier.height(2.dp))
                    Text("Add a title or some content to save.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                if (existing != null) {
                    SecondaryButton(
                        text = "Delete note",
                        icon = Icons.Rounded.Delete,
                        contentColor = MaterialTheme.colorScheme.error,
                        onClick = { showDelete = true },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
