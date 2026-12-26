package com.future.life.domain

import com.future.life.data.db.ActivityEntity
import com.future.life.data.db.EventEntity
import com.future.life.data.db.HabitEntity
import com.future.life.data.db.HabitLogEntity
import com.future.life.data.db.TaskEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId

class DashboardMathTest {
    private val zone: ZoneId = ZoneId.of("UTC")
    private val today: LocalDate = LocalDate.of(2026, 4, 15)

    private fun startOfDay(date: LocalDate): Long =
        date.atStartOfDay(zone).toInstant().toEpochMilli()

    private fun at(date: LocalDate, hour: Int, minute: Int = 0): Long =
        date.atStartOfDay(zone)
            .plusHours(hour.toLong())
            .plusMinutes(minute.toLong())
            .toInstant()
            .toEpochMilli()

    private fun dailyHabit(
        id: Long = 1L,
        created: LocalDate = today.minusDays(60),
        archived: Boolean = false,
        archivedAt: Long? = null
    ): HabitEntity = HabitEntity(
        id = id,
        name = "Read",
        createdAt = startOfDay(created),
        archived = archived,
        archivedAt = archivedAt
    )

    private fun task(
        id: Long,
        title: String,
        dueAt: Long? = null,
        dueHasTime: Boolean = true,
        completed: Boolean = false,
        completedAt: Long? = null,
        archived: Boolean = false,
        scheduledStart: Long? = null,
        scheduledEnd: Long? = null
    ): TaskEntity = TaskEntity(
        id = id,
        title = title,
        dueAt = dueAt,
        dueHasTime = dueHasTime,
        completed = completed,
        completedAt = completedAt,
        archived = archived,
        scheduledStart = scheduledStart,
        scheduledEnd = scheduledEnd
    )

    private fun activity(
        id: Long,
        title: String,
        startMinute: Int,
        endMinute: Int,
        date: LocalDate = today,
        completed: Boolean = false
    ): ActivityEntity = ActivityEntity(
        id = id,
        title = title,
        date = date.toEpochDay(),
        startMinute = startMinute,
        endMinute = endMinute,
        completed = completed
    )

    @Test
    fun nextActionChoosesOverdueAndActiveBlockFirst() {
        val now = at(today, 10)
        val overdue = task(1, "Invoice", dueAt = at(today.minusDays(1), 18))
        val dueToday = task(2, "Call", dueAt = at(today, 15))
        val active = activity(1, "Deep work", startMinute = 9 * 60 + 30, endMinute = 10 * 60 + 30)
        val habit = dailyHabit(10)

        val withOverdue = DashboardMath.chooseNextAction(
            tasks = listOf(overdue, dueToday),
            activeHabits = listOf(habit),
            logs = emptyList(),
            activities = listOf(active),
            today = today,
            now = now,
            zone = zone
        )
        assertEquals(NextActionKind.TASK, withOverdue.kind)
        assertEquals("Invoice", withOverdue.title)
        assertTrue(withOverdue.meta.contains("Overdue"))

        val withoutOverdue = DashboardMath.chooseNextAction(
            tasks = listOf(dueToday),
            activeHabits = listOf(habit),
            logs = emptyList(),
            activities = listOf(active),
            today = today,
            now = now,
            zone = zone
        )
        assertEquals(NextActionKind.ACTIVITY, withoutOverdue.kind)
        assertEquals("Deep work", withoutOverdue.title)
    }

    @Test
    fun nextActionPlacesUpcomingBlockBeforeTimedTaskAndHabit() {
        val now = at(today, 9)
        val scheduled = task(
            id = 1,
            title = "Plan session",
            scheduledStart = at(today, 11),
            scheduledEnd = at(today, 12)
        )
        val due = task(2, "Call", dueAt = at(today, 15))
        val habit = dailyHabit(10)

        val withBlock = DashboardMath.chooseNextAction(
            tasks = listOf(due, scheduled),
            activeHabits = listOf(habit),
            logs = emptyList(),
            activities = emptyList(),
            today = today,
            now = now,
            zone = zone
        )
        assertEquals("Plan session", withBlock.title)

        val withoutBlock = DashboardMath.chooseNextAction(
            tasks = listOf(due),
            activeHabits = listOf(habit),
            logs = emptyList(),
            activities = emptyList(),
            today = today,
            now = now,
            zone = zone
        )
        assertEquals("Call", withoutBlock.title)

        val onlyHabit = DashboardMath.chooseNextAction(
            tasks = emptyList(),
            activeHabits = listOf(habit),
            logs = emptyList(),
            activities = emptyList(),
            today = today,
            now = now,
            zone = zone
        )
        assertEquals(NextActionKind.HABIT, onlyHabit.kind)
    }

    @Test
    fun skippedHabitsAreNotOfferedOrCountedAsRemaining() {
        val pending = dailyHabit(1)
        val skipped = dailyHabit(2)
        val completed = dailyHabit(3)
        val logs = listOf(
            HabitLogEntity(habitId = 2, date = today.toEpochDay(), skipped = true),
            HabitLogEntity(habitId = 3, date = today.toEpochDay(), completed = true)
        )

        val snapshot = DashboardMath.todaySnapshot(
            tasks = emptyList(),
            activeHabits = listOf(pending, skipped, completed),
            logs = logs,
            events = emptyList(),
            activities = emptyList(),
            today = today,
            now = at(today, 10),
            zone = zone
        )
        assertEquals(2, snapshot.habitsDue)
        assertEquals(1, snapshot.habitsDone)

        val hero = DashboardMath.chooseNextAction(
            tasks = emptyList(),
            activeHabits = listOf(pending, skipped, completed),
            logs = logs,
            activities = emptyList(),
            today = today,
            now = at(today, 10),
            zone = zone
        )
        assertEquals(NextActionKind.HABIT, hero.kind)
        assertEquals(1L, hero.habit?.id)
    }

    @Test
    fun todaySnapshotCountsRelevantTasksBlocksAndEvents() {
        val now = at(today, 10)
        val tasks = listOf(
            task(1, "Due today", dueAt = at(today, 15)),
            task(2, "Overdue", dueAt = at(today.minusDays(1), 18)),
            task(3, "Done today", dueAt = at(today.minusDays(2), 12), completed = true, completedAt = at(today, 9)),
            task(4, "Future", dueAt = at(today.plusDays(1), 12)),
            task(5, "Archived", dueAt = at(today, 12), archived = true),
            task(6, "Inbox")
        )
        val activities = listOf(
            activity(1, "Later block", startMinute = 11 * 60, endMinute = 12 * 60),
            activity(2, "Ended block", startMinute = 9 * 60, endMinute = 10 * 60),
            activity(3, "Done block", startMinute = 10 * 60 + 30, endMinute = 11 * 60 + 30, completed = true),
            activity(4, "Tomorrow block", startMinute = 10 * 60 + 30, endMinute = 11 * 60 + 30, date = today.plusDays(1))
        )
        val event = EventEntity(
            id = 1,
            title = "Standup",
            startAt = at(today, 14),
            endAt = at(today, 14, 30)
        )

        val snapshot = DashboardMath.todaySnapshot(
            tasks = tasks,
            activeHabits = emptyList(),
            logs = emptyList(),
            events = listOf(event),
            activities = activities,
            today = today,
            now = now,
            zone = zone
        )
        assertEquals(1, snapshot.tasksDone)
        assertEquals(2, snapshot.tasksRemaining)
        assertEquals(1, snapshot.blocksRemaining)
        assertEquals(1, snapshot.events.size)
        assertEquals("Standup", snapshot.events.first().title)
    }

    @Test
    fun upcomingEventsKeepsOngoingAllDayAndRecurringOccurrences() {
        val now = at(today, 12)
        val ongoingAllDay = EventEntity(
            id = 1,
            title = "Offsite",
            startAt = startOfDay(today.minusDays(1)),
            endAt = startOfDay(today.plusDays(1)),
            allDay = true
        )
        val pastTimed = EventEntity(
            id = 2,
            title = "Past",
            startAt = at(today, 9),
            endAt = at(today, 10)
        )
        val later = EventEntity(
            id = 3,
            title = "Dentist",
            startAt = at(today, 15),
            endAt = at(today, 16)
        )
        val recurring = EventEntity(
            id = 4,
            title = "Daily review",
            startAt = at(today.minusDays(5), 13),
            endAt = at(today.minusDays(5), 13, 30),
            recurrence = RecurrenceType.DAILY
        )

        val result = DashboardMath.upcomingEvents(
            events = listOf(ongoingAllDay, pastTimed, later, recurring),
            today = today,
            now = now,
            zone = zone,
            limit = 10
        )
        val titles = result.map { it.title }
        assertTrue("Offsite" in titles)
        assertTrue("Dentist" in titles)
        assertTrue("Daily review" in titles)
        assertFalse("Past" in titles)
        assertEquals(at(today, 13), result.first { it.title == "Daily review" }.startAt)
    }

    @Test
    fun consistencyEmptyDataIsSafe() {
        val snapshot = DashboardMath.consistency(emptyList(), emptyList(), emptyList(), today, zone)
        assertNull(snapshot.weeklyPercent)
        assertNull(snapshot.fourWeekPercent)
        assertNull(snapshot.recovery)
        assertFalse(snapshot.hasData)
        assertEquals(84, snapshot.heatmap.size)
        assertEquals(LocalDate.of(2026, 1, 26), snapshot.heatmap.first().date)
        assertEquals(LocalDate.of(2026, 4, 19), snapshot.heatmap.last().date)
        assertEquals(4, snapshot.heatmap.count { it.isFuture })
    }

    @Test
    fun consistencyComputesWeeklyAndFourWeekPercentages() {
        val habit = dailyHabit(1, created = today.minusDays(60))
        val completedDates = listOf(
            today,
            today.minusDays(2),
            today.minusDays(7),
            today.minusDays(8),
            today.minusDays(9),
            today.minusDays(10),
            today.minusDays(14),
            today.minusDays(15),
            today.minusDays(16),
            today.minusDays(17),
            today.minusDays(21),
            today.minusDays(22)
        )
        val missedDate = today.minusDays(1)
        val daily = (0L..27L).map { offset ->
            val date = today.minusDays(offset)
            DailyMetric(
                date = date,
                habitsCompleted = if (date in completedDates) 1 else 0,
                habitsMissed = if (date == missedDate) 1 else 0,
                tasksCompleted = 0,
                focusSeconds = 0
            )
        }

        val snapshot = DashboardMath.consistency(listOf(habit), emptyList(), daily, today, zone)
        assertEquals(67, snapshot.weeklyPercent)
        assertEquals(50, snapshot.fourWeekPercent)
        assertTrue(snapshot.hasData)

        val todayHeat = snapshot.heatmap.first { it.date == today }
        assertEquals(1, todayHeat.completed)
        assertEquals(1, todayHeat.expected)
        assertEquals(1f, todayHeat.ratio, 0.001f)
        assertFalse(todayHeat.isFuture)

        val missedHeat = snapshot.heatmap.first { it.date == missedDate }
        assertEquals(1, missedHeat.missed)
        assertEquals(1, missedHeat.expected)
        assertEquals(0f, missedHeat.ratio, 0.001f)

        val tomorrow = snapshot.heatmap.first { it.date == today.plusDays(1) }
        assertTrue(tomorrow.isFuture)
        assertEquals(0, tomorrow.expected)
        assertEquals(0f, tomorrow.ratio, 0.001f)
    }

    @Test
    fun expectedForHabitHandlesWeeklySpecificAndArchivedHabits() {
        val weekly = HabitEntity(
            id = 5,
            name = "Run",
            frequency = HabitFrequency.TIMES_PER_WEEK,
            timesPerWeek = 3,
            createdAt = startOfDay(today.minusDays(90))
        )
        val weekStart = DateUtils.startOfWeek(today)
        assertEquals(3, DashboardMath.weeklyExpectedForHabit(weekly, weekStart, today, zone))
        assertEquals(14, DashboardMath.expectedForHabit(weekly, today.minusDays(29), today, today, zone))
        assertEquals(0, DashboardMath.expectedForHabit(weekly, today.plusDays(1), today.plusDays(5), today, zone))

        val scheduled = HabitEntity(
            id = 6,
            name = "Gym",
            frequency = HabitFrequency.SPECIFIC_DAYS,
            daysMask = DayMask.WEDNESDAY or DayMask.FRIDAY,
            createdAt = startOfDay(LocalDate.of(2026, 4, 1))
        )
        assertEquals(5, DashboardMath.expectedForHabit(scheduled, LocalDate.of(2026, 4, 1), today, today, zone))

        val archived = scheduled.copy(
            archived = true,
            archivedAt = startOfDay(LocalDate.of(2026, 4, 10))
        )
        assertEquals(3, DashboardMath.expectedForHabit(archived, LocalDate.of(2026, 4, 1), today, today, zone))
    }

    @Test
    fun recoverySuggestsSmallestStepAfterRecentGap() {
        val habit = HabitEntity(
            id = 1,
            name = "Stretch",
            type = HabitType.DURATION,
            targetValue = 10.0,
            unit = "min",
            createdAt = startOfDay(today.minusDays(30))
        )
        val missed = HabitLogEntity(habitId = 1, date = today.minusDays(1).toEpochDay(), missed = true)

        val snapshot = DashboardMath.consistency(listOf(habit), listOf(missed), emptyList(), today, zone)
        val step = snapshot.recovery
        assertNotNull(step)
        assertEquals("Just 5 min", step!!.tinyStep)
        assertEquals(today.minusDays(1), step.missedDate)

        val completedToday = HabitLogEntity(habitId = 1, date = today.toEpochDay(), completed = true)
        assertNull(DashboardMath.consistency(listOf(habit), listOf(missed, completedToday), emptyList(), today, zone).recovery)

        val skippedInstead = HabitLogEntity(habitId = 1, date = today.minusDays(1).toEpochDay(), skipped = true)
        val earlierDone = (2L..7L).map { daysAgo ->
            HabitLogEntity(habitId = 1, date = today.minusDays(daysAgo).toEpochDay(), completed = true)
        }
        assertNull(DashboardMath.consistency(listOf(habit), listOf(skippedInstead) + earlierDone, emptyList(), today, zone).recovery)
    }

    @Test
    fun realityComputesWindowsCapacityAndFocusEstimate() {
        val habit = dailyHabit(1, created = today.minusDays(60))
        val daily = (29L downTo 0L).map { offset ->
            DailyMetric(
                date = today.minusDays(offset),
                habitsCompleted = 1,
                habitsMissed = 0,
                tasksCompleted = 1,
                focusSeconds = 0
            )
        }
        val snapshot = DashboardMath.reality(
            activeHabits = listOf(habit),
            daily = daily,
            today = today,
            zone = zone,
            plannedTasks7 = 10,
            completedTasks7 = 5,
            plannedTasks30 = 20,
            completedTasks30 = 12,
            plannedFocusSec30 = 30 * 1800,
            actualFocusSec30 = 30 * 1200,
            focusSessions30 = 15
        )

        assertEquals(17, snapshot.week.planned)
        assertEquals(12, snapshot.week.completed)
        assertEquals(12f / 17f, snapshot.week.rate!!, 0.0001f)
        assertEquals(50, snapshot.month.planned)
        assertEquals(42, snapshot.month.completed)
        assertEquals(0.84f, snapshot.month.rate!!, 0.0001f)
        assertEquals(2f, snapshot.capacityItemsPerDay, 0.001f)
        assertEquals(20f, snapshot.capacityFocusMinPerDay, 0.001f)

        val time = snapshot.time
        assertNotNull(time)
        assertEquals(30f, time!!.plannedMinPerDay, 0.001f)
        assertEquals(20f, time.actualMinPerDay, 0.001f)
        assertEquals(15, time.sessions)
        assertTrue(snapshot.hasData)
    }

    @Test
    fun realityHandlesNoDataAndNoFocusSessions() {
        val empty = DashboardMath.reality(
            activeHabits = emptyList(),
            daily = emptyList(),
            today = today,
            zone = zone,
            plannedTasks7 = 0,
            completedTasks7 = 0,
            plannedTasks30 = 0,
            completedTasks30 = 0,
            plannedFocusSec30 = 0,
            actualFocusSec30 = 0,
            focusSessions30 = 0
        )
        assertFalse(empty.hasData)
        assertNull(empty.time)
        assertEquals(0, empty.week.planned)
        assertNull(empty.week.rate)

        val plannedOnly = DashboardMath.reality(
            activeHabits = emptyList(),
            daily = emptyList(),
            today = today,
            zone = zone,
            plannedTasks7 = 3,
            completedTasks7 = 1,
            plannedTasks30 = 4,
            completedTasks30 = 2,
            plannedFocusSec30 = 12000,
            actualFocusSec30 = 6000,
            focusSessions30 = 0
        )
        assertTrue(plannedOnly.hasData)
        assertNull(plannedOnly.time)
        assertEquals(1f / 3f, plannedOnly.week.rate!!, 0.001f)
    }

    @Test
    fun lifeLogChoosesMostLoggedTrackerAndFillsMissingDays() {
        val trackers = listOf(
            TrackerTrack(1, "Water", "ml", today.minusDays(2), 250.0),
            TrackerTrack(1, "Water", "ml", today.minusDays(1), 500.0),
            TrackerTrack(1, "Water", "ml", today, 750.0),
            TrackerTrack(2, "Run", "km", today, 5.0)
        )

        val series = DashboardMath.lifeLog(trackers, emptyList(), today)
        assertEquals(LifeLogSource.TRACKER, series.source)
        assertEquals("Water", series.title)
        assertEquals("ml", series.unit)
        assertEquals("Last 14 days · 3 entries", series.subtitle)
        assertEquals(14, series.points.size)
        assertEquals(750f, series.points.last().value!!, 0.001f)
        assertNull(series.points[10].value)
        assertTrue(series.hasData)
    }

    @Test
    fun lifeLogFallsBackFromFocusToItemsToEmpty() {
        val focusSeries = DashboardMath.lifeLog(
            trackers = emptyList(),
            daily = listOf(
                DailyMetric(today.minusDays(1), habitsCompleted = 2, habitsMissed = 0, tasksCompleted = 1, focusSeconds = 600)
            ),
            today = today
        )
        assertEquals(LifeLogSource.FOCUS, focusSeries.source)
        assertEquals("Focus minutes", focusSeries.title)
        assertEquals(10f, focusSeries.points[12].value!!, 0.001f)
        assertEquals(0f, focusSeries.points[13].value!!, 0.001f)

        val itemsSeries = DashboardMath.lifeLog(
            trackers = emptyList(),
            daily = listOf(
                DailyMetric(today, habitsCompleted = 2, habitsMissed = 0, tasksCompleted = 1, focusSeconds = 0)
            ),
            today = today
        )
        assertEquals(LifeLogSource.ITEMS, itemsSeries.source)
        assertEquals("Completed items", itemsSeries.title)
        assertEquals(3f, itemsSeries.points.last().value!!, 0.001f)

        val emptySeries = DashboardMath.lifeLog(emptyList(), emptyList(), today)
        assertEquals(LifeLogSource.NONE, emptySeries.source)
        assertEquals("Life log", emptySeries.title)
        assertFalse(emptySeries.hasData)
        assertEquals(14, emptySeries.points.size)
        assertTrue(emptySeries.points.all { it.value == null })
    }
}
