package com.future.life.notify

import android.app.AlarmManager
import android.app.PendingIntent
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.os.Build
import com.future.life.domain.DateUtils
import com.future.life.domain.atMinute
import com.future.life.domain.EVENT_REMINDER_MORNING_OF
import com.future.life.domain.HabitMath
import com.future.life.domain.GoalStatus
import com.future.life.domain.RecurrenceEngine
import com.future.life.domain.RecurrenceType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

const val ACTION_REMINDER = "com.future.life.action.REMINDER"
const val ACTION_FOCUS_ALARM = "com.future.life.action.FOCUS_ALARM"
const val EXTRA_ALARM_TYPE = "alarm_type"
const val EXTRA_ALARM_ID = "alarm_id"
const val EXTRA_OCCURRENCE_START = "occurrence_start"
const val EXTRA_OCCURRENCE_END = "occurrence_end"
const val EXTRA_REMINDER_CODE = "reminder_code"

private const val TYPE_TASK = "task"
private const val TYPE_EVENT = "event"
private const val TYPE_HABIT = "habit"
private const val TYPE_GOAL = "goal"
private const val TYPE_ACTIVITY = "activity"

private const val FOCUS_ALARM_REQUEST_CODE = 900_001
private const val PREFS_NAME = "future_alarms"
private const val KEY_CODES = "scheduled_reminder_codes"
private const val EVENT_HORIZON_DAYS = 45L
private const val ACTIVITY_HORIZON_DAYS = 14L
private const val HABIT_HORIZON_DAYS = 14L
private const val MAX_OCCURRENCES_PER_EVENT = 8
private const val MAX_OCCURRENCES_PER_HABIT = 10

class ReminderScheduler(
    private val context: Context,
    private val db: com.future.life.data.db.AppDatabase
) {
    private val alarmManager = context.getSystemService(AlarmManager::class.java)
    private val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    private val mutex = Mutex()
    private var scheduledCodes = mutableSetOf<Int>()

    fun canScheduleExactAlarms(): Boolean {
        return Build.VERSION.SDK_INT < Build.VERSION_CODES.S || alarmManager.canScheduleExactAlarms()
    }

    suspend fun rescheduleAll() {
        mutex.withLock {
            withContext(Dispatchers.IO) {
                cancelTrackedReminders()
                scheduledCodes = mutableSetOf()
                val now = System.currentTimeMillis()
                val zone = ZoneId.systemDefault()
                scheduleTasks(now)
                scheduleEvents(now, zone)
                scheduleHabits(now, zone)
                scheduleGoals(now, zone)
                scheduleActivities(now, zone)
                prefs.edit().putStringSet(KEY_CODES, scheduledCodes.map { it.toString() }.toSet()).apply()
            }
        }
    }

    private suspend fun scheduleTasks(now: Long) {
        val tasks = db.taskDao().getActive()
        tasks.forEach { task ->
            val dueAt = task.dueAt ?: return@forEach
            val minutes = task.reminderMinutesBefore ?: return@forEach
            if (!task.dueHasTime || task.completed || task.archived) return@forEach
            val triggerAt = dueAt - minutes * 60_000L
            if (triggerAt > now) {
                val code = 10_000 + (task.id % 60_000).toInt()
                scheduleReminder(code, triggerAt, TYPE_TASK, task.id)
            }
        }
    }

    private suspend fun scheduleEvents(now: Long, zone: ZoneId) {
        val events = db.eventDao().getAll()
        val rangeEnd = now + EVENT_HORIZON_DAYS * 24L * 60L * 60L * 1000L
        events.forEach { event ->
            val minutes = event.reminderMinutesBefore ?: return@forEach
            val occurrences = RecurrenceEngine.expand(
                startAt = event.startAt,
                endAt = event.endAt,
                recurrence = event.recurrence,
                recurrenceUntil = event.recurrenceUntil,
                allDay = event.allDay,
                rangeStart = now,
                rangeEnd = rangeEnd,
                zone = zone
            )
            var slot = 0
            for (occ in occurrences) {
                if (slot >= MAX_OCCURRENCES_PER_EVENT) break
                val triggerAt = if (event.allDay && minutes == EVENT_REMINDER_MORNING_OF) {
                    Instant.ofEpochMilli(occ.startAt).atZone(zone).toLocalDate().atMinute(9 * 60, zone)
                } else {
                    occ.startAt - minutes * 60_000L
                }
                if (triggerAt > now) {
                    val code = 100_000 + (event.id % 20_000).toInt() * MAX_OCCURRENCES_PER_EVENT + slot
                    scheduleReminder(code, triggerAt, TYPE_EVENT, event.id, occ.startAt, occ.endAt)
                    slot++
                }
            }
        }
    }

    private suspend fun scheduleHabits(now: Long, zone: ZoneId) {
        val habits = db.habitDao().getActive()
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        habits.forEach { habit ->
            if (!habit.reminderEnabled) return@forEach
            var slot = 0
            for (offset in 0..HABIT_HORIZON_DAYS) {
                if (slot >= MAX_OCCURRENCES_PER_HABIT) break
                val date = today.plusDays(offset)
                if (!HabitMath.isScheduledOn(habit, date, zone)) continue
                val triggerAt = date.atMinute(habit.reminderMinute, zone)
                if (triggerAt > now) {
                    val code = 300_000 + (habit.id % 10_000).toInt() * MAX_OCCURRENCES_PER_HABIT + slot
                    scheduleReminder(code, triggerAt, TYPE_HABIT, habit.id)
                    slot++
                }
            }
        }
    }

    private suspend fun scheduleGoals(now: Long, zone: ZoneId) {
        val goals = db.goalDao().getAll()
        goals.forEach { goal ->
            if (!goal.reminderEnabled || goal.status != GoalStatus.ACTIVE) return@forEach
            val target = goal.targetDate ?: return@forEach
            val targetDate = LocalDate.ofEpochDay(target)
            val triggerAt = targetDate.atMinute(9 * 60, zone)
            if (triggerAt > now) {
                val code = 500_000 + (goal.id % 50_000).toInt()
                scheduleReminder(code, triggerAt, TYPE_GOAL, goal.id)
            }
        }
    }

    private suspend fun scheduleActivities(now: Long, zone: ZoneId) {
        val activities = db.activityDao().getAll()
        val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
        activities.forEach { activity ->
            val minutes = activity.reminderMinutesBefore ?: return@forEach
            if (activity.completed) return@forEach
            val date = LocalDate.ofEpochDay(activity.date)
            if (date.isBefore(today) || date.isAfter(today.plusDays(ACTIVITY_HORIZON_DAYS))) return@forEach
            val startAt = date.atMinute(activity.startMinute, zone)
            val triggerAt = startAt - minutes * 60_000L
            if (triggerAt > now) {
                val code = 600_000 + (activity.id % 100_000).toInt()
                scheduleReminder(code, triggerAt, TYPE_ACTIVITY, activity.id)
            }
        }
    }

    private fun scheduleReminder(code: Int, triggerAt: Long, type: String, id: Long, occurrenceStart: Long = 0L, occurrenceEnd: Long = 0L) {
        val intent = Intent(context, ReminderReceiver::class.java).apply {
            action = ACTION_REMINDER
            putExtra(EXTRA_ALARM_TYPE, type)
            putExtra(EXTRA_ALARM_ID, id)
            putExtra(EXTRA_OCCURRENCE_START, occurrenceStart)
            putExtra(EXTRA_OCCURRENCE_END, occurrenceEnd)
            putExtra(EXTRA_REMINDER_CODE, code)
        }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            code,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        setAlarm(triggerAt, pendingIntent)
        scheduledCodes.add(code)
    }

    private fun setAlarm(triggerAt: Long, pendingIntent: PendingIntent) {
        if (canScheduleExactAlarms()) {
            alarmManager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        } else {
            alarmManager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP, triggerAt, pendingIntent)
        }
    }

    private fun cancelTrackedReminders() {
        val stored = prefs.getStringSet(KEY_CODES, emptySet()).orEmpty()
        stored.forEach { raw ->
            val code = raw.toIntOrNull() ?: return@forEach
            cancelReminder(code)
        }
    }

    private fun cancelReminder(code: Int) {
        val intent = Intent(context, ReminderReceiver::class.java).apply { action = ACTION_REMINDER }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            code,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

    fun scheduleFocusAlarm(triggerAt: Long) {
        if (triggerAt <= System.currentTimeMillis()) return
        val intent = Intent(context, FocusAlarmReceiver::class.java).apply { action = ACTION_FOCUS_ALARM }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            FOCUS_ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        setAlarm(triggerAt, pendingIntent)
    }

    fun cancelFocusAlarm() {
        val intent = Intent(context, FocusAlarmReceiver::class.java).apply { action = ACTION_FOCUS_ALARM }
        val pendingIntent = PendingIntent.getBroadcast(
            context,
            FOCUS_ALARM_REQUEST_CODE,
            intent,
            PendingIntent.FLAG_NO_CREATE or PendingIntent.FLAG_IMMUTABLE
        )
        if (pendingIntent != null) {
            alarmManager.cancel(pendingIntent)
            pendingIntent.cancel()
        }
    }

}

data class ReminderContent(val title: String, val body: String, val route: String)

suspend fun buildReminderContent(context: Context, type: String, id: Long, occurrenceStart: Long, occurrenceEnd: Long): ReminderContent? {
    val db = com.future.life.data.db.AppDatabase.get(context)
    val zone = ZoneId.systemDefault()
    return when (type) {
        TYPE_TASK -> {
            val task = db.taskDao().getById(id) ?: return null
            if (task.completed || task.archived) return null
            val due = task.dueAt ?: return null
            val label = DateUtils.dueLabel(due, task.dueHasTime, zone = zone)
            val body = buildString {
                append("Due ")
                append(label)
                if (task.priority.label != "None") append(" · ${task.priority.label} priority")
            }
            ReminderContent(task.title, body, "tasks")
        }
        TYPE_EVENT -> {
            val event = db.eventDao().getById(id) ?: return null
            val start = if (occurrenceStart > 0L) occurrenceStart else event.startAt
            val end = if (occurrenceEnd > 0L) occurrenceEnd else event.endAt
            if (event.recurrenceUntil != null && start > event.recurrenceUntil) return null
            if (event.recurrence == RecurrenceType.NONE && event.endAt <= System.currentTimeMillis()) return null
            val body = if (event.allDay) {
                "All day · ${event.category}"
            } else {
                "${DateUtils.formatTime(start, zone)} – ${DateUtils.formatTime(end, zone)} · ${event.category}"
            }
            ReminderContent(event.title, body, "calendar")
        }
        TYPE_HABIT -> {
            val habit = db.habitDao().getById(id) ?: return null
            if (habit.archived) return null
            ReminderContent(habit.name, "A gentle nudge for your ${habit.category.lowercase()} habit.", "habit/$id")
        }
        TYPE_GOAL -> {
            val goal = db.goalDao().getById(id) ?: return null
            if (goal.status != GoalStatus.ACTIVE) return null
            ReminderContent("Goal check-in · ${goal.title}", "Today is your target date. Pause and reflect on how far you've come.", "goal/$id")
        }
        TYPE_ACTIVITY -> {
            val activity = db.activityDao().getById(id) ?: return null
            if (activity.completed) return null
            ReminderContent(
                activity.title,
                "Starts at ${DateUtils.formatMinuteOfDay(activity.startMinute)} · ${activity.category}",
                "planner"
            )
        }
        else -> null
    }
}

class ReminderReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_REMINDER) return
        val pendingResult = goAsync()
        val app = context.applicationContext as com.future.life.FutureApp
        val type = intent.getStringExtra(EXTRA_ALARM_TYPE) ?: return pendingResult.finish()
        val id = intent.getLongExtra(EXTRA_ALARM_ID, 0L)
        val occStart = intent.getLongExtra(EXTRA_OCCURRENCE_START, 0L)
        val occEnd = intent.getLongExtra(EXTRA_OCCURRENCE_END, 0L)
        val code = intent.getIntExtra(EXTRA_REMINDER_CODE, 0)
        app.applicationScope.launch {
            try {
                val content = buildReminderContent(context, type, id, occStart, occEnd)
                if (content != null) {
                    app.container.notifications.notifyReminder(code, content.title, content.body, content.route)
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}

class RescheduleReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        val pendingResult = goAsync()
        val app = context.applicationContext as com.future.life.FutureApp
        app.applicationScope.launch {
            try {
                runCatching { app.container.focusController.restoreAfterBoot() }
                runCatching { app.container.reminders.rescheduleAll() }
            } finally {
                pendingResult.finish()
            }
        }
    }
}

class FocusAlarmReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_FOCUS_ALARM) return
        val pendingResult = goAsync()
        val app = context.applicationContext as com.future.life.FutureApp
        app.applicationScope.launch {
            try {
                app.container.focusController.finalizeIfDue(notify = true)
            } finally {
                pendingResult.finish()
            }
        }
    }
}
