package com.future.life.domain

import com.future.life.data.db.ActivityEntity
import com.future.life.data.db.HabitEntity
import com.future.life.data.db.TaskEntity
import java.time.LocalDate

data class DailyMetric(
    val date: LocalDate,
    val habitsCompleted: Int,
    val habitsMissed: Int,
    val tasksCompleted: Int,
    val focusSeconds: Int
)

data class FocusHourMetric(
    val hour: Int,
    val seconds: Int
)

data class TrackerTrack(
    val trackerId: Long,
    val name: String,
    val unit: String,
    val date: LocalDate,
    val value: Double
)

enum class NextActionKind { TASK, HABIT, ACTIVITY, NONE }

data class NextAction(
    val kind: NextActionKind,
    val title: String,
    val meta: String,
    val dueAt: Long? = null,
    val minuteOfDay: Int? = null,
    val task: TaskEntity? = null,
    val habit: HabitEntity? = null,
    val activity: ActivityEntity? = null
)

data class DashboardEvent(
    val id: Long,
    val title: String,
    val startAt: Long,
    val endAt: Long,
    val allDay: Boolean,
    val category: String
)

data class TodaySnapshot(
    val tasksDone: Int,
    val tasksRemaining: Int,
    val habitsDone: Int,
    val habitsDue: Int,
    val events: List<DashboardEvent>,
    val blocksRemaining: Int
)

data class HeatDay(
    val date: LocalDate,
    val completed: Int,
    val missed: Int,
    val expected: Int,
    val ratio: Float,
    val isFuture: Boolean
)

data class RecoveryStep(
    val habitId: Long,
    val habitName: String,
    val tinyStep: String,
    val missedDate: LocalDate
)

data class ConsistencySnapshot(
    val weeklyPercent: Int?,
    val fourWeekPercent: Int?,
    val heatmap: List<HeatDay>,
    val recovery: RecoveryStep?,
    val hasData: Boolean
)

data class RealityWindow(
    val days: Int,
    val planned: Int,
    val completed: Int
) {
    val rate: Float?
        get() = if (planned <= 0) null else (completed.toFloat() / planned.toFloat()).coerceIn(0f, 1f)
}

data class TimeEstimate(
    val plannedMinPerDay: Float,
    val actualMinPerDay: Float,
    val sessions: Int
)

data class RealitySnapshot(
    val week: RealityWindow,
    val month: RealityWindow,
    val time: TimeEstimate?,
    val capacityItemsPerDay: Float,
    val capacityFocusMinPerDay: Float,
    val hasData: Boolean
)

data class LifeLogPoint(
    val date: LocalDate,
    val value: Float?
)

enum class LifeLogSource { TRACKER, FOCUS, ITEMS, NONE }

data class LifeLogSeries(
    val title: String,
    val subtitle: String,
    val unit: String,
    val points: List<LifeLogPoint>,
    val hasData: Boolean,
    val source: LifeLogSource
)

data class DashboardInsight(
    val ruleId: String,
    val text: String,
    val minDataDays: Int
)

data class DashboardState(
    val loaded: Boolean,
    val today: LocalDate,
    val hero: NextAction?,
    val todaySnapshot: TodaySnapshot?,
    val consistency: ConsistencySnapshot?,
    val reality: RealitySnapshot?,
    val lifeLog: LifeLogSeries?,
    val insight: DashboardInsight?,
    val persona: PersonaState?
) {
    companion object {
        val Empty = DashboardState(
            loaded = false,
            today = LocalDate.of(1970, 1, 1),
            hero = null,
            todaySnapshot = null,
            consistency = null,
            reality = null,
            lifeLog = null,
            insight = null,
            persona = null
        )
    }
}
