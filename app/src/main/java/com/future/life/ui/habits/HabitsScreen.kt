package com.future.life.ui.habits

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Restore
import androidx.compose.material.icons.rounded.SelfImprovement
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.future.life.data.db.HabitEntity
import com.future.life.data.db.HabitLogEntity
import com.future.life.domain.DayMask
import com.future.life.domain.HabitFrequency
import com.future.life.domain.HabitMath
import com.future.life.domain.HabitType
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
import com.future.life.ui.components.PrimaryButton
import com.future.life.ui.components.ProgressRing
import com.future.life.ui.components.SecondaryButton
import com.future.life.ui.components.SegmentedControl
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.SkipNext
import com.future.life.ui.components.FeedbackEngine
import com.future.life.ui.components.SwipeActionRow
import com.future.life.ui.components.WeekStrip
import com.future.life.ui.theme.FutureMotion
import com.future.life.ui.theme.FutureRadii
import com.future.life.ui.theme.LocalFutureHaptics
import com.future.life.ui.theme.LocalFutureIsDark
import com.future.life.ui.theme.LocalFutureSounds
import com.future.life.ui.theme.ensureContrast
import androidx.compose.ui.platform.LocalContext
import java.time.LocalDate
import kotlin.math.roundToInt

@Composable
fun HabitsScreen(vm: FutureViewModel, onNavigate: (String) -> Unit) {
    val habits by vm.habits.collectAsStateWithLifecycle()
    val logs by vm.habitLogs.collectAsStateWithLifecycle()
    val today = remember { LocalDate.now() }
    var tab by rememberSaveable { mutableIntStateOf(0) }
    var selectedEpoch by rememberSaveable { mutableLongStateOf(today.toEpochDay()) }
    val selectedDate = LocalDate.ofEpochDay(selectedEpoch)

    val active = habits.filter { !it.archived }
    val archived = habits.filter { it.archived }
    val context = LocalContext.current
    val hapticsEnabled = LocalFutureHaptics.current
    val soundsEnabled = LocalFutureSounds.current

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            FutureTopBar(
                title = "Habits",
                subtitle = "Daily protocols. Tracked.",
                actions = {
                    FutureIconButton(Icons.Rounded.Add, "New habit", onClick = { onNavigate(Routes.habitEdit(0)) })
                }
            )
        }
        item {
            SegmentedControl(
                options = listOf("Today", "All habits", "Archived"),
                selectedIndex = tab,
                onSelect = { tab = it }
            )
        }

        if (tab == 0) {
            val due = active.filter { HabitMath.isDueOn(it, selectedDate, logs, today) }
            val doneCount = due.count { h -> logs.any { it.habitId == h.id && it.date == selectedDate.toEpochDay() && it.completed } }
            item(key = "today_hero") {
                TodayHabitHero(habits = active, logs = logs, today = today)
            }
            item(key = "week_strip") {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.surface,
                    border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
                ) {
                    WeekStrip(
                        selectedDate = selectedDate,
                        onDateSelected = { selectedEpoch = it.toEpochDay() },
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }
            if (due.isEmpty()) {
                item(key = "today_empty") {
                    if (active.isEmpty()) {
                        EmptyState(
                            icon = Icons.Rounded.AutoAwesome,
                            title = "No protocols yet",
                            message = "Add a recurring habit to lock in daily execution.",
                            actionLabel = "Create a habit",
                            onAction = { onNavigate(Routes.habitEdit(0)) }
                        )
                    } else {
                        FutureCard {
                            Text(
                                if (selectedDate == today) "Nothing scheduled for today. Clear deck." else "No habits scheduled on ${com.future.life.domain.DateUtils.relativeDayLabel(selectedDate).lowercase()}.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            } else {
                item(key = "today_label") {
                    Row(Modifier.fillMaxWidth().padding(top = 2.dp), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(
                            if (selectedDate == today) "Today's check-ins" else com.future.life.domain.DateUtils.relativeDayLabel(selectedDate),
                            style = MaterialTheme.typography.titleLarge
                        )
                        Text("$doneCount of ${due.size} done", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                items(due, key = { "due_${it.id}" }) { habit ->
                    val log = logs.firstOrNull { it.habitId == habit.id && it.date == selectedDate.toEpochDay() }
                    val step = if (habit.type == HabitType.DURATION && habit.targetValue >= 10.0) 5.0 else 1.0
                    val streak = HabitMath.currentStreak(habit, logs, today)
                    Box(Modifier.animateItem(placementSpec = FutureMotion.settle())) {
                        SwipeActionRow(
                            onSwipeRight = {
                                val cue = if (log?.completed == true) FeedbackEngine.Cue.TICK
                                    else if (streak >= 6) FeedbackEngine.Cue.MILESTONE
                                    else FeedbackEngine.Cue.COMPLETE
                                FeedbackEngine.play(context, cue, hapticsEnabled, soundsEnabled)
                                vm.toggleHabit(habit, selectedDate)
                            },
                            swipeRightLabel = if (log?.completed == true) "Undo ${habit.name}" else "Complete ${habit.name}",
                            onSwipeLeft = {
                                val skipping = log?.skipped != true
                                FeedbackEngine.play(
                                    context,
                                    if (skipping) FeedbackEngine.Cue.SNOOZE else FeedbackEngine.Cue.TICK,
                                    hapticsEnabled,
                                    soundsEnabled
                                )
                                vm.setHabitSkipped(habit, selectedDate, skipping)
                            },
                            swipeLeftLabel = if (log?.skipped == true) "Unskip ${habit.name}" else "Skip ${habit.name}",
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
                                        if (isRight) Icons.Rounded.Check else Icons.Rounded.SkipNext,
                                        contentDescription = null,
                                        tint = fg,
                                        modifier = Modifier.size(18.dp)
                                    )
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        if (isRight) "Done" else "Skip",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = fg
                                    )
                                }
                            }
                        ) {
                            TodayHabitCard(
                                habit = habit,
                                logs = logs,
                                selectedDate = selectedDate,
                                today = today,
                                milestone = streak >= 6,
                                onToggle = { vm.toggleHabit(habit, selectedDate) },
                                onIncrement = {
                                    val next = (log?.value ?: 0.0) + step
                                    val cue = if (next >= habit.targetValue) FeedbackEngine.Cue.COMPLETE else FeedbackEngine.Cue.TICK
                                    FeedbackEngine.play(context, cue, hapticsEnabled, soundsEnabled)
                                    vm.saveHabitLog(habit, selectedDate, next, skipped = false, missed = false, note = log?.note.orEmpty())
                                },
                                onOpen = { onNavigate(Routes.habit(habit.id)) }
                            )
                        }
                    }
                }
            }
            if (active.isNotEmpty() && active.size < 3) {
                item(key = "suggestions") {
                    HabitSuggestions(
                        existingNames = active.map { it.name.lowercase() }.toSet(),
                        onCreate = { habit -> vm.saveHabit(habit, successMessage = "${habit.name} added") }
                    )
                }
            }
        }

        if (tab == 1) {
            if (active.isEmpty()) {
                item(key = "all_empty") {
                    Column {
                        EmptyState(
                            icon = Icons.Rounded.SelfImprovement,
                            title = "No habits yet",
                            message = "Create your first habit, or borrow a simple idea below to get moving.",
                            actionLabel = "Create a habit",
                            onAction = { onNavigate(Routes.habitEdit(0)) }
                        )
                        HabitSuggestions(
                            existingNames = emptySet(),
                            onCreate = { habit -> vm.saveHabit(habit, successMessage = "${habit.name} added") }
                        )
                    }
                }
            } else {
                items(active, key = { "all_${it.id}" }) { habit ->
                    AllHabitCard(habit = habit, logs = logs, today = today, onOpen = { onNavigate(Routes.habit(habit.id)) })
                }
            }
        }

        if (tab == 2) {
            if (archived.isEmpty()) {
                item(key = "archived_empty") {
                    EmptyState(
                        icon = Icons.Rounded.Restore,
                        title = "Nothing archived",
                        message = "Habits you archive will live here with their history kept intact, ready to restore whenever you like."
                    )
                }
            } else {
                items(archived, key = { "archived_${it.id}" }) { habit ->
                    FutureCard(onClick = { onNavigate(Routes.habit(habit.id)) }) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconBadge(Icons.Rounded.AutoAwesome, tint = Color(habit.colorArgb).copy(alpha = 0.75f), size = 40.dp)
                            Spacer(Modifier.width(12.dp))
                            Column(Modifier.weight(1f)) {
                                Text(habit.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${habit.category} · ${scheduleSummary(habit)}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
                            }
                            Surface(
                                onClick = { vm.setHabitArchived(habit, false) },
                                shape = CircleShape,
                                color = MaterialTheme.colorScheme.primaryContainer,
                                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                            ) {
                                Text("Restore", style = MaterialTheme.typography.labelMedium, modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TodayHabitHero(habits: List<HabitEntity>, logs: List<HabitLogEntity>, today: LocalDate) {
    val due = habits.filter { HabitMath.isDueOn(it, today, logs, today) }
    val done = due.count { h -> logs.any { it.habitId == h.id && it.date == today.toEpochDay() && it.completed } }
    val progress = if (due.isEmpty()) 0f else done.toFloat() / due.size
    val weekStart = com.future.life.domain.DateUtils.startOfWeek(today)
    val weekLogs = logs.count { log -> log.completed && log.date in weekStart.toEpochDay()..(weekStart.toEpochDay() + 6) && habits.any { it.id == log.habitId } }
    FutureCard {
        Row(verticalAlignment = Alignment.CenterVertically) {
            ProgressRing(progress = progress, modifier = Modifier.size(82.dp), strokeWidth = 8.dp) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("$done", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface)
                    Text("of ${due.size}", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.width(16.dp))
            Column(Modifier.weight(1f)) {
                Text("Today's rhythm", style = MaterialTheme.typography.titleLarge)
                Spacer(Modifier.height(3.dp))
                Text(
                    when {
                        due.isEmpty() -> "Nothing scheduled — a little breathing room."
                        progress >= 1f -> "All protocols cleared. Ready."
                        done == 0 -> "One small check-in is enough to begin."
                        else -> "${due.size - done} still waiting. No rush."
                    },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(8.dp))
                Text("$weekLogs check-ins completed this week", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
            }
        }
    }
}

@Composable
private fun TodayHabitCard(
    habit: HabitEntity,
    logs: List<HabitLogEntity>,
    selectedDate: LocalDate,
    today: LocalDate,
    milestone: Boolean = false,
    onToggle: () -> Unit,
    onIncrement: () -> Unit,
    onOpen: () -> Unit
) {
    val log = logs.firstOrNull { it.habitId == habit.id && it.date == selectedDate.toEpochDay() }
    val done = log?.completed == true
    val (progressValue, progressTarget) = HabitMath.periodProgress(habit, logs, selectedDate)
    val fraction = if (progressTarget <= 0.0) 0f else (progressValue / progressTarget).coerceIn(0.0, 1.0).toFloat()
    val isFuture = selectedDate.isAfter(today)
    val tint = ensureContrast(
        Color(habit.colorArgb),
        MaterialTheme.colorScheme.surface,
        4.5f,
        LocalFutureIsDark.current
    )
    val stepLabel = if (habit.type == HabitType.DURATION && habit.targetValue >= 10.0) "+5" else "+1"

    FutureCard(onClick = onOpen, contentPadding = PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            if (isFuture) {
                IconBadge(Icons.Rounded.AutoAwesome, tint = tint, size = 42.dp)
            } else {
                FutureCheckbox(checked = done, onCheckedChange = { onToggle() }, color = tint, milestone = milestone)
            }
            Spacer(Modifier.width(6.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    habit.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = if (done) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(2.dp))
                Text(
                    buildString {
                        append(habit.category)
                        when {
                            habit.frequency == HabitFrequency.TIMES_PER_WEEK -> append(" · ${HabitMath.formatValue(progressValue)} of ${habit.timesPerWeek} this week")
                            habit.type != HabitType.BOOLEAN -> append(" · ${HabitMath.formatValue(progressValue)} / ${HabitMath.formatTarget(habit)}")
                            habit.frequency == HabitFrequency.SPECIFIC_DAYS -> append(" · ${DayMask.summary(habit.daysMask)}")
                        }
                        if (log?.skipped == true) append(" · Skipped")
                        if (log?.missed == true) append(" · Missed")
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (habit.type != HabitType.BOOLEAN && habit.frequency != HabitFrequency.TIMES_PER_WEEK) {
                    Spacer(Modifier.height(8.dp))
                    Box(
                        Modifier.fillMaxWidth().height(5.dp).background(MaterialTheme.colorScheme.surfaceVariant, CircleShape)
                    ) {
                        Box(
                            Modifier.fillMaxWidth(fraction).height(5.dp).background(tint, CircleShape)
                        )
                    }
                }
            }
            Spacer(Modifier.width(8.dp))
            if (isFuture) {
                CategoryChip("Upcoming", MaterialTheme.colorScheme.onSurfaceVariant)
            } else if (habit.type != HabitType.BOOLEAN) {
                PillChip(
                    text = stepLabel,
                    selected = done,
                    onClick = onIncrement
                )
            } else {
                CategoryChip(habit.category, tint)
            }
        }
    }
}

@Composable
private fun AllHabitCard(habit: HabitEntity, logs: List<HabitLogEntity>, today: LocalDate, onOpen: () -> Unit) {
    val streak = HabitMath.currentStreak(habit, logs, today)
    FutureCard(onClick = onOpen, contentPadding = PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(Icons.Rounded.AutoAwesome, tint = Color(habit.colorArgb), size = 42.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(habit.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Spacer(Modifier.height(2.dp))
                Text(
                    "${scheduleSummary(habit)} · ${HabitMath.formatTarget(habit)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (streak > 0) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "$streak ${if (habit.frequency == HabitFrequency.TIMES_PER_WEEK) "week" else "day"} streak",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(habit.colorArgb),
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
            Column(horizontalAlignment = Alignment.End) {
                if (habit.reminderEnabled) {
                    Icon(Icons.Rounded.NotificationsActive, contentDescription = "Reminder set", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.height(4.dp))
                }
                CategoryChip(habit.category, Color(habit.colorArgb))
            }
        }
    }
}

@Composable
private fun HabitSuggestions(existingNames: Set<String>, onCreate: (HabitEntity) -> Unit) {
    val suggestions = listOf(
        HabitEntity(
            name = "Drink water",
            category = "Health",
            type = HabitType.NUMERICAL,
            targetValue = 8.0,
            unit = "glasses",
            colorArgb = 0xFF3F6C8E.toInt(),
            description = "Stay gently hydrated through the day."
        ),
        HabitEntity(
            name = "Read 10 pages",
            category = "Learning",
            type = HabitType.NUMERICAL,
            targetValue = 10.0,
            unit = "pages",
            colorArgb = 0xFFB86B3D.toInt(),
            description = "A few pages a day add up to a shelf of ideas."
        ),
        HabitEntity(
            name = "Morning stretch",
            category = "Fitness",
            type = HabitType.BOOLEAN,
            targetValue = 1.0,
            colorArgb = 0xFF2F5D50.toInt(),
            description = "Five unhurried minutes to wake up your body."
        )
    ).filter { it.name.lowercase() !in existingNames }
    if (suggestions.isEmpty()) return
    Column {
        Text("STARTER PROTOCOLS", style = MaterialTheme.typography.labelSmall, letterSpacing = 1.4.sp, color = MaterialTheme.colorScheme.onSurfaceVariant)
        Spacer(Modifier.height(8.dp))
        suggestions.forEach { suggestion ->
            Surface(
                onClick = { onCreate(suggestion) },
                modifier = Modifier.fillMaxWidth().padding(bottom = 8.dp),
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.surface,
                border = androidx.compose.foundation.BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
            ) {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically) {
                    IconBadge(Icons.Rounded.AutoAwesome, tint = Color(suggestion.colorArgb), size = 36.dp)
                    Spacer(Modifier.width(12.dp))
                    Column(Modifier.weight(1f)) {
                        Text(suggestion.name, style = MaterialTheme.typography.titleSmall)
                        Text("${habitTypeLabel(suggestion)} · ${suggestion.category}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Text("+ Add", style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }
}

private fun habitTypeLabel(habit: HabitEntity): String = when (habit.type) {
    HabitType.BOOLEAN -> "Yes / No"
    else -> HabitMath.formatTarget(habit)
}

fun scheduleSummary(habit: HabitEntity): String = when (habit.frequency) {
    HabitFrequency.DAILY -> "Every day"
    HabitFrequency.SPECIFIC_DAYS -> DayMask.summary(habit.daysMask)
    HabitFrequency.TIMES_PER_WEEK -> "${habit.timesPerWeek}× per week"
}
