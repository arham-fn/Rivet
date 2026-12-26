package com.future.life.data.db

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface HabitDao {
    @Query("SELECT * FROM habits ORDER BY archived ASC, sortOrder ASC, createdAt ASC")
    fun observeAll(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habits WHERE archived = 0 ORDER BY sortOrder ASC, createdAt ASC")
    fun observeActive(): Flow<List<HabitEntity>>

    @Query("SELECT * FROM habits WHERE archived = 0")
    suspend fun getActive(): List<HabitEntity>

    @Query("SELECT * FROM habits WHERE id = :id")
    suspend fun getById(id: Long): HabitEntity?

    @Query("SELECT * FROM habits WHERE id = :id")
    fun observeById(id: Long): Flow<HabitEntity?>

    @Insert
    suspend fun insert(habit: HabitEntity): Long

    @Update
    suspend fun update(habit: HabitEntity)

    @Delete
    suspend fun delete(habit: HabitEntity)

    @Query("SELECT * FROM habit_logs ORDER BY date DESC")
    fun observeAllLogs(): Flow<List<HabitLogEntity>>

    @Query("SELECT * FROM habit_logs WHERE habitId = :habitId ORDER BY date DESC")
    fun observeLogsForHabit(habitId: Long): Flow<List<HabitLogEntity>>

    @Query("SELECT * FROM habit_logs WHERE habitId = :habitId AND date = :date LIMIT 1")
    suspend fun getLog(habitId: Long, date: Long): HabitLogEntity?

    @Query("SELECT * FROM habit_logs WHERE habitId = :habitId AND date = :date LIMIT 1")
    fun observeLog(habitId: Long, date: Long): Flow<HabitLogEntity?>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertLog(log: HabitLogEntity): Long

    @Query("DELETE FROM habit_logs WHERE habitId = :habitId AND date = :date")
    suspend fun deleteLog(habitId: Long, date: Long)

    @Query("DELETE FROM habit_logs WHERE habitId = :habitId")
    suspend fun deleteLogsForHabit(habitId: Long)
}

@Dao
interface TaskDao {
    @Query("SELECT * FROM tasks ORDER BY completed ASC, archived ASC, createdAt DESC")
    fun observeAll(): Flow<List<TaskEntity>>

    @Query("SELECT * FROM tasks WHERE archived = 0")
    suspend fun getActive(): List<TaskEntity>

    @Query("SELECT * FROM tasks WHERE id = :id")
    suspend fun getById(id: Long): TaskEntity?

    @Query("SELECT * FROM tasks WHERE id = :id")
    fun observeById(id: Long): Flow<TaskEntity?>

    @Insert
    suspend fun insert(task: TaskEntity): Long

    @Update
    suspend fun update(task: TaskEntity)

    @Delete
    suspend fun delete(task: TaskEntity)

    @Query("SELECT * FROM tasks WHERE seriesKey = :seriesKey AND dueAt = :dueAt LIMIT 1")
    suspend fun findSeriesOccurrence(seriesKey: String, dueAt: Long?): TaskEntity?

    @Query("SELECT * FROM subtasks ORDER BY taskId ASC, sortOrder ASC, id ASC")
    fun observeAllSubtasks(): Flow<List<SubtaskEntity>>

    @Query("SELECT * FROM subtasks WHERE taskId = :taskId ORDER BY sortOrder ASC, id ASC")
    suspend fun getSubtasks(taskId: Long): List<SubtaskEntity>

    @Insert
    suspend fun insertSubtask(subtask: SubtaskEntity): Long

    @Insert
    suspend fun insertSubtasks(subtasks: List<SubtaskEntity>)

    @Update
    suspend fun updateSubtask(subtask: SubtaskEntity)

    @Delete
    suspend fun deleteSubtask(subtask: SubtaskEntity)

    @Query("DELETE FROM subtasks WHERE taskId = :taskId")
    suspend fun deleteSubtasksForTask(taskId: Long)
}

@Dao
interface EventDao {
    @Query("SELECT * FROM events ORDER BY startAt ASC")
    fun observeAll(): Flow<List<EventEntity>>

    @Query("SELECT * FROM events ORDER BY startAt ASC")
    suspend fun getAll(): List<EventEntity>

    @Query("SELECT * FROM events WHERE id = :id")
    suspend fun getById(id: Long): EventEntity?

    @Query("SELECT * FROM events WHERE id = :id")
    fun observeById(id: Long): Flow<EventEntity?>

    @Insert
    suspend fun insert(event: EventEntity): Long

    @Update
    suspend fun update(event: EventEntity)

    @Delete
    suspend fun delete(event: EventEntity)
}

@Dao
interface ActivityDao {
    @Query("SELECT * FROM activities ORDER BY date ASC, startMinute ASC")
    fun observeAll(): Flow<List<ActivityEntity>>

    @Query("SELECT * FROM activities WHERE date = :date ORDER BY startMinute ASC")
    fun observeForDate(date: Long): Flow<List<ActivityEntity>>

    @Query("SELECT * FROM activities ORDER BY date ASC, startMinute ASC")
    suspend fun getAll(): List<ActivityEntity>

    @Query("SELECT * FROM activities WHERE id = :id")
    suspend fun getById(id: Long): ActivityEntity?

    @Query("SELECT * FROM activities WHERE date = :date AND sourceRoutineItemId = :itemId LIMIT 1")
    suspend fun getBySource(date: Long, itemId: Long): ActivityEntity?

    @Insert
    suspend fun insert(activity: ActivityEntity): Long

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun insertIgnore(activity: ActivityEntity): Long

    @Update
    suspend fun update(activity: ActivityEntity)

    @Delete
    suspend fun delete(activity: ActivityEntity)

    @Query("DELETE FROM activities WHERE date = :date AND sourceRoutineId = :routineId")
    suspend fun deleteRoutineActivitiesForDate(date: Long, routineId: Long)
}

@Dao
interface RoutineDao {
    @Query("SELECT * FROM routines WHERE archived = 0 ORDER BY sortOrder ASC, createdAt ASC")
    fun observeRoutines(): Flow<List<RoutineEntity>>

    @Query("SELECT * FROM routines ORDER BY sortOrder ASC, createdAt ASC")
    suspend fun getAll(): List<RoutineEntity>

    @Query("SELECT * FROM routines WHERE id = :id")
    suspend fun getById(id: Long): RoutineEntity?

    @Insert
    suspend fun insert(routine: RoutineEntity): Long

    @Update
    suspend fun update(routine: RoutineEntity)

    @Delete
    suspend fun delete(routine: RoutineEntity)

    @Query("SELECT * FROM routine_items ORDER BY routineId ASC, sortOrder ASC, startMinute ASC")
    fun observeAllItems(): Flow<List<RoutineItemEntity>>

    @Query("SELECT * FROM routine_items WHERE routineId = :routineId ORDER BY sortOrder ASC, startMinute ASC")
    suspend fun getItems(routineId: Long): List<RoutineItemEntity>

    @Insert
    suspend fun insertItem(item: RoutineItemEntity): Long

    @Update
    suspend fun updateItem(item: RoutineItemEntity)

    @Delete
    suspend fun deleteItem(item: RoutineItemEntity)

    @Query("DELETE FROM routine_items WHERE routineId = :routineId")
    suspend fun deleteItemsForRoutine(routineId: Long)
}

@Dao
interface GoalDao {
    @Query("SELECT * FROM goals ORDER BY CASE status WHEN 'ACTIVE' THEN 0 WHEN 'COMPLETED' THEN 1 ELSE 2 END, createdAt DESC")
    fun observeAll(): Flow<List<GoalEntity>>

    @Query("SELECT * FROM goals")
    suspend fun getAll(): List<GoalEntity>

    @Query("SELECT * FROM goals WHERE id = :id")
    suspend fun getById(id: Long): GoalEntity?

    @Query("SELECT * FROM goals WHERE id = :id")
    fun observeById(id: Long): Flow<GoalEntity?>

    @Insert
    suspend fun insert(goal: GoalEntity): Long

    @Update
    suspend fun update(goal: GoalEntity)

    @Delete
    suspend fun delete(goal: GoalEntity)

    @Query("UPDATE tasks SET goalId = NULL WHERE goalId = :goalId")
    suspend fun unlinkTasks(goalId: Long)

    @Query("SELECT * FROM milestones ORDER BY goalId ASC, sortOrder ASC, id ASC")
    fun observeAllMilestones(): Flow<List<MilestoneEntity>>

    @Query("SELECT * FROM milestones WHERE goalId = :goalId ORDER BY sortOrder ASC, id ASC")
    suspend fun getMilestones(goalId: Long): List<MilestoneEntity>

    @Insert
    suspend fun insertMilestone(milestone: MilestoneEntity): Long

    @Update
    suspend fun updateMilestone(milestone: MilestoneEntity)

    @Delete
    suspend fun deleteMilestone(milestone: MilestoneEntity)

    @Query("SELECT * FROM goal_updates ORDER BY goalId ASC, createdAt DESC")
    fun observeAllUpdates(): Flow<List<GoalUpdateEntity>>

    @Insert
    suspend fun insertUpdate(update: GoalUpdateEntity): Long

    @Delete
    suspend fun deleteUpdate(update: GoalUpdateEntity)
}

@Dao
interface TrackerDao {
    @Query("SELECT * FROM trackers WHERE archived = 0 ORDER BY sortOrder ASC, createdAt ASC")
    fun observeActive(): Flow<List<TrackerEntity>>

    @Query("SELECT * FROM trackers ORDER BY sortOrder ASC, createdAt ASC")
    fun observeAll(): Flow<List<TrackerEntity>>

    @Query("SELECT * FROM trackers WHERE id = :id")
    suspend fun getById(id: Long): TrackerEntity?

    @Query("SELECT * FROM trackers WHERE id = :id")
    fun observeById(id: Long): Flow<TrackerEntity?>

    @Insert
    suspend fun insert(tracker: TrackerEntity): Long

    @Update
    suspend fun update(tracker: TrackerEntity)

    @Delete
    suspend fun delete(tracker: TrackerEntity)

    @Query("SELECT * FROM tracker_entries ORDER BY date DESC, id DESC")
    fun observeAllEntries(): Flow<List<TrackerEntryEntity>>

    @Query("SELECT * FROM tracker_entries WHERE trackerId = :trackerId ORDER BY date DESC")
    fun observeEntriesForTracker(trackerId: Long): Flow<List<TrackerEntryEntity>>

    @Query("SELECT * FROM tracker_entries WHERE trackerId = :trackerId AND date = :date LIMIT 1")
    suspend fun getEntry(trackerId: Long, date: Long): TrackerEntryEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertEntry(entry: TrackerEntryEntity): Long

    @Delete
    suspend fun deleteEntry(entry: TrackerEntryEntity)
}

@Dao
interface NoteDao {
    @Query("SELECT * FROM notes ORDER BY pinned DESC, updatedAt DESC")
    fun observeAll(): Flow<List<NoteEntity>>

    @Query("SELECT * FROM notes WHERE id = :id")
    fun observeById(id: Long): Flow<NoteEntity?>

    @Query("SELECT * FROM notes WHERE id = :id")
    suspend fun getById(id: Long): NoteEntity?

    @Query("SELECT * FROM notes WHERE linkedType = :type AND linkedId = :linkedId ORDER BY updatedAt DESC")
    fun observeForLink(type: String, linkedId: Long): Flow<List<NoteEntity>>

    @Insert
    suspend fun insert(note: NoteEntity): Long

    @Update
    suspend fun update(note: NoteEntity)

    @Delete
    suspend fun delete(note: NoteEntity)

    @Query("UPDATE notes SET linkedType = NULL, linkedId = NULL WHERE linkedType = :type AND linkedId = :linkedId")
    suspend fun clearLink(type: String, linkedId: Long)
}

@Dao
interface FocusDao {
    @Query("SELECT * FROM focus_sessions ORDER BY startedAt DESC")
    fun observeAll(): Flow<List<FocusSessionEntity>>

    @Insert
    suspend fun insert(session: FocusSessionEntity): Long
}
