package com.future.life.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId

class RecurrenceEngineTest {
    private val utc: ZoneId = ZoneId.of("UTC")
    private val berlin: ZoneId = ZoneId.of("Europe/Berlin")

    private fun millis(date: LocalDate, hour: Int, minute: Int, zone: ZoneId): Long =
        date.atTime(LocalTime.of(hour, minute)).atZone(zone).toInstant().toEpochMilli()

    @Test
    fun dailyEventExpandsWithinRange() {
        val start = LocalDate.of(2026, 3, 1)
        val startAt = millis(start, 9, 0, utc)
        val endAt = startAt + 60 * 60 * 1000L
        val result = RecurrenceEngine.expand(
            startAt = startAt,
            endAt = endAt,
            recurrence = RecurrenceType.DAILY,
            recurrenceUntil = null,
            allDay = false,
            rangeStart = start.atStartOfDay(utc).toInstant().toEpochMilli(),
            rangeEnd = start.plusDays(5).atStartOfDay(utc).toInstant().toEpochMilli(),
            zone = utc
        )
        assertEquals(5, result.size)
        assertEquals(60 * 60 * 1000L, result.first().endAt - result.first().startAt)
        assertTrue(result.all { it.startAt % (24 * 60 * 60 * 1000L) == startAt % (24 * 60 * 60 * 1000L) })
    }

    @Test
    fun dailyRecurrenceKeepsWallClockTimeAcrossDst() {
        val start = LocalDate.of(2026, 3, 28)
        val startAt = millis(start, 9, 0, berlin)
        val result = RecurrenceEngine.expand(
            startAt = startAt,
            endAt = startAt + 30 * 60 * 1000L,
            recurrence = RecurrenceType.DAILY,
            recurrenceUntil = null,
            allDay = false,
            rangeStart = start.atStartOfDay(berlin).toInstant().toEpochMilli(),
            rangeEnd = start.plusDays(5).atStartOfDay(berlin).toInstant().toEpochMilli(),
            zone = berlin
        )
        assertEquals(5, result.size) // Mar 28, 29, 30, 31 and Apr 1
        result.forEach { occ ->
            val local = Instant.ofEpochMilli(occ.startAt).atZone(berlin)
            assertEquals(9, local.hour)
            assertEquals(0, local.minute)
        }
        // The DST transition means the gap between occurrences is not always 24h.
        val gaps = result.zipWithNext { a, b -> b.startAt - a.startAt }.distinct()
        assertTrue(gaps.any { it != 24 * 60 * 60 * 1000L })
    }

    @Test
    fun weeklyRecurrenceAndUntilCutoff() {
        val start = LocalDate.of(2026, 1, 5)
        val startAt = millis(start, 18, 30, utc)
        val firstTwoWeeksEnd = start.plusDays(14).atStartOfDay(utc).toInstant().toEpochMilli()
        val until = startAt + 7L * 24 * 60 * 60 * 1000
        val result = RecurrenceEngine.expand(
            startAt = startAt,
            endAt = startAt + 60 * 60 * 1000L,
            recurrence = RecurrenceType.WEEKLY,
            recurrenceUntil = until,
            allDay = false,
            rangeStart = start.atStartOfDay(utc).toInstant().toEpochMilli(),
            rangeEnd = firstTwoWeeksEnd,
            zone = utc
        )
        assertEquals(2, result.size)
        assertEquals(startAt, result[0].startAt)
        assertEquals(startAt + 7L * 24 * 60 * 60 * 1000, result[1].startAt)
    }

    @Test
    fun allDayMultiDayEventAppearsOnEverySpannedDay() {
        val start = LocalDate.of(2026, 6, 10)
        val startAt = start.atStartOfDay(utc).toInstant().toEpochMilli()
        val endAt = start.plusDays(3).atStartOfDay(utc).toInstant().toEpochMilli()
        for (offset in 0L..2L) {
            val day = start.plusDays(offset)
            val occ = RecurrenceEngine.occurrencesForDate(
                startAt = startAt,
                endAt = endAt,
                recurrence = RecurrenceType.NONE,
                recurrenceUntil = null,
                allDay = true,
                date = day,
                zone = utc
            )
            assertEquals(1, occ.size)
            assertEquals(startAt, occ.first().startAt)
            assertEquals(endAt, occ.first().endAt)
        }
        val outside = RecurrenceEngine.occurrencesForDate(
            startAt = startAt,
            endAt = endAt,
            recurrence = RecurrenceType.NONE,
            recurrenceUntil = null,
            allDay = true,
            date = start.plusDays(3),
            zone = utc
        )
        assertTrue(outside.isEmpty())
    }

    @Test
    fun nonRecurringEventOnlyInRange() {
        val start = LocalDate.of(2026, 2, 1)
        val startAt = millis(start, 10, 0, utc)
        val before = RecurrenceEngine.occurrencesForDate(
            startAt, startAt + 60_000L, RecurrenceType.NONE, null, false, start.minusDays(1), utc
        )
        val same = RecurrenceEngine.occurrencesForDate(
            startAt, startAt + 60_000L, RecurrenceType.NONE, null, false, start, utc
        )
        assertTrue(before.isEmpty())
        assertEquals(1, same.size)
    }

    @Test
    fun nextAfterHandlesNoneAndMonthClamping() {
        assertNull(RecurrenceEngine.nextAfter(1000L, RecurrenceType.NONE, utc))
        val jan31 = millis(LocalDate.of(2026, 1, 31), 8, 0, utc)
        val next = RecurrenceEngine.nextAfter(jan31, RecurrenceType.MONTHLY, utc)!!
        val local = Instant.ofEpochMilli(next).atZone(utc)
        assertEquals(2, local.monthValue)
        assertEquals(28, local.dayOfMonth)
        assertEquals(8, local.hour)
    }
}
