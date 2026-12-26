package com.future.life.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId

class QuickTaskParserTest {
    private val today = LocalDate.of(2026, 12, 24) // Thursday
    private val zone = ZoneId.of("UTC")

    @Test
    fun parsesTomorrowAndTime() {
        val parsed = QuickTaskParser.parse("gym tomorrow 6pm", today, zone)
        assertEquals("gym", parsed.title)
        assertTrue(parsed.dueHasTime)
        assertEquals(RecurrenceType.NONE, parsed.recurrence)
        val expected = LocalDateTime.of(LocalDate.of(2026, 12, 25), LocalTime.of(18, 0))
            .atZone(zone).toInstant().toEpochMilli()
        assertEquals(expected, parsed.dueAt)
        assertNotNull(parsed.previewLabel)
    }

    @Test
    fun parsesWeekdayWithoutTime() {
        val parsed = QuickTaskParser.parse("call mom fri", today, zone)
        assertEquals("call mom", parsed.title)
        assertFalse(parsed.dueHasTime)
        val expectedDate = LocalDate.of(2026, 12, 25)
        val actualDate = java.time.Instant.ofEpochMilli(parsed.dueAt!!).atZone(zone).toLocalDate()
        assertEquals(expectedDate, actualDate)
    }

    @Test
    fun parsesMonthlyOrdinal() {
        val parsed = QuickTaskParser.parse("pay rent every 1st", today, zone)
        assertEquals("pay rent", parsed.title)
        assertEquals(RecurrenceType.MONTHLY, parsed.recurrence)
        val actualDate = java.time.Instant.ofEpochMilli(parsed.dueAt!!).atZone(zone).toLocalDate()
        assertEquals(LocalDate.of(2027, 1, 1), actualDate)
    }

    @Test
    fun plainTitleLeavesDueNull() {
        val parsed = QuickTaskParser.parse("read chapter 4", today, zone)
        assertEquals("read chapter 4", parsed.title)
        assertNull(parsed.dueAt)
        assertNull(parsed.previewLabel)
    }
}
