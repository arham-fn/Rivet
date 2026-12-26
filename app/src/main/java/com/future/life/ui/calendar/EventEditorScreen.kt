package com.future.life.ui.calendar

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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.future.life.data.db.EventEntity
import com.future.life.domain.DateUtils
import com.future.life.domain.endMillisExclusive
import com.future.life.domain.startMillis
import com.future.life.domain.atMinute
import com.future.life.domain.EVENT_REMINDER_MORNING_OF
import com.future.life.domain.Presets
import com.future.life.domain.RecurrenceType
import com.future.life.ui.FutureViewModel
import com.future.life.ui.components.ChipRow
import com.future.life.ui.components.ColorSwatch
import com.future.life.ui.components.ConfirmDialog
import com.future.life.ui.components.FutureCard
import com.future.life.ui.components.FutureTextField
import com.future.life.ui.components.FutureTopBar
import com.future.life.ui.components.PillChip
import com.future.life.ui.components.PrimaryButton
import com.future.life.ui.components.SecondaryButton
import com.future.life.ui.components.pickDate
import com.future.life.ui.components.showTimePicker
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

@Composable
fun EventEditorScreen(vm: FutureViewModel, eventId: Long, dateEpoch: Long, onBack: () -> Unit) {
    val events by vm.events.collectAsStateWithLifecycle()
    val existing = events.firstOrNull { it.id == eventId }
    val isNew = eventId == 0L
    val context = LocalContext.current
    val zone = remember { ZoneId.systemDefault() }
    val today = remember { LocalDate.now() }
    val seedDate = remember(dateEpoch, today) { if (dateEpoch >= 0L) LocalDate.ofEpochDay(dateEpoch) else today }

    var title by remember(eventId) { mutableStateOf("") }
    var description by remember(eventId) { mutableStateOf("") }
    var category by remember(eventId) { mutableStateOf("Personal") }
    var location by remember(eventId) { mutableStateOf("") }
    var allDay by remember(eventId) { mutableStateOf(false) }
    var startDate by remember(eventId) { mutableStateOf(seedDate) }
    var endDate by remember(eventId) { mutableStateOf(seedDate) }
    var startMinute by remember(eventId) { mutableIntStateOf(9 * 60) }
    var endMinute by remember(eventId) { mutableIntStateOf(10 * 60) }
    var recurrence by remember(eventId) { mutableStateOf(RecurrenceType.NONE) }
    var hasUntil by remember(eventId) { mutableStateOf(false) }
    var untilDate by remember(eventId) { mutableStateOf(seedDate.plusMonths(1)) }
    var reminderMinutes by remember(eventId) { mutableStateOf<Int?>(null) }
    var colorArgb by remember(eventId) { mutableStateOf<Int?>(null) }
    var initialized by remember(eventId) { mutableStateOf(isNew) }
    var showDelete by remember { mutableStateOf(false) }

    LaunchedEffect(existing?.id, eventId) {
        if (!initialized && existing != null) {
            title = existing.title
            description = existing.description
            category = existing.category
            location = existing.location
            allDay = existing.allDay
            val startZdt = Instant.ofEpochMilli(existing.startAt).atZone(zone)
            val endZdt = Instant.ofEpochMilli(existing.endAt).atZone(zone)
            startDate = startZdt.toLocalDate()
            if (existing.allDay) {
                val lastDay = endZdt.toLocalDate().minusDays(1)
                endDate = if (lastDay.isBefore(startDate)) startDate else lastDay
            } else {
                endDate = endZdt.toLocalDate().let { if (it.isBefore(startDate)) startDate else it }
                startMinute = startZdt.hour * 60 + startZdt.minute
                endMinute = endZdt.hour * 60 + endZdt.minute
                if (endDate == startDate && endMinute <= startMinute) {
                    endMinute = (startMinute + 60).coerceAtMost(1439)
                }
            }
            recurrence = existing.recurrence
            if (existing.recurrenceUntil != null) {
                hasUntil = true
                val until = Instant.ofEpochMilli(existing.recurrenceUntil).atZone(zone).toLocalDate()
                if (!until.isBefore(startDate)) untilDate = until
            } else if (existing.recurrenceUntil == null) {
                untilDate = startDate.plusMonths(1)
            }
            reminderMinutes = existing.reminderMinutesBefore
            colorArgb = existing.colorArgb
            initialized = true
        }
    }

    if (!initialized) {
        Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
            FutureTopBar(title = "Edit event", onBack = onBack)
        }
        return
    }

    if (showDelete && existing != null) {
        ConfirmDialog(
            title = "Delete \"${existing.title}\"?",
            message = if (existing.recurrence != RecurrenceType.NONE) "This removes the whole recurring series and its reminders." else "This event and its reminder will be removed from your calendar.",
            onConfirm = {
                vm.deleteEvent(existing.id)
                onBack()
            },
            onDismiss = { showDelete = false }
        )
    }

    val timeValid = allDay || endDate.isAfter(startDate) || (endDate == startDate && endMinute > startMinute)
    val dateValid = !endDate.isBefore(startDate)
    val untilValid = recurrence == RecurrenceType.NONE || !hasUntil || !untilDate.isBefore(startDate)
    val valid = title.isNotBlank() && dateValid && timeValid && untilValid

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "top") {
            FutureTopBar(
                title = if (isNew) "New event" else "Edit event",
                subtitle = if (isNew) "Something to look forward to" else if (recurrence != RecurrenceType.NONE) "Changes apply to the whole series" else "Update the details",
                onBack = onBack
            )
        }

        item(key = "basics") {
            FutureCard {
                FutureTextField(value = title, onValueChange = { title = it }, label = "Event title", placeholder = "e.g. Dentist appointment")
                Spacer(Modifier.height(10.dp))
                FutureTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = "Description (optional)",
                    placeholder = "Anything to remember",
                    singleLine = false,
                    minLines = 2
                )
                Spacer(Modifier.height(10.dp))
                FutureTextField(value = location, onValueChange = { location = it }, label = "Location (optional)", placeholder = "Place or link")
                Spacer(Modifier.height(12.dp))
                Text("CATEGORY", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                ChipRow {
                    Presets.eventCategories.forEach { option ->
                        PillChip(text = option, selected = category == option, onClick = { category = option }, dotColor = Color(Presets.colorForCategory(option)))
                    }
                }
            }
        }

        item(key = "when") {
            FutureCard {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("All-day event", style = MaterialTheme.typography.titleMedium)
                        Text("No specific start or end time", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = allDay, onCheckedChange = {
                        allDay = it
                        reminderMinutes = null
                        if (it) {
                            if (endDate.isBefore(startDate)) endDate = startDate
                        } else {
                            if (!endDate.isAfter(startDate)) endDate = startDate
                            if (endDate == startDate && endMinute <= startMinute) endMinute = (startMinute + 60).coerceAtMost(1439)
                        }
                    })
                }
                Spacer(Modifier.height(12.dp))
                if (allDay) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        PillChip(
                            text = "Starts ${DateUtils.relativeDayLabel(startDate, today)}",
                            selected = true,
                            leadingIcon = Icons.Rounded.CalendarMonth,
                            onClick = {
                                pickDate(context, startDate) { picked ->
                                    startDate = picked
                                    if (endDate.isBefore(picked)) endDate = picked
                                    if (untilDate.isBefore(picked)) untilDate = picked.plusMonths(1)
                                }
                            }
                        )
                        PillChip(
                            text = "Ends ${DateUtils.relativeDayLabel(endDate, today)}",
                            selected = false,
                            leadingIcon = Icons.Rounded.CalendarMonth,
                            onClick = { pickDate(context, endDate) { picked -> endDate = if (picked.isBefore(startDate)) startDate else picked } }
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        if (startDate == endDate) "A single all-day event on ${DateUtils.formatMediumDate(startDate)}." else "Spans ${endDate.toEpochDay() - startDate.toEpochDay() + 1} days, ${DateUtils.formatMonthDay(startDate)} – ${DateUtils.formatMonthDay(endDate)}.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Surface(
                        onClick = {
                            pickDate(context, startDate) { picked ->
                                startDate = picked
                                if (endDate.isBefore(picked)) endDate = picked
                                if (untilDate.isBefore(picked)) untilDate = picked.plusMonths(1)
                            }
                        },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ) {
                        Row(Modifier.padding(horizontal = 14.dp, vertical = 8.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(15.dp))
                            Spacer(Modifier.width(7.dp))
                            Text("Starts ${DateUtils.relativeDayLabel(startDate, today)}", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            onClick = { showTimePicker(context, startMinute) { picked ->
                                startMinute = picked
                                if (endDate == startDate && endMinute <= picked) endMinute = (picked + 60).coerceAtMost(1439)
                            } },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(Modifier.padding(horizontal = 12.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(6.dp))
                                Column {
                                    Text("STARTS AT", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(DateUtils.formatMinuteOfDay(startMinute), style = MaterialTheme.typography.titleSmall)
                                }
                            }
                        }
                        Surface(
                            onClick = { pickDate(context, endDate) { picked -> endDate = if (picked.isBefore(startDate)) startDate else picked } },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.7f),
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(Modifier.padding(horizontal = 12.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(6.dp))
                                Column {
                                    Text("ENDS ON", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(DateUtils.relativeDayLabel(endDate, today), style = MaterialTheme.typography.titleSmall)
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            onClick = {
                                if (endDate == startDate) {
                                    showTimePicker(context, endMinute) { picked ->
                                        if (picked > startMinute) endMinute = picked else {
                                            endMinute = (startMinute + 60).coerceAtMost(1439)
                                        }
                                    }
                                } else {
                                    showTimePicker(context, endMinute) { picked -> endMinute = picked }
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
                                    Text("ENDS AT", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(DateUtils.formatMinuteOfDay(endMinute), style = MaterialTheme.typography.titleSmall)
                                }
                            }
                        }
                    }
                    if (!timeValid) {
                        Spacer(Modifier.height(8.dp))
                        Text("The event must end after it starts. For same-day events, pick an end time later than the start time.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    } else {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            if (endDate == startDate) "${DateUtils.formatMinuteRange(startMinute, endMinute)} on ${DateUtils.formatMediumDate(startDate)}"
                            else "${DateUtils.formatMediumDate(startDate)} ${DateUtils.formatMinuteOfDay(startMinute)} → ${DateUtils.formatMediumDate(endDate)} ${DateUtils.formatMinuteOfDay(endMinute)}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item(key = "repeat") {
            FutureCard {
                Text("REPEAT", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                ChipRow {
                    RecurrenceType.values().forEach { option ->
                        PillChip(text = option.label, selected = recurrence == option, onClick = { recurrence = option })
                    }
                }
                if (recurrence != RecurrenceType.NONE) {
                    Spacer(Modifier.height(10.dp))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Stop repeating", style = MaterialTheme.typography.titleSmall)
                            Text("Choose a final date for this series", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = hasUntil, onCheckedChange = {
                            hasUntil = it
                            if (it && untilDate.isBefore(startDate)) untilDate = startDate.plusMonths(1)
                        })
                    }
                    if (hasUntil) {
                        Spacer(Modifier.height(8.dp))
                        PillChip(
                            text = "Until ${DateUtils.relativeDayLabel(untilDate, today)}",
                            selected = false,
                            leadingIcon = Icons.Rounded.CalendarMonth,
                            onClick = { pickDate(context, untilDate) { picked -> untilDate = if (picked.isBefore(startDate)) startDate else picked } }
                        )
                        if (!untilValid) {
                            Spacer(Modifier.height(6.dp))
                            Text("The end of the series cannot be before its start date.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Recurring events repeat at the same local time, even across daylight-saving changes.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item(key = "reminder") {
            FutureCard {
                Text("REMINDER", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                if (allDay) {
                    ChipRow {
                        PillChip(text = "None", selected = reminderMinutes == null, onClick = { reminderMinutes = null })
                        PillChip(
                            text = "Morning of, 9:00 AM",
                            selected = reminderMinutes == EVENT_REMINDER_MORNING_OF,
                            onClick = { reminderMinutes = EVENT_REMINDER_MORNING_OF }
                        )
                    }
                    Spacer(Modifier.height(8.dp))
                    Text("All-day reminders arrive at 9:00 AM on the day the event begins.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    ChipRow {
                        listOf<Pair<Int?, String>>(
                            null to "None",
                            0 to "At start",
                            5 to "5 min before",
                            10 to "10 min before",
                            15 to "15 min before",
                            30 to "30 min before",
                            60 to "1 hour before",
                            120 to "2 hours before",
                            1440 to "1 day before"
                        ).forEach { (minutes, label) ->
                            PillChip(text = label, selected = reminderMinutes == minutes, onClick = { reminderMinutes = minutes })
                        }
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Reminders are scheduled for the next 45 days, with up to 8 upcoming occurrences per recurring event. Re-opening the app refreshes them.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item(key = "color") {
            FutureCard {
                Text("COLOUR", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                ChipRow {
                    PillChip(text = "Auto (${category.lowercase()})", selected = colorArgb == null, onClick = { colorArgb = null })
                    Presets.artColors.forEach { argb ->
                        ColorSwatch(color = Color(argb), selected = colorArgb == argb, onClick = { colorArgb = argb })
                    }
                }
            }
        }

        item(key = "actions") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PrimaryButton(
                    text = if (isNew) "Add event" else "Save changes",
                    enabled = valid,
                    onClick = {
                        val base = existing ?: EventEntity(
                            title = "",
                            startAt = startDate.atMinute(startMinute, zone),
                            endAt = startDate.atMinute(endMinute, zone).coerceAtLeast(startDate.atMinute(startMinute, zone) + 1)
                        )
                        val startAt = if (allDay) startDate.startMillis(zone) else startDate.atMinute(startMinute, zone)
                        val endAt = if (allDay) endDate.endMillisExclusive(zone) else endDate.atMinute(endMinute, zone)
                        val entity = base.copy(
                            title = title.trim(),
                            description = description.trim(),
                            category = category,
                            location = location.trim(),
                            startAt = startAt,
                            endAt = endAt,
                            allDay = allDay,
                            recurrence = recurrence,
                            recurrenceUntil = if (recurrence != RecurrenceType.NONE && hasUntil) untilDate.endMillisExclusive(zone) - 1 else null,
                            reminderMinutesBefore = reminderMinutes,
                            colorArgb = colorArgb
                        )
                        vm.saveEvent(entity, successMessage = if (isNew) "Event added" else "Event updated")
                        onBack()
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                if (!valid) {
                    Text(
                        when {
                            title.isBlank() -> "Give the event a title to continue."
                            !dateValid -> "The event cannot end before it starts."
                            !timeValid -> "For a same-day event, the end time must be after the start time."
                            else -> "The repeat end date must be on or after the event start date."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                if (existing != null) {
                    SecondaryButton(
                        text = if (existing.recurrence != RecurrenceType.NONE) "Delete entire series" else "Delete event",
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
