package com.future.life.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.future.life.AppContainer
import com.future.life.FutureApp
import com.future.life.data.db.ActivityEntity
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
import com.future.life.data.prefs.ThemeMode
import com.future.life.data.prefs.UserPreferences
import com.future.life.domain.DashboardState
import com.future.life.domain.FocusMode
import com.future.life.domain.GoalStatus
import com.future.life.domain.LinkType
import com.future.life.domain.RecurrenceType
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.LocalDate

class FutureViewModel(application: Application) : AndroidViewModel(application) {
    private val container: AppContainer = (application as FutureApp).container
    private val repo = container.repository
    private val prefsRepo = container.preferences
    private val backupManager = com.future.life.data.backup.BackupManager(container.database, prefsRepo)

    suspend fun exportBackupJson(): String = backupManager.exportJson()

    suspend fun importBackupJson(raw: String): Result<com.future.life.data.backup.BackupSummary> =
        backupManager.importJson(raw)

    val prefs: StateFlow<UserPreferences?> = prefsRepo.preferences.stateIn(viewModelScope, SharingStarted.Eagerly, null)
    val dashboard: StateFlow<DashboardState> = container.dashboardRepository.state

    val habits: StateFlow<List<HabitEntity>> = repo.observeHabits().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val habitLogs: StateFlow<List<HabitLogEntity>> = repo.observeAllHabitLogs().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val tasks: StateFlow<List<TaskEntity>> = repo.observeTasks().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val subtasks: StateFlow<List<SubtaskEntity>> = repo.observeSubtasks().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val events: StateFlow<List<EventEntity>> = repo.observeEvents().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val activities: StateFlow<List<ActivityEntity>> = repo.observeActivities().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val routines: StateFlow<List<RoutineEntity>> = repo.observeRoutines().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val routineItems: StateFlow<List<RoutineItemEntity>> = repo.observeRoutineItems().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val goals: StateFlow<List<GoalEntity>> = repo.observeGoals().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val milestones: StateFlow<List<MilestoneEntity>> = repo.observeMilestones().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val goalUpdates: StateFlow<List<GoalUpdateEntity>> = repo.observeGoalUpdates().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val trackers: StateFlow<List<TrackerEntity>> = repo.observeAllTrackers().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val trackerEntries: StateFlow<List<TrackerEntryEntity>> = repo.observeAllTrackerEntries().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val notes: StateFlow<List<NoteEntity>> = repo.observeNotes().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())
    val focusSessions: StateFlow<List<FocusSessionEntity>> = repo.observeFocusSessions().stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    data class UiBanner(
        val message: String,
        val actionLabel: String? = null,
        val onAction: (() -> Unit)? = null
    )

    private val _messages = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val messages = _messages.asSharedFlow()

    private val _banners = MutableSharedFlow<UiBanner>(extraBufferCapacity = 4)
    val banners = _banners.asSharedFlow()

    private val _pendingRoute = MutableStateFlow<String?>(null)
    val pendingRoute: StateFlow<String?> = _pendingRoute.asStateFlow()

    var bootAnimationShown: Boolean = false
        private set

    fun markBootAnimationShown() {
        bootAnimationShown = true
    }

    fun showMessage(text: String) {
        _messages.tryEmit(text)
    }

    fun openRoute(route: String) {
        _pendingRoute.value = route
    }

    fun consumePendingRoute() {
        _pendingRoute.value = null
    }

    private fun launchAction(successMessage: String? = null, syncReminders: Boolean = false, block: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                block()
                if (syncReminders) {
                    runCatching { container.reminders.rescheduleAll() }
                }
                if (successMessage != null) _messages.tryEmit(successMessage)
            } catch (e: Exception) {
                _messages.tryEmit(e.message ?: "Something went wrong. Please try again.")
            }
        }
    }

    fun onAppForeground() {
        viewModelScope.launch {
            runCatching { container.focusController.finalizeIfDue(notify = false) }
            runCatching { container.reminders.rescheduleAll() }
        }
    }

    fun canScheduleExactAlarms(): Boolean = container.reminders.canScheduleExactAlarms()

    // ---------- Preferences ----------
    fun completeOnboarding(name: String) = launchAction { prefsRepo.completeOnboarding(name) }
    fun setUserName(name: String) = launchAction(syncReminders = false) { prefsRepo.setUserName(name) }
    fun setThemeMode(mode: ThemeMode) = launchAction { prefsRepo.setThemeMode(mode) }
    fun setPalette(id: String) = launchAction { prefsRepo.setPalette(id) }
    fun setCustomAccent(argb: Int?) = launchAction { prefsRepo.setCustomAccent(argb) }
    fun setCustomBackground(argb: Int?) = launchAction { prefsRepo.setCustomBackground(argb) }
    fun setCustomSurface(argb: Int?) = launchAction { prefsRepo.setCustomSurface(argb) }
    fun resetCustomColors() = launchAction {
        prefsRepo.setCustomAccent(null)
        prefsRepo.setCustomBackground(null)
        prefsRepo.setCustomSurface(null)
    }
    fun setCompactMode(compact: Boolean) = launchAction { prefsRepo.setCompactMode(compact) }
    fun setGeminiConfig(apiKey: String, model: String) = launchAction(successMessage = "Aliya AI settings saved") {
        prefsRepo.setGeminiConfig(apiKey, model)
    }
    fun setAliyaName(name: String) = launchAction { prefsRepo.setAliyaName(name) }
    fun setAliyaFace(face: String) = launchAction { prefsRepo.setAliyaFace(face) }
    fun setAliyaPersonality(personality: String) = launchAction { prefsRepo.setAliyaPersonality(personality) }
    fun setAliyaMood(mood: String) = launchAction { prefsRepo.setAliyaMood(mood) }
    fun setAliyaProactiveEnabled(enabled: Boolean) = launchAction { prefsRepo.setAliyaProactiveEnabled(enabled) }
    fun setCalmMode(calm: Boolean) = launchAction { prefsRepo.setCalmMode(calm) }
    fun setOneHandedMode(oneHanded: Boolean) = launchAction { prefsRepo.setOneHandedMode(oneHanded) }
    fun setHapticsEnabled(enabled: Boolean) = launchAction { prefsRepo.setHapticsEnabled(enabled) }
    fun setSoundsEnabled(enabled: Boolean) = launchAction { prefsRepo.setSoundsEnabled(enabled) }
    fun resetAppearanceDefaults() = launchAction(successMessage = "Appearance reset to defaults") { prefsRepo.resetAppearanceDefaults() }
    fun resetComfortDefaults() = launchAction(successMessage = "Comfort & motion reset to defaults") { prefsRepo.resetComfortDefaults() }
    fun resetFocusDefaults() = launchAction(successMessage = "Focus defaults reset") { prefsRepo.resetFocusDefaults() }
    fun setFocusDurations(focusMin: Int, shortBreakMin: Int, longBreakMin: Int) =
        launchAction { prefsRepo.setFocusDurations(focusMin, shortBreakMin, longBreakMin) }
    fun setFocusDefaults(category: String, label: String) = launchAction { prefsRepo.setFocusDefaults(category, label) }

    // ---------- Habits ----------
    fun saveHabit(habit: HabitEntity, successMessage: String = "Habit saved") =
        launchAction(successMessage = successMessage, syncReminders = true) { repo.saveHabit(habit) }
    fun setHabitArchived(habit: HabitEntity, archived: Boolean) =
        launchAction(successMessage = if (archived) "Habit archived" else "Habit restored", syncReminders = true) {
            repo.setHabitArchived(habit, archived)
        }
    fun deleteHabit(habitId: Long) = launchAction(successMessage = "Habit deleted", syncReminders = true) { repo.deleteHabit(habitId) }
    fun toggleHabit(habit: HabitEntity, date: LocalDate) = launchAction { repo.toggleHabitCompleted(habit, date) }
    fun saveHabitLog(habit: HabitEntity, date: LocalDate, value: Double, skipped: Boolean, missed: Boolean, note: String) =
        launchAction(successMessage = "Check-in saved") { repo.saveHabitLog(habit, date, value, skipped, missed, note) }
    fun setHabitSkipped(habit: HabitEntity, date: LocalDate, skipped: Boolean) = launchAction {
        repo.setHabitSkipped(habit, date, skipped)
    }
    fun setHabitMissed(habit: HabitEntity, date: LocalDate, missed: Boolean) = launchAction {
        repo.setHabitMissed(habit, date, missed)
    }
    fun deleteHabitLog(habitId: Long, date: LocalDate) = launchAction(successMessage = "Check-in cleared") {
        repo.deleteHabitLog(habitId, date)
    }

    // ---------- Tasks ----------
    fun saveTask(task: TaskEntity, successMessage: String = "Task saved") =
        launchAction(successMessage = successMessage, syncReminders = true) { repo.saveTask(task) }
    fun toggleTask(task: TaskEntity) = launchAction(syncReminders = true) {
        repo.toggleTaskCompleted(task)
        _banners.tryEmit(
            UiBanner(
                message = if (!task.completed) "Completed \"${task.title}\"" else "Reopened \"${task.title}\"",
                actionLabel = "UNDO",
                onAction = { launchAction(syncReminders = true) { repo.toggleTaskCompleted(task.copy(completed = !task.completed)) } }
            )
        )
    }
    fun snoozeTask(task: TaskEntity, newDueAt: Long, newDueHasTime: Boolean = false, label: String = "Rescheduled") =
        launchAction(syncReminders = true) {
            repo.saveTask(task.copy(dueAt = newDueAt, dueHasTime = newDueHasTime))
            _banners.tryEmit(
                UiBanner(
                    message = "$label: \"${task.title}\"",
                    actionLabel = "UNDO",
                    onAction = { launchAction(syncReminders = true) { repo.saveTask(task) } }
                )
            )
        }
    fun quickCreateTask(
        title: String,
        dueAt: Long?,
        dueHasTime: Boolean,
        recurrence: RecurrenceType,
        category: String
    ) = launchAction(successMessage = "Task added", syncReminders = true) {
        repo.saveTask(
            TaskEntity(
                title = title.trim(),
                dueAt = dueAt,
                dueHasTime = dueHasTime,
                recurrence = recurrence,
                category = category
            )
        )
    }
    fun setTaskArchived(task: TaskEntity, archived: Boolean) =
        launchAction(syncReminders = true) {
            repo.setTaskArchived(task, archived)
            _banners.tryEmit(
                UiBanner(
                    message = if (archived) "Archived \"${task.title}\"" else "Restored \"${task.title}\"",
                    actionLabel = "UNDO",
                    onAction = { launchAction(syncReminders = true) { repo.setTaskArchived(task, !archived) } }
                )
            )
        }
    fun bulkCompleteTasks(selected: List<TaskEntity>) = launchAction(syncReminders = true) {
        selected.filter { !it.completed }.forEach { repo.toggleTaskCompleted(it) }
        _banners.tryEmit(
            UiBanner(
                message = "${selected.size} tasks completed",
                actionLabel = "UNDO",
                onAction = {
                    launchAction(syncReminders = true) {
                        selected.filter { !it.completed }.forEach { repo.toggleTaskCompleted(it.copy(completed = true)) }
                    }
                }
            )
        )
    }
    fun bulkSnoozeTasks(selected: List<TaskEntity>, newDueAt: Long) = launchAction(syncReminders = true) {
        selected.forEach { repo.saveTask(it.copy(dueAt = newDueAt, dueHasTime = false)) }
        _banners.tryEmit(
            UiBanner(
                message = "${selected.size} tasks moved to tomorrow",
                actionLabel = "UNDO",
                onAction = {
                    launchAction(syncReminders = true) { selected.forEach { repo.saveTask(it) } }
                }
            )
        )
    }
    fun bulkArchiveTasks(selected: List<TaskEntity>) = launchAction(syncReminders = true) {
        selected.forEach { repo.setTaskArchived(it, true) }
        _banners.tryEmit(
            UiBanner(
                message = "${selected.size} tasks archived",
                actionLabel = "UNDO",
                onAction = {
                    launchAction(syncReminders = true) { selected.forEach { repo.setTaskArchived(it, false) } }
                }
            )
        )
    }
    fun deleteTask(taskId: Long) = launchAction(successMessage = "Task deleted", syncReminders = true) { repo.deleteTask(taskId) }
    fun addSubtask(taskId: Long, title: String) = launchAction { repo.addSubtask(taskId, title) }
    fun toggleSubtask(subtask: SubtaskEntity) = launchAction { repo.toggleSubtask(subtask) }
    fun deleteSubtask(subtask: SubtaskEntity) = launchAction { repo.deleteSubtask(subtask) }

    // ---------- Events ----------
    fun saveEvent(event: EventEntity, successMessage: String = "Event saved") =
        launchAction(successMessage = successMessage, syncReminders = true) { repo.saveEvent(event) }
    fun deleteEvent(eventId: Long) = launchAction(successMessage = "Event deleted", syncReminders = true) { repo.deleteEvent(eventId) }

    // ---------- Activities & routines ----------
    fun saveActivity(activity: ActivityEntity, successMessage: String = "Block saved") =
        launchAction(successMessage = successMessage, syncReminders = true) { repo.saveActivity(activity) }
    fun toggleActivity(activity: ActivityEntity) = launchAction(syncReminders = true) { repo.toggleActivityCompleted(activity) }
    fun deleteActivity(activityId: Long) = launchAction(successMessage = "Block deleted", syncReminders = true) { repo.deleteActivity(activityId) }
    fun applyRoutine(routineId: Long, date: LocalDate) = launchAction(syncReminders = true) {
        val count = repo.applyRoutine(routineId, date)
        _messages.tryEmit(if (count > 0) "$count block${if (count == 1) "" else "s"} added to ${com.future.life.domain.DateUtils.relativeDayLabel(date).lowercase()}" else "Routine is already on that day — refreshed any open blocks")
    }
    fun applyRoutinesForDate(date: LocalDate) = launchAction(syncReminders = true) {
        val count = repo.applyRoutinesForDate(date)
        _messages.tryEmit(if (count > 0) "$count routine block${if (count == 1) "" else "s"} added" else "No new routine blocks to add")
    }
    fun removeRoutineFromDate(routineId: Long, date: LocalDate) =
        launchAction(successMessage = "Routine blocks removed from this day", syncReminders = true) { repo.removeRoutineFromDate(routineId, date) }
    fun saveRoutine(routine: RoutineEntity, items: List<RoutineItemEntity>) =
        launchAction(successMessage = "Routine saved") { repo.saveRoutine(routine, items) }
    fun deleteRoutine(routineId: Long) = launchAction(successMessage = "Routine deleted") { repo.deleteRoutine(routineId) }
    fun createStarterRoutines() = launchAction(successMessage = "Starter routines added") { repo.createStarterRoutines() }

    // ---------- Goals ----------
    fun saveGoal(goal: GoalEntity, successMessage: String = "Goal saved") =
        launchAction(successMessage = successMessage, syncReminders = true) { repo.saveGoal(goal) }
    fun addMilestone(goalId: Long, title: String) = launchAction { repo.addMilestone(goalId, title) }
    fun toggleMilestone(milestone: MilestoneEntity) = launchAction(syncReminders = true) { repo.toggleMilestone(milestone) }
    fun deleteMilestone(milestone: MilestoneEntity) = launchAction(syncReminders = true) { repo.deleteMilestone(milestone) }
    fun setGoalManualProgress(goal: GoalEntity, progress: Int) =
        launchAction(syncReminders = true) { repo.setGoalManualProgress(goal, progress) }
    fun setGoalStatus(goal: GoalEntity, status: GoalStatus) =
        launchAction(successMessage = "Goal marked ${status.label.lowercase()}", syncReminders = true) { repo.setGoalStatus(goal, status) }
    fun deleteGoal(goalId: Long) = launchAction(successMessage = "Goal deleted", syncReminders = true) { repo.deleteGoal(goalId) }
    fun addGoalUpdate(goal: GoalEntity, text: String) = launchAction(successMessage = "Reflection added") { repo.addGoalUpdate(goal, text) }
    fun deleteGoalUpdate(update: GoalUpdateEntity) = launchAction { repo.deleteGoalUpdate(update) }

    // ---------- Trackers ----------
    fun saveTracker(tracker: TrackerEntity, successMessage: String = "Tracker saved") =
        launchAction(successMessage = successMessage) { repo.saveTracker(tracker) }
    fun setTrackerArchived(tracker: TrackerEntity, archived: Boolean) =
        launchAction(successMessage = if (archived) "Tracker archived" else "Tracker restored") { repo.setTrackerArchived(tracker, archived) }
    fun deleteTracker(trackerId: Long) = launchAction(successMessage = "Tracker deleted") { repo.deleteTracker(trackerId) }
    fun logTracker(trackerId: Long, date: LocalDate, value: Double, note: String) =
        launchAction(successMessage = "Entry saved") { repo.logTrackerEntry(trackerId, date, value, note) }
    fun deleteTrackerEntry(entry: TrackerEntryEntity) = launchAction(successMessage = "Entry removed") { repo.deleteTrackerEntry(entry) }

    // ---------- Notes ----------
    fun saveNote(note: NoteEntity, successMessage: String = "Note saved") =
        launchAction(successMessage = successMessage) { repo.saveNote(note) }
    fun deleteNote(noteId: Long) = launchAction(successMessage = "Note deleted") { repo.deleteNote(noteId) }
    fun toggleNotePin(note: NoteEntity) = launchAction { repo.toggleNotePinned(note) }
    fun addLinkedNote(type: LinkType, linkedId: Long, content: String, category: String = "General") =
        launchAction(successMessage = "Note added") { repo.addLinkedNote(type, linkedId, content, category) }

    // ---------- Focus ----------
    fun startTimer(
        mode: FocusMode,
        taskId: Long? = null,
        labelOverride: String? = null,
        categoryOverride: String? = null,
        persistDefaults: Boolean = false
    ) {
        viewModelScope.launch {
            val p = prefsRepo.preferences.first()
            val seconds = when (mode) {
                FocusMode.FOCUS -> p.focusDurationMin * 60
                FocusMode.SHORT_BREAK -> p.shortBreakMin * 60
                FocusMode.LONG_BREAK -> p.longBreakMin * 60
            }
            val label = when {
                mode != FocusMode.FOCUS -> mode.label
                !labelOverride.isNullOrBlank() -> labelOverride.trim()
                p.focusLabel.isNotBlank() -> p.focusLabel
                else -> "Deep focus"
            }
            val category = categoryOverride?.trim()?.ifBlank { null } ?: p.focusCategory.ifBlank { "Study" }
            val ok = container.focusController.start(mode, seconds, label, category, taskId)
            if (ok) {
                if (persistDefaults && mode == FocusMode.FOCUS) prefsRepo.setFocusDefaults(category, label)
            } else {
                _messages.tryEmit("A session is already in progress. Finish it before starting another.")
            }
        }
    }
    fun pauseTimer() = launchAction { container.focusController.pause() }
    fun resumeTimer() = launchAction { container.focusController.resume() }
    fun finishTimerEarly() = launchAction { container.focusController.finishEarly() }
    fun discardTimer() = launchAction { container.focusController.discard() }
    fun finalizeTimerIfDue() = launchAction { container.focusController.finalizeIfDue(notify = false) }
}
