package com.future.life.data.db

import androidx.room.Dao
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

data class DailyActivityRow(
    val day: String,
    val habitsCompleted: Int,
    val habitsMissed: Int,
    val tasksCompleted: Int,
    val focusSeconds: Int
)

data class RealityRow(
    val plannedTasks7: Int,
    val completedTasks7: Int,
    val plannedTasks30: Int,
    val completedTasks30: Int,
    val plannedFocusSeconds30: Int,
    val actualFocusSeconds30: Int,
    val focusSessions30: Int
)

data class FocusHourRow(
    val hour: Int,
    val seconds: Int
)

data class TrackerSparkRow(
    val trackerId: Long,
    val name: String,
    val unit: String,
    val date: Long,
    val value: Double
)

@Dao
interface DashboardDao {

    @Query(
        """
        SELECT * FROM tasks
        WHERE archived = 0 AND (
            (dueAt IS NOT NULL AND dueAt < :dayEnd) OR
            (scheduledStart IS NOT NULL AND scheduledStart >= :dayStart AND scheduledStart < :dayEnd) OR
            (completedAt IS NOT NULL AND completedAt >= :dayStart AND completedAt < :dayEnd)
        )
        ORDER BY completed ASC, dueAt ASC, scheduledStart ASC
        """
    )
    fun observeTodayTasks(dayStart: Long, dayEnd: Long): Flow<List<TaskEntity>>

    @Query(
        """
        SELECT * FROM events
        WHERE startAt < :rangeEnd
          AND (recurrence != 'NONE' OR endAt > :rangeStart)
          AND (recurrenceUntil IS NULL OR recurrenceUntil >= :rangeStart)
        ORDER BY startAt ASC
        """
    )
    fun observeEventsForWindow(rangeStart: Long, rangeEnd: Long): Flow<List<EventEntity>>

    @Query(
        """
        SELECT hl.* FROM habit_logs hl
        INNER JOIN habits h ON h.id = hl.habitId
        WHERE h.archived = 0 AND hl.date BETWEEN :fromEpochDay AND :toEpochDay
        ORDER BY hl.date ASC
        """
    )
    fun observeHabitLogsInRange(fromEpochDay: Long, toEpochDay: Long): Flow<List<HabitLogEntity>>

    @Query(
        """
        SELECT day,
               COALESCE(SUM(habitsCompleted), 0) AS habitsCompleted,
               COALESCE(SUM(habitsMissed), 0) AS habitsMissed,
               COALESCE(SUM(tasksCompleted), 0) AS tasksCompleted,
               COALESCE(SUM(focusSeconds), 0) AS focusSeconds
        FROM (
            SELECT date(hl.date * 86400, 'unixepoch') AS day,
                   SUM(CASE WHEN hl.completed THEN 1 ELSE 0 END) AS habitsCompleted,
                   SUM(CASE WHEN hl.missed THEN 1 ELSE 0 END) AS habitsMissed,
                   0 AS tasksCompleted,
                   0 AS focusSeconds
            FROM habit_logs hl
            INNER JOIN habits h ON h.id = hl.habitId
            WHERE h.archived = 0 AND hl.date BETWEEN :fromEpochDay AND :toEpochDay
            GROUP BY day
            UNION ALL
            SELECT date(t.completedAt / 1000, 'unixepoch', 'localtime') AS day,
                   0 AS habitsCompleted,
                   0 AS habitsMissed,
                   COUNT(*) AS tasksCompleted,
                   0 AS focusSeconds
            FROM tasks t
            WHERE t.archived = 0 AND t.completed = 1 AND t.completedAt IS NOT NULL
              AND t.completedAt >= :fromMillis AND t.completedAt < :toMillis
            GROUP BY day
            UNION ALL
            SELECT date(f.startedAt / 1000, 'unixepoch', 'localtime') AS day,
                   0 AS habitsCompleted,
                   0 AS habitsMissed,
                   0 AS tasksCompleted,
                   COALESCE(SUM(f.focusedSeconds), 0) AS focusSeconds
            FROM focus_sessions f
            WHERE f.mode = 'FOCUS' AND f.startedAt >= :fromMillis AND f.startedAt < :toMillis
            GROUP BY day
        )
        GROUP BY day
        ORDER BY day ASC
        """
    )
    fun observeDailyActivity(
        fromEpochDay: Long,
        toEpochDay: Long,
        fromMillis: Long,
        toMillis: Long
    ): Flow<List<DailyActivityRow>>

    @Query(
        """
        SELECT
            (SELECT COUNT(*) FROM tasks
             WHERE archived = 0 AND (
                 (dueAt >= :task7Start AND dueAt < :task7End) OR
                 (scheduledStart >= :task7Start AND scheduledStart < :task7End)
             )) AS plannedTasks7,
            (SELECT COUNT(*) FROM tasks
             WHERE archived = 0 AND completed = 1 AND (
                 (dueAt >= :task7Start AND dueAt < :task7End) OR
                 (scheduledStart >= :task7Start AND scheduledStart < :task7End)
             )) AS completedTasks7,
            (SELECT COUNT(*) FROM tasks
             WHERE archived = 0 AND (
                 (dueAt >= :task30Start AND dueAt < :task30End) OR
                 (scheduledStart >= :task30Start AND scheduledStart < :task30End)
             )) AS plannedTasks30,
            (SELECT COUNT(*) FROM tasks
             WHERE archived = 0 AND completed = 1 AND (
                 (dueAt >= :task30Start AND dueAt < :task30End) OR
                 (scheduledStart >= :task30Start AND scheduledStart < :task30End)
             )) AS completedTasks30,
            (SELECT COALESCE(SUM(plannedSeconds), 0) FROM focus_sessions
             WHERE mode = 'FOCUS' AND startedAt >= :focus30Start AND startedAt < :focus30End) AS plannedFocusSeconds30,
            (SELECT COALESCE(SUM(focusedSeconds), 0) FROM focus_sessions
             WHERE mode = 'FOCUS' AND startedAt >= :focus30Start AND startedAt < :focus30End) AS actualFocusSeconds30,
            (SELECT COUNT(*) FROM focus_sessions
             WHERE mode = 'FOCUS' AND startedAt >= :focus30Start AND startedAt < :focus30End) AS focusSessions30
        """
    )
    fun observeReality(
        task7Start: Long,
        task7End: Long,
        task30Start: Long,
        task30End: Long,
        focus30Start: Long,
        focus30End: Long
    ): Flow<RealityRow>

    @Query(
        """
        SELECT CAST(strftime('%H', startedAt / 1000, 'unixepoch', 'localtime') AS INTEGER) AS hour,
               COALESCE(SUM(focusedSeconds), 0) AS seconds
        FROM focus_sessions
        WHERE mode = 'FOCUS' AND startedAt >= :fromMillis AND startedAt < :toMillis
        GROUP BY hour
        ORDER BY hour ASC
        """
    )
    fun observeFocusByHour(fromMillis: Long, toMillis: Long): Flow<List<FocusHourRow>>

    @Query(
        """
        SELECT e.trackerId AS trackerId, t.name AS name, t.unit AS unit, e.date AS date, e.value AS value
        FROM tracker_entries e
        INNER JOIN trackers t ON t.id = e.trackerId
        WHERE t.archived = 0 AND e.date BETWEEN :fromEpochDay AND :toEpochDay
        ORDER BY t.sortOrder ASC, e.trackerId ASC, e.date ASC
        """
    )
    fun observeTrackerSparkRows(fromEpochDay: Long, toEpochDay: Long): Flow<List<TrackerSparkRow>>
}
