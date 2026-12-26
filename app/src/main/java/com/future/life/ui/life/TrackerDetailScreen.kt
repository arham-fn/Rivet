package com.future.life.ui.life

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Archive
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.Unarchive
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.future.life.domain.DateUtils
import com.future.life.domain.HabitMath
import com.future.life.domain.StatsMath
import com.future.life.domain.TrackerFrequency
import com.future.life.ui.FutureViewModel
import com.future.life.ui.Routes
import com.future.life.ui.components.BarChart
import com.future.life.ui.components.ConfirmDialog
import com.future.life.ui.components.EmptyState
import com.future.life.ui.components.FutureCard
import com.future.life.ui.components.FutureIconButton
import com.future.life.ui.components.FutureTextField
import com.future.life.ui.components.FutureTopBar
import com.future.life.ui.components.PillChip
import com.future.life.ui.components.PrimaryButton
import com.future.life.ui.components.ProgressRing
import com.future.life.ui.components.SectionHeader
import com.future.life.ui.components.SecondaryButton
import java.time.LocalDate
import kotlin.math.roundToInt

@Composable
fun TrackerDetailScreen(vm: FutureViewModel, trackerId: Long, onBack: () -> Unit) {
    val trackers by vm.trackers.collectAsStateWithLifecycle()
    val allEntries by vm.trackerEntries.collectAsStateWithLifecycle()
    val tracker = trackers.firstOrNull { it.id == trackerId }

    if (tracker == null) {
        Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
            FutureTopBar(title = "Tracker", onBack = onBack)
            EmptyState(icon = Icons.Rounded.ShowChart, title = "Tracker not found", message = "This tracker may have been deleted.")
        }
        return
    }

    val today = remember { LocalDate.now() }
    val color = Color(tracker.colorArgb)
    val entries = allEntries.filter { it.trackerId == trackerId }.sortedByDescending { it.date }
    val todayEpoch = today.toEpochDay()
    val todayEntry = entries.firstOrNull { it.date == todayEpoch }
    val periodSum = StatsMath.trackerPeriodSum(entries, trackerId, tracker.frequency, today)
    val progress = StatsMath.trackerPeriodProgress(trackerId, tracker.targetValue, entries, tracker.frequency, today)
    val periodStart = StatsMath.trackerPeriodStart(tracker.frequency, today)

    var valueText by remember(trackerId) { mutableStateOf("") }
    var noteText by remember(trackerId) { mutableStateOf("") }
    var loadedInitial by remember(trackerId) { mutableStateOf(false) }
    var showDelete by remember { mutableStateOf(false) }

    LaunchedEffect(trackerId, todayEntry?.id, todayEntry?.updatedAt, loadedInitial) {
        if (!loadedInitial) {
            valueText = todayEntry?.let { HabitMath.formatValue(it.value) } ?: ""
            noteText = todayEntry?.note ?: ""
            loadedInitial = true
        }
    }

    if (showDelete) {
        ConfirmDialog(
            title = "Delete \"${tracker.name}\"?",
            message = "This permanently removes the tracker and all ${entries.size} logged entr${if (entries.size == 1) "y" else "ies"}.",
            onConfirm = {
                vm.deleteTracker(trackerId)
                onBack()
            },
            onDismiss = { showDelete = false }
        )
    }

    val parsedValue = valueText.trim().replace(',', '.').toDoubleOrNull()
    val valueValid = parsedValue != null && parsedValue >= 0.0

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "top") {
            FutureTopBar(
                title = "Tracker",
                subtitle = tracker.frequency.label + " target",
                onBack = onBack,
                actions = {
                    FutureIconButton(Icons.Rounded.Edit, "Edit tracker", onClick = { onNavigateTrackerEdit(vm, trackerId) })
                }
            )
        }

        item(key = "hero") {
            FutureCard {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    ProgressRing(progress = progress, modifier = Modifier.size(104.dp), strokeWidth = 10.dp, color = color) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text("${(progress * 100).roundToInt()}%", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface)
                            Text("of target", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                    Spacer(Modifier.width(16.dp))
                    Column(Modifier.weight(1f)) {
                        Text(tracker.name, style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "${HabitMath.formatValue(periodSum)} of ${HabitMath.formatValue(tracker.targetValue)} ${tracker.unit} ${tracker.frequency.unitLabel}".trim(),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (tracker.archived) {
                            Spacer(Modifier.height(6.dp))
                            Text("Archived · restore to log new entries", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.secondary)
                        }
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    when (tracker.frequency) {
                        TrackerFrequency.DAILY -> "Resets each day. Log as you go: ${DateUtils.formatMediumDate(periodStart)}."
                        TrackerFrequency.WEEKLY -> "This week began ${DateUtils.formatMediumDate(periodStart)}."
                        TrackerFrequency.MONTHLY -> "This month began ${DateUtils.formatMediumDate(periodStart)}."
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        if (!tracker.archived) {
            item(key = "log") {
                FutureCard {
                    val title = if (todayEntry != null) "Update today's entry" else "Log today"
                    Text(title, style = MaterialTheme.typography.titleMedium)
                    Text(DateUtils.formatFullDate(today), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        FutureTextField(
                            value = valueText,
                            onValueChange = { valueText = it },
                            label = if (tracker.unit.isBlank()) "Value" else "Value (${tracker.unit})",
                            modifier = Modifier.weight(1f),
                            keyboardOptions = androidx.compose.foundation.text.KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            isError = valueText.isNotBlank() && !valueValid
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    FutureTextField(value = noteText, onValueChange = { noteText = it }, label = "Note (optional)", placeholder = "Context for today's number")
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        PillChip(
                            text = "Quick +1",
                            selected = false,
                            leadingIcon = Icons.Rounded.Add,
                            onClick = {
                                val base = todayEntry?.value ?: 0.0
                                vm.logTracker(trackerId, today, base + 1.0, todayEntry?.note ?: noteText)
                                valueText = HabitMath.formatValue(base + 1.0)
                            }
                        )
                        PillChip(
                            text = "Set to target",
                            selected = false,
                            onClick = {
                                vm.logTracker(trackerId, today, tracker.targetValue, todayEntry?.note ?: noteText)
                                valueText = HabitMath.formatValue(tracker.targetValue)
                            }
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    PrimaryButton(
                        text = if (todayEntry != null) "Save today's entry" else "Log entry",
                        enabled = valueValid,
                        onClick = {
                            val v = parsedValue ?: return@PrimaryButton
                            vm.logTracker(trackerId, today, v, noteText)
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (valueText.isNotBlank() && !valueValid) {
                        Spacer(Modifier.height(6.dp))
                        Text("Enter a number of 0 or more.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                }
            }
        }

        item(key = "chart") {
            val days = remember(today) { (6L downTo 0L).map { today.minusDays(it) } }
            val values = days.map { day ->
                entries.filter { it.date == day.toEpochDay() }.sumOf { it.value }.toFloat()
            }
            FutureCard {
                Text("Last 7 days", style = MaterialTheme.typography.titleMedium)
                Text(
                    "${tracker.unit.ifBlank { "units" }.replaceFirstChar { it.uppercase() }} logged per day",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.height(12.dp))
                BarChart(
                    values = values,
                    labels = days.map { DateUtils.formatWeekdayNarrow(it) },
                    color = color,
                    highlightIndex = 6
                )
            }
        }

        item(key = "history_header") {
            SectionHeader(
                title = "History",
                subtitle = when {
                    entries.isEmpty() -> "No entries yet"
                    entries.size == 1 -> "1 entry"
                    entries.size > 30 -> "Latest 30 of ${entries.size} entries"
                    else -> "${entries.size} entries"
                }
            )
        }

        if (entries.isEmpty()) {
            item(key = "history_empty") {
                FutureCard {
                    Text(
                        "Your logged numbers will appear here. Each day keeps one entry — saving again updates that day.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(entries.take(30).size, key = { "entry_${entries[it].id}" }) { index ->
                val entry = entries[index]
                val date = LocalDate.ofEpochDay(entry.date)
                FutureCard(contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(HabitMath.formatValue(entry.value), style = MaterialTheme.typography.titleLarge, color = color)
                                if (tracker.unit.isNotBlank()) {
                                    Spacer(Modifier.width(4.dp))
                                    Text(tracker.unit, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                }
                            }
                            Text(
                                "${DateUtils.relativeDayLabel(date, today)} · ${DateUtils.formatMediumDate(date)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            if (entry.note.isNotBlank()) {
                                Spacer(Modifier.height(2.dp))
                                Text(entry.note, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurface, maxLines = 2, overflow = TextOverflow.Ellipsis)
                            }
                        }
                        IconButton(onClick = { vm.deleteTrackerEntry(entry) }, modifier = Modifier.size(36.dp)) {
                            Icon(Icons.Rounded.Delete, contentDescription = "Delete entry", tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }

        item(key = "actions") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                SecondaryButton(
                    text = if (tracker.archived) "Restore tracker" else "Archive tracker",
                    icon = if (tracker.archived) Icons.Rounded.Unarchive else Icons.Rounded.Archive,
                    onClick = { vm.setTrackerArchived(tracker, !tracker.archived) },
                    modifier = Modifier.fillMaxWidth()
                )
                SecondaryButton(
                    text = "Delete tracker",
                    icon = Icons.Rounded.Delete,
                    contentColor = MaterialTheme.colorScheme.error,
                    onClick = { showDelete = true },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

private fun onNavigateTrackerEdit(vm: FutureViewModel, trackerId: Long) {
    vm.openRoute(Routes.trackerEdit(trackerId))
}
