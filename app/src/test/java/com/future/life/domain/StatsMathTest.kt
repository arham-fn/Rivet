package com.future.life.domain

import com.future.life.data.db.FocusSessionEntity
import com.future.life.data.db.GoalEntity
import com.future.life.data.db.HabitEntity
import com.future.life.data.db.HabitLogEntity
import com.future.life.data.db.MilestoneEntity
import com.future.life.data.db.TaskEntity
import com.future.life.data.db.TrackerEntryEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class StatsMathTest {
    private val zone: ZoneId = ZoneId.of("UTC")
    private val today: LocalDate = LocalDate.of(2026, 4, 15) // Wednesday

    private fun startOfDay(date: LocalDate): Long =
        date.atStartOfDay(zone).toInstant().toEpochMilli()

    private fun entry(trackerId: Long, date: LocalDate, value: Double) =
        TrackerEntryEntity(trackerId = trackerId, date = date.toEpochDay(), value = value)

    @Test
    fun goalProgressUsesMilestonesWhenPresentOtherwiseManual() {
        val goal = GoalEntity(id = 1, title = "G", manualProgress = 40)
        assertEquals(40, GoalMath.progress(goal, emptyList()))
        val milestones = listOf(
            MilestoneEntity(id = 1, goalId = 1, title = "a", done = true),
            MilestoneEntity(id = 2, goalId = 1, title = "b", done = false),
            MilestoneEntity(id = 3, goalId = 1, title = "c", done = false)
        )
        assertEquals(33, GoalMath.progress(goal, milestones))
        val allDone = milestones.map { it.copy(done = true) }
        assertEquals(100, GoalMath.progress(goal, allDone))
    }

    @Test
    fun goalDaysRemainingUsesEpochDayStorage() {
        val noDate = GoalEntity(id = 1, title = "G", targetDate = null)
        assertNull(GoalMath.daysRemaining(noDate, today, zone))
        val goal = GoalEntity(id = 1, title = "G", targetDate = today.plusDays(10).toEpochDay())
        assertEquals(10L, GoalMath.daysRemaining(goal, today, zone))
        val past = goal.copy(targetDate = today.minusDays(3).toEpochDay())
        assertEquals(-3L, GoalMath.daysRemaining(past, today, zone))
    }

    @Test
    fun trackerSumsRespectPeriodBoundaries() {
        val entries = listOf(
            // Week of Monday 2026-04-13 .. Sunday 2026-04-19
            entry(1, LocalDate.of(2026, 4, 12), 100.0), // previous week (Sunday)
            entry(1, LocalDate.of(2026, 4, 13), 2.0),
            entry(1, today, 3.0),
            entry(1, LocalDate.of(2026, 4, 19), 4.0),
            entry(2, today, 50.0) // different tracker
        )
        assertEquals(5.0, StatsMath.trackerPeriodSum(entries, 1, TrackerFrequency.WEEKLY, today), 0.001)
        assertEquals(3.0, StatsMath.trackerPeriodSum(entries, 1, TrackerFrequency.DAILY, today), 0.001)
        // Monthly includes Apr 12 and Apr 13 and today; the future Apr 19 entry is not counted yet.
        assertEquals(105.0, StatsMath.trackerPeriodSum(entries, 1, TrackerFrequency.MONTHLY, today), 0.001)
        assertEquals(0.625f, StatsMath.trackerPeriodProgress(1, 8.0, entries, TrackerFrequency.WEEKLY, today), 0.001f)
        assertEquals(1f, StatsMath.trackerPeriodProgress(1, 2.0, entries, TrackerFrequency.WEEKLY, today), 0.001f)
        assertEquals(0f, StatsMath.trackerPeriodProgress(1, 0.0, entries, TrackerFrequency.WEEKLY, today), 0.001f)
    }

    @Test
    fun trackerPeriodStartAlignsToMondayAndMonthStart() {
        assertEquals(LocalDate.of(2026, 4, 13), StatsMath.trackerPeriodStart(TrackerFrequency.WEEKLY, today))
        assertEquals(LocalDate.of(2026, 4, 1), StatsMath.trackerPeriodStart(TrackerFrequency.MONTHLY, today))
        assertEquals(today, StatsMath.trackerPeriodStart(TrackerFrequency.DAILY, today))
    }

    @Test
    fun dailyProgressAveragesHabitsAndRelevantTasks() {
        val habit = HabitEntity(id = 1, name = "Read", createdAt = startOfDay(today.minusDays(3)))
        val logs = listOf(HabitLogEntity(habitId = 1, date = today.toEpochDay(), completed = true))
        val tasks = listOf(
            TaskEntity(id = 1, title = "Today", dueAt = startOfDay(today) + 18 * 3600_000L, dueHasTime = true),
            TaskEntity(id = 2, title = "Done today", dueAt = startOfDay(today) + 9 * 3600_000L, dueHasTime = true, completed = true, completedAt = startOfDay(today) + 10 * 3600_000L),
            TaskEntity(id = 3, title = "Future", dueAt = startOfDay(today.plusDays(2)))
        )
        val progress = StatsMath.dailyProgress(
            habits = listOf(habit),
            logs = logs,
            tasks = tasks,
            today = today,
            now = startOfDay(today) + 12 * 3600_000L,
            zone = zone
        )
        assertEquals(1, progress.habitsDone)
        assertEquals(1, progress.habitsTotal)
        assertEquals(1, progress.tasksDone)
        assertEquals(2, progress.tasksTotal)
        assertEquals(0.75f, progress.percent, 0.001f)
    }

    @Test
    fun dailyProgressWithNoObligationsIsZero() {
        val progress = StatsMath.dailyProgress(emptyList(), emptyList(), emptyList(), today, startOfDay(today), zone)
        assertEquals(0f, progress.percent, 0.001f)
    }

    @Test
    fun rangeStatsComputesSeriesAndAggregates() {
        val from = today.minusDays(3)
        val habit = HabitEntity(id = 1, name = "Study", category = "Fitness", createdAt = startOfDay(from.minusDays(5)))
        val logs = listOf(
            HabitLogEntity(habitId = 1, date = today.minusDays(2).toEpochDay(), completed = true),
            HabitLogEntity(habitId = 1, date = today.toEpochDay(), completed = true)
        )
        val tasks = listOf(
            TaskEntity(id = 1, title = "A", completed = true, completedAt = startOfDay(today.minusDays(1)) + 3600_000L),
            TaskEntity(id = 2, title = "B", completed = true, completedAt = startOfDay(today) + 3600_000L),
            TaskEntity(id = 3, title = "C", completed = true, completedAt = startOfDay(from.minusDays(3)) + 3600_000L) // outside range
        )
        val sessions = listOf(
            FocusSessionEntity(startedAt = startOfDay(today.minusDays(1)) + 10 * 3600_000L, endedAt = startOfDay(today.minusDays(1)) + 10 * 3600_000L + 25 * 60_000L, plannedSeconds = 1500, focusedSeconds = 1500, label = "Study", category = "Study"),
            FocusSessionEntity(startedAt = startOfDay(today) + 10 * 3600_000L, endedAt = startOfDay(today) + 10 * 3600_000L + 40 * 60_000L, plannedSeconds = 2400, focusedSeconds = 2400, label = "Write", category = "Work")
        )
        val stats = StatsMath.rangeStats(from, today, listOf(habit), logs, tasks, sessions, zone)
        assertEquals(4, stats.totalDays)
        assertEquals(4, stats.series.size)
        assertEquals(2, stats.tasksCompleted)
        assertEquals(65, stats.focusMinutes)
        assertEquals(25, stats.studyMinutes)
        assertEquals(2, stats.exerciseSessions)
        assertEquals(2, stats.focusSessionCount)
        assertEquals(0.5f, stats.habitConsistency ?: 0f, 0.001f)
        assertEquals(3, stats.productiveDays)
        // Day-by-day series reflects the same numbers.
        assertEquals(25, stats.series[2].focusMinutes) // yesterday
        assertEquals(1, stats.series[2].tasksCompleted)
        assertEquals(0, stats.series[0].tasksCompleted)
        assertTrue(stats.series[1].productive) // habit completed two days ago
        assertEquals(1, stats.series[1].habitsCompleted)
        assertFalse(stats.series[0].productive) // range start had no obligations met
        assertEquals(0, stats.series[2].habitsCompleted)
    }
}
