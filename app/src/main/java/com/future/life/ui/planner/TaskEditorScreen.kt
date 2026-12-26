package com.future.life.ui.planner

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.future.life.data.db.TaskEntity
import com.future.life.domain.DateUtils
import com.future.life.domain.atMinute
import com.future.life.domain.GoalStatus
import com.future.life.domain.Presets
import com.future.life.domain.Priority
import com.future.life.domain.RecurrenceType
import com.future.life.ui.FutureViewModel
import com.future.life.ui.components.ChipRow
import com.future.life.ui.components.FutureCard
import com.future.life.ui.components.FutureTextField
import com.future.life.ui.components.FutureTopBar
import com.future.life.ui.components.PillChip
import com.future.life.ui.components.PrimaryButton
import com.future.life.ui.components.pickDate
import com.future.life.ui.components.showTimePicker
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@Composable
fun TaskEditorScreen(vm: FutureViewModel, taskId: Long, dateEpoch: Long, onBack: () -> Unit) {
    val tasks by vm.tasks.collectAsStateWithLifecycle()
    val goals by vm.goals.collectAsStateWithLifecycle()
    val existing = tasks.firstOrNull { it.id == taskId }
    val isNew = taskId == 0L
    val context = LocalContext.current
    val today = remember { LocalDate.now() }
    val zone = remember { ZoneId.systemDefault() }
    val seedDate = remember(dateEpoch, today) {
        if (dateEpoch >= 0L) LocalDate.ofEpochDay(dateEpoch) else today
    }

    var title by remember(taskId) { mutableStateOf("") }
    var description by remember(taskId) { mutableStateOf("") }
    var category by remember(taskId) { mutableStateOf("Personal") }
    var priority by remember(taskId) { mutableStateOf(Priority.MEDIUM) }
    var tags by remember(taskId) { mutableStateOf("") }
    var hasDue by remember(taskId) { mutableStateOf(dateEpoch >= 0L) }
    var dueDate by remember(taskId) { mutableStateOf(seedDate) }
    var dueHasTime by remember(taskId) { mutableStateOf(false) }
    var dueMinute by remember(taskId) { mutableIntStateOf(9 * 60) }
    var reminderMinutes by remember(taskId) { mutableStateOf<Int?>(null) }
    var recurrence by remember(taskId) { mutableStateOf(RecurrenceType.NONE) }
    var scheduledEnabled by remember(taskId) { mutableStateOf(false) }
    var scheduledDate by remember(taskId) { mutableStateOf(seedDate) }
    var scheduledStartMinute by remember(taskId) { mutableIntStateOf(9 * 60) }
    var scheduledEndMinute by remember(taskId) { mutableIntStateOf(10 * 60) }
    var goalId by remember(taskId) { mutableStateOf<Long?>(null) }
    var initialized by remember(taskId) { mutableStateOf(isNew) }

    LaunchedEffect(existing?.id, taskId) {
        if (!initialized && existing != null) {
            title = existing.title
            description = existing.description
            category = existing.category
            priority = existing.priority
            tags = existing.tags
            hasDue = existing.dueAt != null
            if (existing.dueAt != null) {
                val zdt = Instant.ofEpochMilli(existing.dueAt).atZone(zone)
                dueDate = zdt.toLocalDate()
                dueHasTime = existing.dueHasTime
                dueMinute = zdt.hour * 60 + zdt.minute
            }
            reminderMinutes = existing.reminderMinutesBefore
            recurrence = existing.recurrence
            if (existing.scheduledStart != null) {
                val s = Instant.ofEpochMilli(existing.scheduledStart).atZone(zone)
                val e = existing.scheduledEnd?.let { Instant.ofEpochMilli(it).atZone(zone) }
                scheduledEnabled = true
                scheduledDate = s.toLocalDate()
                scheduledStartMinute = s.hour * 60 + s.minute
                scheduledEndMinute = e?.let { it.hour * 60 + it.minute }.takeIf { existing.scheduledEnd != null } ?: (s.hour * 60 + s.minute + 60).coerceAtMost(23 * 60 + 59)
            }
            goalId = existing.goalId
            initialized = true
        }
    }

    if (!initialized) {
        Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
            FutureTopBar(title = "Edit task", onBack = onBack)
        }
        return
    }

    val scheduleValid = !scheduledEnabled || scheduledEndMinute > scheduledStartMinute
    val canSave = title.isNotBlank() && scheduleValid
    val activeGoals = goals.filter { it.status != GoalStatus.ARCHIVED || it.id == goalId }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "top") {
            FutureTopBar(
                title = if (isNew) "New task" else "Edit task",
                subtitle = "Capture it, then let it rest",
                onBack = onBack
            )
        }

        item(key = "basics") {
            FutureCard {
                Text("WHAT NEEDS DOING?", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))
                FutureTextField(value = title, onValueChange = { title = it }, label = "Task title", placeholder = "e.g. Send the application email")
                Spacer(Modifier.height(10.dp))
                FutureTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = "Details (optional)",
                    placeholder = "Context, links, or first steps",
                    singleLine = false,
                    minLines = 2
                )
                Spacer(Modifier.height(12.dp))
                Text("CATEGORY", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                ChipRow {
                    Presets.taskCategories.forEach { option ->
                        PillChip(text = option, selected = category == option, onClick = { category = option })
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text("PRIORITY", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                ChipRow {
                    Priority.values().forEach { option ->
                        PillChip(text = option.label, selected = priority == option, onClick = { priority = option }, dotColor = priorityColor(option))
                    }
                }
                Spacer(Modifier.height(12.dp))
                FutureTextField(value = tags, onValueChange = { tags = it }, label = "Tags (optional)", placeholder = "comma, separated, tags")
            }
        }

        item(key = "due") {
            FutureCard {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Due date", style = MaterialTheme.typography.titleMedium)
                        Text("When should this be finished?", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = hasDue, onCheckedChange = {
                        hasDue = it
                        if (!it) {
                            dueHasTime = false
                            reminderMinutes = null
                        }
                    })
                }
                if (hasDue) {
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            onClick = { pickDate(context, dueDate) { dueDate = it } },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.primaryContainer,
                            contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                        ) {
                            Row(Modifier.padding(horizontal = 14.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(7.dp))
                                Text(DateUtils.relativeDayLabel(dueDate, today), style = MaterialTheme.typography.labelLarge)
                            }
                        }
                        PillChip(
                            text = if (dueHasTime) "Has a time" else "Any time that day",
                            selected = dueHasTime,
                            onClick = {
                                dueHasTime = !dueHasTime
                                if (!dueHasTime) reminderMinutes = null
                            }
                        )
                    }
                    if (dueHasTime) {
                        Spacer(Modifier.height(8.dp))
                        Surface(
                            onClick = { showTimePicker(context, dueMinute) { dueMinute = it } },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            contentColor = MaterialTheme.colorScheme.onSurface
                        ) {
                            Row(Modifier.padding(horizontal = 14.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(7.dp))
                                Text("Due at ${DateUtils.formatMinuteOfDay(dueMinute)}", style = MaterialTheme.typography.labelLarge)
                                Spacer(Modifier.width(10.dp))
                                Text("Change", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                        Text("REMIND ME", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(8.dp))
                        ChipRow {
                            listOf<Pair<Int?, String>>(
                                null to "None",
                                0 to "At time",
                                5 to "5 min",
                                10 to "10 min",
                                15 to "15 min",
                                30 to "30 min",
                                60 to "1 hour",
                                120 to "2 hours",
                                1440 to "1 day"
                            ).forEach { (minutes, label) ->
                                PillChip(
                                    text = label,
                                    selected = reminderMinutes == minutes,
                                    onClick = { reminderMinutes = minutes }
                                )
                            }
                        }
                    } else {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Reminders need a specific time. Switch to \"Has a time\" to add one.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item(key = "schedule") {
            FutureCard {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Time block", style = MaterialTheme.typography.titleMedium)
                        Text("Reserve a slot in your planner", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = scheduledEnabled, onCheckedChange = {
                        scheduledEnabled = it
                        if (it) {
                            if (scheduledDate == today && !hasDue) scheduledDate = seedDate.takeIf { dateEpoch >= 0 } ?: today
                        }
                    })
                }
                if (scheduledEnabled) {
                    Spacer(Modifier.height(12.dp))
                    Surface(
                        onClick = { pickDate(context, scheduledDate) { scheduledDate = it } },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ) {
                        Row(Modifier.padding(horizontal = 14.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(7.dp))
                            Text(DateUtils.relativeDayLabel(scheduledDate, today), style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            onClick = { showTimePicker(context, scheduledStartMinute) { picked -> scheduledStartMinute = picked; if (scheduledEndMinute <= picked) scheduledEndMinute = (picked + 60).coerceAtMost(1439) } },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                Text("STARTS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(DateUtils.formatMinuteOfDay(scheduledStartMinute), style = MaterialTheme.typography.titleSmall)
                            }
                        }
                        Surface(
                            onClick = { showTimePicker(context, scheduledEndMinute) { scheduledEndMinute = it } },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                Text("ENDS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(DateUtils.formatMinuteOfDay(scheduledEndMinute), style = MaterialTheme.typography.titleSmall)
                            }
                        }
                    }
                    if (!scheduleValid) {
                        Spacer(Modifier.height(8.dp))
                        Text("The end time must be after the start time.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                    Spacer(Modifier.height(6.dp))
                    Text("Scheduled tasks appear on your Planner timeline. Focus on this task from its details to begin.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        item(key = "repeat_goal") {
            FutureCard {
                Text("REPEAT", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                ChipRow {
                    RecurrenceType.values().forEach { option ->
                        PillChip(text = option.label, selected = recurrence == option, onClick = { recurrence = option })
                    }
                }
                if (recurrence != RecurrenceType.NONE) {
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "When you complete this task, RIVET automatically adds the next occurrence${if (hasDue) " based on its due date" else " for tomorrow"}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Spacer(Modifier.height(16.dp))
                Text("LINK TO A GOAL", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                if (activeGoals.isEmpty()) {
                    Text("No goals yet. Create one in Life to connect tasks to bigger intentions.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    ChipRow {
                        PillChip(text = "None", selected = goalId == null, onClick = { goalId = null })
                        activeGoals.forEach { goal ->
                            PillChip(text = goal.title, selected = goalId == goal.id, onClick = { goalId = goal.id })
                        }
                    }
                }
            }
        }

        item(key = "save") {
            Column {
                PrimaryButton(
                    text = if (isNew) "Create task" else "Save changes",
                    enabled = canSave,
                    onClick = {
                        val base = existing ?: TaskEntity(title = "")
                        val dueAt = if (hasDue) {
                            dueDate.atMinute(if (dueHasTime) dueMinute else 0, zone)
                        } else null
                        val scheduledStart = if (scheduledEnabled) scheduledDate.atMinute(scheduledStartMinute, zone) else null
                        val scheduledEnd = if (scheduledEnabled) scheduledDate.atMinute(scheduledEndMinute, zone) else null
                        val entity = base.copy(
                            title = title.trim(),
                            description = description.trim(),
                            category = category,
                            priority = priority,
                            tags = com.future.life.domain.TaskMath.tagString(com.future.life.domain.TaskMath.parseTags(tags)),
                            dueAt = dueAt,
                            dueHasTime = hasDue && dueHasTime,
                            reminderMinutesBefore = if (hasDue && dueHasTime) reminderMinutes else null,
                            recurrence = recurrence,
                            scheduledStart = scheduledStart,
                            scheduledEnd = scheduledEnd,
                            goalId = goalId,
                            updatedAt = System.currentTimeMillis()
                        )
                        vm.saveTask(entity, successMessage = if (isNew) "Task added" else "Task updated")
                        onBack()
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                if (!scheduleValid) {
                    Spacer(Modifier.height(6.dp))
                    Text("Fix the highlighted time block before saving.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}
