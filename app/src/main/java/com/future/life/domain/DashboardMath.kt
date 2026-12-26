package com.future.life.domain

import com.future.life.data.db.ActivityEntity
import com.future.life.data.db.EventEntity
import com.future.life.data.db.HabitEntity
import com.future.life.data.db.HabitLogEntity
import com.future.life.data.db.TaskEntity
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import kotlin.math.ceil
import kotlin.math.max
import kotlin.math.roundToInt

object DashboardMath {

    private data class Candidate(
        val bucket: Int,
        val timeKey: Long,
        val priority: Int,
        val order: Int,
        val action: NextAction
    )

    fun chooseNextAction(
        tasks: List<TaskEntity>,
        activeHabits: List<HabitEntity>,
        logs: List<HabitLogEntity>,
        activities: List<ActivityEntity>,
        today: LocalDate,
        now: Long,
        zone: ZoneId = DateUtils.zone()
    ): NextAction {
        val candidates = ArrayList<Candidate>()
        val todayEpochDay = today.toEpochDay()
        val nowMinute = DateUtils.minuteOfDay(now, zone)

        tasks.forEachIndexed { index, task ->
            if (task.archived || task.completed) return@forEachIndexed
            val priority = TaskMath.priorityWeight(task.priority)
            val category = task.category.takeIf { it.isNotBlank() }
            when {
                TaskMath.isOverdue(task, now, zone) -> {
                    val due = task.dueAt
                    val dueLabel = due?.let { DateUtils.dueLabel(it, task.dueHasTime, today, zone) } ?: "Overdue"
                    candidates.add(
                        Candidate(
                            bucket = 1,
                            timeKey = due ?: Long.MAX_VALUE,
                            priority = priority,
                            order = index,
                            action = NextAction(
                                kind = NextActionKind.TASK,
                                title = task.title,
                                meta = listOfNotNull("Overdue", dueLabel, category).joinToString(" · "),
                                dueAt = due,
                                minuteOfDay = due?.let { if (task.dueHasTime) DateUtils.minuteOfDay(it, zone) else null },
                                task = task
                            )
                        )
                    )
                }
                TaskMath.isScheduledOn(task, today, zone) -> {
                    val start = task.scheduledStart ?: return@forEachIndexed
                    val end = task.scheduledEnd ?: (start + 60L * 60L * 1000L)
                    val bucket = when {
                        end <= now -> 4
                        start <= now -> 2
                        else -> 3
                    }
                    val timeLabel = "${DateUtils.formatTime(start, zone)}–${DateUtils.formatTime(end, zone)}"
                    val meta = when (bucket) {
                        2 -> "Time block now · $timeLabel"
                        3 -> "Time block · $timeLabel"
                        else -> "Time block passed · $timeLabel"
                    }
                    candidates.add(
                        Candidate(
                            bucket = bucket,
                            timeKey = start,
                            priority = priority,
                            order = index,
                            action = NextAction(
                                kind = NextActionKind.TASK,
                                title = task.title,
                                meta = listOfNotNull(meta, category).joinToString(" · "),
                                dueAt = task.dueAt,
                                minuteOfDay = DateUtils.minuteOfDay(start, zone),
                                task = task
                            )
                        )
                    )
                }
                TaskMath.isDueOn(task, today, zone) && task.dueAt != null -> {
                    val due = task.dueAt
                    val timed = task.dueHasTime
                    val meta = if (timed) {
                        listOfNotNull("Due ${DateUtils.formatTime(due, zone)}", category).joinToString(" · ")
                    } else {
                        listOfNotNull("Due today", category).joinToString(" · ")
                    }
                    candidates.add(
                        Candidate(
                            bucket = if (timed) 5 else 6,
                            timeKey = due,
                            priority = priority,
                            order = index,
                            action = NextAction(
                                kind = NextActionKind.TASK,
                                title = task.title,
                                meta = meta,
                                dueAt = due,
                                minuteOfDay = if (timed) DateUtils.minuteOfDay(due, zone) else null,
                                task = task
                            )
                        )
                    )
                }
            }
        }

        activities.forEachIndexed { index, activity ->
            if (activity.completed || activity.date != todayEpochDay || activity.endMinute <= nowMinute) return@forEachIndexed
            val start = today.atMinute(activity.startMinute, zone)
            val active = activity.startMinute <= nowMinute
            val meta = if (active) {
                "Now · ${DateUtils.formatMinuteRange(activity.startMinute, activity.endMinute)}"
            } else {
                "Time block · ${DateUtils.formatMinuteRange(activity.startMinute, activity.endMinute)}"
            }
            candidates.add(
                Candidate(
                    bucket = if (active) 2 else 3,
                    timeKey = start,
                    priority = 0,
                    order = index,
                    action = NextAction(
                        kind = NextActionKind.ACTIVITY,
                        title = activity.title,
                        meta = listOfNotNull(meta, activity.category.takeIf { it.isNotBlank() }).joinToString(" · "),
                        minuteOfDay = activity.startMinute,
                        activity = activity
                    )
                )
            )
        }

        activeHabits.forEachIndexed { index, habit ->
            if (habit.archived) return@forEachIndexed
            if (!HabitMath.isDueOn(habit, today, logs, today, zone)) return@forEachIndexed
            val todayLog = logs.firstOrNull { it.habitId == habit.id && it.date == todayEpochDay }
            if (todayLog?.completed == true || todayLog?.skipped == true) return@forEachIndexed
            candidates.add(
                Candidate(
                    bucket = 7,
                    timeKey = 0L,
                    priority = 0,
                    order = index,
                    action = NextAction(
                        kind = NextActionKind.HABIT,
                        title = habit.name,
                        meta = listOfNotNull("Habit", habit.category.takeIf { it.isNotBlank() }).joinToString(" · "),
                        habit = habit
                    )
                )
            )
        }

        val winner = candidates.minWithOrNull(
            compareBy<Candidate> { it.bucket }
                .thenBy { it.timeKey }
                .thenByDescending { it.priority }
                .thenBy { it.order }
        )
        return winner?.action ?: NextAction(
            kind = NextActionKind.NONE,
            title = "Nothing on the plate right now",
            meta = "Add a task or plan a block when you're ready."
        )
    }

    fun upcomingEvents(
        events: List<EventEntity>,
        today: LocalDate,
        now: Long,
        zone: ZoneId = DateUtils.zone(),
        limit: Int = 3
    ): List<DashboardEvent> {
        val rangeStart = today.startMillis(zone)
        val rangeEnd = today.plusDays(8).startMillis(zone)
        return events.flatMap { event ->
            RecurrenceEngine.expand(
                startAt = event.startAt,
                endAt = event.endAt,
                recurrence = event.recurrence,
                recurrenceUntil = event.recurrenceUntil,
                allDay = event.allDay,
                rangeStart = rangeStart,
                rangeEnd = rangeEnd,
                zone = zone
            ).map { occurrence -> event to occurrence }
        }
            .filter { (event, occurrence) ->
                if (event.allDay) occurrence.endAt > now else occurrence.startAt >= now
            }
            .sortedBy { it.second.startAt }
            .take(limit)
            .map { (event, occurrence) ->
                DashboardEvent(
                    id = event.id,
                    title = event.title,
                    startAt = occurrence.startAt,
                    endAt = occurrence.endAt,
                    allDay = event.allDay,
                    category = event.category
                )
            }
    }

    fun todaySnapshot(
        tasks: List<TaskEntity>,
        activeHabits: List<HabitEntity>,
        logs: List<HabitLogEntity>,
        events: List<EventEntity>,
        activities: List<ActivityEntity>,
        today: LocalDate,
        now: Long,
        zone: ZoneId = DateUtils.zone()
    ): TodaySnapshot {
        val epochDay = today.toEpochDay()
        val relevantTasks = tasks.filter { TaskMath.homeRelevant(it, today, now, zone) }
        val skippedToday = logs.filter { it.date == epochDay && it.skipped && !it.completed }.map { it.habitId }.toSet()
        val dueHabits = activeHabits.filter { it.id !in skippedToday && HabitMath.isDueOn(it, today, logs, today, zone) }
        val nowMinute = DateUtils.minuteOfDay(now, zone)
        return TodaySnapshot(
            tasksDone = relevantTasks.count { it.completed },
            tasksRemaining = relevantTasks.count { !it.completed },
            habitsDone = dueHabits.count { habit ->
                logs.any { it.habitId == habit.id && it.date == epochDay && it.completed }
            },
            habitsDue = dueHabits.size,
            events = upcomingEvents(events, today, now, zone, limit = 3),
            blocksRemaining = activities.count {
                it.date == epochDay && !it.completed && it.endMinute > nowMinute
            }
        )
    }

    /** Daily expected habit count for heatmap cells; weekly-quota habits are measured at week level. */
    fun habitExpectedOnDay(habit: HabitEntity, date: LocalDate, today: LocalDate, zone: ZoneId = DateUtils.zone()): Int {
        val effective = minOf(today, HabitMath.effectiveToday(habit, today, zone))
        if (date > effective) return 0
        if (date.isBefore(HabitMath.createdDate(habit, zone))) return 0
        return when (habit.frequency) {
            HabitFrequency.DAILY -> 1
            HabitFrequency.SPECIFIC_DAYS -> if (habit.daysMask and dayOfWeekBit(date.dayOfWeek) != 0) 1 else 0
            HabitFrequency.TIMES_PER_WEEK -> 0
        }
    }

    fun weeklyExpectedForHabit(habit: HabitEntity, weekStart: LocalDate, today: LocalDate, zone: ZoneId = DateUtils.zone()): Int {
        if (weekStart.isAfter(today)) return 0
        val effective = minOf(today, HabitMath.effectiveToday(habit, today, zone))
        val created = HabitMath.createdDate(habit, zone)
        val end = minOf(effective, weekStart.plusDays(6))
        val start = maxOf(created, weekStart)
        if (end.isBefore(start)) return 0
        return when (habit.frequency) {
            HabitFrequency.TIMES_PER_WEEK -> habit.timesPerWeek.coerceAtLeast(1)
            HabitFrequency.DAILY -> (ChronoUnit.DAYS.between(start, end) + 1L).toInt()
            HabitFrequency.SPECIFIC_DAYS -> {
                var count = 0
                var cursor = start
                while (!cursor.isAfter(end)) {
                    if (habit.daysMask and dayOfWeekBit(cursor.dayOfWeek) != 0) count++
                    cursor = cursor.plusDays(1)
                }
                count
            }
        }
    }

    /** Expected completions for one habit in an inclusive date range. */
    fun expectedForHabit(
        habit: HabitEntity,
        from: LocalDate,
        to: LocalDate,
        today: LocalDate = DateUtils.today(),
        zone: ZoneId = DateUtils.zone()
    ): Int {
        val effective = minOf(to, today, HabitMath.effectiveToday(habit, today, zone))
        val start = maxOf(from, HabitMath.createdDate(habit, zone))
        if (effective.isBefore(start)) return 0
        return when (habit.frequency) {
            HabitFrequency.DAILY -> (ChronoUnit.DAYS.between(start, effective) + 1L).toInt()
            HabitFrequency.SPECIFIC_DAYS -> {
                var count = 0
                var cursor = start
                while (!cursor.isAfter(effective)) {
                    if (habit.daysMask and dayOfWeekBit(cursor.dayOfWeek) != 0) count++
                    cursor = cursor.plusDays(1)
                }
                count
            }
            HabitFrequency.TIMES_PER_WEEK -> {
                val target = habit.timesPerWeek.coerceAtLeast(1)
                var total = 0
                var week = DateUtils.startOfWeek(start)
                while (!week.isAfter(effective)) {
                    val overlapStart = maxOf(week, start)
                    val overlapEnd = minOf(week.plusDays(6), effective)
                    val overlapDays = (ChronoUnit.DAYS.between(overlapStart, overlapEnd) + 1L).toInt()
                    total += if (overlapDays >= 7) {
                        target
                    } else {
                        ceil(target * overlapDays / 7.0).toInt().coerceAtMost(target)
                    }
                    week = week.plusWeeks(1)
                }
                total
            }
        }
    }

    fun consistency(
        activeHabits: List<HabitEntity>,
        logs: List<HabitLogEntity>,
        daily: List<DailyMetric>,
        today: LocalDate,
        zone: ZoneId = DateUtils.zone()
    ): ConsistencySnapshot {
        val byDate = daily.associateBy { it.date }
        val currentWeek = DateUtils.startOfWeek(today)
        val heatStart = currentWeek.minusWeeks(11)
        val heatEnd = currentWeek.plusDays(6)

        val heatmap = generateSequence(heatStart) { it.plusDays(1) }
            .takeWhile { !it.isAfter(heatEnd) }
            .map { date ->
                val future = date.isAfter(today)
                val metric = byDate[date]
                val completed = if (future) 0 else metric?.habitsCompleted ?: 0
                val missed = if (future) 0 else metric?.habitsMissed ?: 0
                val expected = if (future) 0 else activeHabits.sumOf { habitExpectedOnDay(it, date, today, zone) }
                val ratio = when {
                    future -> 0f
                    expected > 0 -> (completed.toFloat() / expected.toFloat()).coerceIn(0f, 1f)
                    completed > 0 -> 1f
                    else -> 0f
                }
                HeatDay(
                    date = date,
                    completed = completed,
                    missed = missed,
                    expected = expected,
                    ratio = ratio,
                    isFuture = future
                )
            }
            .toList()

        fun weekCounts(weekStart: LocalDate): Pair<Int, Int> {
            val weekEnd = weekStart.plusDays(6)
            val expected = activeHabits.sumOf { weeklyExpectedForHabit(it, weekStart, today, zone) }
            if (expected <= 0) return 0 to 0
            val actual = daily.filter { it.date in weekStart..weekEnd }.sumOf { it.habitsCompleted }.coerceAtMost(expected)
            return expected to actual
        }

        fun percentOf(expected: Int, actual: Int): Int? =
            if (expected <= 0) null else ((actual.toFloat() / expected.toFloat()) * 100f).roundToInt().coerceIn(0, 100)

        val current = weekCounts(currentWeek)
        val fourWeek = (3 downTo 0).map { weekCounts(currentWeek.minusWeeks(it.toLong())) }
        val fourExpected = fourWeek.sumOf { it.first }
        val fourActual = fourWeek.sumOf { it.second }

        return ConsistencySnapshot(
            weeklyPercent = percentOf(current.first, current.second),
            fourWeekPercent = percentOf(fourExpected, fourActual),
            heatmap = heatmap,
            recovery = recoveryStep(activeHabits, logs, today, zone),
            hasData = daily.any { it.habitsCompleted > 0 || it.habitsMissed > 0 }
        )
    }

    private fun recoveryStep(
        activeHabits: List<HabitEntity>,
        logs: List<HabitLogEntity>,
        today: LocalDate,
        zone: ZoneId
    ): RecoveryStep? {
        val recentDates = (1..7).map { today.minusDays(it.toLong()) }
        data class Candidate(val step: RecoveryStep, val sortOrder: Int)

        val candidates = activeHabits.mapIndexedNotNull { index, habit ->
            val todayLog = logs.firstOrNull { it.habitId == habit.id && it.date == today.toEpochDay() }
            if (todayLog?.completed == true || todayLog?.skipped == true) return@mapIndexedNotNull null
            val missedDate = recentDates.firstOrNull { date ->
                val log = logs.firstOrNull { it.habitId == habit.id && it.date == date.toEpochDay() }
                if (log?.completed == true || log?.skipped == true || (log != null && log.value > 0.0)) return@firstOrNull false
                HabitMath.isDueOn(habit, date, logs, today, zone)
            } ?: return@mapIndexedNotNull null
            Candidate(
                step = RecoveryStep(
                    habitId = habit.id,
                    habitName = habit.name,
                    tinyStep = tinyStep(habit),
                    missedDate = missedDate
                ),
                sortOrder = index
            )
        }
        return candidates.minWithOrNull(
            compareByDescending<Candidate> { it.step.missedDate.toEpochDay() }.thenBy { it.sortOrder }
        )?.step
    }

    private fun tinyStep(habit: HabitEntity): String = when (habit.type) {
        HabitType.BOOLEAN -> "Just 1 minute"
        HabitType.REPETITION -> "Just 1 rep"
        HabitType.DURATION -> "Just ${formatNumber(max(1.0, habit.targetValue / 2.0))} ${habit.unit.ifBlank { "min" }}"
        HabitType.NUMERICAL -> {
            val amount = formatNumber(max(1.0, habit.targetValue / 2.0))
            if (habit.unit.isBlank()) "Just $amount" else "Just $amount ${habit.unit}"
        }
    }

    fun reality(
        activeHabits: List<HabitEntity>,
        daily: List<DailyMetric>,
        today: LocalDate,
        zone: ZoneId = DateUtils.zone(),
        plannedTasks7: Int,
        completedTasks7: Int,
        plannedTasks30: Int,
        completedTasks30: Int,
        plannedFocusSec30: Int,
        actualFocusSec30: Int,
        focusSessions30: Int
    ): RealitySnapshot {
        val from7 = today.minusDays(6)
        val from30 = today.minusDays(29)
        val daily7 = daily.filter { it.date in from7..today }
        val daily30 = daily.filter { it.date in from30..today }

        val habitExpected7 = activeHabits.sumOf { expectedForHabit(it, from7, today, today, zone) }
        val habitExpected30 = activeHabits.sumOf { expectedForHabit(it, from30, today, today, zone) }
        val habitsDone7 = daily7.sumOf { it.habitsCompleted }
        val habitsDone30 = daily30.sumOf { it.habitsCompleted }

        val actualItems30 = daily30.sumOf { it.habitsCompleted + it.tasksCompleted } / 30f
        val focusPerDay30 = actualFocusSec30 / 60f / 30f
        val time = if (focusSessions30 > 0) {
            TimeEstimate(
                plannedMinPerDay = plannedFocusSec30 / 60f / 30f,
                actualMinPerDay = focusPerDay30,
                sessions = focusSessions30
            )
        } else {
            null
        }
        val hasData = daily30.any {
            it.habitsCompleted > 0 || it.habitsMissed > 0 || it.tasksCompleted > 0 || it.focusSeconds > 0
        } || plannedTasks30 > 0 || habitExpected30 > 0 || focusSessions30 > 0

        return RealitySnapshot(
            week = RealityWindow(
                days = 7,
                planned = plannedTasks7 + habitExpected7,
                completed = completedTasks7 + habitsDone7
            ),
            month = RealityWindow(
                days = 30,
                planned = plannedTasks30 + habitExpected30,
                completed = completedTasks30 + habitsDone30
            ),
            time = time,
            capacityItemsPerDay = actualItems30,
            capacityFocusMinPerDay = focusPerDay30,
            hasData = hasData
        )
    }

    fun lifeLog(
        trackers: List<TrackerTrack>,
        daily: List<DailyMetric>,
        today: LocalDate
    ): LifeLogSeries {
        val days = (13 downTo 0).map { today.minusDays(it.toLong()) }
        val byDate = daily.associateBy { it.date }

        if (trackers.isNotEmpty()) {
            val groups = LinkedHashMap<Triple<Long, String, String>, MutableList<TrackerTrack>>()
            trackers.forEach { track ->
                groups.getOrPut(Triple(track.trackerId, track.name, track.unit)) { ArrayList() }.add(track)
            }
            val best = groups.entries.maxByOrNull { it.value.size }
            if (best != null) {
                val valuesByDate = best.value.associate { it.date to it.value.toFloat() }
                val points = days.map { date -> LifeLogPoint(date, valuesByDate[date]) }
                val name = best.key.second.ifBlank { "Tracker" }
                val count = best.value.size
                return LifeLogSeries(
                    title = name,
                    subtitle = "Last 14 days · $count ${if (count == 1) "entry" else "entries"}",
                    unit = best.key.third,
                    points = points,
                    hasData = true,
                    source = LifeLogSource.TRACKER
                )
            }
        }

        val focusPoints = days.map { date ->
            LifeLogPoint(date, (byDate[date]?.focusSeconds ?: 0) / 60f)
        }
        if (focusPoints.any { (it.value ?: 0f) > 0f }) {
            return LifeLogSeries(
                title = "Focus minutes",
                subtitle = "Last 14 days · focus sessions",
                unit = "min",
                points = focusPoints,
                hasData = true,
                source = LifeLogSource.FOCUS
            )
        }

        val itemPoints = days.map { date ->
            val metric = byDate[date]
            LifeLogPoint(date, ((metric?.habitsCompleted ?: 0) + (metric?.tasksCompleted ?: 0)).toFloat())
        }
        if (itemPoints.any { (it.value ?: 0f) > 0f }) {
            return LifeLogSeries(
                title = "Completed items",
                subtitle = "Last 14 days · tasks + habits",
                unit = "items",
                points = itemPoints,
                hasData = true,
                source = LifeLogSource.ITEMS
            )
        }

        return LifeLogSeries(
            title = "Life log",
            subtitle = "No entries yet",
            unit = "",
            points = days.map { LifeLogPoint(it, null) },
            hasData = false,
            source = LifeLogSource.NONE
        )
    }

    fun formatNumber(value: Double): String =
        if (value % 1.0 == 0.0) value.toInt().toString() else "%.1f".format(value)
}
