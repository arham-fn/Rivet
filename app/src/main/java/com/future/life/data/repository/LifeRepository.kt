package com.future.life.data.repository

import androidx.room.withTransaction
import com.future.life.data.db.ActivityEntity
import com.future.life.data.db.AppDatabase
import com.future.life.data.db.EventEntity
import com.future.life.data.db.FocusSessionEntity
import com.future.life.data.db.GoalEntity
import com.future.life.data.db.GoalUpdateEntity
import com.future.life.data.db.HabitEntity
import com.future.life.data.db.HabitLogEntity
import com.future.life.data.db.MilestoneEntity
import com.future.life.data.db.NoteEntity
import com.future.life.data.db.RoutineEntity
import com.future.life.data.db.RoutineItemEntity
import com.future.life.data.db.SubtaskEntity
import com.future.life.data.db.TaskEntity
import com.future.life.data.db.TrackerEntity
import com.future.life.data.db.TrackerEntryEntity
import com.future.life.domain.DateUtils
import com.future.life.domain.GoalMath
import com.future.life.domain.GoalStatus
import com.future.life.domain.HabitType
import com.future.life.domain.LinkType
import com.future.life.domain.RecurrenceEngine
import com.future.life.domain.RecurrenceType
import kotlinx.coroutines.flow.Flow
import java.time.LocalDate

class LifeRepository(private val db: AppDatabase) {
    private val habitDao = db.habitDao()
    private val taskDao = db.taskDao()
    private val eventDao = db.eventDao()
    private val activityDao = db.activityDao()
    private val routineDao = db.routineDao()
    private val goalDao = db.goalDao()
    private val trackerDao = db.trackerDao()
    private val noteDao = db.noteDao()
    private val focusDao = db.focusDao()

    // ---------- Habits ----------
    fun observeHabits(): Flow<List<HabitEntity>> = habitDao.observeAll()
    fun observeActiveHabits(): Flow<List<HabitEntity>> = habitDao.observeActive()
    fun observeHabit(id: Long): Flow<HabitEntity?> = habitDao.observeById(id)
    suspend fun getHabit(id: Long): HabitEntity? = habitDao.getById(id)
    fun observeAllHabitLogs(): Flow<List<HabitLogEntity>> = habitDao.observeAllLogs()
    fun observeHabitLogs(habitId: Long): Flow<List<HabitLogEntity>> = habitDao.observeLogsForHabit(habitId)

    suspend fun saveHabit(habit: HabitEntity): Long {
        return if (habit.id == 0L) {
            habitDao.insert(habit)
        } else {
            habitDao.update(habit)
            habit.id
        }
    }

    suspend fun setHabitArchived(habit: HabitEntity, archived: Boolean) {
        habitDao.update(
            habit.copy(
                archived = archived,
                archivedAt = if (archived) System.currentTimeMillis() else null
            )
        )
    }

    suspend fun deleteHabit(habitId: Long) {
        db.withTransaction {
            noteDao.clearLink(LinkType.HABIT.name, habitId)
            habitDao.getById(habitId)?.let { habitDao.delete(it) }
        }
    }

    /** Returns true when the habit is now completed for [date]. */
    suspend fun toggleHabitCompleted(habit: HabitEntity, date: LocalDate): Boolean {
        return db.withTransaction {
            val epochDay = date.toEpochDay()
            val existing = habitDao.getLog(habit.id, epochDay)
            if (existing?.completed == true) {
                habitDao.deleteLog(habit.id, epochDay)
                false
            } else {
                val value = when (habit.type) {
                    HabitType.BOOLEAN -> 1.0
                    else -> habit.targetValue
                }
                habitDao.upsertLog(
                    HabitLogEntity(
                        id = existing?.id ?: 0,
                        habitId = habit.id,
                        date = epochDay,
                        value = value,
                        completed = true,
                        skipped = false,
                        missed = false,
                        note = existing?.note ?: "",
                        updatedAt = System.currentTimeMillis()
                    )
                )
                true
            }
        }
    }

    suspend fun saveHabitLog(
        habit: HabitEntity,
        date: LocalDate,
        value: Double,
        skipped: Boolean,
        missed: Boolean,
        note: String
    ) {
        db.withTransaction {
            val epochDay = date.toEpochDay()
            val existing = habitDao.getLog(habit.id, epochDay)
            val cleanValue = value.coerceAtLeast(0.0)
            val completed = when {
                skipped || missed -> false
                habit.type == HabitType.BOOLEAN -> cleanValue >= 1.0
                else -> cleanValue > 0.0 && cleanValue >= habit.targetValue
            }
            val effectiveValue = if (skipped || missed) 0.0 else cleanValue
            if (!completed && !skipped && !missed && effectiveValue <= 0.0 && note.isBlank()) {
                habitDao.deleteLog(habit.id, epochDay)
            } else {
                habitDao.upsertLog(
                    HabitLogEntity(
                        id = existing?.id ?: 0,
                        habitId = habit.id,
                        date = epochDay,
                        value = effectiveValue,
                        completed = completed,
                        skipped = skipped,
                        missed = missed,
                        note = note.trim(),
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    suspend fun setHabitSkipped(habit: HabitEntity, date: LocalDate, skipped: Boolean) {
        val existing = habitDao.getLog(habit.id, date.toEpochDay())
        saveHabitLog(
            habit = habit,
            date = date,
            value = if (existing?.skipped == true) 0.0 else (existing?.value ?: 0.0),
            skipped = skipped,
            missed = false,
            note = existing?.note ?: ""
        )
    }

    suspend fun setHabitMissed(habit: HabitEntity, date: LocalDate, missed: Boolean) {
        val existing = habitDao.getLog(habit.id, date.toEpochDay())
        saveHabitLog(
            habit = habit,
            date = date,
            value = if (existing?.missed == true) 0.0 else (existing?.value ?: 0.0),
            skipped = false,
            missed = missed,
            note = existing?.note ?: ""
        )
    }

    suspend fun deleteHabitLog(habitId: Long, date: LocalDate) {
        habitDao.deleteLog(habitId, date.toEpochDay())
    }

    // ---------- Tasks ----------
    fun observeTasks(): Flow<List<TaskEntity>> = taskDao.observeAll()
    fun observeTask(id: Long): Flow<TaskEntity?> = taskDao.observeById(id)
    fun observeSubtasks(): Flow<List<SubtaskEntity>> = taskDao.observeAllSubtasks()
    suspend fun getSubtaskList(taskId: Long): List<SubtaskEntity> = taskDao.getSubtasks(taskId)

    suspend fun saveTask(task: TaskEntity): Long {
        val now = System.currentTimeMillis()
        val normalized = task.copy(
            title = task.title.trim(),
            updatedAt = now
        )
        return if (normalized.id == 0L) {
            taskDao.insert(normalized)
        } else {
            taskDao.update(normalized)
            normalized.id
        }
    }

    /** Returns the new completion state. Completing a recurring task creates its next occurrence. */
    suspend fun toggleTaskCompleted(task: TaskEntity): Boolean {
        return db.withTransaction {
            val now = System.currentTimeMillis()
            val fresh = taskDao.getById(task.id) ?: return@withTransaction !task.completed
            if (fresh.completed) {
                taskDao.update(fresh.copy(completed = false, completedAt = null, updatedAt = now))
                false
            } else {
                val seriesKey = fresh.seriesKey ?: "task-${fresh.id}"
                taskDao.update(
                    fresh.copy(
                        completed = true,
                        completedAt = now,
                        archived = false,
                        seriesKey = if (fresh.recurrence != RecurrenceType.NONE) seriesKey else fresh.seriesKey,
                        updatedAt = now
                    )
                )
                if (fresh.recurrence != RecurrenceType.NONE) {
                    val base = fresh.dueAt ?: now
                    val nextDue = RecurrenceEngine.nextAfter(base, fresh.recurrence)
                    if (nextDue != null) {
                        val existingNext = taskDao.findSeriesOccurrence(seriesKey, nextDue)
                        if (existingNext == null) {
                            val shift = nextDue - base
                            val nextId = taskDao.insert(
                                fresh.copy(
                                    id = 0,
                                    completed = false,
                                    completedAt = null,
                                    archived = false,
                                    dueAt = nextDue,
                                    scheduledStart = fresh.scheduledStart?.plus(shift),
                                    scheduledEnd = fresh.scheduledEnd?.plus(shift),
                                    seriesKey = seriesKey,
                                    reminderMinutesBefore = fresh.reminderMinutesBefore,
                                    createdAt = now,
                                    updatedAt = now
                                )
                            )
                            if (nextId > 0) {
                                val subs = taskDao.getSubtasks(fresh.id)
                                if (subs.isNotEmpty()) {
                                    taskDao.insertSubtasks(
                                        subs.map { it.copy(id = 0, taskId = nextId, done = false) }
                                    )
                                }
                            }
                        }
                    }
                }
                true
            }
        }
    }

    suspend fun setTaskArchived(task: TaskEntity, archived: Boolean) {
        taskDao.update(task.copy(archived = archived, updatedAt = System.currentTimeMillis()))
    }

    suspend fun deleteTask(taskId: Long) {
        db.withTransaction {
            noteDao.clearLink(LinkType.TASK.name, taskId)
            taskDao.getById(taskId)?.let { taskDao.delete(it) }
        }
    }

    suspend fun addSubtask(taskId: Long, title: String): Long {
        val existing = taskDao.getSubtasks(taskId)
        val order = (existing.maxOfOrNull { it.sortOrder } ?: -1) + 1
        return taskDao.insertSubtask(SubtaskEntity(taskId = taskId, title = title.trim(), sortOrder = order))
    }

    suspend fun toggleSubtask(subtask: SubtaskEntity) {
        taskDao.updateSubtask(subtask.copy(done = !subtask.done))
    }

    suspend fun deleteSubtask(subtask: SubtaskEntity) {
        taskDao.deleteSubtask(subtask)
    }

    // ---------- Events ----------
    fun observeEvents(): Flow<List<EventEntity>> = eventDao.observeAll()
    fun observeEvent(id: Long): Flow<EventEntity?> = eventDao.observeById(id)

    suspend fun saveEvent(event: EventEntity): Long {
        return if (event.id == 0L) {
            eventDao.insert(event)
        } else {
            eventDao.update(event)
            event.id
        }
    }

    suspend fun deleteEvent(eventId: Long) {
        db.withTransaction {
            noteDao.clearLink(LinkType.EVENT.name, eventId)
            eventDao.getById(eventId)?.let { eventDao.delete(it) }
        }
    }

    // ---------- Activities & routines ----------
    fun observeActivities(): Flow<List<ActivityEntity>> = activityDao.observeAll()

    suspend fun saveActivity(activity: ActivityEntity): Long {
        val normalized = activity.copy(
            title = activity.title.trim(),
            startMinute = activity.startMinute.coerceIn(0, 1439),
            endMinute = activity.endMinute.coerceIn(1, 1440)
        )
        return if (normalized.id == 0L) {
            activityDao.insert(normalized)
        } else {
            activityDao.update(normalized)
            normalized.id
        }
    }

    suspend fun toggleActivityCompleted(activity: ActivityEntity) {
        val now = System.currentTimeMillis()
        activityDao.update(
            activity.copy(
                completed = !activity.completed,
                completedAt = if (activity.completed) null else now
            )
        )
    }

    suspend fun deleteActivity(activityId: Long) {
        activityDao.getById(activityId)?.let { activityDao.delete(it) }
    }

    fun observeRoutines(): Flow<List<RoutineEntity>> = routineDao.observeRoutines()
    fun observeRoutineItems(): Flow<List<RoutineItemEntity>> = routineDao.observeAllItems()

    suspend fun saveRoutine(routine: RoutineEntity, items: List<RoutineItemEntity>): Long {
        return db.withTransaction {
            val routineId = if (routine.id == 0L) {
                routineDao.insert(routine)
            } else {
                routineDao.update(routine)
                routine.id
            }
            val existing = routineDao.getItems(routineId)
            val keptIds = items.mapNotNull { it.id.takeIf { id -> id != 0L } }.toSet()
            existing.filter { it.id !in keptIds }.forEach { routineDao.deleteItem(it) }
            items.forEachIndexed { index, item ->
                val normalized = item.copy(
                    routineId = routineId,
                    title = item.title.trim(),
                    startMinute = item.startMinute.coerceIn(0, 1439),
                    endMinute = item.endMinute.coerceIn(1, 1440),
                    sortOrder = index
                )
                if (normalized.id == 0L) routineDao.insertItem(normalized) else routineDao.updateItem(normalized)
            }
            routineId
        }
    }

    suspend fun deleteRoutine(routineId: Long) {
        db.withTransaction {
            routineDao.getById(routineId)?.let { routineDao.delete(it) }
        }
    }

    /** Returns how many new blocks were created. Existing blocks for the same routine item are refreshed in place. */
    suspend fun applyRoutine(routineId: Long, date: LocalDate): Int {
        return db.withTransaction {
            val routine = routineDao.getById(routineId) ?: return@withTransaction 0
            val items = routineDao.getItems(routineId)
            val epochDay = date.toEpochDay()
            var inserted = 0
            items.forEach { item ->
                val existing = activityDao.getBySource(epochDay, item.id)
                if (existing == null) {
                    val result = activityDao.insertIgnore(
                        ActivityEntity(
                            title = item.title,
                            date = epochDay,
                            startMinute = item.startMinute,
                            endMinute = item.endMinute,
                            category = item.category,
                            linkedHabitId = item.linkedHabitId,
                            sourceRoutineId = routine.id,
                            sourceRoutineItemId = item.id
                        )
                    )
                    if (result > 0) inserted++
                } else if (!existing.completed) {
                    activityDao.update(
                        existing.copy(
                            title = item.title,
                            startMinute = item.startMinute,
                            endMinute = item.endMinute,
                            category = item.category,
                            linkedHabitId = item.linkedHabitId
                        )
                    )
                }
            }
            inserted
        }
    }

    suspend fun applyRoutinesForDate(date: LocalDate): Int {
        val bit = 1 shl (date.dayOfWeek.value - 1)
        val routines = routineDao.getAll().filter { !it.archived && it.daysMask and bit != 0 }
        var inserted = 0
        routines.forEach { routine -> inserted += applyRoutine(routine.id, date) }
        return inserted
    }

    suspend fun removeRoutineFromDate(routineId: Long, date: LocalDate) {
        activityDao.deleteRoutineActivitiesForDate(date.toEpochDay(), routineId)
    }

    suspend fun createStarterRoutines() {
        db.withTransaction {
            if (routineDao.getAll().isNotEmpty()) return@withTransaction
            val morning = RoutineEntity(name = "Morning reset", description = "Start slowly, arrive intentionally.", colorArgb = 0xFFB18A2E.toInt(), daysMask = 127, sortOrder = 0)
            val morningId = routineDao.insert(morning)
            routineDao.insertItem(RoutineItemEntity(routineId = morningId, title = "Stretch & hydrate", startMinute = 420, endMinute = 450, category = "Health", sortOrder = 0))
            routineDao.insertItem(RoutineItemEntity(routineId = morningId, title = "Breakfast & plan the day", startMinute = 450, endMinute = 480, category = "Personal", sortOrder = 1))

            val study = RoutineEntity(name = "Deep study", description = "Two focused blocks with a real break.", colorArgb = 0xFF3F6C8E.toInt(), daysMask = 1 + 2 + 4 + 8 + 16, sortOrder = 1)
            val studyId = routineDao.insert(study)
            routineDao.insertItem(RoutineItemEntity(routineId = studyId, title = "Study block one", startMinute = 540, endMinute = 630, category = "Study", sortOrder = 0))
            routineDao.insertItem(RoutineItemEntity(routineId = studyId, title = "Walk & recharge", startMinute = 630, endMinute = 645, category = "Break", sortOrder = 1))
            routineDao.insertItem(RoutineItemEntity(routineId = studyId, title = "Study block two", startMinute = 645, endMinute = 735, category = "Study", sortOrder = 2))

            val evening = RoutineEntity(name = "Evening wind-down", description = "Close the day gently.", colorArgb = 0xFF7B568A.toInt(), daysMask = 127, sortOrder = 2)
            val eveningId = routineDao.insert(evening)
            routineDao.insertItem(RoutineItemEntity(routineId = eveningId, title = "Tidy up", startMinute = 1260, endMinute = 1290, category = "Home", sortOrder = 0))
            routineDao.insertItem(RoutineItemEntity(routineId = eveningId, title = "Read & reflect", startMinute = 1290, endMinute = 1320, category = "Personal", sortOrder = 1))
        }
    }

    // ---------- Goals ----------
    fun observeGoals(): Flow<List<GoalEntity>> = goalDao.observeAll()
    fun observeMilestones(): Flow<List<MilestoneEntity>> = goalDao.observeAllMilestones()
    fun observeGoalUpdates(): Flow<List<GoalUpdateEntity>> = goalDao.observeAllUpdates()
    fun observeGoal(id: Long): Flow<GoalEntity?> = goalDao.observeById(id)

    suspend fun saveGoal(goal: GoalEntity): Long {
        val normalized = goal.copy(title = goal.title.trim(), manualProgress = goal.manualProgress.coerceIn(0, 100))
        return if (normalized.id == 0L) {
            goalDao.insert(normalized)
        } else {
            goalDao.update(normalized)
            normalized.id
        }
    }

    suspend fun addMilestone(goalId: Long, title: String): Long {
        val existing = goalDao.getMilestones(goalId)
        return goalDao.insertMilestone(
            MilestoneEntity(goalId = goalId, title = title.trim(), sortOrder = (existing.maxOfOrNull { it.sortOrder } ?: -1) + 1)
        )
    }

    suspend fun toggleMilestone(milestone: MilestoneEntity) {
        db.withTransaction {
            val now = System.currentTimeMillis()
            val updated = milestone.copy(done = !milestone.done, completedAt = if (milestone.done) null else now)
            goalDao.updateMilestone(updated)
            val goal = goalDao.getById(milestone.goalId) ?: return@withTransaction
            val milestones = goalDao.getMilestones(goal.id)
            syncGoalProgress(goal, GoalMath.progress(goal, milestones), now)
        }
    }

    suspend fun deleteMilestone(milestone: MilestoneEntity) {
        db.withTransaction {
            goalDao.deleteMilestone(milestone)
            val goal = goalDao.getById(milestone.goalId) ?: return@withTransaction
            val milestones = goalDao.getMilestones(goal.id)
            syncGoalProgress(goal, GoalMath.progress(goal, milestones), System.currentTimeMillis())
        }
    }

    suspend fun setGoalManualProgress(goal: GoalEntity, progress: Int) {
        syncGoalProgress(goal, progress.coerceIn(0, 100), System.currentTimeMillis())
    }

    private suspend fun syncGoalProgress(goal: GoalEntity, progress: Int, now: Long) {
        if (goal.status == GoalStatus.ARCHIVED) {
            goalDao.update(goal.copy(manualProgress = progress))
            return
        }
        val updated = when {
            progress >= 100 -> goal.copy(manualProgress = progress, status = GoalStatus.COMPLETED, completedAt = goal.completedAt ?: now)
            goal.status == GoalStatus.COMPLETED -> goal.copy(manualProgress = progress, status = GoalStatus.ACTIVE, completedAt = null)
            else -> goal.copy(manualProgress = progress)
        }
        goalDao.update(updated)
    }

    suspend fun setGoalStatus(goal: GoalEntity, status: GoalStatus) {
        val now = System.currentTimeMillis()
        val updated = when (status) {
            GoalStatus.ACTIVE -> goal.copy(status = GoalStatus.ACTIVE, completedAt = null, archivedAt = null)
            GoalStatus.COMPLETED -> goal.copy(status = GoalStatus.COMPLETED, completedAt = goal.completedAt ?: now, archivedAt = null)
            GoalStatus.ARCHIVED -> goal.copy(status = GoalStatus.ARCHIVED, archivedAt = now)
        }
        goalDao.update(updated)
    }

    suspend fun deleteGoal(goalId: Long) {
        db.withTransaction {
            noteDao.clearLink(LinkType.GOAL.name, goalId)
            goalDao.unlinkTasks(goalId)
            goalDao.getById(goalId)?.let { goalDao.delete(it) }
        }
    }

    suspend fun addGoalUpdate(goal: GoalEntity, text: String) {
        val milestones = goalDao.getMilestones(goal.id)
        val progress = GoalMath.progress(goal, milestones)
        goalDao.insertUpdate(GoalUpdateEntity(goalId = goal.id, text = text.trim(), progressAt = progress))
    }

    suspend fun deleteGoalUpdate(update: GoalUpdateEntity) {
        goalDao.deleteUpdate(update)
    }

    // ---------- Trackers ----------
    fun observeActiveTrackers(): Flow<List<TrackerEntity>> = trackerDao.observeActive()
    fun observeAllTrackers(): Flow<List<TrackerEntity>> = trackerDao.observeAll()
    fun observeTracker(id: Long): Flow<TrackerEntity?> = trackerDao.observeById(id)
    fun observeAllTrackerEntries(): Flow<List<TrackerEntryEntity>> = trackerDao.observeAllEntries()
    fun observeTrackerEntries(trackerId: Long): Flow<List<TrackerEntryEntity>> = trackerDao.observeEntriesForTracker(trackerId)

    suspend fun saveTracker(tracker: TrackerEntity): Long {
        val normalized = tracker.copy(name = tracker.name.trim(), unit = tracker.unit.trim())
        return if (normalized.id == 0L) {
            trackerDao.insert(normalized)
        } else {
            trackerDao.update(normalized)
            normalized.id
        }
    }

    suspend fun setTrackerArchived(tracker: TrackerEntity, archived: Boolean) {
        trackerDao.update(tracker.copy(archived = archived))
    }

    suspend fun deleteTracker(trackerId: Long) {
        trackerDao.getById(trackerId)?.let { trackerDao.delete(it) }
    }

    suspend fun logTrackerEntry(trackerId: Long, date: LocalDate, value: Double, note: String) {
        db.withTransaction {
            val epochDay = date.toEpochDay()
            val existing = trackerDao.getEntry(trackerId, epochDay)
            val now = System.currentTimeMillis()
            trackerDao.upsertEntry(
                TrackerEntryEntity(
                    id = existing?.id ?: 0,
                    trackerId = trackerId,
                    date = epochDay,
                    value = value,
                    note = note.trim(),
                    createdAt = existing?.createdAt ?: now,
                    updatedAt = now
                )
            )
        }
    }

    suspend fun deleteTrackerEntry(entry: TrackerEntryEntity) {
        trackerDao.deleteEntry(entry)
    }

    // ---------- Notes ----------
    fun observeNotes(): Flow<List<NoteEntity>> = noteDao.observeAll()
    fun observeNote(id: Long): Flow<NoteEntity?> = noteDao.observeById(id)
    fun observeNotesForLink(type: LinkType, linkedId: Long): Flow<List<NoteEntity>> =
        noteDao.observeForLink(type.name, linkedId)

    suspend fun getNote(id: Long): NoteEntity? = noteDao.getById(id)

    suspend fun saveNote(note: NoteEntity): Long {
        val now = System.currentTimeMillis()
        val normalized = note.copy(
            title = note.title.trim().ifBlank { "Untitled note" },
            content = note.content.trim(),
            updatedAt = now
        )
        return if (normalized.id == 0L) {
            noteDao.insert(normalized.copy(createdAt = now))
        } else {
            noteDao.update(normalized)
            normalized.id
        }
    }

    suspend fun deleteNote(noteId: Long) {
        noteDao.getById(noteId)?.let { noteDao.delete(it) }
    }

    suspend fun toggleNotePinned(note: NoteEntity) {
        noteDao.update(note.copy(pinned = !note.pinned, updatedAt = System.currentTimeMillis()))
    }

    suspend fun addLinkedNote(type: LinkType, linkedId: Long, content: String, category: String = "General"): Long {
        val now = System.currentTimeMillis()
        return noteDao.insert(
            NoteEntity(
                title = "Note",
                content = content.trim(),
                category = category,
                linkedType = type,
                linkedId = linkedId,
                createdAt = now,
                updatedAt = now
            )
        )
    }

    // ---------- Focus ----------
    fun observeFocusSessions(): Flow<List<FocusSessionEntity>> = focusDao.observeAll()

    suspend fun recordFocusSession(session: FocusSessionEntity): Long = focusDao.insert(session)
}
