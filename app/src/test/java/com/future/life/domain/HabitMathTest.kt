package com.future.life.domain

import com.future.life.data.db.HabitEntity
import com.future.life.data.db.HabitLogEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.ZoneId

class HabitMathTest {
    private val zone: ZoneId = ZoneId.of("UTC")
    private val today: LocalDate = LocalDate.of(2026, 5, 20) // Wednesday

    private fun startOfDay(date: LocalDate): Long =
        date.atStartOfDay(zone).toInstant().toEpochMilli()

    private fun dailyHabit(created: LocalDate = today.minusDays(10)): HabitEntity =
        HabitEntity(id = 1L, name = "Read", createdAt = startOfDay(created))

    private fun log(habitId: Long, date: LocalDate, completed: Boolean = false, skipped: Boolean = false, missed: Boolean = false, value: Double = 0.0): HabitLogEntity =
        HabitLogEntity(habitId = habitId, date = date.toEpochDay(), value = value, completed = completed, skipped = skipped, missed = missed)

    @Test
    fun currentStreakCountsCompletedDaysAndLeavesTodayOpen() {
        val habit = dailyHabit()
        val logs = listOf(
            log(1, today.minusDays(1), completed = true),
            log(1, today.minusDays(2), completed = true),
            log(1, today.minusDays(3), completed = true)
        )
        assertEquals(3, HabitMath.currentStreak(habit, logs, today, zone))
        val withToday = logs + log(1, today, completed = true)
        assertEquals(4, HabitMath.currentStreak(habit, withToday, today, zone))
    }

    @Test
    fun skippedDayDoesNotBreakStreakButMissedDayDoes() {
        val habit = dailyHabit()
        val base = listOf(
            log(1, today.minusDays(1), completed = true),
            log(1, today.minusDays(2), completed = true),
            log(1, today.minusDays(4), completed = true),
            log(1, today.minusDays(5), completed = true)
        )
        val skipped = base + log(1, today.minusDays(3), skipped = true)
        assertEquals(4, HabitMath.currentStreak(habit, skipped, today, zone))
        val missed = base + log(1, today.minusDays(3), missed = true)
        assertEquals(2, HabitMath.currentStreak(habit, missed, today, zone))
    }

    @Test
    fun missingPastDayBreaksDailyStreak() {
        val habit = dailyHabit()
        val logs = listOf(
            log(1, today.minusDays(1), completed = true),
            // today.minusDays(2) missing
            log(1, today.minusDays(3), completed = true)
        )
        assertEquals(1, HabitMath.currentStreak(habit, logs, today, zone))
        assertEquals(1, HabitMath.longestStreak(habit, logs, today, zone))
    }

    @Test
    fun longestStreakFindsBestRun() {
        val habit = dailyHabit()
        val logs = listOf(
            log(1, today.minusDays(1), completed = true),
            log(1, today.minusDays(2), completed = true),
            log(1, today.minusDays(4), completed = true),
            log(1, today.minusDays(5), completed = true),
            log(1, today.minusDays(6), completed = true)
        )
        assertEquals(2, HabitMath.currentStreak(habit, logs, today, zone))
        assertEquals(3, HabitMath.longestStreak(habit, logs, today, zone))
    }

    @Test
    fun specificDaysOnlyScheduledWeekdaysCount() {
        val habit = HabitEntity(
            id = 1L,
            name = "Gym",
            frequency = HabitFrequency.SPECIFIC_DAYS,
            daysMask = DayMask.forDayOfWeek(DayOfWeek.MONDAY) or DayMask.forDayOfWeek(DayOfWeek.WEDNESDAY) or DayMask.forDayOfWeek(DayOfWeek.FRIDAY),
            createdAt = startOfDay(today.minusDays(14))
        )
        assertTrue(HabitMath.isScheduledOn(habit, today, zone))
        assertFalse(HabitMath.isScheduledOn(habit, today.minusDays(1), zone))
        assertTrue(HabitMath.isScheduledOn(habit, today.minusDays(2), zone))
        val logs = listOf(
            log(1, today, completed = true), // this Wednesday
            log(1, today.minusDays(2), completed = true), // this Monday
            log(1, today.minusDays(5), completed = true) // last Friday
        )
        // The previous Wednesday (today.minusDays(7)) is unscheduled-then-missing and ends the run.
        assertEquals(3, HabitMath.currentStreak(habit, logs, today, zone))
    }

    @Test
    fun timesPerWeekHidesOnceQuotaMet() {
        val monday = DateUtils.startOfWeek(today)
        val habit = HabitEntity(
            id = 2L,
            name = "Run",
            frequency = HabitFrequency.TIMES_PER_WEEK,
            timesPerWeek = 2,
            createdAt = startOfDay(monday.minusWeeks(2))
        )
        val logs = listOf(
            log(2, monday, completed = true),
            log(2, monday.plusDays(1), completed = true)
        )
        assertFalse(HabitMath.isDueOn(habit, today, logs, today, zone))
        // Past days of the week remain attributable until the quota is met.
        assertTrue(HabitMath.isDueOn(habit, monday.plusDays(1), logs, today, zone))
        assertEquals(2, HabitMath.weekCompletedCount(2L, monday, logs))
    }

    @Test
    fun timesPerWeekStreakCountsCompletedWeeks() {
        val weekStart = DateUtils.startOfWeek(today)
        val habit = HabitEntity(
            id = 3L,
            name = "Swim",
            frequency = HabitFrequency.TIMES_PER_WEEK,
            timesPerWeek = 1,
            createdAt = startOfDay(weekStart.minusWeeks(4))
        )
        val logs = listOf(
            log(3, weekStart.minusWeeks(1), completed = true),
            log(3, weekStart.minusWeeks(2), completed = true),
            log(3, weekStart.minusWeeks(3), completed = true)
        )
        val (current, longest) = HabitMath.weeklyStreaksForTest(habit, logs, today, zone)
        assertEquals(3, current)
        assertEquals(3, longest)
    }

    @Test
    fun archivedHabitFreezesExpectedHistory() {
        val created = today.minusDays(10)
        val archivedDate = today.minusDays(5)
        val habit = HabitEntity(
            id = 1L,
            name = "Read",
            createdAt = startOfDay(created),
            archived = true,
            archivedAt = startOfDay(archivedDate)
        )
        val logs = listOf(
            log(1, created, completed = true),
            log(1, created.plusDays(1), completed = true),
            log(1, created.plusDays(2), completed = true)
        )
        // Eligible window ends the day before archiving.
        val (expected, actual) = HabitMath.expectedAndActual(habit, logs, created, today, today, zone)
        assertEquals(5, expected) // created .. archivedDate - 1 inclusive
        assertEquals(3, actual)
        assertFalse(HabitMath.isScheduledOn(habit, archivedDate, zone))
        assertFalse(HabitMath.isScheduledOn(habit, today, zone))
    }

    @Test
    fun expectedAndActualIgnoresDaysBeforeCreation() {
        val created = today.minusDays(2)
        val habit = dailyHabit(created)
        val logs = listOf(log(1, created, completed = true), log(1, today, completed = true))
        val (expected, actual) = HabitMath.expectedAndActual(habit, logs, today.minusDays(10), today, today, zone)
        assertEquals(3, expected)
        assertEquals(2, actual)
    }

    @Test
    fun dayStateCategories() {
        val habit = dailyHabit()
        val yesterday = today.minusDays(1)
        assertEquals(HabitDayState.COMPLETED, HabitMath.dayState(habit, listOf(log(1, yesterday, completed = true)), yesterday, today, zone))
        assertEquals(HabitDayState.SKIPPED, HabitMath.dayState(habit, listOf(log(1, yesterday, skipped = true)), yesterday, today, zone))
        assertEquals(HabitDayState.MISSED, HabitMath.dayState(habit, emptyList(), yesterday, today, zone))
        assertEquals(HabitDayState.PENDING, HabitMath.dayState(habit, emptyList(), today, today, zone))
    }

    @Test
    fun formatValueDropsTrailingZeroForIntegers() {
        assertEquals("2", HabitMath.formatValue(2.0))
        assertEquals("2.5", HabitMath.formatValue(2.5))
    }
}

// Exposes the private weekly streak helper through the public API surface without changing production behavior.
private fun HabitMath.weeklyStreaksForTest(habit: HabitEntity, logs: List<HabitLogEntity>, today: LocalDate, zone: ZoneId): Pair<Int, Int> =
    currentStreak(habit, logs, today, zone) to longestStreak(habit, logs, today, zone)
