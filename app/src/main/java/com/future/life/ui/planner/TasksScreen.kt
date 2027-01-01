package com.future.life.ui.planner

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Sort
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import com.future.life.ui.components.SwipeActionRow
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.future.life.data.db.SubtaskEntity
import com.future.life.data.db.TaskEntity
import com.future.life.domain.DateUtils
import com.future.life.domain.Priority
import com.future.life.domain.TaskMath
import com.future.life.domain.TaskSort
import com.future.life.domain.TaskView
import com.future.life.ui.FutureViewModel
import com.future.life.ui.Routes
import com.future.life.ui.components.CategoryChip
import com.future.life.ui.components.ChipRow
import com.future.life.ui.components.EmptyState
import com.future.life.ui.components.FeedbackEngine
import com.future.life.ui.components.FutureCard
import com.future.life.ui.components.FutureCheckbox
import com.future.life.ui.components.FutureIconButton
import com.future.life.ui.components.FutureTextField
import com.future.life.ui.components.FutureTopBar
import com.future.life.ui.components.futureSharedElement
import com.future.life.ui.theme.FutureMotion
import com.future.life.ui.theme.FutureRadii
import com.future.life.ui.theme.LocalFutureHaptics
import com.future.life.ui.theme.LocalFutureSounds
import androidx.compose.ui.platform.LocalContext
import com.future.life.ui.theme.hardOffsetShadow
import com.future.life.ui.components.PillChip
import java.time.LocalDate

fun priorityColor(priority: Priority): Color = when (priority) {
    Priority.URGENT -> Color(0xFFB04E42)
    Priority.HIGH -> Color(0xFFB86B3D)
    Priority.MEDIUM -> Color(0xFF3F6C8E)
    Priority.LOW -> Color(0xFF5E7A45)
    Priority.NONE -> Color(0xFF8A8578)
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun TasksScreen(vm: FutureViewModel, onNavigate: (String) -> Unit, onBack: (() -> Unit)? = null) {
    val tasks by vm.tasks.collectAsStateWithLifecycle()
    val subtasks by vm.subtasks.collectAsStateWithLifecycle()
    val today = remember { LocalDate.now() }
    var view by rememberSaveable { mutableStateOf(TaskView.ALL.name) }
    var sort by rememberSaveable { mutableStateOf(TaskSort.DUE_DATE.name) }
    var query by rememberSaveable { mutableStateOf("") }
    val selectedView = runCatching { TaskView.valueOf(view) }.getOrDefault(TaskView.ALL)
    val selectedSort = runCatching { TaskSort.valueOf(sort) }.getOrDefault(TaskSort.DUE_DATE)
    val now = System.currentTimeMillis()

    val filtered = TaskMath.sort(
        tasks.filter { TaskMath.matchesView(it, selectedView, today, now) && TaskMath.matchesQuery(it, query) },
        selectedSort
    )
    val overdueCount = tasks.count { TaskMath.isOverdue(it, now) }
    val subtasksByTask = subtasks.groupBy { it.taskId }
    var selectedIds by remember { mutableStateOf(setOf<Long>()) }
    val multiSelect = selectedIds.isNotEmpty()
    val context = LocalContext.current
    val hapticsEnabled = LocalFutureHaptics.current
    val soundsEnabled = LocalFutureSounds.current
    val haptic = LocalHapticFeedback.current

    Box(Modifier.fillMaxSize()) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = if (multiSelect) 96.dp else 32.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item(key = "top") {
                FutureTopBar(
                    title = if (multiSelect) "${selectedIds.size} selected" else "Tasks",
                    subtitle = if (multiSelect) "Tap tasks to toggle selection" else "A clear mind, one item at a time",
                    onBack = if (multiSelect) {
                        { selectedIds = emptySet() }
                    } else onBack,
                    actions = {
                        if (multiSelect) {
                            FutureIconButton(Icons.Rounded.Close, "Clear selection", onClick = { selectedIds = emptySet() })
                        } else {
                            FutureIconButton(Icons.Rounded.Add, "New task", onClick = { onNavigate(Routes.taskEdit(0L)) })
                        }
                    }
                )
            }
        item(key = "search") {
            FutureTextField(
                value = query,
                onValueChange = { query = it },
                label = "Search tasks",
                placeholder = "Title, tag, or category",
                leadingIcon = Icons.Rounded.Search
            )
        }
        item(key = "views") {
            ChipRow {
                TaskView.values().forEach { option ->
                    val label = if (option == TaskView.OVERDUE && overdueCount > 0) "${option.label} ($overdueCount)" else option.label
                    PillChip(
                        text = label,
                        selected = selectedView == option,
                        onClick = { view = option.name }
                    )
                }
            }
        }
        item(key = "sort_row") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "${filtered.size} task${if (filtered.size == 1) "" else "s"}",
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Surface(
                    onClick = {
                        val values = TaskSort.values()
                        sort = values[(values.indexOf(selectedSort) + 1) % values.size].name
                    },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f))
                ) {
                    Row(Modifier.padding(horizontal = 12.dp, vertical = 7.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Sort, contentDescription = null, modifier = Modifier.size(15.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(6.dp))
                        Text("Sort: ${selectedSort.label}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }

        if (filtered.isEmpty()) {
            val (title, message) = when {
                query.isNotBlank() -> "No matches" to "Nothing here matches \"$query\". Try a different word or clear the search."
                selectedView == TaskView.INBOX -> "Inbox zero" to "Unscheduled thoughts land here. Capture something on your mind without deciding when yet."
                selectedView == TaskView.TODAY -> "Today is clear" to "No tasks are due or scheduled for today."
                selectedView == TaskView.UPCOMING -> "Nothing upcoming" to "Tasks with future due dates will gather here."
                selectedView == TaskView.OVERDUE -> "Nothing overdue" to "You're all caught up. Lovely."
                selectedView == TaskView.COMPLETED -> "No completed tasks yet" to "Finished tasks are kept here so you can see how far you've come."
                selectedView == TaskView.ARCHIVED -> "Nothing archived" to "Archived tasks stay here with their details, ready to restore."
                else -> "Your list is clear" to "Add a task and give your mind a little more room."
            }
            item(key = "empty") {
                EmptyState(
                    icon = Icons.Rounded.Checklist,
                    title = title,
                    message = message,
                    actionLabel = if (query.isBlank() && (selectedView == TaskView.ALL || selectedView == TaskView.INBOX || selectedView == TaskView.TODAY) && tasks.none { !it.archived }) "Add a task" else null,
                    onAction = if (query.isBlank() && (selectedView == TaskView.ALL || selectedView == TaskView.INBOX || selectedView == TaskView.TODAY) && tasks.none { !it.archived }) {
                        { onNavigate(Routes.taskEdit(0L)) }
                    } else null
                )
            }
        } else {
            items(filtered, key = { "task_${it.id}" }) { task ->
                val isSelected = task.id in selectedIds
                SwipeActionRow(
                    onSwipeRight = if (!task.archived && !multiSelect) {
                        {
                            val cue = if (task.completed) FeedbackEngine.Cue.TICK else FeedbackEngine.Cue.COMPLETE
                            FeedbackEngine.play(context, cue, hapticsEnabled, soundsEnabled)
                            vm.toggleTask(task)
                        }
                    } else null,
                    swipeRightLabel = "Complete ${task.title}",
                    onSwipeLeft = if (!task.archived && !multiSelect) {
                        {
                            FeedbackEngine.play(context, FeedbackEngine.Cue.SNOOZE, hapticsEnabled, soundsEnabled)
                            val tomorrow9am = java.time.LocalDateTime.of(today.plusDays(1), java.time.LocalTime.of(9, 0))
                                .atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
                            vm.snoozeTask(task, tomorrow9am, newDueHasTime = false, label = "Moved to tomorrow")
                        }
                    } else null,
                    modifier = Modifier.animateItem(placementSpec = FutureMotion.settle()),
                    background = { offsetPx, committed ->
                        val isRight = offsetPx > 0f
                        val bg = if (isRight) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer
                        val fg = if (isRight) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSecondaryContainer
                        Row(
                            modifier = Modifier
                                .matchParentSize()
                                .clip(RoundedCornerShape(FutureRadii.card))
                                .background(if (committed) bg else bg.copy(alpha = 0.55f))
                                .padding(horizontal = 16.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = if (isRight) Arrangement.Start else Arrangement.End
                        ) {
                            Icon(
                                if (isRight) Icons.Rounded.Check else Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = fg,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(
                                if (isRight) "Done" else "Tomorrow",
                                style = MaterialTheme.typography.labelMedium,
                                color = fg
                            )
                        }
                    }
                ) {
                    TaskListCard(
                        task = task,
                        subtasks = subtasksByTask[task.id].orEmpty(),
                        now = now,
                        today = today,
                        selected = isSelected,
                        modifier = Modifier.futureSharedElement("task_${task.id}"),
                        onToggle = { vm.toggleTask(task) },
                        onOpen = {
                            if (multiSelect) {
                                selectedIds = if (isSelected) selectedIds - task.id else selectedIds + task.id
                            } else {
                                onNavigate(Routes.task(task.id))
                            }
                        },
                        onLongPress = {
                            if (hapticsEnabled) haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            selectedIds = if (isSelected) selectedIds - task.id else selectedIds + task.id
                        },
                        onRestore = { vm.setTaskArchived(task, false) }
                    )
                }
            }
        }
    }

        if (multiSelect) {
            val selectedTasks = filtered.filter { it.id in selectedIds }
            Surface(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 16.dp, vertical = 14.dp)
                    .fillMaxWidth()
                    .hardOffsetShadow(
                        color = MaterialTheme.colorScheme.onBackground,
                        offsetX = 3.dp,
                        offsetY = 3.dp,
                        cornerRadius = FutureRadii.dock
                    ),
                shape = RoundedCornerShape(FutureRadii.dock),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(2.dp, MaterialTheme.colorScheme.onBackground)
            ) {
                FlowRow(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    PillChip(
                        text = "Complete",
                        selected = true,
                        leadingIcon = Icons.Rounded.Check,
                        onClick = {
                            vm.bulkCompleteTasks(selectedTasks)
                            selectedIds = emptySet()
                        }
                    )
                    PillChip(
                        text = "Tomorrow",
                        leadingIcon = Icons.Rounded.Schedule,
                        onClick = {
                            val tomorrow9am = java.time.LocalDateTime.of(today.plusDays(1), java.time.LocalTime.of(9, 0))
                                .atZone(java.time.ZoneId.systemDefault()).toInstant().toEpochMilli()
                            vm.bulkSnoozeTasks(selectedTasks, tomorrow9am)
                            selectedIds = emptySet()
                        }
                    )
                    PillChip(
                        text = "Archive",
                        leadingIcon = Icons.Rounded.Archive,
                        onClick = {
                            vm.bulkArchiveTasks(selectedTasks)
                            selectedIds = emptySet()
                        }
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TaskListCard(
    task: TaskEntity,
    subtasks: List<SubtaskEntity>,
    now: Long,
    today: LocalDate,
    selected: Boolean = false,
    modifier: Modifier = Modifier,
    onToggle: () -> Unit,
    onOpen: () -> Unit,
    onLongPress: () -> Unit,
    onRestore: () -> Unit
) {
    val overdue = TaskMath.isOverdue(task, now)
    val meta = buildString {
        when {
            task.archived -> append("Archived")
            task.completed -> append("Completed")
            task.dueAt != null -> {
                if (overdue) append("Overdue · ")
                append("Due ")
                append(DateUtils.dueLabel(task.dueAt, task.dueHasTime, today))
            }
            task.scheduledStart != null -> {
                append("Scheduled ")
                append(DateUtils.dueLabel(task.scheduledStart, true, today))
            }
            else -> append("No due date")
        }
        if (!task.archived && task.scheduledStart != null && task.dueAt != null) {
            append(" · Block ${DateUtils.formatTime(task.scheduledStart)}")
        }
        if (subtasks.isNotEmpty()) {
            append(" · ${subtasks.count { it.done }}/${subtasks.size} steps")
        }
        if (task.tags.isNotBlank()) {
            append(" · #${task.tags.split(",").first().trim().removePrefix("#")}")
        }
    }
    Surface(
        modifier = modifier
            .fillMaxWidth()
            .graphicsLayer {
                if (selected) {
                    scaleX = 1.02f
                    scaleY = 1.02f
                }
            }
            .then(
                if (selected) Modifier.hardOffsetShadow(
                    color = MaterialTheme.colorScheme.primary,
                    offsetX = 3.dp,
                    offsetY = 3.dp,
                    cornerRadius = FutureRadii.card
                ) else Modifier
            )
            .combinedClickable(onClick = onOpen, onLongClick = onLongPress),
        shape = RoundedCornerShape(FutureRadii.card),
        color = if (selected) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f) else MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(
            if (selected) 2.dp else 1.dp,
            if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f)
        )
    ) {
        Column(Modifier.padding(horizontal = 12.dp, vertical = 10.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (task.archived) {
                Box(Modifier.width(42.dp), contentAlignment = Alignment.Center) {
                    Surface(shape = CircleShape, color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.size(24.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Rounded.Checklist, contentDescription = null, modifier = Modifier.size(13.dp), tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            } else {
                FutureCheckbox(
                    checked = task.completed,
                    onCheckedChange = { onToggle() },
                    shapeCircle = false,
                    color = if (overdue) MaterialTheme.colorScheme.error else priorityColor(task.priority),
                    size = 23.dp
                )
            }
            Spacer(Modifier.width(4.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    task.title,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (task.completed || task.archived) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    meta,
                    style = MaterialTheme.typography.bodySmall,
                    color = if (overdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(6.dp))
            Column(horizontalAlignment = Alignment.End) {
                if (task.archived) {
                    Surface(
                        onClick = onRestore,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ) {
                        Text("Restore", style = MaterialTheme.typography.labelSmall, modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp))
                    }
                } else {
                    if (task.priority != Priority.NONE && !task.completed) {
                        CategoryChip(task.priority.label, priorityColor(task.priority))
                    }
                    if (task.recurrence != com.future.life.domain.RecurrenceType.NONE && !task.completed) {
                        Spacer(Modifier.height(4.dp))
                        Icon(Icons.Rounded.Repeat, contentDescription = "Recurring task", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(15.dp))
                    }
                }
            }
        }
        }
    }
}
