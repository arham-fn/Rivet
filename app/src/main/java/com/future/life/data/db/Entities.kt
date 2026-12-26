package com.future.life.data.db

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import com.future.life.domain.FocusMode
import com.future.life.domain.GoalStatus
import com.future.life.domain.HabitFrequency
import com.future.life.domain.HabitType
import com.future.life.domain.LinkType
import com.future.life.domain.Priority
import com.future.life.domain.RecurrenceType
import com.future.life.domain.TrackerFrequency

@Entity(tableName = "habits")
data class HabitEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String = "",
    val notes: String = "",
    val category: String = "Health",
    val type: HabitType = HabitType.BOOLEAN,
    val targetValue: Double = 1.0,
    val unit: String = "",
    val frequency: HabitFrequency = HabitFrequency.DAILY,
    val daysMask: Int = 127,
    val timesPerWeek: Int = 3,
    val colorArgb: Int = 0xFF2F5D50.toInt(),
    val icon: String = "spark",
    val reminderEnabled: Boolean = false,
    val reminderMinute: Int = 540,
    val archived: Boolean = false,
    val archivedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val sortOrder: Int = 0
)

@Entity(
    tableName = "habit_logs",
    foreignKeys = [
        ForeignKey(
            entity = HabitEntity::class,
            parentColumns = ["id"],
            childColumns = ["habitId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index("habitId"),
        Index(value = ["habitId", "date"], unique = true),
        Index("date"),
        Index(value = ["completed", "date"]),
        Index(value = ["missed", "date"])
    ]
)
data class HabitLogEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val habitId: Long,
    val date: Long,
    val value: Double = 0.0,
    val completed: Boolean = false,
    val skipped: Boolean = false,
    val missed: Boolean = false,
    val note: String = "",
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "tasks",
    indices = [
        Index("dueAt"),
        Index("completed"),
        Index("archived"),
        Index("scheduledStart"),
        Index("seriesKey"),
        Index("completedAt"),
        Index(value = ["archived", "completed", "dueAt"]),
        Index(value = ["archived", "completed", "scheduledStart"])
    ]
)
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String = "",
    val priority: Priority = Priority.MEDIUM,
    val dueAt: Long? = null,
    val dueHasTime: Boolean = true,
    val category: String = "Personal",
    val tags: String = "",
    val completed: Boolean = false,
    val completedAt: Long? = null,
    val archived: Boolean = false,
    val recurrence: RecurrenceType = RecurrenceType.NONE,
    val reminderMinutesBefore: Int? = null,
    val scheduledStart: Long? = null,
    val scheduledEnd: Long? = null,
    val goalId: Long? = null,
    val seriesKey: String? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "subtasks",
    foreignKeys = [
        ForeignKey(
            entity = TaskEntity::class,
            parentColumns = ["id"],
            childColumns = ["taskId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("taskId")]
)
data class SubtaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val taskId: Long,
    val title: String,
    val done: Boolean = false,
    val sortOrder: Int = 0
)

@Entity(tableName = "events", indices = [Index("startAt"), Index(value = ["startAt", "recurrence"])])
data class EventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String = "",
    val category: String = "Personal",
    val location: String = "",
    val startAt: Long,
    val endAt: Long,
    val allDay: Boolean = false,
    val recurrence: RecurrenceType = RecurrenceType.NONE,
    val recurrenceUntil: Long? = null,
    val reminderMinutesBefore: Int? = null,
    val colorArgb: Int? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(
    tableName = "activities",
    indices = [Index("date"), Index(value = ["date", "sourceRoutineItemId"], unique = true), Index("sourceRoutineId")]
)
data class ActivityEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String = "",
    val date: Long,
    val startMinute: Int,
    val endMinute: Int,
    val category: String = "Personal",
    val linkedTaskId: Long? = null,
    val linkedHabitId: Long? = null,
    val reminderMinutesBefore: Int? = null,
    val sourceRoutineId: Long? = null,
    val sourceRoutineItemId: Long? = null,
    val completed: Boolean = false,
    val completedAt: Long? = null,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "routines")
data class RoutineEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val description: String = "",
    val colorArgb: Int = 0xFF2F5D50.toInt(),
    val daysMask: Int = 127,
    val archived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val sortOrder: Int = 0
)

@Entity(
    tableName = "routine_items",
    foreignKeys = [
        ForeignKey(
            entity = RoutineEntity::class,
            parentColumns = ["id"],
            childColumns = ["routineId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("routineId")]
)
data class RoutineItemEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val routineId: Long,
    val title: String,
    val startMinute: Int,
    val endMinute: Int,
    val category: String = "Personal",
    val linkedHabitId: Long? = null,
    val sortOrder: Int = 0
)

@Entity(tableName = "goals")
data class GoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String = "",
    val category: String = "Growth",
    val targetDate: Long? = null,
    val status: GoalStatus = GoalStatus.ACTIVE,
    val colorArgb: Int = 0xFF2F5D50.toInt(),
    val manualProgress: Int = 0,
    val reminderEnabled: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val completedAt: Long? = null,
    val archivedAt: Long? = null
)

@Entity(
    tableName = "milestones",
    foreignKeys = [
        ForeignKey(
            entity = GoalEntity::class,
            parentColumns = ["id"],
            childColumns = ["goalId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("goalId")]
)
data class MilestoneEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val goalId: Long,
    val title: String,
    val done: Boolean = false,
    val completedAt: Long? = null,
    val sortOrder: Int = 0
)

@Entity(
    tableName = "goal_updates",
    foreignKeys = [
        ForeignKey(
            entity = GoalEntity::class,
            parentColumns = ["id"],
            childColumns = ["goalId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("goalId")]
)
data class GoalUpdateEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val goalId: Long,
    val text: String,
    val progressAt: Int,
    val createdAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "trackers")
data class TrackerEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val unit: String = "",
    val targetValue: Double = 1.0,
    val frequency: TrackerFrequency = TrackerFrequency.WEEKLY,
    val colorArgb: Int = 0xFF3F6C8E.toInt(),
    val icon: String = "chart",
    val archived: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val sortOrder: Int = 0
)

@Entity(
    tableName = "tracker_entries",
    foreignKeys = [
        ForeignKey(
            entity = TrackerEntity::class,
            parentColumns = ["id"],
            childColumns = ["trackerId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("trackerId"), Index(value = ["trackerId", "date"], unique = true), Index("date")]
)
data class TrackerEntryEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val trackerId: Long,
    val date: Long,
    val value: Double,
    val note: String = "",
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "notes", indices = [Index("category"), Index(value = ["linkedType", "linkedId"])])
data class NoteEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val content: String,
    val category: String = "General",
    val pinned: Boolean = false,
    val linkedType: LinkType? = null,
    val linkedId: Long? = null,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

@Entity(tableName = "focus_sessions", indices = [Index("startedAt"), Index("taskId"), Index(value = ["mode", "startedAt"])])
data class FocusSessionEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val startedAt: Long,
    val endedAt: Long,
    val plannedSeconds: Int,
    val focusedSeconds: Int,
    val mode: FocusMode = FocusMode.FOCUS,
    val label: String = "Focus",
    val category: String = "Study",
    val taskId: Long? = null,
    val completed: Boolean = true
)
