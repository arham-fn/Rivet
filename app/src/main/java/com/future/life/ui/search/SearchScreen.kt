package com.future.life.ui.search

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.future.life.ui.FutureViewModel
import com.future.life.ui.Routes
import com.future.life.ui.components.EmptyState
import com.future.life.ui.components.FutureCard
import com.future.life.ui.components.FutureCheckbox
import com.future.life.ui.components.FutureTextField
import com.future.life.ui.components.FutureTopBar
import com.future.life.ui.components.IconBadge
import com.future.life.ui.components.SectionHeader
import com.future.life.ui.theme.FutureSpacing

@Composable
fun SearchScreen(
    vm: FutureViewModel,
    onNavigate: (String) -> Unit,
    onBack: () -> Unit
) {
    var query by rememberSaveable { mutableStateOf("") }
    val focusRequester = remember { FocusRequester() }
    val tasks by vm.tasks.collectAsStateWithLifecycle()
    val habits by vm.habits.collectAsStateWithLifecycle()
    val notes by vm.notes.collectAsStateWithLifecycle()

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }

    val q = query.trim().lowercase()
    val matchedTasks = remember(tasks, q) {
        if (q.isEmpty()) emptyList()
        else tasks.filter { !it.archived && (it.title.lowercase().contains(q) || it.category.lowercase().contains(q)) }.take(12)
    }
    val matchedHabits = remember(habits, q) {
        if (q.isEmpty()) emptyList()
        else habits.filter { !it.archived && (it.name.lowercase().contains(q) || it.category.lowercase().contains(q)) }.take(8)
    }
    val matchedNotes = remember(notes, q) {
        if (q.isEmpty()) emptyList()
        else notes.filter { it.title.lowercase().contains(q) || it.content.lowercase().contains(q) }.take(8)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = FutureSpacing.gutter, end = FutureSpacing.gutter, top = 6.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(FutureSpacing.md)
    ) {
        item(key = "top") {
            FutureTopBar(title = "Search", subtitle = "Tasks, habits & notes", onBack = onBack)
        }
        item(key = "input") {
            FutureTextField(
                value = query,
                onValueChange = { query = it },
                label = "Search everything",
                placeholder = "Type a keyword...",
                leadingIcon = Icons.Rounded.Search,
                modifier = Modifier.focusRequester(focusRequester),
                trailingIcon = if (query.isNotEmpty()) {
                    {
                        IconButton(onClick = { query = "" }) {
                            Icon(Icons.Rounded.Close, contentDescription = "Clear search")
                        }
                    }
                } else null
            )
        }

        if (q.isEmpty()) {
            item(key = "hint") {
                EmptyState(
                    icon = Icons.Rounded.Search,
                    title = "Find anything offline",
                    message = "Search across open tasks, habits, and notes in one place."
                )
            }
        } else if (matchedTasks.isEmpty() && matchedHabits.isEmpty() && matchedNotes.isEmpty()) {
            item(key = "empty") {
                EmptyState(
                    icon = Icons.Rounded.Search,
                    title = "No matches",
                    message = "Nothing matched \"$query\"."
                )
            }
        } else {
            if (matchedTasks.isNotEmpty()) {
                item(key = "hdr_tasks") { SectionHeader(title = "Tasks", subtitle = "${matchedTasks.size} found") }
                items(matchedTasks, key = { "t_${it.id}" }) { task ->
                    FutureCard(
                        onClick = { onNavigate(Routes.task(task.id)) },
                        modifier = Modifier.animateItem()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            FutureCheckbox(
                                checked = task.completed,
                                onCheckedChange = { vm.toggleTask(task) },
                                shapeCircle = false
                            )
                            Spacer(Modifier.width(4.dp))
                            Column(Modifier.weight(1f)) {
                                Text(task.title, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(task.category, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            IconBadge(icon = Icons.Rounded.Checklist, size = 32.dp)
                        }
                    }
                }
            }
            if (matchedHabits.isNotEmpty()) {
                item(key = "hdr_habits") { SectionHeader(title = "Habits", subtitle = "${matchedHabits.size} found") }
                items(matchedHabits, key = { "h_${it.id}" }) { habit ->
                    FutureCard(
                        onClick = { onNavigate(Routes.habit(habit.id)) },
                        modifier = Modifier.animateItem()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconBadge(icon = Icons.Rounded.TrackChanges, size = 36.dp)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(habit.name, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(habit.category, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
            if (matchedNotes.isNotEmpty()) {
                item(key = "hdr_notes") { SectionHeader(title = "Notes", subtitle = "${matchedNotes.size} found") }
                items(matchedNotes, key = { "n_${it.id}" }) { note ->
                    FutureCard(
                        onClick = { onNavigate(Routes.noteEdit(note.id)) },
                        modifier = Modifier.animateItem()
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconBadge(icon = Icons.Rounded.EditNote, size = 36.dp)
                            Spacer(Modifier.width(10.dp))
                            Column(Modifier.weight(1f)) {
                                Text(note.title.ifBlank { "Untitled note" }, style = MaterialTheme.typography.titleSmall, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text(note.content, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            }
                        }
                    }
                }
            }
        }
    }
}
