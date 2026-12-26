package com.future.life.ui.habits

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.future.life.data.db.HabitEntity
import com.future.life.data.db.HabitLogEntity
import com.future.life.domain.DateUtils
import com.future.life.domain.HabitDayState
import com.future.life.domain.HabitFrequency
import com.future.life.domain.HabitMath
import com.future.life.domain.HabitType
import com.future.life.domain.LinkType
import com.future.life.domain.toLocalDate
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
import com.future.life.ui.components.PillChip
import com.future.life.ui.components.PrimaryButton
import com.future.life.ui.components.SecondaryButton
import com.future.life.ui.components.SectionHeader
import com.future.life.ui.components.StatTile
import java.time.LocalDate
import kotlin.math.roundToInt

@Composable
fun HabitDetailScreen(vm: FutureViewModel, habitId: Long, onNavigate: (String) -> Unit, onBack: () -> Unit) {
    val habits by vm.habits.collectAsStateWithLifecycle()
    val logs by vm.habitLogs.collectAsStateWithLifecycle()
    val notes by vm.notes.collectAsStateWithLifecycle()
    val habit = habits.firstOrNull { it.id == habitId }

    if (habit == null) {
        Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
            FutureTopBar(title = "Habit", onBack = onBack)
            EmptyState(
                icon = Icons.Rounded.Archive,
                title = "Habit not found",
                message = "This habit may have been deleted. Its history is no longer available."
            )
        }
        return
    }

    val today = remember { LocalDate.now() }
    var selectedEpoch by rememberSaveable(habitId) { mutableLongStateOf(today.toEpochDay()) }
    val selectedDate = LocalDate.ofEpochDay(selectedEpoch)
    val habitLogs = logs.filter { it.habitId == habitId }
    val selectedLog = habitLogs.firstOrNull { it.date == selectedEpoch }
    val linkedNotes = notes.filter { it.linkedType == LinkType.HABIT && it.linkedId == habitId }
    val tint = Color(habit.colorArgb)

    var valueText by remember(habitId) { mutableStateOf("") }
    var noteText by remember(habitId) { mutableStateOf("") }
    var newNoteText by remember(habitId) { mutableStateOf("") }
    var showDelete by remember { mutableStateOf(false) }

    LaunchedEffect(selectedEpoch, selectedLog?.updatedAt, selectedLog?.id, selectedLog?.completed) {
        valueText = if (selectedLog != null && selectedLog.value > 0.0) HabitMath.formatValue(selectedLog.value) else ""
        noteText = selectedLog?.note ?: ""
    }

    if (showDelete) {
        ConfirmDialog(
            title = "Delete \"${habit.name}\"?",
            message = "This permanently removes the habit and all of its check-in history from this device. This cannot be undone.",
            onConfirm = {
                vm.deleteHabit(habitId)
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
                title = habit.name,
                subtitle = "${habit.category} · ${scheduleSummary(habit)}",
                onBack = onBack,
                actions = {
                    FutureIconButton(Icons.Rounded.Edit, "Edit habit", onClick = { onNavigate(Routes.habitEdit(habit.id)) })
                }
            )
        }

        if (habit.archived) {
            item(key = "archived_banner") {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Rounded.Archive, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.width(10.dp))
                        Text(
                            "Archived. History is kept intact, but this habit no longer counts toward your day.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item(key = "summary") {
            FutureCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(Icons.Rounded.AutoAwesome, tint = tint, size = 48.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(
                            habit.description.ifBlank { "A quiet promise you keep to yourself." },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Spacer(Modifier.height(8.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            CategoryChip("Goal: ${HabitMath.formatTarget(habit)}", tint)
                            if (habit.reminderEnabled) {
                                CategoryChip("Reminder ${DateUtils.formatMinuteOfDay(habit.reminderMinute)}", MaterialTheme.colorScheme.secondary)
                            }
                        }
                    }
                }
                if (habit.notes.isNotBlank()) {
                    Spacer(Modifier.height(12.dp))
                    Text(habit.notes, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        item(key = "stats") {
            val streak = HabitMath.currentStreak(habit, logs, today)
            val best = HabitMath.longestStreak(habit, logs, today)
            val rate = HabitMath.completionRate(habit, logs, today.minusDays(29), today, today)
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile(
                    label = "Current streak",
                    value = streak.toString(),
                    caption = if (habit.frequency == HabitFrequency.TIMES_PER_WEEK) "week${if (streak == 1) "" else "s"}" else "day${if (streak == 1) "" else "s"}",
                    tint = tint,
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    label = "Best streak",
                    value = best.toString(),
                    caption = if (habit.frequency == HabitFrequency.TIMES_PER_WEEK) "weeks" else "days",
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    label = "30-day rate",
                    value = rate?.let { "${(it * 100).roundToInt()}%" } ?: "—",
                    caption = "consistency",
                    tint = MaterialTheme.colorScheme.secondary,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        item(key = "checkin") {
            FutureCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    IconButton(onClick = { selectedEpoch -= 1 }) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous day")
                    }
                    Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(DateUtils.relativeDayLabel(selectedDate, today), style = MaterialTheme.typography.titleLarge)
                        Text(DateUtils.formatLongDate(selectedDate), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    IconButton(onClick = { if (selectedEpoch < today.toEpochDay()) selectedEpoch += 1 }, enabled = selectedEpoch < today.toEpochDay()) {
                        Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next day")
                    }
                }
                Spacer(Modifier.height(4.dp))
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center, verticalAlignment = Alignment.CenterVertically) {
                    StatusPill(selectedLog)
                    if (selectedDate != today) {
                        Spacer(Modifier.width(8.dp))
                        PillChip(text = "Jump to today", onClick = { selectedEpoch = today.toEpochDay() })
                    }
                }
                Spacer(Modifier.height(14.dp))

                if (selectedDate.isAfter(today)) {
                    Text(
                        "This day hasn't arrived yet. You can check in when it does.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp)
                    )
                } else if (habit.type == HabitType.BOOLEAN) {
                    val done = selectedLog?.completed == true
                    PrimaryButton(
                        text = if (done) "Completed — tap to undo" else "Mark complete",
                        onClick = { vm.toggleHabit(habit, selectedDate) },
                        icon = if (done) Icons.Rounded.Check else null,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PillChip(
                            text = "Skip day",
                            selected = selectedLog?.skipped == true,
                            onClick = { vm.setHabitSkipped(habit, selectedDate, selectedLog?.skipped != true) }
                        )
                        PillChip(
                            text = "Missed",
                            selected = selectedLog?.missed == true,
                            onClick = { vm.setHabitMissed(habit, selectedDate, selectedLog?.missed != true) }
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    FutureTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        label = "A short note (optional)",
                        placeholder = "How did it feel?",
                        singleLine = false,
                        minLines = 2
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = {
                            vm.saveHabitLog(
                                habit = habit,
                                date = selectedDate,
                                value = if (selectedLog?.completed == true) 1.0 else 0.0,
                                skipped = selectedLog?.skipped ?: false,
                                missed = selectedLog?.missed ?: false,
                                note = noteText
                            )
                        }) { Text("Save note") }
                    }
                } else {
                    val target = habit.targetValue.coerceAtLeast(0.001)
                    val currentValue = valueText.toDoubleOrNull() ?: 0.0
                    val step = if (habit.type == HabitType.DURATION) 5.0 else 1.0
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalIconButton(onClick = {
                            valueText = HabitMath.formatValue((currentValue - step).coerceAtLeast(0.0))
                        }) { Text("−", style = MaterialTheme.typography.titleLarge) }
                        FutureTextField(
                            value = valueText,
                            onValueChange = { input -> valueText = input.filter { it.isDigit() || it == '.' }.take(8) },
                            label = "Amount",
                            placeholder = "0",
                            modifier = Modifier.weight(1f),
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal)
                        )
                        FilledTonalIconButton(onClick = {
                            valueText = HabitMath.formatValue(currentValue + step)
                        }) { Text("+", style = MaterialTheme.typography.titleLarge) }
                    }
                    Spacer(Modifier.height(10.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween, modifier = Modifier.fillMaxWidth()) {
                        Text(
                            "${HabitMath.formatValue(currentValue)} of ${HabitMath.formatTarget(habit)}",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        TextButton(onClick = { valueText = HabitMath.formatValue(target) }) {
                            Text("Fill goal")
                        }
                    }
                    Box(Modifier.fillMaxWidth().height(7.dp).background(MaterialTheme.colorScheme.surfaceVariant, CircleShape)) {
                        Box(
                            Modifier
                                .fillMaxWidth((currentValue / target).coerceIn(0.0, 1.0).toFloat())
                                .height(7.dp)
                                .background(tint, CircleShape)
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        PrimaryButton(
                            text = "Save check-in",
                            onClick = {
                                vm.saveHabitLog(
                                    habit = habit,
                                    date = selectedDate,
                                    value = valueText.toDoubleOrNull() ?: 0.0,
                                    skipped = false,
                                    missed = false,
                                    note = noteText
                                )
                            },
                            modifier = Modifier.weight(1f)
                        )
                        PillChip(
                            text = "Skip",
                            selected = selectedLog?.skipped == true,
                            onClick = { vm.setHabitSkipped(habit, selectedDate, selectedLog?.skipped != true) }
                        )
                        PillChip(
                            text = "Missed",
                            selected = selectedLog?.missed == true,
                            onClick = { vm.setHabitMissed(habit, selectedDate, selectedLog?.missed != true) }
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    FutureTextField(
                        value = noteText,
                        onValueChange = { noteText = it },
                        label = "A short note (optional)",
                        placeholder = "Anything worth remembering?",
                        singleLine = false,
                        minLines = 2
                    )
                }

                if (selectedLog != null && !selectedDate.isAfter(today)) {
                    Spacer(Modifier.height(4.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        TextButton(onClick = {
                            vm.deleteHabitLog(habit.id, selectedDate)
                            valueText = ""
                            noteText = ""
                        }) { Text("Clear this check-in", color = MaterialTheme.colorScheme.error) }
                    }
                }
            }
        }

        item(key = "history") {
            HistoryHeatmap(
                habit = habit,
                logs = logs,
                today = today,
                selectedDate = selectedDate,
                onSelect = { date -> selectedEpoch = date.toEpochDay() }
            )
        }

        item(key = "recent") {
            Column {
                SectionHeader(title = "Recent check-ins")
                Spacer(Modifier.height(8.dp))
                val recent = habitLogs.sortedByDescending { it.date }.take(8)
                if (recent.isEmpty()) {
                    FutureCard {
                        Text("No check-ins yet. Your first one is the hardest — and the most meaningful.", style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                } else {
                    FutureCard(contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp)) {
                        recent.forEachIndexed { index, log ->
                            val date = LocalDate.ofEpochDay(log.date)
                            Row(
                                modifier = Modifier.fillMaxWidth().clickable(enabled = !date.isAfter(today)) {
                                    if (!date.isAfter(today)) selectedEpoch = log.date
                                }.padding(vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(Modifier.weight(1f)) {
                                    Text(DateUtils.relativeDayLabel(date, today), style = MaterialTheme.typography.titleSmall)
                                    Text(DateUtils.formatMediumDate(date), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    if (log.note.isNotBlank()) {
                                        Text("\"${log.note}\"", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                                    }
                                }
                                Column(horizontalAlignment = Alignment.End) {
                                    val (label, color) = when {
                                        log.completed -> "Completed" to tint
                                        log.skipped -> "Skipped" to MaterialTheme.colorScheme.secondary
                                        log.missed -> "Missed" to MaterialTheme.colorScheme.error
                                        log.value > 0.0 -> "Partial" to MaterialTheme.colorScheme.primary
                                        else -> "Noted" to MaterialTheme.colorScheme.onSurfaceVariant
                                    }
                                    Text(label, style = MaterialTheme.typography.labelMedium, color = color, fontWeight = FontWeight.SemiBold)
                                    if (habit.type != HabitType.BOOLEAN && log.value > 0.0) {
                                        Text("${HabitMath.formatValue(log.value)} ${habit.unit}".trim(), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                            if (index != recent.lastIndex) {
                                Box(Modifier.fillMaxWidth().height(1.dp).background(MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)))
                            }
                        }
                    }
                }
            }
        }

        item(key = "notes") {
            Column {
                SectionHeader(title = "Notes & reflections", subtitle = if (linkedNotes.isEmpty()) null else "${linkedNotes.size} attached to this habit")
                Spacer(Modifier.height(8.dp))
                FutureCard {
                    if (linkedNotes.isNotEmpty()) {
                        linkedNotes.forEach { note ->
                            Surface(
                                onClick = { onNavigate(Routes.noteEdit(note.id)) },
                                shape = MaterialTheme.shapes.small,
                                color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f),
                                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp)
                            ) {
                                Column(Modifier.padding(12.dp)) {
                                    Text(note.content.ifBlank { note.title }, style = MaterialTheme.typography.bodyMedium, maxLines = 3, overflow = TextOverflow.Ellipsis)
                                    Spacer(Modifier.height(4.dp))
                                    Text(DateUtils.formatMediumDate(note.updatedAt.toLocalDate()), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                        }
                    } else {
                        Text("Keep notes or reminders connected to this habit.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.height(8.dp))
                    FutureTextField(
                        value = newNoteText,
                        onValueChange = { newNoteText = it },
                        label = "Add a reflection",
                        placeholder = "What are you noticing?"
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                        PrimaryButton(
                            text = "Add note",
                            enabled = newNoteText.isNotBlank(),
                            icon = Icons.Rounded.Add,
                            onClick = {
                                vm.addLinkedNote(LinkType.HABIT, habit.id, newNoteText, "Reflection")
                                newNoteText = ""
                            }
                        )
                    }
                }
            }
        }

        item(key = "actions") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SecondaryButton(
                    text = if (habit.archived) "Restore habit" else "Archive habit",
                    icon = if (habit.archived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                    onClick = { vm.setHabitArchived(habit, !habit.archived) },
                    modifier = Modifier.fillMaxWidth()
                )
                SecondaryButton(
                    text = "Delete habit",
                    icon = Icons.Rounded.Delete,
                    contentColor = MaterialTheme.colorScheme.error,
                    onClick = { showDelete = true },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun StatusPill(log: HabitLogEntity?) {
    val (text, color) = when {
        log == null -> "Not logged" to MaterialTheme.colorScheme.onSurfaceVariant
        log.completed -> "Completed" to MaterialTheme.colorScheme.primary
        log.skipped -> "Skipped" to MaterialTheme.colorScheme.secondary
        log.missed -> "Missed" to MaterialTheme.colorScheme.error
        log.value > 0.0 -> "In progress" to MaterialTheme.colorScheme.primary
        else -> "Not logged" to MaterialTheme.colorScheme.onSurfaceVariant
    }
    Surface(shape = CircleShape, color = color.copy(alpha = 0.14f), contentColor = MaterialTheme.colorScheme.onSurface) {
        Text(text, style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
    }
}

@Composable
private fun HistoryHeatmap(
    habit: HabitEntity,
    logs: List<HabitLogEntity>,
    today: LocalDate,
    selectedDate: LocalDate,
    onSelect: (LocalDate) -> Unit
) {
    val tint = Color(habit.colorArgb)
    val weekStart = com.future.life.domain.DateUtils.startOfWeek(today)
    val weeks = (4 downTo 0).map { weekStart.minusWeeks(it.toLong()) }
    FutureCard {
        Text("Last five weeks", style = MaterialTheme.typography.titleLarge)
        Spacer(Modifier.height(4.dp))
        Text("Tap any day to view or edit that check-in.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            listOf("M", "T", "W", "T", "F", "S", "S").forEach { label ->
                Text(
                    label,
                    modifier = Modifier.weight(1f),
                    textAlign = TextAlign.Center,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(4.dp))
        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
            weeks.forEach { start ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (offset in 0..6) {
                        val date = start.plusDays(offset.toLong())
                        val state = HabitMath.dayState(habit, logs, date, today)
                        val selected = date == selectedDate
                        val future = date.isAfter(today)
                        val cellColor: Color = when {
                            future -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f)
                            else -> when (state) {
                                HabitDayState.COMPLETED -> tint
                                HabitDayState.SKIPPED -> MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f)
                                HabitDayState.MISSED -> MaterialTheme.colorScheme.errorContainer
                                HabitDayState.PARTIAL -> tint.copy(alpha = 0.35f)
                                HabitDayState.PENDING -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f)
                                HabitDayState.NOT_DUE -> MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.22f)
                            }
                        }
                        val textColor: Color = when {
                            future -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                            state == HabitDayState.COMPLETED -> MaterialTheme.colorScheme.onPrimary
                            state == HabitDayState.MISSED -> MaterialTheme.colorScheme.onErrorContainer
                            state == HabitDayState.NOT_DUE || state == HabitDayState.SKIPPED -> MaterialTheme.colorScheme.onSurfaceVariant
                            else -> MaterialTheme.colorScheme.onSurface
                        }
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(38.dp)
                                .clip(RoundedCornerShape(9.dp))
                                .background(cellColor)
                                .then(if (selected) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, RoundedCornerShape(9.dp)) else Modifier)
                                .clickable(enabled = !future) { onSelect(date) },
                            contentAlignment = Alignment.Center
                        ) {
                            Text(date.dayOfMonth.toString(), style = MaterialTheme.typography.labelSmall, color = textColor, fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal)
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp), verticalAlignment = Alignment.CenterVertically) {
            LegendDot(tint, "Complete")
            LegendDot(tint.copy(alpha = 0.35f), "Partial")
            LegendDot(MaterialTheme.colorScheme.secondary.copy(alpha = 0.55f), "Skipped")
            LegendDot(MaterialTheme.colorScheme.errorContainer, "Missed")
        }
    }
}

@Composable
private fun LegendDot(color: Color, label: String) {
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(Modifier.size(9.dp).background(color, CircleShape))
        Spacer(Modifier.width(5.dp))
        Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
