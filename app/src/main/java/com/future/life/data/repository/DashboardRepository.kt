package com.future.life.data.repository

import com.future.life.data.db.ActivityEntity
import com.future.life.data.db.AppDatabase
import com.future.life.data.db.DailyActivityRow
import com.future.life.data.db.EventEntity
import com.future.life.data.db.FocusHourRow
import com.future.life.data.db.HabitEntity
import com.future.life.data.db.HabitLogEntity
import com.future.life.data.db.RealityRow
import com.future.life.data.db.TaskEntity
import com.future.life.data.db.TrackerSparkRow
import com.future.life.domain.DailyMetric
import com.future.life.domain.DashboardMath
import com.future.life.domain.DashboardState
import com.future.life.domain.DateUtils
import com.future.life.domain.FocusHourMetric
import com.future.life.domain.InsightEngine
import com.future.life.domain.PersonaEngine
import com.future.life.domain.TaskMath
import com.future.life.domain.TrackerTrack
import com.future.life.domain.startMillis
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.stateIn
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

@OptIn(ExperimentalCoroutinesApi::class)
class DashboardRepository(
    private val db: AppDatabase,
    scope: CoroutineScope,
    private val zone: ZoneId = DateUtils.zone()
) {
    private val dao = db.dashboardDao()

    val state: StateFlow<DashboardState> = observeDays()
        .distinctUntilChanged()
        .flatMapLatest { today -> buildDayFlow(today) }
        .flowOn(Dispatchers.Default)
        .stateIn(
            scope = scope,
            started = SharingStarted.WhileSubscribed(5_000L),
            initialValue = DashboardState.Empty
        )

    private data class CoreOne(
        val habits: List<HabitEntity>,
        val logs: List<HabitLogEntity>,
        val activities: List<ActivityEntity>,
        val tasks: List<TaskEntity>
    )

    private data class CoreTwo(
        val events: List<EventEntity>,
        val dailyRows: List<DailyActivityRow>,
        val reality: RealityRow,
        val focusHours: List<FocusHourRow>
    )

    private fun observeDays(): Flow<LocalDate> = flow {
        while (true) {
            val today = LocalDate.now(zone)
            emit(today)
            val nextMidnight = today.plusDays(1).startMillis(zone)
            delay((nextMidnight - System.currentTimeMillis()).coerceAtLeast(1_000L))
        }
    }

    private fun buildDayFlow(today: LocalDate): Flow<DashboardState> {
        val todayStart = today.startMillis(zone)
        val tomorrowStart = today.plusDays(1).startMillis(zone)
        val weekStart = DateUtils.startOfWeek(today)
        val heatFrom = weekStart.minusWeeks(11)
        val heatFromMillis = heatFrom.startMillis(zone)
        val range7From = today.minusDays(6)
        val range30From = today.minusDays(29)
        val range7Start = range7From.startMillis(zone)
        val range30Start = range30From.startMillis(zone)
        val eventsEnd = today.plusDays(8).startMillis(zone)

        val habitsFlow = db.habitDao().observeActive()
        val logsFrom = DateUtils.startOfWeek(today.minusDays(6))
        val logsFlow = dao.observeHabitLogsInRange(logsFrom.toEpochDay(), today.toEpochDay())
        val activitiesFlow = db.activityDao().observeForDate(today.toEpochDay())
        val todayTasksFlow = dao.observeTodayTasks(todayStart, tomorrowStart)
        val eventsFlow = dao.observeEventsForWindow(todayStart, eventsEnd)
        val dailyRowsFlow = dao.observeDailyActivity(
            fromEpochDay = heatFrom.toEpochDay(),
            toEpochDay = today.toEpochDay(),
            fromMillis = heatFromMillis,
            toMillis = tomorrowStart
        )
        val realityFlow = dao.observeReality(
            task7Start = range7Start,
            task7End = tomorrowStart,
            task30Start = range30Start,
            task30End = tomorrowStart,
            focus30Start = range30Start,
            focus30End = tomorrowStart
        )
        val focusHoursFlow = dao.observeFocusByHour(range30Start, tomorrowStart)
        val trackerFlow = dao.observeTrackerSparkRows(today.minusDays(13).toEpochDay(), today.toEpochDay())

        val one = combine(habitsFlow, logsFlow, activitiesFlow, todayTasksFlow) { habits, logs, activities, tasks ->
            CoreOne(habits, logs, activities, tasks)
        }
        val two = combine(eventsFlow, dailyRowsFlow, realityFlow, focusHoursFlow) { events, dailyRows, reality, focusHours ->
            CoreTwo(events, dailyRows, reality, focusHours)
        }

        return combine(one, two, trackerFlow) { coreOne, coreTwo, trackerRows ->
            buildState(
                today = today,
                now = System.currentTimeMillis(),
                coreOne = coreOne,
                coreTwo = coreTwo,
                trackerRows = trackerRows,
                heatFrom = heatFrom
            )
        }
    }

    private fun buildState(
        today: LocalDate,
        now: Long,
        coreOne: CoreOne,
        coreTwo: CoreTwo,
        trackerRows: List<TrackerSparkRow>,
        heatFrom: LocalDate
    ): DashboardState {
        val daily = mapDaily(coreTwo.dailyRows, heatFrom, today)
        val range30From = today.minusDays(29)
        val daily30 = daily.filter { !it.date.isBefore(range30From) && !it.date.isAfter(today) }
        val todayMetric = daily.firstOrNull { it.date == today }

        val todaySnapshot = DashboardMath.todaySnapshot(
            tasks = coreOne.tasks,
            activeHabits = coreOne.habits,
            logs = coreOne.logs,
            events = coreTwo.events,
            activities = coreOne.activities,
            today = today,
            now = now,
            zone = zone
        )
        val hero = DashboardMath.chooseNextAction(
            tasks = coreOne.tasks,
            activeHabits = coreOne.habits,
            logs = coreOne.logs,
            activities = coreOne.activities,
            today = today,
            now = now,
            zone = zone
        )
        val consistency = DashboardMath.consistency(
            activeHabits = coreOne.habits,
            logs = coreOne.logs,
            daily = daily,
            today = today,
            zone = zone
        )
        val reality = DashboardMath.reality(
            activeHabits = coreOne.habits,
            daily = daily,
            today = today,
            zone = zone,
            plannedTasks7 = coreTwo.reality.plannedTasks7,
            completedTasks7 = coreTwo.reality.completedTasks7,
            plannedTasks30 = coreTwo.reality.plannedTasks30,
            completedTasks30 = coreTwo.reality.completedTasks30,
            plannedFocusSec30 = coreTwo.reality.plannedFocusSeconds30,
            actualFocusSec30 = coreTwo.reality.actualFocusSeconds30,
            focusSessions30 = coreTwo.reality.focusSessions30
        )
        val trackers = trackerRows.map { row ->
            TrackerTrack(
                trackerId = row.trackerId,
                name = row.name,
                unit = row.unit,
                date = LocalDate.ofEpochDay(row.date),
                value = row.value
            )
        }
        val lifeLog = DashboardMath.lifeLog(trackers, daily, today)

        val insightFacts = InsightEngine.Facts(
            daily = daily30,
            planned30 = reality.month.planned,
            completed30 = reality.month.completed,
            focusByHour = coreTwo.focusHours.map { FocusHourMetric(it.hour, it.seconds) }
        )
        val insight = InsightEngine.insightFor(insightFacts, today)

        val completionParts = ArrayList<Float>()
        if (todaySnapshot.habitsDue > 0) {
            completionParts.add(todaySnapshot.habitsDone.toFloat() / todaySnapshot.habitsDue.toFloat())
        }
        val taskTotal = todaySnapshot.tasksDone + todaySnapshot.tasksRemaining
        if (taskTotal > 0) {
            completionParts.add(todaySnapshot.tasksDone.toFloat() / taskTotal.toFloat())
        }
        val completionRate = if (completionParts.isEmpty()) null else completionParts.average().toFloat()
        val overdueCount = coreOne.tasks.count { TaskMath.isOverdue(it, now, zone) }
        val recentMissed = coreOne.logs.count {
            it.missed && it.date in today.minusDays(6).toEpochDay()..today.toEpochDay()
        }
        val hasAnyData = todaySnapshot.tasksDone + todaySnapshot.tasksRemaining + todaySnapshot.habitsDue +
            todaySnapshot.blocksRemaining > 0 ||
            consistency.hasData ||
            reality.hasData ||
            todaySnapshot.events.isNotEmpty()
        val persona = PersonaEngine.current(
            hour = LocalTime.now(zone).hour,
            dayOfWeek = today.dayOfWeek,
            completionRate = completionRate,
            overdueCount = overdueCount,
            missedRecent = recentMissed,
            weeklyPercent = consistency.weeklyPercent,
            focusMinutesToday = (todayMetric?.focusSeconds ?: 0) / 60,
            hasAnyData = hasAnyData
        )

        return DashboardState(
            loaded = true,
            today = today,
            hero = hero,
            todaySnapshot = todaySnapshot,
            consistency = consistency,
            reality = reality,
            lifeLog = lifeLog,
            insight = insight,
            persona = persona
        )
    }

    private fun mapDaily(rows: List<DailyActivityRow>, from: LocalDate, to: LocalDate): List<DailyMetric> {
        val byDate = HashMap<LocalDate, DailyActivityRow>()
        rows.forEach { row ->
            runCatching { LocalDate.parse(row.day) }.getOrNull()?.let { byDate[it] = row }
        }
        val result = ArrayList<DailyMetric>()
        var cursor = from
        while (!cursor.isAfter(to)) {
            val row = byDate[cursor]
            result.add(
                DailyMetric(
                    date = cursor,
                    habitsCompleted = row?.habitsCompleted ?: 0,
                    habitsMissed = row?.habitsMissed ?: 0,
                    tasksCompleted = row?.tasksCompleted ?: 0,
                    focusSeconds = row?.focusSeconds ?: 0
                )
            )
            cursor = cursor.plusDays(1)
        }
        return result
    }
}
