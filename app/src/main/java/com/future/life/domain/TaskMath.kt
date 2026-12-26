package com.future.life.domain

import com.future.life.data.db.TaskEntity
import java.time.LocalDate
import java.time.ZoneId

enum class TaskView(val label: String) {
    INBOX("Inbox"),
    TODAY("Today"),
    UPCOMING("Upcoming"),
    OVERDUE("Overdue"),
    COMPLETED("Completed"),
    ALL("All"),
    ARCHIVED("Archived")
}

enum class TaskSort(val label: String) {
    DUE_DATE("Due date"),
    PRIORITY("Priority"),
    CREATED("Newest"),
    TITLE("Title")
}

object TaskMath {
    fun priorityWeight(priority: Priority): Int = when (priority) {
        Priority.URGENT -> 4
        Priority.HIGH -> 3
        Priority.MEDIUM -> 2
        Priority.LOW -> 1
        Priority.NONE -> 0
    }

    fun isOverdue(task: TaskEntity, now: Long = DateUtils.nowMillis(), zone: ZoneId = DateUtils.zone()): Boolean {
        if (task.completed || task.archived || task.dueAt == null) return false
        return if (task.dueHasTime) {
            task.dueAt < now
        } else {
            task.dueAt.toLocalDate(zone).isBefore(now.toLocalDate(zone))
        }
    }

    fun isDueOn(task: TaskEntity, date: LocalDate, zone: ZoneId = DateUtils.zone()): Boolean =
        task.dueAt != null && task.dueAt.toLocalDate(zone) == date

    fun isScheduledOn(task: TaskEntity, date: LocalDate, zone: ZoneId = DateUtils.zone()): Boolean =
        task.scheduledStart != null && task.scheduledStart.toLocalDate(zone) == date

    fun isScheduledSpanning(task: TaskEntity, date: LocalDate, zone: ZoneId = DateUtils.zone()): Boolean {
        val start = task.scheduledStart ?: return false
        val end = task.scheduledEnd ?: (start + 60 * 60 * 1000L)
        return start < date.endMillisExclusive(zone) && end > date.startMillis(zone)
    }

    fun completedOn(task: TaskEntity, date: LocalDate, zone: ZoneId = DateUtils.zone()): Boolean =
        task.completedAt != null && task.completedAt.toLocalDate(zone) == date

    fun matchesView(task: TaskEntity, view: TaskView, today: LocalDate = DateUtils.today(), now: Long = DateUtils.nowMillis(), zone: ZoneId = DateUtils.zone()): Boolean {
        val active = !task.completed && !task.archived
        return when (view) {
            TaskView.INBOX -> active && task.dueAt == null && task.scheduledStart == null
            TaskView.TODAY -> !task.archived && (
                ((task.dueAt != null && isDueOn(task, today, zone)) ||
                    isScheduledOn(task, today, zone) ||
                    (task.completed && completedOn(task, today, zone)))
                )
            TaskView.UPCOMING -> active && task.dueAt != null && task.dueAt.toLocalDate(zone).isAfter(today)
            TaskView.OVERDUE -> isOverdue(task, now, zone)
            TaskView.COMPLETED -> task.completed && !task.archived
            TaskView.ALL -> !task.archived
            TaskView.ARCHIVED -> task.archived
        }
    }

    fun homeRelevant(task: TaskEntity, today: LocalDate = DateUtils.today(), now: Long = DateUtils.nowMillis(), zone: ZoneId = DateUtils.zone()): Boolean {
        if (task.archived) return false
        return isOverdue(task, now, zone) ||
            isDueOn(task, today, zone) ||
            isScheduledOn(task, today, zone) ||
            (task.completed && completedOn(task, today, zone))
    }

    fun sort(tasks: List<TaskEntity>, sort: TaskSort): List<TaskEntity> = when (sort) {
        TaskSort.DUE_DATE -> tasks.sortedWith(
            compareBy<TaskEntity> { it.completed }
                .thenBy { it.dueAt ?: Long.MAX_VALUE }
                .thenByDescending { priorityWeight(it.priority) }
        )
        TaskSort.PRIORITY -> tasks.sortedWith(
            compareBy<TaskEntity> { it.completed }
                .thenByDescending { priorityWeight(it.priority) }
                .thenBy { it.dueAt ?: Long.MAX_VALUE }
        )
        TaskSort.CREATED -> tasks.sortedWith(compareBy<TaskEntity> { it.completed }.thenByDescending { it.createdAt })
        TaskSort.TITLE -> tasks.sortedWith(compareBy<TaskEntity> { it.completed }.thenBy { it.title.lowercase() })
    }

    fun homeOrder(tasks: List<TaskEntity>, now: Long = DateUtils.nowMillis(), zone: ZoneId = DateUtils.zone()): List<TaskEntity> =
        tasks.sortedWith(
            compareBy<TaskEntity> { if (it.completed) 2 else if (isOverdue(it, now, zone)) 0 else 1 }
                .thenBy { it.dueAt ?: if (it.scheduledStart != null) it.scheduledStart else Long.MAX_VALUE }
                .thenByDescending { priorityWeight(it.priority) }
        )

    fun parseTags(raw: String): List<String> =
        raw.split(",", ";", " ").map { it.trim().removePrefix("#") }.filter { it.isNotBlank() }.distinct()

    fun tagString(tags: List<String>): String =
        tags.map { it.trim().removePrefix("#") }.filter { it.isNotBlank() }.distinct().joinToString(", ")

    fun matchesQuery(task: TaskEntity, query: String): Boolean {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return true
        return task.title.lowercase().contains(q) ||
            task.description.lowercase().contains(q) ||
            task.category.lowercase().contains(q) ||
            task.tags.lowercase().contains(q)
    }
}
