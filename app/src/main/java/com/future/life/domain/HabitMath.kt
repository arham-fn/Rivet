package com.future.life.domain

import com.future.life.data.db.HabitEntity
import com.future.life.data.db.HabitLogEntity
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit

enum class HabitDayState { COMPLETED, SKIPPED, MISSED, PARTIAL, PENDING, NOT_DUE }

object HabitMath {

    fun createdDate(habit: HabitEntity, zone: ZoneId = DateUtils.zone()): LocalDate =
        habit.createdAt.toLocalDate(zone)

    fun effectiveToday(habit: HabitEntity, today: LocalDate, zone: ZoneId = DateUtils.zone()): LocalDate {
        val archived = habit.archivedAt ?: return today
        val archiveDate = archived.toLocalDate(zone).minusDays(1)
        return if (archiveDate.isBefore(today)) archiveDate else today
    }

    fun isScheduledOn(habit: HabitEntity, date: LocalDate, zone: ZoneId = DateUtils.zone()): Boolean {
        if (date.isBefore(createdDate(habit, zone))) return false
        if (habit.archived) {
            val archiveDate = habit.archivedAt?.toLocalDate(zone) ?: return false
            if (!date.isBefore(archiveDate)) return false
        }
        return when (habit.frequency) {
            HabitFrequency.DAILY -> true
            HabitFrequency.SPECIFIC_DAYS -> habit.daysMask and dayOfWeekBit(date.dayOfWeek) != 0
            HabitFrequency.TIMES_PER_WEEK -> true
        }
    }

    fun weekCompletedCount(habitId: Long, weekStart: LocalDate, logs: List<HabitLogEntity>): Int {
        val from = weekStart.toEpochDay()
        val to = weekStart.plusDays(6).toEpochDay()
        return logs.count { it.habitId == habitId && it.completed && it.date in from..to }
    }

    /** Whether the habit belongs on the user's plate for [date] (for TIMES_PER_WEEK it hides once the week's quota is met). */
    fun isDueOn(
        habit: HabitEntity,
        date: LocalDate,
        logs: List<HabitLogEntity>,
        today: LocalDate = DateUtils.today(),
        zone: ZoneId = DateUtils.zone()
    ): Boolean {
        if (date.isBefore(createdDate(habit, zone))) return false
        if (habit.archived) {
            val archiveDate = habit.archivedAt?.toLocalDate(zone) ?: return false
            if (!date.isBefore(archiveDate)) return false
        }
        return when (habit.frequency) {
            HabitFrequency.DAILY -> true
            HabitFrequency.SPECIFIC_DAYS -> habit.daysMask and dayOfWeekBit(date.dayOfWeek) != 0
            HabitFrequency.TIMES_PER_WEEK -> {
                val log = logs.firstOrNull { it.habitId == habit.id && it.date == date.toEpochDay() }
                if (log != null && (log.completed || log.skipped || log.missed)) return true
                if (!date.isAfter(today) && date.isBefore(today)) {
                    // For past days, show as due only if the week's quota was not already fulfilled before that day.
                    val weekStart = DateUtils.startOfWeek(date).toEpochDay()
                    val before = logs.count {
                        it.habitId == habit.id && it.completed && it.date in weekStart until date.toEpochDay()
                    }
                    before < habit.timesPerWeek.coerceAtLeast(1)
                } else {
                    val weekStart = DateUtils.startOfWeek(date)
                    weekCompletedCount(habit.id, weekStart, logs) < habit.timesPerWeek.coerceAtLeast(1)
                }
            }
        }
    }

    fun currentStreak(
        habit: HabitEntity,
        logs: List<HabitLogEntity>,
        today: LocalDate = DateUtils.today(),
        zone: ZoneId = DateUtils.zone()
    ): Int {
        val created = createdDate(habit, zone)
        val byDate = logs.filter { it.habitId == habit.id }.associateBy { it.date }
        if (habit.frequency == HabitFrequency.TIMES_PER_WEEK) {
            return weeklyStreaks(habit, logs, today, zone).first
        }
        var cursor = effectiveToday(habit, today, zone)
        var streak = 0
        var guard = 0
        // Today never breaks a streak while it is still open.
        if (isScheduledOn(habit, cursor, zone)) {
            val log = byDate[cursor.toEpochDay()]
            if (log?.missed == true) return 0
            if (log?.completed != true && log?.skipped != true) cursor = cursor.minusDays(1)
        } else {
            cursor = cursor.minusDays(1)
        }
        while (!cursor.isBefore(created) && guard < 5000) {
            guard++
            if (isScheduledOn(habit, cursor, zone)) {
                val log = byDate[cursor.toEpochDay()]
                when {
                    log?.completed == true -> streak++
                    log?.skipped == true -> Unit
                    else -> return streak
                }
            }
            cursor = cursor.minusDays(1)
        }
        return streak
    }

    fun longestStreak(
        habit: HabitEntity,
        logs: List<HabitLogEntity>,
        today: LocalDate = DateUtils.today(),
        zone: ZoneId = DateUtils.zone()
    ): Int {
        if (habit.frequency == HabitFrequency.TIMES_PER_WEEK) {
            return weeklyStreaks(habit, logs, today, zone).second
        }
        val created = createdDate(habit, zone)
        val byDate = logs.filter { it.habitId == habit.id }.associateBy { it.date }
        val endDate = effectiveToday(habit, today, zone)
        var cursor = created
        var current = 0
        var best = 0
        var guard = 0
        while (!cursor.isAfter(endDate) && guard < 5000) {
            guard++
            if (isScheduledOn(habit, cursor, zone)) {
                val log = byDate[cursor.toEpochDay()]
                when {
                    log?.completed == true -> {
                        current++
                        if (current > best) best = current
                    }
                    log?.skipped == true -> Unit
                    else -> current = 0
                }
            }
            cursor = cursor.plusDays(1)
        }
        return best
    }

    private fun weeklyStreaks(
        habit: HabitEntity,
        logs: List<HabitLogEntity>,
        today: LocalDate,
        zone: ZoneId
    ): Pair<Int, Int> {
        val target = habit.timesPerWeek.coerceAtLeast(1)
        val createdWeek = DateUtils.startOfWeek(createdDate(habit, zone))
        val currentWeek = DateUtils.startOfWeek(effectiveToday(habit, today, zone))

        var current = 0
        var cursor = currentWeek
        var guard = 0
        if (weekCompletedCount(habit.id, cursor, logs) >= target) {
            current++
        }
        cursor = cursor.minusWeeks(1)
        while (!cursor.isBefore(createdWeek) && guard < 520) {
            guard++
            if (weekCompletedCount(habit.id, cursor, logs) >= target) current++ else break
            cursor = cursor.minusWeeks(1)
        }

        var best = 0
        var run = 0
        cursor = createdWeek
        guard = 0
        while (!cursor.isAfter(currentWeek) && guard < 520) {
            guard++
            if (weekCompletedCount(habit.id, cursor, logs) >= target) {
                run++
                if (run > best) best = run
            } else if (cursor != currentWeek) {
                run = 0
            }
            cursor = cursor.plusWeeks(1)
        }
        return current to maxOf(current, best)
    }

    fun periodProgress(habit: HabitEntity, logs: List<HabitLogEntity>, date: LocalDate): Pair<Double, Double> {
        val log = logs.firstOrNull { it.habitId == habit.id && it.date == date.toEpochDay() }
        return when (habit.frequency) {
            HabitFrequency.TIMES_PER_WEEK -> {
                val count = weekCompletedCount(habit.id, DateUtils.startOfWeek(date), logs).toDouble()
                count to habit.timesPerWeek.coerceAtLeast(1).toDouble()
            }
            else -> when (habit.type) {
                HabitType.BOOLEAN -> (if (log?.completed == true) 1.0 else 0.0) to 1.0
                else -> (log?.value ?: 0.0) to habit.targetValue.coerceAtLeast(0.001)
            }
        }
    }

    fun expectedAndActual(
        habit: HabitEntity,
        logs: List<HabitLogEntity>,
        from: LocalDate,
        to: LocalDate,
        today: LocalDate = DateUtils.today(),
        zone: ZoneId = DateUtils.zone()
    ): Pair<Int, Int> {
        val start = maxOf(from, createdDate(habit, zone))
        val end = minOf(to, effectiveToday(habit, today, zone))
        if (end.isBefore(start)) return 0 to 0
        val mine = logs.filter { it.habitId == habit.id }
        return when (habit.frequency) {
            HabitFrequency.TIMES_PER_WEEK -> {
                val target = habit.timesPerWeek.coerceAtLeast(1)
                var expected = 0
                var actual = 0
                var week = DateUtils.startOfWeek(start)
                while (!week.isAfter(end)) {
                    val weekEnd = week.plusDays(6)
                    // Count only weeks that have fully elapsed by the end of the range.
                    if (!weekEnd.isAfter(end)) {
                        expected += target
                        actual += minOf(target, weekCompletedCount(habit.id, week, mine))
                    }
                    week = week.plusWeeks(1)
                }
                expected to actual
            }
            else -> {
                var expected = 0
                var actual = 0
                var cursor = start
                val completedDates = mine.filter { it.completed }.map { it.date }.toHashSet()
                while (!cursor.isAfter(end)) {
                    if (isScheduledOn(habit, cursor, zone)) {
                        expected++
                        if (completedDates.contains(cursor.toEpochDay())) actual++
                    }
                    cursor = cursor.plusDays(1)
                }
                expected to actual
            }
        }
    }

    fun completionRate(
        habit: HabitEntity,
        logs: List<HabitLogEntity>,
        from: LocalDate,
        to: LocalDate,
        today: LocalDate = DateUtils.today(),
        zone: ZoneId = DateUtils.zone()
    ): Float? {
        val (expected, actual) = expectedAndActual(habit, logs, from, to, today, zone)
        return if (expected == 0) null else (actual.toFloat() / expected.toFloat()).coerceIn(0f, 1f)
    }

    fun dayState(
        habit: HabitEntity,
        logs: List<HabitLogEntity>,
        date: LocalDate,
        today: LocalDate = DateUtils.today(),
        zone: ZoneId = DateUtils.zone()
    ): HabitDayState {
        val log = logs.firstOrNull { it.habitId == habit.id && it.date == date.toEpochDay() }
        val due = isDueOn(habit, date, logs, today, zone)
        return when {
            log?.completed == true -> HabitDayState.COMPLETED
            log?.skipped == true -> HabitDayState.SKIPPED
            log?.missed == true -> HabitDayState.MISSED
            !due -> HabitDayState.NOT_DUE
            date.isBefore(today) -> HabitDayState.MISSED
            log != null && habit.type != HabitType.BOOLEAN && log.value > 0.0 -> HabitDayState.PARTIAL
            else -> HabitDayState.PENDING
        }
    }

    fun formatTarget(habit: HabitEntity): String = when (habit.type) {
        HabitType.BOOLEAN -> "Complete once"
        else -> {
            val num = if (habit.targetValue % 1.0 == 0.0) habit.targetValue.toInt().toString() else "%.1f".format(habit.targetValue)
            val unit = habit.unit.ifBlank {
                when (habit.type) {
                    HabitType.NUMERICAL -> ""
                    HabitType.DURATION -> "min"
                    HabitType.REPETITION -> "reps"
                    else -> ""
                }
            }
            if (unit.isBlank()) num else "$num $unit"
        }
    }

    fun formatValue(value: Double): String =
        if (value % 1.0 == 0.0) value.toInt().toString() else String.format("%.1f", value)

    fun daysBetweenInclusive(from: LocalDate, to: LocalDate): Long =
        ChronoUnit.DAYS.between(from, to) + 1
}
