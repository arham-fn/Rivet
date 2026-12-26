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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.StickyNote2
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.future.life.data.db.GoalEntity
import com.future.life.data.db.MilestoneEntity
import com.future.life.data.db.TrackerEntity
import com.future.life.domain.DateUtils
import com.future.life.domain.GoalMath
import com.future.life.domain.GoalStatus
import com.future.life.domain.HabitMath
import com.future.life.domain.StatsMath
import com.future.life.ui.FutureViewModel
import com.future.life.ui.Routes
import com.future.life.ui.components.CategoryChip
import com.future.life.ui.components.EmptyState
import com.future.life.ui.components.FutureCard
import com.future.life.ui.components.FutureIconButton
import com.future.life.ui.components.FutureTopBar
import com.future.life.ui.components.IconBadge
import com.future.life.ui.components.PillChip
import com.future.life.ui.components.SectionHeader
import com.future.life.ui.components.StatTile
import java.time.LocalDate
import kotlin.math.roundToInt

@Composable
fun LifeScreen(vm: FutureViewModel, onNavigate: (String) -> Unit) {
    val goals by vm.goals.collectAsStateWithLifecycle()
    val milestones by vm.milestones.collectAsStateWithLifecycle()
    val trackers by vm.trackers.collectAsStateWithLifecycle()
    val trackerEntries by vm.trackerEntries.collectAsStateWithLifecycle()
    val notes by vm.notes.collectAsStateWithLifecycle()
    val sessions by vm.focusSessions.collectAsStateWithLifecycle()
    val today = remember { LocalDate.now() }
    val weekStart = remember(today) { DateUtils.startOfWeek(today) }
    var showArchivedGoals by remember { mutableStateOf(false) }
    var showArchivedTrackers by remember { mutableStateOf(false) }

    val activeGoals = goals.filter { it.status == GoalStatus.ACTIVE }
    val otherGoals = goals.filter { it.status != GoalStatus.ACTIVE }
    val archivedGoalCount = otherGoals.count { it.status == GoalStatus.ARCHIVED }
    val visibleGoals = if (showArchivedGoals) goals else goals.filter { it.status != GoalStatus.ARCHIVED }

    val activeTrackers = trackers.filter { !it.archived }
    val archivedTrackers = trackers.filter { it.archived }
    val visibleTrackers = if (showArchivedTrackers) trackers else activeTrackers

    val focusWeekMin = StatsMath.focusMinutes(sessions, weekStart, today)
    val recentNotes = notes.take(3)

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        item(key = "top") {
            FutureTopBar(
                title = "Life",
                subtitle = "The bigger picture, kept close",
                actions = {
                    FutureIconButton(Icons.Rounded.Settings, "Settings", onClick = { onNavigate(Routes.SETTINGS) })
                }
            )
        }

        item(key = "overview") {
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                StatTile(
                    label = "Goals",
                    value = activeGoals.size.toString(),
                    caption = if (activeGoals.isEmpty()) "none active" else "active",
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    label = "Trackers",
                    value = activeTrackers.size.toString(),
                    caption = "being logged",
                    modifier = Modifier.weight(1f),
                    tint = MaterialTheme.colorScheme.secondary
                )
                StatTile(
                    label = "Focus",
                    value = if (focusWeekMin == 0) "0m" else DateUtils.humanDuration(focusWeekMin),
                    caption = "this week",
                    modifier = Modifier.weight(1f),
                    tint = MaterialTheme.colorScheme.tertiary
                )
            }
        }

        item(key = "shortcuts") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LifeShortcut(Icons.Rounded.StickyNote2, "Notes", "${notes.size} saved", Modifier.weight(1f)) { onNavigate(Routes.NOTES) }
                    LifeShortcut(Icons.Rounded.Insights, "Insights", "Trends & stats", Modifier.weight(1f)) { onNavigate(Routes.INSIGHTS) }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LifeShortcut(Icons.Rounded.Repeat, "Routines", "Reusable days", Modifier.weight(1f)) { onNavigate(Routes.ROUTINES) }
                    LifeShortcut(Icons.Rounded.Timer, "Focus", "Start a session", Modifier.weight(1f)) { onNavigate(Routes.FOCUS) }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    LifeShortcut(Icons.Rounded.CalendarMonth, "Calendar", "Events & dates", Modifier.weight(1f)) { onNavigate(Routes.CALENDAR) }
                    LifeShortcut(Icons.Rounded.Flag, "Goals", "${activeGoals.size} active", Modifier.weight(1f)) { onNavigate(Routes.goalEdit(0L)) }
                }
            }
        }

        item(key = "goals_header") {
            SectionHeader(
                title = "Goals",
                subtitle = if (goals.isEmpty()) "What are you moving toward?" else "${activeGoals.size} active · ${otherGoals.count { it.status == GoalStatus.COMPLETED }} completed",
                actionLabel = "New goal",
                onAction = { onNavigate(Routes.goalEdit(0L)) }
            )
        }

        if (visibleGoals.isEmpty()) {
            item(key = "goals_empty") {
                FutureCard {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        IconBadge(Icons.Rounded.Flag, tint = MaterialTheme.colorScheme.primary, size = 52.dp)
                        Spacer(Modifier.height(10.dp))
                        Text(if (goals.isEmpty()) "No goals yet" else "No active goals", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Set a direction, break it into milestones, and watch the progress add up.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                        Spacer(Modifier.height(12.dp))
                        PillChip(text = "Create a goal", selected = true, leadingIcon = Icons.Rounded.Add, onClick = { onNavigate(Routes.goalEdit(0L)) })
                    }
                }
            }
        } else {
            items(visibleGoals.size, key = { "goal_${visibleGoals[it].id}" }) { index ->
                val goal = visibleGoals[index]
                GoalSummaryCard(
                    goal = goal,
                    milestones = milestones.filter { it.goalId == goal.id },
                    today = today,
                    onClick = { onNavigate(Routes.goal(goal.id)) }
                )
            }
        }

        if (archivedGoalCount > 0) {
            item(key = "goals_archive_toggle") {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    PillChip(
                        text = if (showArchivedGoals) "Hide archived goals" else "Show archived goals ($archivedGoalCount)",
                        selected = showArchivedGoals,
                        onClick = { showArchivedGoals = !showArchivedGoals }
                    )
                }
            }
        }

        item(key = "trackers_header") {
            SectionHeader(
                title = "Trackers",
                subtitle = if (trackers.isEmpty()) "Custom numbers worth watching" else "${activeTrackers.size} active",
                actionLabel = "New tracker",
                onAction = { onNavigate(Routes.trackerEdit(0L)) }
            )
        }

        if (visibleTrackers.isEmpty()) {
            item(key = "trackers_empty") {
                FutureCard {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        IconBadge(Icons.Rounded.ShowChart, tint = MaterialTheme.colorScheme.secondary, size = 52.dp)
                        Spacer(Modifier.height(10.dp))
                        Text(if (trackers.isEmpty()) "No trackers yet" else "No active trackers", style = MaterialTheme.typography.titleMedium)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Create your own trackers — water, pages read, savings, anything with a number and a target.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                        Spacer(Modifier.height(12.dp))
                        PillChip(text = "Create a tracker", selected = true, leadingIcon = Icons.Rounded.Add, onClick = { onNavigate(Routes.trackerEdit(0L)) })
                    }
                }
            }
        } else {
            items(visibleTrackers.size, key = { "tracker_${visibleTrackers[it].id}" }) { index ->
                val tracker = visibleTrackers[index]
                val entries = trackerEntries.filter { it.trackerId == tracker.id }
                val sum = StatsMath.trackerPeriodSum(entries, tracker.id, tracker.frequency, today)
                val progress = StatsMath.trackerPeriodProgress(tracker.id, tracker.targetValue, entries, tracker.frequency, today)
                val color = Color(tracker.colorArgb)
                FutureCard(onClick = { onNavigate(Routes.tracker(tracker.id)) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconBadge(Icons.Rounded.ShowChart, tint = color, size = 38.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(tracker.name, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                                if (tracker.archived) CategoryChip("Archived", MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text(
                                "${HabitMath.formatValue(sum)} / ${HabitMath.formatValue(tracker.targetValue)} ${tracker.unit} · ${tracker.frequency.unitLabel}".trim(),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Text("${(progress * 100).roundToInt()}%", style = MaterialTheme.typography.titleMedium, color = color)
                    }
                    Spacer(Modifier.height(10.dp))
                    Box(Modifier.fillMaxWidth().height(7.dp).background(MaterialTheme.colorScheme.surfaceVariant, CircleShape)) {
                        Box(Modifier.fillMaxWidth(progress.coerceIn(0f, 1f)).height(7.dp).background(color, CircleShape))
                    }
                }
            }
        }

        if (archivedTrackers.isNotEmpty()) {
            item(key = "trackers_archive_toggle") {
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.Center) {
                    PillChip(
                        text = if (showArchivedTrackers) "Hide archived trackers" else "Show archived trackers (${archivedTrackers.size})",
                        selected = showArchivedTrackers,
                        onClick = { showArchivedTrackers = !showArchivedTrackers }
                    )
                }
            }
        }

        item(key = "notes_header") {
            SectionHeader(
                title = "Notes & journal",
                subtitle = if (notes.isEmpty()) "A place for loose thoughts" else "${notes.size} note${if (notes.size == 1) "" else "s"}",
                actionLabel = "Open notes",
                onAction = { onNavigate(Routes.NOTES) }
            )
        }

        if (recentNotes.isEmpty()) {
            item(key = "notes_empty") {
                EmptyState(
                    icon = Icons.Rounded.StickyNote2,
                    title = "Nothing written yet",
                    message = "Capture an idea, a reflection, or something you don't want to forget.",
                    actionLabel = "Write a note",
                    onAction = { onNavigate(Routes.noteEdit(0L)) }
                )
            }
        } else {
            items(recentNotes.size, key = { "note_${recentNotes[it].id}" }) { index ->
                val note = recentNotes[index]
                FutureCard(onClick = { onNavigate(Routes.noteEdit(note.id)) }, contentPadding = PaddingValues(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(note.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                note.content.ifBlank { "Empty note" },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        CategoryChip(note.category, MaterialTheme.colorScheme.tertiary)
                    }
                }
            }
        }
    }
}

@Composable
private fun LifeShortcut(icon: ImageVector, title: String, subtitle: String, modifier: Modifier = Modifier, onClick: () -> Unit) {
    FutureCard(onClick = onClick, modifier = modifier, contentPadding = PaddingValues(14.dp)) {
        IconBadge(icon, tint = MaterialTheme.colorScheme.primary, size = 36.dp)
        Spacer(Modifier.height(10.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, maxLines = 1)
        Text(subtitle, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
    }
}

@Composable
fun GoalSummaryCard(goal: GoalEntity, milestones: List<MilestoneEntity>, today: LocalDate, onClick: () -> Unit) {
    val color = Color(goal.colorArgb)
    val progress = GoalMath.progress(goal, milestones)
    val daysLeft = GoalMath.daysRemaining(goal, today)
    FutureCard(onClick = onClick) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconBadge(Icons.Rounded.Flag, tint = color, size = 38.dp)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    goal.title,
                    style = MaterialTheme.typography.titleMedium,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = if (goal.status == GoalStatus.ARCHIVED) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.onSurface
                )
                Spacer(Modifier.height(4.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                    CategoryChip(goal.category, color)
                    if (goal.status == GoalStatus.COMPLETED) CategoryChip("Completed", MaterialTheme.colorScheme.primary)
                    if (goal.status == GoalStatus.ARCHIVED) CategoryChip("Archived", MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
            Spacer(Modifier.width(8.dp))
            Text("$progress%", style = MaterialTheme.typography.headlineSmall, color = color)
        }
        Spacer(Modifier.height(10.dp))
        Box(Modifier.fillMaxWidth().height(8.dp).background(MaterialTheme.colorScheme.surfaceVariant, CircleShape)) {
            Box(Modifier.fillMaxWidth((progress / 100f).coerceIn(0f, 1f)).height(8.dp).background(color, CircleShape))
        }
        Spacer(Modifier.height(8.dp))
        val detail = buildString {
            if (milestones.isNotEmpty()) {
                append("${milestones.count { it.done }}/${milestones.size} milestones")
            } else {
                append("Manual progress")
            }
            when {
                goal.status == GoalStatus.COMPLETED -> append(" · Completed")
                goal.status == GoalStatus.ARCHIVED -> append(" · Archived")
                daysLeft == null -> Unit
                daysLeft < 0 -> append(" · ${-daysLeft} day${if (daysLeft == -1L) "" else "s"} past target")
                daysLeft == 0L -> append(" · Target is today")
                else -> append(" · $daysLeft day${if (daysLeft == 1L) "" else "s"} to go")
            }
        }
        Text(detail, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
    }
}
