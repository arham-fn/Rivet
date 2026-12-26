package com.future.life.ui.planner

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.future.life.data.db.ActivityEntity
import com.future.life.domain.DateUtils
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
import com.future.life.ui.components.pickDate
import com.future.life.ui.components.showTimePicker
import java.time.LocalDate
import java.time.LocalTime

@Composable
fun ActivityEditorScreen(vm: FutureViewModel, activityId: Long, dateEpoch: Long, onBack: () -> Unit) {
    val activities by vm.activities.collectAsStateWithLifecycle()
    val tasks by vm.tasks.collectAsStateWithLifecycle()
    val habits by vm.habits.collectAsStateWithLifecycle()
    val existing = activities.firstOrNull { it.id == activityId }
    val isNew = activityId == 0L
    val context = LocalContext.current
    val today = remember { LocalDate.now() }
    val seedDate = remember(dateEpoch, today) { if (dateEpoch >= 0L) LocalDate.ofEpochDay(dateEpoch) else today }
    val defaultStart = remember {
        val now = LocalTime.now()
        val rounded = ((now.hour * 60 + now.minute + 29) / 30) * 30
        rounded.coerceIn(0, 22 * 60 + 30)
    }

    var title by remember(activityId) { mutableStateOf("") }
    var description by remember(activityId) { mutableStateOf("") }
    var date by remember(activityId) { mutableStateOf(seedDate) }
    var startMinute by remember(activityId) { mutableIntStateOf(defaultStart) }
    var endMinute by remember(activityId) { mutableIntStateOf((defaultStart + 60).coerceAtMost(1440)) }
    var category by remember(activityId) { mutableStateOf("Personal") }
    var linkedTaskId by remember(activityId) { mutableStateOf<Long?>(null) }
    var linkedHabitId by remember(activityId) { mutableStateOf<Long?>(null) }
    var reminderMinutes by remember(activityId) { mutableStateOf<Int?>(null) }
    var initialized by remember(activityId) { mutableStateOf(isNew) }
    var showDelete by remember { mutableStateOf(false) }

    LaunchedEffect(existing?.id, activityId) {
        if (!initialized && existing != null) {
            title = existing.title
            description = existing.description
            date = LocalDate.ofEpochDay(existing.date)
            startMinute = existing.startMinute
            endMinute = existing.endMinute
            category = existing.category
            linkedTaskId = existing.linkedTaskId
            linkedHabitId = existing.linkedHabitId
            reminderMinutes = existing.reminderMinutesBefore
            initialized = true
        }
    }

    if (!initialized) {
        Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
            FutureTopBar(title = "Edit block", onBack = onBack)
        }
        return
    }

    if (showDelete && existing != null) {
        ConfirmDialog(
            title = "Delete \"${existing.title}\"?",
            message = "This time block will be removed from your Planner.",
            onConfirm = {
                vm.deleteActivity(existing.id)
                onBack()
            },
            onDismiss = { showDelete = false }
        )
    }

    val valid = title.isNotBlank() && endMinute > startMinute
    val sameDayOthers = activities.filter { it.date == date.toEpochDay() && it.id != existing?.id }
    val overlaps = sameDayOthers.filter { it.startMinute < endMinute && startMinute < it.endMinute }.sortedBy { it.startMinute }
    val activeTasks = tasks.filter { !it.completed && !it.archived }
    val activeHabits = habits.filter { !it.archived }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "top") {
            FutureTopBar(
                title = if (isNew) "New time block" else "Edit time block",
                subtitle = if (existing?.sourceRoutineId != null) "From a routine · editing today's copy" else "Reserve a slice of your day",
                onBack = onBack
            )
        }

        item(key = "basics") {
            FutureCard {
                FutureTextField(value = title, onValueChange = { title = it }, label = "Block title", placeholder = "e.g. Lecture notes review")
                Spacer(Modifier.height(10.dp))
                FutureTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = "Notes (optional)",
                    placeholder = "What will you do in this block?",
                    singleLine = false,
                    minLines = 2
                )
                Spacer(Modifier.height(12.dp))
                Text("CATEGORY", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                ChipRow {
                    Presets.activityCategories.forEach { option ->
                        PillChip(text = option, selected = category == option, onClick = { category = option }, dotColor = Color(Presets.colorForCategory(option)))
                    }
                }
            }
        }

        item(key = "when") {
            FutureCard {
                Text("WHEN", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                Surface(
                    onClick = { pickDate(context, date) { date = it } },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                ) {
                    Row(Modifier.padding(horizontal = 14.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(7.dp))
                        Text("${DateUtils.relativeDayLabel(date, today)} · ${DateUtils.formatMediumDate(date)}", style = MaterialTheme.typography.labelLarge)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        onClick = {
                            showTimePicker(context, startMinute) { picked ->
                                startMinute = picked
                                if (endMinute <= picked) endMinute = (picked + 60).coerceAtMost(1440)
                            }
                        },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(Modifier.padding(horizontal = 12.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(6.dp))
                            Column {
                                Text("STARTS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(DateUtils.formatMinuteOfDay(startMinute), style = MaterialTheme.typography.titleSmall)
                            }
                        }
                    }
                    Surface(
                        onClick = { showTimePicker(context, if (endMinute >= 1440) 0 else endMinute) { picked -> endMinute = if (picked == 0) 1440 else picked } },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                        contentColor = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    ) {
                        Row(Modifier.padding(horizontal = 12.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(6.dp))
                            Column {
                                Text("ENDS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text(DateUtils.formatMinuteOfDay(endMinute), style = MaterialTheme.typography.titleSmall)
                            }
                        }
                    }
                }
                if (endMinute <= startMinute) {
                    Spacer(Modifier.height(8.dp))
                    Text("The end time must be after the start time. Pick 12:00 AM to end at midnight.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                if (overlaps.isNotEmpty() && endMinute > startMinute) {
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.7f),
                        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            "Overlaps with " + overlaps.take(2).joinToString(", ") { "\"${it.title}\" (${DateUtils.formatMinuteRange(it.startMinute, it.endMinute)})" } + (if (overlaps.size > 2) " and ${overlaps.size - 2} more" else "") + ". You can still save — overlapping blocks are allowed.",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.padding(10.dp)
                        )
                    }
                }
            }
        }

        item(key = "reminder") {
            FutureCard {
                Text("REMINDER", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                ChipRow {
                    listOf<Pair<Int?, String>>(
                        null to "None",
                        0 to "At start",
                        5 to "5 min before",
                        10 to "10 min before",
                        15 to "15 min before",
                        30 to "30 min before",
                        60 to "1 hour before"
                    ).forEach { (minutes, label) ->
                        PillChip(text = label, selected = reminderMinutes == minutes, onClick = { reminderMinutes = minutes })
                    }
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    "Reminders fire for blocks scheduled from today through the next 14 days.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item(key = "links") {
            FutureCard {
                Text("LINK A TASK (OPTIONAL)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                if (activeTasks.isEmpty()) {
                    Text("No open tasks to link yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    ChipRow {
                        PillChip(text = "None", selected = linkedTaskId == null, onClick = { linkedTaskId = null })
                        activeTasks.forEach { task ->
                            PillChip(text = task.title, selected = linkedTaskId == task.id, onClick = { linkedTaskId = task.id })
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                Text("LINK A HABIT (OPTIONAL)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                if (activeHabits.isEmpty()) {
                    Text("No active habits to link yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    ChipRow {
                        PillChip(text = "None", selected = linkedHabitId == null, onClick = { linkedHabitId = null })
                        activeHabits.forEach { habit ->
                            PillChip(text = habit.name, selected = linkedHabitId == habit.id, onClick = { linkedHabitId = habit.id }, dotColor = Color(habit.colorArgb))
                        }
                    }
                }
                Spacer(Modifier.height(6.dp))
                Text(
                    "Links are for reference and never change the linked item's schedule.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item(key = "actions") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PrimaryButton(
                    text = if (isNew) "Add to planner" else "Save changes",
                    enabled = valid,
                    onClick = {
                        val base = existing ?: ActivityEntity(title = "", date = date.toEpochDay(), startMinute = startMinute, endMinute = endMinute)
                        val entity = base.copy(
                            title = title.trim(),
                            description = description.trim(),
                            date = date.toEpochDay(),
                            startMinute = startMinute,
                            endMinute = endMinute,
                            category = category,
                            linkedTaskId = linkedTaskId,
                            linkedHabitId = linkedHabitId,
                            reminderMinutesBefore = reminderMinutes
                        )
                        vm.saveActivity(entity, successMessage = if (isNew) "Block added to planner" else "Block updated")
                        onBack()
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                if (!valid) {
                    Text(
                        if (title.isBlank()) "Give this block a title to continue." else "Fix the end time before saving.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                if (existing != null) {
                    if (existing.sourceRoutineId != null) {
                        SecondaryButton(
                            text = "Remove this routine's blocks from the day",
                            contentColor = MaterialTheme.colorScheme.error,
                            onClick = {
                                vm.removeRoutineFromDate(existing.sourceRoutineId, LocalDate.ofEpochDay(existing.date))
                                onBack()
                            },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                    SecondaryButton(
                        text = "Delete block",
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
