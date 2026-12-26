package com.future.life.ui.planner

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.ViewTimeline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.future.life.data.db.ActivityEntity
import com.future.life.data.db.EventEntity
import com.future.life.data.db.RoutineEntity
import com.future.life.data.db.TaskEntity
import com.future.life.domain.DateUtils
import com.future.life.domain.Occurrence
import com.future.life.domain.Presets
import com.future.life.domain.RecurrenceEngine
import com.future.life.domain.RecurrenceType
import com.future.life.ui.FutureViewModel
import com.future.life.ui.Routes
import com.future.life.ui.components.CategoryChip
import com.future.life.ui.components.EmptyState
import com.future.life.ui.components.FutureCard
import com.future.life.ui.components.FutureCheckbox
import com.future.life.ui.components.FutureIconButton
import com.future.life.ui.components.FutureTopBar
import com.future.life.ui.components.IconBadge
import com.future.life.ui.components.PillChip
import com.future.life.ui.components.SectionHeader
import com.future.life.ui.components.WeekStrip
import com.future.life.ui.components.pickDate
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

private enum class PlanKind { ACTIVITY, TASK, EVENT }

private data class PlanEntry(
    val kind: PlanKind,
    val startMinute: Int,
    val endMinute: Int,
    val allDay: Boolean,
    val title: String,
    val subtitle: String,
    val category: String,
    val color: Color,
    val icon: ImageVector,
    val activity: ActivityEntity? = null,
    val task: TaskEntity? = null,
    val event: EventEntity? = null,
    val occurrence: Occurrence? = null,
    val completed: Boolean = false
)

@Composable
fun PlannerScreen(vm: FutureViewModel, onNavigate: (String) -> Unit) {
    val activities by vm.activities.collectAsStateWithLifecycle()
    val tasks by vm.tasks.collectAsStateWithLifecycle()
    val events by vm.events.collectAsStateWithLifecycle()
    val routines by vm.routines.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val today = remember { LocalDate.now() }
    var selectedEpoch by rememberSaveable { mutableLongStateOf(today.toEpochDay()) }
    val selectedDate = remember(selectedEpoch) { LocalDate.ofEpochDay(selectedEpoch) }
    val zone = remember { ZoneId.systemDefault() }

    val dayActivities = activities.filter { it.date == selectedDate.toEpochDay() }.sortedBy { it.startMinute }
    val scheduledTasks = tasks.filter { task ->
        !task.archived && task.scheduledStart != null && Instant.ofEpochMilli(task.scheduledStart).atZone(zone).toLocalDate() == selectedDate
    }.sortedBy { it.scheduledStart }
    val eventOccurrences = events.flatMap { event ->
        RecurrenceEngine.occurrencesForDate(
            startAt = event.startAt,
            endAt = event.endAt,
            recurrence = event.recurrence,
            recurrenceUntil = event.recurrenceUntil,
            allDay = event.allDay,
            date = selectedDate,
            zone = zone
        ).map { event to it }
    }.sortedBy { it.second.startAt }

    val entries = ArrayList<PlanEntry>()
    dayActivities.forEach { act ->
        entries.add(
            PlanEntry(
                kind = PlanKind.ACTIVITY,
                startMinute = act.startMinute,
                endMinute = act.endMinute,
                allDay = false,
                title = act.title,
                subtitle = act.category,
                category = act.category,
                color = Color(Presets.colorForCategory(act.category)),
                icon = Icons.Rounded.ViewTimeline,
                activity = act,
                completed = act.completed
            )
        )
    }
    scheduledTasks.forEach { task ->
        val start = task.scheduledStart ?: return@forEach
        val end = task.scheduledEnd ?: (start + 60 * 60 * 1000L)
        val startLocal = Instant.ofEpochMilli(start).atZone(zone)
        val endLocal = Instant.ofEpochMilli(end).atZone(zone)
        val startMin = startLocal.hour * 60 + startLocal.minute
        val endMin = if (DateUtils.isSameDay(start, end, zone)) (endLocal.hour * 60 + endLocal.minute).coerceAtLeast(startMin + 1) else 1440
        entries.add(
            PlanEntry(
                kind = PlanKind.TASK,
                startMinute = startMin,
                endMinute = endMin,
                allDay = false,
                title = task.title,
                subtitle = "Scheduled task · ${task.category}",
                category = task.category,
                color = priorityColor(task.priority),
                icon = Icons.Rounded.Checklist,
                task = task,
                completed = task.completed
            )
        )
    }
    eventOccurrences.forEach { (event, occ) ->
        val startLocal = Instant.ofEpochMilli(occ.startAt).atZone(zone)
        val endLocal = Instant.ofEpochMilli(occ.endAt).atZone(zone)
        val startMin = startLocal.hour * 60 + startLocal.minute
        val endMin = if (event.allDay) 1440 else if (DateUtils.isSameDay(occ.startAt, occ.endAt, zone)) {
            (endLocal.hour * 60 + endLocal.minute).coerceAtLeast(startMin + 1)
        } else 1440
        entries.add(
            PlanEntry(
                kind = PlanKind.EVENT,
                startMinute = if (event.allDay) 0 else startMin,
                endMinute = endMin,
                allDay = event.allDay,
                title = event.title,
                subtitle = if (event.allDay) "All day · ${event.category}" else "Event · ${event.category}",
                category = event.category,
                color = event.colorArgb?.let { Color(it) } ?: Color(Presets.colorForCategory(event.category)),
                icon = Icons.Rounded.Event,
                event = event,
                occurrence = occ
            )
        )
    }
    val sortedEntries = entries.sortedWith(compareBy<PlanEntry>({ if (it.allDay) 0 else 1 }, { it.startMinute }, { it.endMinute }))
    val conflictIds = remember(sortedEntries) {
        val ids = HashSet<PlanEntry>()
        sortedEntries.forEach { a ->
            if (a.allDay) return@forEach
            val overlaps = sortedEntries.any { b ->
                b !== a && !b.allDay && a.startMinute < b.endMinute && b.startMinute < a.endMinute
            }
            if (overlaps) ids.add(a)
        }
        ids
    }

    val weekdayBit = 1 shl (selectedDate.dayOfWeek.value - 1)
    val dueRoutines: List<RoutineEntity> = routines.filter { it.daysMask and weekdayBit != 0 }
    val routineBlocksToday = dayActivities.filter { it.sourceRoutineId != null }
    val summaryParts = ArrayList<String>()
    if (dayActivities.isNotEmpty()) summaryParts.add("${dayActivities.size} block${if (dayActivities.size == 1) "" else "s"}")
    if (scheduledTasks.isNotEmpty()) summaryParts.add("${scheduledTasks.size} task${if (scheduledTasks.size == 1) "" else "s"}")
    if (eventOccurrences.isNotEmpty()) summaryParts.add("${eventOccurrences.size} event${if (eventOccurrences.size == 1) "" else "s"}")

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "top") {
            FutureTopBar(
                title = "Planner",
                subtitle = if (summaryParts.isEmpty()) "Shape the hours of your day" else summaryParts.joinToString(" · "),
                actions = {
                    FutureIconButton(Icons.Rounded.Repeat, "Routines", onClick = { onNavigate(Routes.ROUTINES) })
                    FutureIconButton(Icons.Rounded.Add, "Add time block", onClick = { onNavigate(Routes.activityEdit(0L, selectedDate.toEpochDay())) })
                }
            )
        }

        item(key = "date_nav") {
            Column {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    IconButton(onClick = { selectedEpoch -= 1 }) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous day")
                    }
                    Surface(
                        onClick = { pickDate(context, selectedDate) { selectedEpoch = it.toEpochDay() } },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ) {
                        Row(Modifier.padding(horizontal = 16.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text(
                                "${DateUtils.relativeDayLabel(selectedDate, today)} · ${DateUtils.formatMonthDay(selectedDate)}",
                                style = MaterialTheme.typography.titleSmall
                            )
                        }
                    }
                    IconButton(onClick = { selectedEpoch += 1 }) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next day")
                    }
                }
                Spacer(Modifier.height(8.dp))
                WeekStrip(
                    selectedDate = selectedDate,
                    onDateSelected = { selectedEpoch = it.toEpochDay() },
                    firstDayOfWeek = DateUtils.startOfWeek(selectedDate)
                )
                if (selectedDate != today) {
                    Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.Center) {
                        PillChip(text = "Jump to today", selected = false, onClick = { selectedEpoch = today.toEpochDay() })
                    }
                }
            }
        }

        if (dueRoutines.isNotEmpty()) {
            item(key = "routines") {
                FutureCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(Icons.Rounded.Repeat, tint = MaterialTheme.colorScheme.secondary, size = 36.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Routines for ${selectedDate.dayOfWeek.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.getDefault())}", style = MaterialTheme.typography.titleMedium)
                            Text(
                                dueRoutines.joinToString(" · ") { it.name } +
                                    if (routineBlocksToday.isNotEmpty()) " — ${routineBlocksToday.count { it.completed }} of ${routineBlocksToday.size} done" else "",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        PillChip(
                            text = if (routineBlocksToday.isEmpty()) "Apply" else "Refresh",
                            selected = true,
                            onClick = { vm.applyRoutinesForDate(selectedDate) }
                        )
                    }
                }
            }
        }

        if (sortedEntries.isEmpty()) {
            item(key = "empty") {
                EmptyState(
                    icon = Icons.Rounded.ViewTimeline,
                    title = "A clear day",
                    message = "Nothing is blocked out yet. Add a time block, or let your routines shape the day for you.",
                    actionLabel = "Add time block",
                    onAction = { onNavigate(Routes.activityEdit(0L, selectedDate.toEpochDay())) }
                )
            }
        } else {
            item(key = "timeline_header") {
                SectionHeader(
                    title = "Timeline",
                    subtitle = if (conflictIds.isNotEmpty()) "Some entries overlap — look for the marker" else "Your day, in order"
                )
            }
            sortedEntries.forEachIndexed { index, entry ->
                item(key = "entry_${entry.kind}_${entry.activity?.id ?: entry.task?.id ?: entry.event?.id}_${entry.startMinute}_$index") {
                    TimelineEntryRow(
                        entry = entry,
                        overlaps = conflictIds.contains(entry),
                        zone = zone,
                        onToggle = {
                            when (entry.kind) {
                                PlanKind.ACTIVITY -> entry.activity?.let { vm.toggleActivity(it) }
                                PlanKind.TASK -> entry.task?.let { vm.toggleTask(it) }
                                PlanKind.EVENT -> Unit
                            }
                        },
                        onOpen = {
                            when (entry.kind) {
                                PlanKind.ACTIVITY -> onNavigate(Routes.activityEdit(entry.activity?.id ?: 0L, selectedDate.toEpochDay()))
                                PlanKind.TASK -> entry.task?.let { onNavigate(Routes.task(it.id)) }
                                PlanKind.EVENT -> entry.event?.let { onNavigate(Routes.eventEdit(it.id, selectedDate.toEpochDay())) }
                            }
                        }
                    )
                }
            }
        }

        item(key = "add_block") {
            Surface(
                onClick = { onNavigate(Routes.activityEdit(0L, selectedDate.toEpochDay())) },
                shape = MaterialTheme.shapes.medium,
                color = Color.Transparent,
                contentColor = MaterialTheme.colorScheme.primary,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.45f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    Modifier.padding(vertical = 14.dp, horizontal = 16.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.width(8.dp))
                    Text("Add a time block to this day", style = MaterialTheme.typography.labelLarge)
                }
            }
        }

        item(key = "links") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                PillChip(
                    text = "All tasks",
                    selected = false,
                    onClick = { onNavigate(Routes.TASKS) },
                    leadingIcon = Icons.Rounded.Checklist,
                    modifier = Modifier.weight(1f)
                )
                PillChip(
                    text = "Manage routines",
                    selected = false,
                    onClick = { onNavigate(Routes.ROUTINES) },
                    leadingIcon = Icons.Rounded.Repeat,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun TimelineEntryRow(
    entry: PlanEntry,
    overlaps: Boolean,
    zone: ZoneId,
    onToggle: () -> Unit,
    onOpen: () -> Unit
) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Column(
            modifier = Modifier.width(62.dp).padding(top = 14.dp),
            horizontalAlignment = Alignment.End
        ) {
            if (entry.allDay) {
                Text("All day", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary, fontWeight = FontWeight.SemiBold)
            } else {
                Text(DateUtils.formatMinuteOfDay(entry.startMinute), style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface, fontWeight = FontWeight.SemiBold)
                Text(DateUtils.formatMinuteOfDay(entry.endMinute), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
        Box(
            Modifier.padding(horizontal = 10.dp).width(4.dp).height(76.dp),
            contentAlignment = Alignment.TopCenter
        ) {
            Box(Modifier.width(4.dp).height(76.dp).background(entry.color.copy(alpha = 0.85f), CircleShape))
        }
        Surface(
            onClick = onOpen,
            modifier = Modifier.weight(1f),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surface,
            border = androidx.compose.foundation.BorderStroke(
                1.dp,
                if (overlaps) MaterialTheme.colorScheme.secondary.copy(alpha = 0.8f) else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
            )
        ) {
            Row(Modifier.padding(horizontal = 12.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                if (entry.kind != PlanKind.EVENT) {
                    FutureCheckbox(
                        checked = entry.completed,
                        onCheckedChange = { onToggle() },
                        color = entry.color,
                        size = 22.dp,
                        shapeCircle = entry.kind != PlanKind.TASK
                    )
                    Spacer(Modifier.width(4.dp))
                } else {
                    IconBadge(entry.icon, tint = entry.color, size = 34.dp)
                    Spacer(Modifier.width(10.dp))
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        entry.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = if (entry.completed) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                        textDecoration = if (entry.completed) TextDecoration.LineThrough else null,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        entry.subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(6.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        CategoryChip(entry.category, entry.color)
                        if (entry.activity?.sourceRoutineId != null) {
                            CategoryChip("Routine", MaterialTheme.colorScheme.secondary)
                        }
                        entry.task?.recurrence?.takeIf { it != RecurrenceType.NONE }?.let { rec ->
                            CategoryChip(rec.label, MaterialTheme.colorScheme.tertiary)
                        }
                        if (overlaps) {
                            CategoryChip("Overlap", MaterialTheme.colorScheme.secondary)
                        }
                    }
                }
            }
        }
    }
}
