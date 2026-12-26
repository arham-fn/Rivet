package com.future.life.domain

import com.future.life.data.db.TaskEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.ZoneId

class TaskMathTest {
    private val zone: ZoneId = ZoneId.of("UTC")
    private val today: LocalDate = LocalDate.of(2026, 7, 15)
    private val now: Long = today.atTime(12, 0).atZone(zone).toInstant().toEpochMilli()

    private fun millis(date: LocalDate, hour: Int = 9, minute: Int = 0): Long =
        date.atTime(hour, minute).atZone(zone).toInstant().toEpochMilli()

    @Test
    fun untimedTaskIsOverdueOnlyAfterItsDayEnds() {
        val yesterday = TaskEntity(id = 1, title = "Yesterday", dueAt = millis(today.minusDays(1), 0), dueHasTime = false)
        val todayTask = TaskEntity(id = 2, title = "Today", dueAt = millis(today, 0), dueHasTime = false)
        val tomorrow = TaskEntity(id = 3, title = "Tomorrow", dueAt = millis(today.plusDays(1), 0), dueHasTime = false)
        assertTrue(TaskMath.isOverdue(yesterday, now, zone))
        assertFalse(TaskMath.isOverdue(todayTask, now, zone))
        assertFalse(TaskMath.isOverdue(tomorrow, now, zone))
    }

    @Test
    fun timedTaskIsOverdueAfterItsMoment() {
        val past = TaskEntity(id = 1, title = "Past", dueAt = millis(today, 11, 0), dueHasTime = true)
        val future = TaskEntity(id = 2, title = "Future", dueAt = millis(today, 13, 0), dueHasTime = true)
        assertTrue(TaskMath.isOverdue(past, now, zone))
        assertFalse(TaskMath.isOverdue(future, now, zone))
    }

    @Test
    fun completedOrArchivedTasksAreNeverOverdue() {
        val base = TaskEntity(id = 1, title = "Done", dueAt = millis(today.minusDays(3)), dueHasTime = true)
        assertFalse(TaskMath.isOverdue(base.copy(completed = true), now, zone))
        assertFalse(TaskMath.isOverdue(base.copy(archived = true), now, zone))
    }

    @Test
    fun viewsPartitionTasksReasonably() {
        val inbox = TaskEntity(id = 1, title = "Inbox")
        val todayTask = TaskEntity(id = 2, title = "Today", dueAt = millis(today, 18, 0), dueHasTime = true)
        val scheduledToday = TaskEntity(id = 3, title = "Block", scheduledStart = millis(today, 14, 0), scheduledEnd = millis(today, 15, 0))
        val upcoming = TaskEntity(id = 4, title = "Soon", dueAt = millis(today.plusDays(2)))
        val overdue = TaskEntity(id = 5, title = "Late", dueAt = millis(today.minusDays(1)))
        val completedToday = TaskEntity(id = 6, title = "Done", completed = true, completedAt = millis(today, 10, 0))
        val archived = TaskEntity(id = 7, title = "Old", archived = true)

        assertTrue(TaskMath.matchesView(inbox, TaskView.INBOX, today, now, zone))
        assertTrue(TaskMath.matchesView(todayTask, TaskView.TODAY, today, now, zone))
        assertTrue(TaskMath.matchesView(scheduledToday, TaskView.TODAY, today, now, zone))
        assertTrue(TaskMath.matchesView(completedToday, TaskView.TODAY, today, now, zone))
        assertTrue(TaskMath.matchesView(upcoming, TaskView.UPCOMING, today, now, zone))
        assertTrue(TaskMath.matchesView(overdue, TaskView.OVERDUE, today, now, zone))
        assertTrue(TaskMath.matchesView(archived, TaskView.ARCHIVED, today, now, zone))
        assertFalse(TaskMath.matchesView(archived, TaskView.ALL, today, now, zone))
        assertFalse(TaskMath.matchesView(completedToday, TaskView.INBOX, today, now, zone))
    }

    @Test
    fun homeRelevantIncludesTodayAndOverdueOnly() {
        val todayTask = TaskEntity(id = 1, title = "Today", dueAt = millis(today, 18, 0), dueHasTime = true)
        val overdue = TaskEntity(id = 2, title = "Late", dueAt = millis(today.minusDays(1)))
        val future = TaskEntity(id = 3, title = "Later", dueAt = millis(today.plusDays(3)))
        val inbox = TaskEntity(id = 4, title = "Inbox")
        assertTrue(TaskMath.homeRelevant(todayTask, today, now, zone))
        assertTrue(TaskMath.homeRelevant(overdue, today, now, zone))
        assertFalse(TaskMath.homeRelevant(future, today, now, zone))
        assertFalse(TaskMath.homeRelevant(inbox, today, now, zone))
    }

    @Test
    fun tagParsingNormalizesAndDeduplicates() {
        val parsed = TaskMath.parseTags("#home, errands; deep work #home  ")
        assertEquals(listOf("home", "errands", "deep", "work"), parsed)
        assertEquals("home, errands", TaskMath.tagString(listOf("#home", " home ", "errands")))
    }

    @Test
    fun sortByPriorityPlacesCompletedLast() {
        val low = TaskEntity(id = 1, title = "Low", priority = Priority.LOW)
        val urgent = TaskEntity(id = 2, title = "Urgent", priority = Priority.URGENT)
        val done = TaskEntity(id = 3, title = "Done", priority = Priority.URGENT, completed = true)
        val sorted = TaskMath.sort(listOf(low, urgent, done), TaskSort.PRIORITY)
        assertEquals(listOf(2L, 1L, 3L), sorted.map { it.id })
    }

    @Test
    fun searchMatchesTitleDescriptionCategoryTags() {
        val task = TaskEntity(id = 1, title = "Write report", description = "Annual summary", category = "Work", tags = "deep")
        assertTrue(TaskMath.matchesQuery(task, "report"))
        assertTrue(TaskMath.matchesQuery(task, "annual"))
        assertTrue(TaskMath.matchesQuery(task, "WORK"))
        assertTrue(TaskMath.matchesQuery(task, "deep"))
        assertFalse(TaskMath.matchesQuery(task, "garden"))
        assertTrue(TaskMath.matchesQuery(task, "  "))
    }

    @Test
    fun overdueQueryIgnoresBlankSearch() {
        assertTrue(TaskMath.matchesQuery(TaskEntity(title = "x"), ""))
    }
}
