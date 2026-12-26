package com.future.life.domain

import com.future.life.data.db.FocusSessionEntity
import com.future.life.data.db.GoalEntity
import com.future.life.data.db.HabitEntity
import com.future.life.data.db.HabitLogEntity
import com.future.life.data.db.MilestoneEntity
import com.future.life.data.db.TaskEntity
import com.future.life.data.db.TrackerEntryEntity
import java.time.LocalDate
import java.time.ZoneId
import kotlin.math.min

data class DailyProgress(
    val percent: Float,
    val habitsDone: Int,
    val habitsTotal: Int,
    val tasksDone: Int,
    val tasksTotal: Int,
    val habitsPercent: Float,
    val tasksPercent: Float
)

data class DayStat(
    val date: LocalDate,
    val habitsCompleted: Int,
    val habitsDue: Int,
    val tasksCompleted: Int,
    val focusMinutes: Int,
    val productive: Boolean
)

data class LifeStats(
    val habitConsistency: Float?,
    val tasksCompleted: Int,
    val focusMinutes: Int,
    val studyMinutes: Int,
    val exerciseSessions: Int,
    val productiveDays: Int,
    val totalDays: Int,
    val focusSessionCount: Int,
    val series: List<DayStat>
)

object GoalMath {
    fun progress(goal: GoalEntity, milestones: List<MilestoneEntity>): Int {
        if (milestones.isEmpty()) return goal.manualProgress.coerceIn(0, 100)
        val done = milestones.count { it.done }
        return ((done * 100f) / milestones.size).toInt().coerceIn(0, 100)
    }

    fun daysRemaining(goal: GoalEntity, today: LocalDate = DateUtils.today(), zone: ZoneId = DateUtils.zone()): Long? =
        goal.targetDate?.let { DateUtils.daysUntil(LocalDate.ofEpochDay(it), today) }
}

object StatsMath {
    data class HabitProgress(
        val totalExpected: Int,
        val totalActual: Int
    )

    fun dailyProgress(
        habits: List<HabitEntity>,
        logs: List<HabitLogEntity>,
        tasks: List<TaskEntity>,
        today: LocalDate = DateUtils.today(),
        now: Long = DateUtils.nowMillis(),
        zone: ZoneId = DateUtils.zone()
    ): DailyProgress {
        val activeHabits = habits.filter { !it.archived }
        val dueHabits = activeHabits.filter { HabitMath.isDueOn(it, today, logs, today, zone) }
        val habitsDone = dueHabits.count { h -> logs.any { it.habitId == h.id && it.date == today.toEpochDay() && it.completed } }
        val relevantTasks = tasks.filter { TaskMath.homeRelevant(it, today, now, zone) }
        val tasksDone = relevantTasks.count { it.completed }
        val habitsPercent = if (dueHabits.isEmpty()) 0f else habitsDone.toFloat() / dueHabits.size
        val tasksPercent = if (relevantTasks.isEmpty()) 0f else tasksDone.toFloat() / relevantTasks.size
        val percent = when {
            dueHabits.isEmpty() && relevantTasks.isEmpty() -> 0f
            dueHabits.isEmpty() -> tasksPercent
            relevantTasks.isEmpty() -> habitsPercent
            else -> (habitsPercent + tasksPercent) / 2f
        }
        return DailyProgress(
            percent = percent.coerceIn(0f, 1f),
            habitsDone = habitsDone,
            habitsTotal = dueHabits.size,
            tasksDone = tasksDone,
            tasksTotal = relevantTasks.size,
            habitsPercent = habitsPercent,
            tasksPercent = tasksPercent
        )
    }

    fun habitAggregate(
        habits: List<HabitEntity>,
        logs: List<HabitLogEntity>,
        from: LocalDate,
        to: LocalDate,
        today: LocalDate = DateUtils.today(),
        zone: ZoneId = DateUtils.zone(),
        activeOnly: Boolean = false
    ): HabitProgress {
        var expected = 0
        var actual = 0
        habits.filter { !activeOnly || !it.archived }.forEach { habit ->
            val (e, a) = HabitMath.expectedAndActual(habit, logs, from, to, today, zone)
            expected += e
            actual += a
        }
        return HabitProgress(expected, actual)
    }

    fun focusMinutes(sessions: List<FocusSessionEntity>, from: LocalDate, to: LocalDate, zone: ZoneId = DateUtils.zone(), category: String? = null): Int =
        sessions.filter {
            it.mode == FocusMode.FOCUS &&
                it.startedAt.toLocalDate(zone) in from..to &&
                (category == null || it.category.equals(category, ignoreCase = true))
        }.sumOf { it.focusedSeconds } / 60

    fun focusMinutesOn(sessions: List<FocusSessionEntity>, date: LocalDate, zone: ZoneId = DateUtils.zone()): Int =
        sessions.filter { it.mode == FocusMode.FOCUS && it.startedAt.toLocalDate(zone) == date }.sumOf { it.focusedSeconds } / 60

    fun dayStat(
        date: LocalDate,
        habits: List<HabitEntity>,
        logs: List<HabitLogEntity>,
        tasks: List<TaskEntity>,
        sessions: List<FocusSessionEntity>,
        zone: ZoneId = DateUtils.zone()
    ): DayStat {
        val scheduled = habits.filter { HabitMath.isScheduledOn(it, date, zone) }
        val completed = scheduled.count { h -> logs.any { it.habitId == h.id && it.date == date.toEpochDay() && it.completed } }
        val tasksDone = tasks.count { it.completedAt != null && it.completedAt.toLocalDate(zone) == date }
        val focus = focusMinutesOn(sessions, date, zone)
        val habitRate = if (scheduled.isEmpty()) null else completed.toFloat() / scheduled.size
        val productive = (habitRate != null && habitRate >= 0.6f) || tasksDone >= 2 || focus >= 25
        return DayStat(date, completed, scheduled.size, tasksDone, focus, productive)
    }

    fun rangeStats(
        from: LocalDate,
        to: LocalDate,
        habits: List<HabitEntity>,
        logs: List<HabitLogEntity>,
        tasks: List<TaskEntity>,
        sessions: List<FocusSessionEntity>,
        zone: ZoneId = DateUtils.zone()
    ): LifeStats {
        val today = DateUtils.today()
        val aggregate = habitAggregate(habits, logs, from, to, today, zone)
        val consistency = if (aggregate.totalExpected == 0) null else (aggregate.totalActual.toFloat() / aggregate.totalExpected).coerceIn(0f, 1f)
        val series = ArrayList<DayStat>()
        var cursor = from
        while (!cursor.isAfter(to)) {
            series.add(dayStat(cursor, habits, logs, tasks, sessions, zone))
            cursor = cursor.plusDays(1)
        }
        val tasksCompleted = tasks.count { it.completedAt != null && it.completedAt.toLocalDate(zone) in from..to }
        val focusAll = focusMinutes(sessions, from, to, zone)
        val study = focusMinutes(sessions, from, to, zone, category = "Study")
        val exercise = logs.count { log ->
            log.completed && log.date in from.toEpochDay()..to.toEpochDay() &&
                habits.any { it.id == log.habitId && it.category.equals("Fitness", ignoreCase = true) }
        }
        val sessionsCount = sessions.count {
            it.mode == FocusMode.FOCUS && it.startedAt.toLocalDate(zone) in from..to
        }
        return LifeStats(
            habitConsistency = consistency,
            tasksCompleted = tasksCompleted,
            focusMinutes = focusAll,
            studyMinutes = study,
            exerciseSessions = exercise,
            productiveDays = series.count { it.productive },
            totalDays = series.size,
            focusSessionCount = sessionsCount,
            series = series
        )
    }

    fun trackerPeriodStart(frequency: TrackerFrequency, date: LocalDate): LocalDate = when (frequency) {
        TrackerFrequency.DAILY -> date
        TrackerFrequency.WEEKLY -> DateUtils.startOfWeek(date)
        TrackerFrequency.MONTHLY -> DateUtils.startOfMonth(date)
    }

    fun trackerPeriodSum(entries: List<TrackerEntryEntity>, trackerId: Long, frequency: TrackerFrequency, date: LocalDate = DateUtils.today()): Double {
        val start = trackerPeriodStart(frequency, date).toEpochDay()
        val end = date.toEpochDay()
        return entries.filter { it.trackerId == trackerId && it.date in start..end }.sumOf { it.value }
    }

    fun trackerPeriodProgress(trackerId: Long, target: Double, entries: List<TrackerEntryEntity>, frequency: TrackerFrequency, date: LocalDate = DateUtils.today()): Float {
        if (target <= 0.0) return 0f
        return (trackerPeriodSum(entries, trackerId, frequency, date) / target).toFloat().coerceIn(0f, 1f)
    }

    fun habitWeeklyTotals(habits: List<HabitEntity>, logs: List<HabitLogEntity>, weekStart: LocalDate): Int {
        val from = weekStart.toEpochDay()
        val to = weekStart.plusDays(6).toEpochDay()
        return logs.count { log -> log.completed && log.date in from..to && habits.any { it.id == log.habitId } }
    }

    fun miniSummary(stats: LifeStats): String {
        val parts = ArrayList<String>()
        stats.habitConsistency?.let { parts.add("${(it * 100).toInt()}% habit consistency") }
        parts.add("${stats.tasksCompleted} tasks completed")
        parts.add("${DateUtils.humanDuration(stats.focusMinutes)} focused")
        parts.add("${stats.productiveDays} of ${stats.totalDays} days productive")
        return parts.joinToString(" · ")
    }
}
