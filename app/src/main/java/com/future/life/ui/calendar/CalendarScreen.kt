package com.future.life.ui.calendar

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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.LocationOn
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.future.life.data.db.EventEntity
import com.future.life.domain.DateUtils
import com.future.life.domain.endMillisExclusive
import com.future.life.domain.Occurrence
import com.future.life.domain.Presets
import com.future.life.domain.RecurrenceEngine
import com.future.life.domain.RecurrenceType
import com.future.life.ui.FutureViewModel
import com.future.life.ui.Routes
import com.future.life.ui.components.CategoryChip
import com.future.life.ui.components.EmptyState
import com.future.life.ui.components.FutureCard
import com.future.life.ui.components.FutureIconButton
import com.future.life.ui.components.FutureTopBar
import com.future.life.ui.components.IconBadge
import com.future.life.ui.components.MonthNavigator
import com.future.life.ui.components.PillChip
import com.future.life.ui.components.SegmentedControl
import com.future.life.ui.components.WeekStrip
import com.future.life.ui.components.pickDate
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.TextStyle
import java.util.Locale

private enum class CalendarView(val label: String) { MONTH("Month"), WEEK("Week"), DAY("Day"), UPCOMING("Upcoming") }

fun eventsOnDate(events: List<EventEntity>, date: LocalDate, zone: ZoneId = ZoneId.systemDefault()): List<Pair<EventEntity, Occurrence>> =
    events.flatMap { event ->
        RecurrenceEngine.occurrencesForDate(
            startAt = event.startAt,
            endAt = event.endAt,
            recurrence = event.recurrence,
            recurrenceUntil = event.recurrenceUntil,
            allDay = event.allDay,
            date = date,
            zone = zone
        ).map { event to it }
    }.sortedWith(compareBy<Pair<EventEntity, Occurrence>>({ if (it.first.allDay) 0 else 1 }, { it.second.startAt }))

private fun eventColor(event: EventEntity): Color =
    event.colorArgb?.let { Color(it) } ?: Color(Presets.colorForCategory(event.category))

@Composable
fun CalendarScreen(vm: FutureViewModel, onNavigate: (String) -> Unit) {
    val events by vm.events.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val zone = remember { ZoneId.systemDefault() }
    val today = remember { LocalDate.now() }
    val now = System.currentTimeMillis()
    var viewName by rememberSaveable { mutableStateOf(CalendarView.MONTH.name) }
    val view = runCatching { CalendarView.valueOf(viewName) }.getOrDefault(CalendarView.MONTH)
    var selectedEpoch by rememberSaveable { mutableLongStateOf(today.toEpochDay()) }
    val selectedDate = remember(selectedEpoch) { LocalDate.ofEpochDay(selectedEpoch) }
    var monthEpoch by rememberSaveable { mutableLongStateOf(today.withDayOfMonth(1).toEpochDay()) }
    val displayedMonth = remember(monthEpoch) { LocalDate.ofEpochDay(monthEpoch) }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 6.dp, bottom = 112.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "top") {
            FutureTopBar(
                title = "Calendar",
                subtitle = DateUtils.formatMonthYear(selectedDate),
                actions = {
                    FutureIconButton(
                        icon = Icons.Rounded.Add,
                        contentDescription = "New event",
                        onClick = { onNavigate(Routes.eventEdit(0L, selectedEpoch)) }
                    )
                }
            )
        }

        item(key = "views") {
            SegmentedControl(
                options = CalendarView.values().map { it.label },
                selectedIndex = view.ordinal,
                onSelect = { viewName = CalendarView.values()[it].name }
            )
        }

        when (view) {
            CalendarView.MONTH -> {
                item(key = "month_nav") {
                    MonthNavigator(
                        month = displayedMonth,
                        onPrevious = { monthEpoch = displayedMonth.minusMonths(1).withDayOfMonth(1).toEpochDay() },
                        onNext = { monthEpoch = displayedMonth.plusMonths(1).withDayOfMonth(1).toEpochDay() }
                    )
                }
                item(key = "month_grid") {
                    val grid = remember(displayedMonth) { DateUtils.monthGridDates(displayedMonth) }
                    val byDate = remember(events, displayedMonth, zone) {
                        grid.associateWith { date -> eventsOnDate(events, date, zone) }
                    }
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        Row(Modifier.fillMaxWidth()) {
                            DayMaskShortDays.forEach { label ->
                                Text(
                                    label,
                                    modifier = Modifier.weight(1f),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center
                                )
                            }
                        }
                        grid.chunked(7).forEach { week ->
                            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                                week.forEach { date ->
                                    val inMonth = date.month == displayedMonth.month
                                    val dayEvents = byDate[date].orEmpty()
                                    val selected = date == selectedDate
                                    val isToday = date == today
                                    Column(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(54.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                            .background(
                                                when {
                                                    selected -> MaterialTheme.colorScheme.primaryContainer
                                                    inMonth -> MaterialTheme.colorScheme.surface.copy(alpha = 0.65f)
                                                    else -> Color.Transparent
                                                }
                                            )
                                            .clickable {
                                                selectedEpoch = date.toEpochDay()
                                                if (!inMonth) monthEpoch = date.withDayOfMonth(1).toEpochDay()
                                            },
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.Center
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(30.dp)
                                                .then(
                                                    if (isToday) Modifier.border(1.4.dp, MaterialTheme.colorScheme.primary, CircleShape) else Modifier
                                                ),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                date.dayOfMonth.toString(),
                                                style = MaterialTheme.typography.titleSmall,
                                                fontWeight = if (selected || isToday) FontWeight.Bold else FontWeight.Normal,
                                                color = when {
                                                    !inMonth -> MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.5f)
                                                    selected -> MaterialTheme.colorScheme.onPrimaryContainer
                                                    else -> MaterialTheme.colorScheme.onSurface
                                                }
                                            )
                                        }
                                        Spacer(Modifier.height(2.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp), verticalAlignment = Alignment.CenterVertically) {
                                            dayEvents.take(3).forEach { (event, _) ->
                                                Box(Modifier.size(5.dp).background(eventColor(event), CircleShape))
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
                item(key = "selected_day_agenda") {
                    DayAgenda(
                        date = selectedDate,
                        events = eventsOnDate(events, selectedDate, zone),
                        today = today,
                        zone = zone,
                        onOpen = { event -> onNavigate(Routes.eventEdit(event.id, selectedEpoch)) },
                        onAdd = { onNavigate(Routes.eventEdit(0L, selectedEpoch)) }
                    )
                }
            }

            CalendarView.WEEK -> {
                val weekStart = DateUtils.startOfWeek(selectedDate)
                val weekDays = (0L..6L).map { weekStart.plusDays(it) }
                item(key = "week_nav") {
                    Column {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
                            IconButton(onClick = { selectedEpoch -= 7 }) {
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowLeft, contentDescription = "Previous week")
                            }
                            Text(
                                "${DateUtils.formatMonthDay(weekStart)} – ${DateUtils.formatMonthDay(weekStart.plusDays(6))}",
                                style = MaterialTheme.typography.titleMedium
                            )
                            IconButton(onClick = { selectedEpoch += 7 }) {
                                Icon(Icons.AutoMirrored.Rounded.KeyboardArrowRight, contentDescription = "Next week")
                            }
                        }
                        WeekStrip(
                            selectedDate = selectedDate,
                            onDateSelected = { selectedEpoch = it.toEpochDay() },
                            firstDayOfWeek = weekStart
                        )
                        if (selectedDate != today) {
                            Row(Modifier.fillMaxWidth().padding(top = 6.dp), horizontalArrangement = Arrangement.Center) {
                                PillChip(text = "Jump to today", selected = false, onClick = { selectedEpoch = today.toEpochDay() })
                            }
                        }
                    }
                }
                weekDays.forEach { day ->
                    item(key = "week_day_${day.toEpochDay()}") {
                        val dayEvents = eventsOnDate(events, day, zone)
                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                                Text(
                                    "${DateUtils.formatWeekdayShort(day)} ${day.dayOfMonth}",
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (day == today) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                                )
                                if (day == selectedDate) {
                                    Spacer(Modifier.width(8.dp))
                                    CategoryChip("Selected", MaterialTheme.colorScheme.primary)
                                }
                                Spacer(Modifier.weight(1f))
                                if (day != selectedDate) {
                                    Text(
                                        "View day",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.clickable { selectedEpoch = day.toEpochDay() }
                                    )
                                }
                            }
                            Spacer(Modifier.height(6.dp))
                            if (dayEvents.isEmpty()) {
                                Text(
                                    "No events",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(vertical = 4.dp)
                                )
                            } else {
                                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                    dayEvents.forEach { (event, occ) ->
                                        EventAgendaCard(
                                            event = event,
                                            occurrence = occ,
                                            day = day,
                                            zone = zone,
                                            compact = true,
                                            onClick = { onNavigate(Routes.eventEdit(event.id, day.toEpochDay())) }
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                item(key = "week_selected_agenda") {
                    DayAgenda(
                        date = selectedDate,
                        events = eventsOnDate(events, selectedDate, zone),
                        today = today,
                        zone = zone,
                        onOpen = { event -> onNavigate(Routes.eventEdit(event.id, selectedEpoch)) },
                        onAdd = { onNavigate(Routes.eventEdit(0L, selectedEpoch)) }
                    )
                }
            }

            CalendarView.DAY -> {
                item(key = "day_nav") {
                    Column {
                        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.SpaceBetween) {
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
                item(key = "day_agenda") {
                    DayAgenda(
                        date = selectedDate,
                        events = eventsOnDate(events, selectedDate, zone),
                        today = today,
                        zone = zone,
                        onOpen = { event -> onNavigate(Routes.eventEdit(event.id, selectedEpoch)) },
                        onAdd = { onNavigate(Routes.eventEdit(0L, selectedEpoch)) }
                    )
                }
            }

            CalendarView.UPCOMING -> {
                val upcoming = run {
                    val horizon = now + 60L * 24 * 60 * 60 * 1000
                    events.flatMap { event ->
                        RecurrenceEngine.expand(
                            startAt = event.startAt,
                            endAt = event.endAt,
                            recurrence = event.recurrence,
                            recurrenceUntil = event.recurrenceUntil,
                            allDay = event.allDay,
                            rangeStart = now,
                            rangeEnd = horizon,
                            zone = zone
                        ).map { event to it }
                    }.filter { (event, occ) -> if (event.allDay) occ.endAt > now else occ.startAt >= now }
                        .sortedBy { it.second.startAt }
                        .take(120)
                }
                if (upcoming.isEmpty()) {
                    item(key = "upcoming_empty") {
                        EmptyState(
                            icon = Icons.Rounded.Event,
                            title = "Nothing coming up",
                            message = "No one-off or recurring events in the next 60 days.",
                            actionLabel = "Add event",
                            onAction = { onNavigate(Routes.eventEdit(0L, today.toEpochDay())) }
                        )
                    }
                } else {
                    itemsIndexed(upcoming) { index, (event, occ) ->
                        val date = Instant.ofEpochMilli(occ.startAt).atZone(zone).toLocalDate()
                        val previousDate = upcoming.getOrNull(index - 1)?.let { Instant.ofEpochMilli(it.second.startAt).atZone(zone).toLocalDate() }
                        Column {
                            if (date != previousDate) {
                                Text(
                                    "${DateUtils.relativeDayLabel(date, today)} · ${DateUtils.formatWeekdayShort(date)}, ${DateUtils.formatMonthDay(date)}".uppercase(),
                                    style = MaterialTheme.typography.labelSmall,
                                    letterSpacing = 1.2.sp,
                                    color = MaterialTheme.colorScheme.secondary,
                                    modifier = Modifier.padding(top = if (index == 0) 0.dp else 8.dp, bottom = 6.dp)
                                )
                            }
                            EventAgendaCard(
                                event = event,
                                occurrence = occ,
                                day = date,
                                zone = zone,
                                showDate = false,
                                onClick = { onNavigate(Routes.eventEdit(event.id, date.toEpochDay())) }
                            )
                        }
                    }
                }
            }
        }
    }
}

private val DayMaskShortDays = listOf("M", "T", "W", "T", "F", "S", "S")

@Composable
private fun DayAgenda(
    date: LocalDate,
    events: List<Pair<EventEntity, Occurrence>>,
    today: LocalDate,
    zone: ZoneId,
    onOpen: (EventEntity) -> Unit,
    onAdd: () -> Unit
) {
    Column {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Column(Modifier.weight(1f)) {
                Text(DateUtils.formatFullDate(date), style = MaterialTheme.typography.titleMedium)
                Text(
                    if (events.isEmpty()) "No events" else "${events.size} event${if (events.size == 1) "" else "s"}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            PillChip(text = "Add event", selected = false, leadingIcon = Icons.Rounded.Add, onClick = onAdd)
        }
        Spacer(Modifier.height(10.dp))
        if (events.isEmpty()) {
            FutureCard {
                Text(
                    "A clear page for ${DateUtils.relativeDayLabel(date, today).lowercase().let { if (it == "today" || it == "tomorrow" || it == "yesterday") it else "this day" }}. Tap \"Add event\" to put something on the calendar.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                events.forEach { (event, occ) ->
                    EventAgendaCard(event = event, occurrence = occ, day = date, zone = zone, onClick = { onOpen(event) })
                }
            }
        }
    }
}

@Composable
private fun EventAgendaCard(
    event: EventEntity,
    occurrence: Occurrence,
    day: LocalDate,
    zone: ZoneId,
    onClick: () -> Unit,
    compact: Boolean = false,
    showDate: Boolean = true
) {
    val color = eventColor(event)
    val startZdt = Instant.ofEpochMilli(occurrence.startAt).atZone(zone)
    val endZdt = Instant.ofEpochMilli(occurrence.endAt).atZone(zone)
    val timeLabel = if (event.allDay) "All day" else DateUtils.formatTime(occurrence.startAt, zone)
    val endLabel = if (event.allDay) null else if (DateUtils.isSameDay(occurrence.startAt, occurrence.endAt, zone)) DateUtils.formatTime(occurrence.endAt, zone) else "${DateUtils.formatMonthDay(endZdt.toLocalDate())} ${DateUtils.formatTime(occurrence.endAt, zone)}"
    val spansMultipleDays = event.allDay && (endZdt.toLocalDate().minusDays(1) != startZdt.toLocalDate()) && DateUtils.isSameDay(occurrence.endAt, day.endMillisExclusive(zone), zone)

    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.Top) {
        Column(Modifier.width(64.dp).padding(top = if (compact) 10.dp else 14.dp), horizontalAlignment = Alignment.End) {
            Text(timeLabel, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
            if (endLabel != null) {
                Text(endLabel, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1)
            }
        }
        Box(Modifier.padding(horizontal = 10.dp).width(4.dp).height(if (compact) 58.dp else 78.dp).background(color, CircleShape))
        Surface(
            onClick = onClick,
            modifier = Modifier.weight(1f),
            shape = MaterialTheme.shapes.medium,
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f))
        ) {
            Row(Modifier.padding(horizontal = 12.dp, vertical = 12.dp), verticalAlignment = Alignment.CenterVertically) {
                IconBadge(Icons.Rounded.Event, tint = color, size = if (compact) 32.dp else 36.dp)
                Spacer(Modifier.width(10.dp))
                Column(Modifier.weight(1f)) {
                    Text(event.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    val subParts = ArrayList<String>()
                    if (showDate) subParts.add(DateUtils.relativeDayLabel(day))
                    if (event.location.isNotBlank() && (compact || !showDate)) subParts.add(event.location)
                    if (subParts.isNotEmpty()) {
                        Text(subParts.joinToString(" · "), style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Spacer(Modifier.height(5.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                        CategoryChip(event.category, color)
                        if (event.recurrence != RecurrenceType.NONE) {
                            CategoryChip(event.recurrence.label, MaterialTheme.colorScheme.tertiary)
                        }
                        if (spansMultipleDays) {
                            CategoryChip("Multi-day", MaterialTheme.colorScheme.secondary)
                        }
                    }
                    if (!compact && event.description.isNotBlank()) {
                        Spacer(Modifier.height(6.dp))
                        Text(event.description, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 2, overflow = TextOverflow.Ellipsis)
                    }
                    if (!compact && event.location.isNotBlank() && showDate) {
                        Spacer(Modifier.height(4.dp))
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.LocationOn, contentDescription = null, tint = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.size(13.dp))
                            Spacer(Modifier.width(4.dp))
                            Text(event.location, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                    }
                }
            }
        }
    }
}
