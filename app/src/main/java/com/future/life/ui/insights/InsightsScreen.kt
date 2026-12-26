package com.future.life.ui.insights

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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.future.life.domain.DateUtils
import com.future.life.domain.HabitMath
import com.future.life.domain.StatsMath
import com.future.life.ui.FutureViewModel
import com.future.life.ui.components.BarChart
import com.future.life.ui.components.FutureCard
import com.future.life.ui.components.FutureTopBar
import com.future.life.ui.components.SectionHeader
import com.future.life.ui.components.SegmentedControl
import com.future.life.ui.components.StatTile
import com.future.life.ui.theme.LocalFutureChartColors
import java.time.LocalDate
import kotlin.math.roundToInt

private enum class InsightMetric(val label: String, val caption: String) {
    FOCUS("Focus", "Minutes of focused sessions per day"),
    TASKS("Tasks", "Tasks completed per day"),
    HABITS("Habits", "Percentage of due habits completed per day")
}

@Composable
fun InsightsScreen(vm: FutureViewModel, onBack: () -> Unit) {
    val habits by vm.habits.collectAsStateWithLifecycle()
    val habitLogs by vm.habitLogs.collectAsStateWithLifecycle()
    val tasks by vm.tasks.collectAsStateWithLifecycle()
    val focusSessions by vm.focusSessions.collectAsStateWithLifecycle()

    val today = remember { LocalDate.now() }
    val zone = remember { DateUtils.zone() }
    var rangeDays by remember { mutableStateOf(30) }
    var metric by remember { mutableStateOf(InsightMetric.FOCUS) }

    val from = remember(rangeDays, today) { today.minusDays((rangeDays - 1).toLong()) }
    val stats = remember(from, today, habits, habitLogs, tasks, focusSessions) {
        StatsMath.rangeStats(from, today, habits, habitLogs, tasks, focusSessions, zone)
    }
    val ranges = listOf(7, 30, 90)
    val habitRows = remember(stats, habits, habitLogs, from, today) {
        habits.filter { h -> !h.archived || habitLogs.any { it.habitId == h.id && it.date in from.toEpochDay()..today.toEpochDay() } }
            .map { habit ->
                val (expected, actual) = HabitMath.expectedAndActual(habit, habitLogs, from, today, today, zone)
                Triple(habit, expected, actual)
            }
            .filter { it.second > 0 || it.third > 0 }
            .sortedByDescending { if (it.second == 0) 0f else it.third.toFloat() / it.second }
    }

    val chartColors = LocalFutureChartColors.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "top") {
            FutureTopBar(
                title = "Insights",
                subtitle = "Patterns from your own data, kept on this device",
                onBack = onBack
            )
        }

        item(key = "range") {
            SegmentedControl(
                options = listOf("7 days", "30 days", "90 days"),
                selectedIndex = ranges.indexOf(rangeDays),
                onSelect = { rangeDays = ranges[it] }
            )
        }

        item(key = "tiles") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile(
                        label = "Habit consistency",
                        value = stats.habitConsistency?.let { "${(it * 100).roundToInt()}%" } ?: "—",
                        caption = "completed vs due",
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        label = "Tasks completed",
                        value = stats.tasksCompleted.toString(),
                        caption = "in this range",
                        tint = chartColors[1],
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile(
                        label = "Focus time",
                        value = DateUtils.humanDuration(stats.focusMinutes),
                        caption = "${stats.focusSessionCount} session${if (stats.focusSessionCount == 1) "" else "s"}",
                        tint = chartColors[2],
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        label = "Study minutes",
                        value = stats.studyMinutes.toString(),
                        caption = "focused in Study",
                        tint = chartColors[3],
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    StatTile(
                        label = "Exercise sessions",
                        value = stats.exerciseSessions.toString(),
                        caption = "Fitness habits done",
                        tint = chartColors[4],
                        modifier = Modifier.weight(1f)
                    )
                    StatTile(
                        label = "Productive days",
                        value = "${stats.productiveDays} of ${stats.totalDays}",
                        caption = "habits, tasks, or focus",
                        tint = chartColors[5],
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        item(key = "chart") {
            FutureCard {
                Text("Activity over time", style = MaterialTheme.typography.titleMedium)
                Spacer(Modifier.height(10.dp))
                SegmentedControl(
                    options = InsightMetric.entries.map { it.label },
                    selectedIndex = InsightMetric.entries.indexOf(metric),
                    onSelect = { metric = InsightMetric.entries[it] }
                )
                Spacer(Modifier.height(8.dp))
                Text(metric.caption, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(12.dp))
                val values = stats.series.map { day ->
                    when (metric) {
                        InsightMetric.FOCUS -> day.focusMinutes.toFloat()
                        InsightMetric.TASKS -> day.tasksCompleted.toFloat()
                        InsightMetric.HABITS -> if (day.habitsDue == 0) 0f else (day.habitsCompleted * 100f / day.habitsDue)
                    }
                }
                val labelStep = when {
                    stats.series.size <= 7 -> 1
                    stats.series.size <= 30 -> 5
                    else -> 15
                }
                val labels = stats.series.mapIndexed { index, day ->
                    val isLast = index == stats.series.lastIndex
                    if (isLast || index % labelStep == 0) {
                        if (stats.series.size <= 7) DateUtils.formatWeekdayNarrow(day.date) else DateUtils.formatDayNumber(day.date)
                    } else ""
                }
                val chartColor = when (metric) {
                    InsightMetric.FOCUS -> chartColors[2]
                    InsightMetric.TASKS -> chartColors[1]
                    InsightMetric.HABITS -> MaterialTheme.colorScheme.primary
                }
                if (values.all { it == 0f }) {
                    Text(
                        "No ${metric.label.lowercase()} activity in this range yet. Your chart will fill in as you log days.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    BarChart(
                        values = values,
                        labels = labels,
                        color = chartColor,
                        highlightIndex = stats.series.lastIndex,
                        height = 148.dp
                    )
                }
            }
        }

        item(key = "summary") {
            FutureCard(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)) {
                Text("In short", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onPrimaryContainer)
                Spacer(Modifier.height(4.dp))
                Text(
                    StatsMath.miniSummary(stats),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onPrimaryContainer
                )
            }
        }

        if (habitRows.isNotEmpty()) {
            item(key = "habit_header") {
                SectionHeader(title = "Habit consistency", subtitle = "Completed checks against what was due in this range")
            }
            items(habitRows.size, key = { "habit_row_${habitRows[it].first.id}" }) { index ->
                val (habit, expected, actual) = habitRows[index]
                val rate = if (expected == 0) 0f else (actual.toFloat() / expected).coerceIn(0f, 1f)
                val habitColor = Color(habit.colorArgb)
                FutureCard(contentPadding = PaddingValues(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(habit.name, style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        Spacer(Modifier.width(8.dp))
                        Text("${actual} / ${expected}", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.height(8.dp))
                    Box(
                        Modifier
                            .fillMaxWidth()
                            .height(6.dp)
                            .clip(RoundedCornerShape(3.dp))
                            .background(MaterialTheme.colorScheme.surfaceVariant)
                    ) {
                        Box(
                            Modifier
                                .fillMaxWidth(rate.coerceAtLeast(if (actual > 0) 0.02f else 0f))
                                .height(6.dp)
                                .clip(RoundedCornerShape(3.dp))
                                .background(habitColor)
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        if (expected == 0) "No scheduled days in this range" else "${(rate * 100).roundToInt()}% consistent",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}
