package com.future.life.ui.planner

import androidx.compose.foundation.background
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.future.life.data.db.SubtaskEntity
import com.future.life.data.db.TaskEntity
import com.future.life.domain.DateUtils
import com.future.life.domain.toLocalDate
import com.future.life.domain.FocusMode
import com.future.life.domain.LinkType
import com.future.life.domain.Priority
import com.future.life.domain.RecurrenceType
import com.future.life.domain.TaskMath
import com.future.life.ui.FutureViewModel
import com.future.life.ui.Routes
import com.future.life.ui.components.CategoryChip
import com.future.life.ui.components.ConfirmDialog
import com.future.life.ui.components.EmptyState
import com.future.life.ui.components.FutureCard
import com.future.life.ui.components.FutureCheckbox
import com.future.life.ui.components.FutureIconButton
import com.future.life.ui.components.FutureTextField
import com.future.life.ui.components.FutureTopBar
import com.future.life.ui.components.LabelValueRow
import com.future.life.ui.components.PrimaryButton
import com.future.life.ui.components.SecondaryButton
import com.future.life.ui.components.futureSharedElement
import com.future.life.ui.components.SectionHeader
import java.time.LocalDate
import java.time.ZoneId

@Composable
fun TaskDetailScreen(vm: FutureViewModel, taskId: Long, onNavigate: (String) -> Unit, onBack: () -> Unit) {
    val tasks by vm.tasks.collectAsStateWithLifecycle()
    val allSubtasks by vm.subtasks.collectAsStateWithLifecycle()
    val notes by vm.notes.collectAsStateWithLifecycle()
    val goals by vm.goals.collectAsStateWithLifecycle()
    val task = tasks.firstOrNull { it.id == taskId }

    if (task == null) {
        Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
            FutureTopBar(title = "Task", onBack = onBack)
            EmptyState(
                icon = Icons.Rounded.Archive,
                title = "Task not found",
                message = "This task may have been deleted."
            )
        }
        return
    }

    val subtasks = allSubtasks.filter { it.taskId == taskId }
    val linkedNotes = notes.filter { it.linkedType == LinkType.TASK && it.linkedId == taskId }
    val goal = goals.firstOrNull { it.id == task.goalId }
    val today = remember { LocalDate.now() }
    var newSubtask by remember(taskId) { mutableStateOf("") }
    var newNote by remember(taskId) { mutableStateOf("") }
    var showDelete by remember { mutableStateOf(false) }

    if (showDelete) {
        ConfirmDialog(
            title = "Delete \"${task.title}\"?",
            message = "This permanently removes the task, its steps, and its reminder from this device. This cannot be undone.",
            onConfirm = {
                vm.deleteTask(taskId)
                onBack()
            },
            onDismiss = { showDelete = false }
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "top") {
            FutureTopBar(
                title = "Task",
                subtitle = when {
                    task.archived -> "Archived"
                    task.completed -> "Completed"
                    else -> task.category
                },
                onBack = onBack,
                actions = {
                    FutureIconButton(
                        icon = if (task.archived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                        contentDescription = if (task.archived) "Restore task" else "Archive task",
                        onClick = { vm.setTaskArchived(task, !task.archived) }
                    )
                    FutureIconButton(Icons.Rounded.Edit, "Edit task", onClick = { onNavigate(Routes.taskEdit(task.id)) })
                }
            )
        }

        item(key = "main") {
            FutureCard(modifier = Modifier.futureSharedElement("task_$taskId")) {
                Row(verticalAlignment = Alignment.Top) {
                    FutureCheckbox(
                        checked = task.completed,
                        onCheckedChange = { vm.toggleTask(task) },
                        shapeCircle = false,
                        color = priorityColor(task.priority),
                        size = 27.dp
                    )
                    Spacer(Modifier.width(8.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            task.title,
                            style = MaterialTheme.typography.headlineSmall,
                            color = if (task.completed) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                            textDecoration = if (task.completed) TextDecoration.LineThrough else null
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            CategoryChip(task.category, Color(com.future.life.domain.Presets.colorForCategory(task.category)))
                            if (task.priority != Priority.NONE) CategoryChip("${task.priority.label} priority", priorityColor(task.priority))
                        }
                    }
                }
                if (task.description.isNotBlank()) {
                    Spacer(Modifier.height(12.dp))
                    Text(task.description, style = MaterialTheme.typography.bodyLarge, color = MaterialTheme.colorScheme.onSurface)
                }
                if (task.recurrence != RecurrenceType.NONE && task.completed && task.seriesKey != null) {
                    Spacer(Modifier.height(10.dp))
                    Text(
                        "Next occurrence was scheduled automatically when you completed this one.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
                Spacer(Modifier.height(14.dp))
                Box(Modifier.fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)))
                Spacer(Modifier.height(10.dp))
                val zone = ZoneId.systemDefault()
                LabelValueRow(
                    label = "Due",
                    value = task.dueAt?.let { due ->
                        buildString {
                            append(DateUtils.dueLabel(due, task.dueHasTime, today))
                            if (TaskMath.isOverdue(task)) append(" · Overdue")
                        }
                    } ?: "No due date",
                    valueColor = if (TaskMath.isOverdue(task)) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                )
                LabelValueRow(
                    label = "Scheduled block",
                    value = task.scheduledStart?.let { start ->
                        val end = task.scheduledEnd
                        val date = start.toLocalDate(zone)
                        "${DateUtils.relativeDayLabel(date, today)} · ${DateUtils.formatTime(start, zone)}" + (end?.let { " – ${DateUtils.formatTime(it, zone)}" } ?: "")
                    } ?: "Not time-blocked"
                )
                LabelValueRow(label = "Repeats", value = task.recurrence.label)
                LabelValueRow(label = "Reminder", value = reminderLabel(task))
                if (goal != null) {
                    LabelValueRow(label = "Linked goal", value = goal.title)
                }
            }
        }

        if (task.tags.isNotBlank()) {
            item(key = "tags") {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    TaskMath.parseTags(task.tags).forEach { tag ->
                        CategoryChip("#$tag", priorityColor(task.priority))
                    }
                }
            }
        }

        if (!task.archived && !task.completed) {
            item(key = "focus") {
                PrimaryButton(
                    text = "Focus on this task",
                    icon = Icons.Rounded.Timer,
                    onClick = {
                        vm.startTimer(FocusMode.FOCUS, task.id, task.title)
                        onNavigate(Routes.FOCUS)
                    },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
        if (task.completed && !task.archived) {
            item(key = "completed_banner") {
                Surface(shape = MaterialTheme.shapes.medium, color = MaterialTheme.colorScheme.primaryContainer, contentColor = MaterialTheme.colorScheme.onPrimaryContainer, modifier = Modifier.fillMaxWidth()) {
                    Text(
                        "Nicely done. Tap the checkbox above if you need to reopen this task.",
                        style = MaterialTheme.typography.bodyMedium,
                        modifier = Modifier.padding(14.dp)
                    )
                }
            }
        }

        item(key = "subtasks") {
            Column {
                SectionHeader(
                    title = "Subtasks",
                    subtitle = if (subtasks.isEmpty()) null else "${subtasks.count { it.done }} of ${subtasks.size} complete"
                )
                Spacer(Modifier.height(8.dp))
                FutureCard {
                    if (subtasks.isEmpty()) {
                        Text("Break this task into small, easy steps.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(8.dp))
                    } else {
                        subtasks.forEach { sub ->
                            SubtaskRow(
                                subtask = sub,
                                onToggle = { vm.toggleSubtask(sub) },
                                onDelete = { vm.deleteSubtask(sub) }
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                    }
                    if (!task.archived) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            FutureTextField(
                                value = newSubtask,
                                onValueChange = { newSubtask = it },
                                label = "Add a step",
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            PrimaryButton(
                                text = "Add",
                                enabled = newSubtask.isNotBlank(),
                                icon = Icons.Rounded.Add,
                                onClick = {
                                    vm.addSubtask(taskId, newSubtask)
                                    newSubtask = ""
                                }
                            )
                        }
                    }
                }
            }
        }

        item(key = "notes") {
            Column {
                SectionHeader(title = "Notes", subtitle = if (linkedNotes.isEmpty()) null else "${linkedNotes.size} attached")
                Spacer(Modifier.height(8.dp))
                FutureCard {
                    if (linkedNotes.isEmpty()) {
                        Text("Keep context, links, or thoughts next to this task.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        linkedNotes.forEach { note ->
                            Surface(
                                onClick = { onNavigate(Routes.noteEdit(note.id)) },
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                            ) {
                                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Rounded.StickyNote2, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(8.dp))
                                    Text(note.content.ifBlank { note.title }, style = MaterialTheme.typography.bodyMedium, maxLines = 3, overflow = TextOverflow.Ellipsis)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    FutureTextField(
                        value = newNote,
                        onValueChange = { newNote = it },
                        label = "Add a note",
                        placeholder = "Anything to remember?"
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        PrimaryButton(
                            text = "Add note",
                            enabled = newNote.isNotBlank(),
                            icon = Icons.Rounded.Add,
                            onClick = {
                                vm.addLinkedNote(LinkType.TASK, taskId, newNote, task.category)
                                newNote = ""
                            }
                        )
                    }
                }
            }
        }

        item(key = "actions") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SecondaryButton(
                    text = if (task.archived) "Restore task" else "Archive task",
                    icon = if (task.archived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                    onClick = { vm.setTaskArchived(task, !task.archived) },
                    modifier = Modifier.fillMaxWidth()
                )
                SecondaryButton(
                    text = "Delete task",
                    icon = Icons.Rounded.Delete,
                    contentColor = MaterialTheme.colorScheme.error,
                    onClick = { showDelete = true },
                    modifier = Modifier.fillMaxWidth()
                )
                if (task.archived) {
                    TextButton(onClick = { onBack() }, modifier = Modifier.fillMaxWidth()) {
                        Text("Back to tasks")
                    }
                }
            }
        }
    }
}

@Composable
private fun SubtaskRow(subtask: SubtaskEntity, onToggle: () -> Unit, onDelete: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        FutureCheckbox(
            checked = subtask.done,
            onCheckedChange = { onToggle() },
            shapeCircle = false,
            size = 21.dp
        )
        Text(
            subtask.title,
            style = MaterialTheme.typography.bodyMedium,
            color = if (subtask.done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            textDecoration = if (subtask.done) TextDecoration.LineThrough else null,
            modifier = Modifier.weight(1f)
        )
        IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
            Icon(Icons.Rounded.Close, contentDescription = "Remove step", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(17.dp))
        }
    }
}

fun reminderLabel(task: TaskEntity): String {
    if (task.dueAt == null || !task.dueHasTime) return "None"
    val minutes = task.reminderMinutesBefore ?: return "None"
    return when {
        minutes <= 0 -> "At due time"
        minutes == 1440 -> "1 day before"
        minutes % 60 == 0 -> "${minutes / 60} hour${if (minutes / 60 == 1) "" else "s"} before"
        else -> "$minutes min before"
    }
}
