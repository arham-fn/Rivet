package com.future.life.ui.life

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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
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
import com.future.life.data.db.GoalEntity
import com.future.life.data.db.MilestoneEntity
import com.future.life.domain.DateUtils
import com.future.life.domain.toLocalDate
import com.future.life.domain.GoalMath
import com.future.life.domain.GoalStatus
import com.future.life.domain.LinkType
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
import com.future.life.ui.components.IconBadge
import com.future.life.ui.components.PrimaryButton
import com.future.life.ui.components.ProgressRing
import com.future.life.ui.components.SecondaryButton
import com.future.life.ui.components.SectionHeader
import java.time.LocalDate
import kotlin.math.roundToInt

@Composable
fun GoalDetailScreen(vm: FutureViewModel, goalId: Long, onNavigate: (String) -> Unit, onBack: () -> Unit) {
    val goals by vm.goals.collectAsStateWithLifecycle()
    val allMilestones by vm.milestones.collectAsStateWithLifecycle()
    val allUpdates by vm.goalUpdates.collectAsStateWithLifecycle()
    val tasks by vm.tasks.collectAsStateWithLifecycle()
    val notes by vm.notes.collectAsStateWithLifecycle()
    val goal = goals.firstOrNull { it.id == goalId }

    if (goal == null) {
        Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
            FutureTopBar(title = "Goal", onBack = onBack)
            EmptyState(icon = Icons.Rounded.Archive, title = "Goal not found", message = "This goal may have been deleted.")
        }
        return
    }

    val today = remember { LocalDate.now() }
    val color = Color(goal.colorArgb)
    val milestones = allMilestones.filter { it.goalId == goalId }
    val updates = allUpdates.filter { it.goalId == goalId }.sortedByDescending { it.createdAt }
    val linkedTasks = tasks.filter { it.goalId == goalId }
    val linkedNotes = notes.filter { it.linkedType == LinkType.GOAL && it.linkedId == goalId }
    val progress = GoalMath.progress(goal, milestones)
    val daysLeft = GoalMath.daysRemaining(goal, today)

    var newMilestone by remember(goalId) { mutableStateOf("") }
    var newUpdate by remember(goalId) { mutableStateOf("") }
    var newNote by remember(goalId) { mutableStateOf("") }
    var showDelete by remember { mutableStateOf(false) }
    var draftProgress by remember(goalId) { mutableFloatStateOf(progress.toFloat()) }
    LaunchedEffect(progress) { draftProgress = progress.toFloat() }

    if (showDelete) {
        ConfirmDialog(
            title = "Delete \"${goal.title}\"?",
            message = "This removes the goal, its milestones, and its reflections. Linked tasks and notes are kept, but they will no longer be connected to this goal.",
            onConfirm = {
                vm.deleteGoal(goalId)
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
                title = "Goal",
                subtitle = goal.status.label,
                onBack = onBack,
                actions = {
                    FutureIconButton(Icons.Rounded.Edit, "Edit goal", onClick = { onNavigate(Routes.goalEdit(goal.id)) })
                }
            )
        }

        item(key = "hero") {
            FutureCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ProgressRing(progress = progress / 100f, modifier = Modifier.size(104.dp), strokeWidth = 10.dp, color = color) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("$progress%", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface)
                            Text("done", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text(goal.title, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface)
                        if (goal.description.isNotBlank()) {
                            Spacer(Modifier.height(4.dp))
                            Text(goal.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            CategoryChip(goal.category, color)
                            if (goal.status == GoalStatus.COMPLETED) CategoryChip("Completed", MaterialTheme.colorScheme.primary)
                            if (goal.status == GoalStatus.ARCHIVED) CategoryChip("Archived", MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
                Spacer(Modifier.height(14.dp))
                val targetLabel = goal.targetDate?.let { epochDay ->
                    val target = LocalDate.ofEpochDay(epochDay)
                    val whenText = when {
                        goal.status == GoalStatus.COMPLETED -> "Completed"
                        daysLeft != null && daysLeft < 0 -> "${-daysLeft} day${if (daysLeft == -1L) "" else "s"} past target (${DateUtils.formatMediumDate(target)})"
                        daysLeft == 0L -> "Target date is today"
                        daysLeft != null -> "$daysLeft day${if (daysLeft == 1L) "" else "s"} to go · ${DateUtils.formatMediumDate(target)}"
                        else -> DateUtils.formatMediumDate(target)
                    }
                    whenText
                } ?: "No target date"
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(Icons.Rounded.Flag, tint = color, size = 32.dp)
                    Spacer(Modifier.width(10.dp))
                    Text(targetLabel, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                }
                Spacer(Modifier.height(8.dp))
                Text(
                    if (milestones.isEmpty()) "Progress is set manually until you add milestones." else "Progress comes from your milestones: ${milestones.count { it.done }} of ${milestones.size} complete." + if (goal.status == GoalStatus.ARCHIVED) " Archived goals keep their status until you change it manually." else "",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        item(key = "status_actions") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                when (goal.status) {
                    GoalStatus.ACTIVE -> {
                        PrimaryButton(
                            text = "Mark complete",
                            icon = Icons.Rounded.Check,
                            onClick = {
                                vm.addGoalUpdate(goal, "Goal marked complete.")
                                vm.setGoalStatus(goal, GoalStatus.COMPLETED)
                            },
                            modifier = Modifier.weight(1f)
                        )
                        SecondaryButton(
                            text = "Archive",
                            icon = Icons.Rounded.Archive,
                            onClick = { vm.setGoalStatus(goal, GoalStatus.ARCHIVED) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    GoalStatus.COMPLETED -> {
                        PrimaryButton(
                            text = "Reopen",
                            icon = Icons.Rounded.Unarchive,
                            onClick = { vm.setGoalStatus(goal, GoalStatus.ACTIVE) },
                            modifier = Modifier.weight(1f)
                        )
                        SecondaryButton(
                            text = "Archive",
                            icon = Icons.Rounded.Archive,
                            onClick = { vm.setGoalStatus(goal, GoalStatus.ARCHIVED) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                    GoalStatus.ARCHIVED -> {
                        PrimaryButton(
                            text = "Restore goal",
                            icon = Icons.Rounded.Unarchive,
                            onClick = { vm.setGoalStatus(goal, GoalStatus.ACTIVE) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        item(key = "milestones") {
            Column {
                SectionHeader(
                    title = "Milestones",
                    subtitle = when {
                        milestones.isEmpty() -> "Break the goal into manageable steps"
                        else -> "${milestones.count { it.done }} of ${milestones.size} complete"
                    }
                )
                Spacer(Modifier.height(8.dp))
                FutureCard {
                    if (milestones.isEmpty()) {
                        Text(
                            "Adding milestones switches your goal to milestone-based progress. Completing all of them completes the goal.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(8.dp))
                    } else {
                        milestones.forEach { milestone ->
                            MilestoneRow(
                                milestone = milestone,
                                color = color,
                                onToggle = { vm.toggleMilestone(milestone) },
                                onDelete = { vm.deleteMilestone(milestone) }
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        FutureTextField(
                            value = newMilestone,
                            onValueChange = { newMilestone = it },
                            label = "Add a milestone",
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(Modifier.width(8.dp))
                        PrimaryButton(
                            text = "Add",
                            enabled = newMilestone.isNotBlank(),
                            icon = Icons.Rounded.Add,
                            onClick = {
                                vm.addMilestone(goalId, newMilestone)
                                newMilestone = ""
                            }
                        )
                    }
                }
            }
        }

        if (milestones.isEmpty() && goal.status != GoalStatus.ARCHIVED) {
            item(key = "manual_progress") {
                FutureCard {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Manual progress", style = MaterialTheme.typography.titleMedium)
                            Text("Drag to reflect where you are", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text("${draftProgress.roundToInt()}%", style = MaterialTheme.typography.headlineSmall, color = color)
                    }
                    Slider(
                        value = draftProgress,
                        onValueChange = { draftProgress = it },
                        onValueChangeFinished = { vm.setGoalManualProgress(goal, draftProgress.roundToInt()) },
                        valueRange = 0f..100f,
                        steps = 19,
                        colors = SliderDefaults.colors(
                            thumbColor = color,
                            activeTrackColor = color,
                            inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant
                        )
                    )
                    Text(
                        "Setting progress to 100% marks the goal complete automatically.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item(key = "reflections") {
            Column {
                SectionHeader(title = "Reflections", subtitle = if (updates.isEmpty()) "Notice how far you've come" else "${updates.size} entr${if (updates.size == 1) "y" else "ies"}")
                Spacer(Modifier.height(8.dp))
                FutureCard {
                    FutureTextField(
                        value = newUpdate,
                        onValueChange = { newUpdate = it },
                        label = "Add a reflection",
                        placeholder = "What changed? What did you learn?",
                        singleLine = false,
                        minLines = 2
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        PrimaryButton(
                            text = "Add reflection",
                            icon = Icons.Rounded.Add,
                            enabled = newUpdate.isNotBlank(),
                            onClick = {
                                vm.addGoalUpdate(goal, newUpdate)
                                newUpdate = ""
                            }
                        )
                    }
                    if (updates.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        updates.forEach { update ->
                            Surface(
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f),
                                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                            ) {
                                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.Top) {
                                    Column(Modifier.weight(1f)) {
                                        Text(update.text, style = MaterialTheme.typography.bodyMedium)
                                        Spacer(Modifier.height(4.dp))
                                        Text(
                                            "${update.progressAt}% · ${DateUtils.formatMediumDate(update.createdAt.toLocalDate())}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    IconButton(onClick = { vm.deleteGoalUpdate(update) }, modifier = Modifier.size(32.dp)) {
                                        Icon(Icons.Rounded.Close, contentDescription = "Delete reflection", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        item(key = "tasks") {
            Column {
                SectionHeader(
                    title = "Linked tasks",
                    subtitle = if (linkedTasks.isEmpty()) "Tasks that move this goal forward" else "${linkedTasks.count { it.completed }}/${linkedTasks.size} complete",
                    actionLabel = "New task",
                    onAction = { onNavigate(Routes.taskEdit(0L)) }
                )
                Spacer(Modifier.height(8.dp))
                if (linkedTasks.isEmpty()) {
                    FutureCard {
                        Text(
                            "No tasks linked yet. Open any task's editor and choose this goal under \"Link to a goal\", or create a new task now.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(10.dp))
                        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                            PrimaryButton(text = "Create task", icon = Icons.Rounded.Checklist, onClick = { onNavigate(Routes.taskEdit(0L)) })
                        }
                    }
                } else {
                    FutureCard(contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)) {
                        linkedTasks.sortedWith(compareBy({ it.completed }, { it.dueAt ?: Long.MAX_VALUE })).forEachIndexed { index, task ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(vertical = 2.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FutureCheckbox(checked = task.completed, onCheckedChange = { vm.toggleTask(task) }, shapeCircle = false, color = color, size = 22.dp)
                                Spacer(Modifier.width(4.dp))
                                Column(
                                    Modifier.weight(1f).padding(vertical = 6.dp)
                                ) {
                                    Text(
                                        task.title,
                                        style = MaterialTheme.typography.titleMedium,
                                        color = if (task.completed) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                                        textDecoration = if (task.completed) TextDecoration.LineThrough else null,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    task.dueAt?.let { due ->
                                        Text(
                                            DateUtils.dueLabel(due, task.dueHasTime, today),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (TaskMath.isOverdue(task)) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                }
                                if (index != linkedTasks.lastIndex) Spacer(Modifier.width(4.dp))
                                IconButton(onClick = { onNavigate(Routes.task(task.id)) }, modifier = Modifier.size(34.dp)) {
                                    Icon(Icons.Rounded.Checklist, contentDescription = "Open task", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                                }
                            }
                            if (index != linkedTasks.lastIndex) {
                                Box(Modifier.fillMaxWidth().padding(start = 36.dp).height(1.dp).background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)))
                            }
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
                        Text("Attach notes to keep relevant thoughts beside this goal.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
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
                    FutureTextField(value = newNote, onValueChange = { newNote = it }, label = "Add a note", placeholder = "Anything to remember?")
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        PrimaryButton(
                            text = "Add note",
                            icon = Icons.Rounded.Add,
                            enabled = newNote.isNotBlank(),
                            onClick = {
                                vm.addLinkedNote(LinkType.GOAL, goalId, newNote, goal.category)
                                newNote = ""
                            }
                        )
                    }
                }
            }
        }

        item(key = "delete") {
            SecondaryButton(
                text = "Delete goal",
                icon = Icons.Rounded.Delete,
                contentColor = MaterialTheme.colorScheme.error,
                onClick = { showDelete = true },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

@Composable
private fun MilestoneRow(milestone: MilestoneEntity, color: Color, onToggle: () -> Unit, onDelete: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        FutureCheckbox(checked = milestone.done, onCheckedChange = { onToggle() }, color = color, size = 22.dp)
        Text(
            milestone.title,
            style = MaterialTheme.typography.bodyMedium,
            color = if (milestone.done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
            textDecoration = if (milestone.done) TextDecoration.LineThrough else null,
            modifier = Modifier.weight(1f)
        )
        IconButton(onClick = onDelete, modifier = Modifier.size(34.dp)) {
            Icon(Icons.Rounded.Close, contentDescription = "Delete milestone", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(17.dp))
        }
    }
}
