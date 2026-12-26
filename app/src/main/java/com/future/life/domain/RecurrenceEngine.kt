package com.future.life.domain

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.temporal.ChronoUnit

data class Occurrence(
    val startAt: Long,
    val endAt: Long
)

object RecurrenceEngine {
    private const val MAX_OCCURRENCES = 5000

    fun nextAfter(baseMillis: Long, recurrence: RecurrenceType, zone: ZoneId = ZoneId.systemDefault()): Long? {
        if (recurrence == RecurrenceType.NONE) return null
        val base = Instant.ofEpochMilli(baseMillis).atZone(zone)
        val next = when (recurrence) {
            RecurrenceType.DAILY -> base.plusDays(1)
            RecurrenceType.WEEKLY -> base.plusWeeks(1)
            RecurrenceType.MONTHLY -> base.plusMonths(1)
            RecurrenceType.YEARLY -> base.plusYears(1)
            RecurrenceType.NONE -> return null
        }
        return next.toInstant().toEpochMilli()
    }

    /**
     * Expands an event (possibly recurring) into occurrences that intersect [rangeStart, rangeEnd).
     * Recurrence is calculated in local wall-clock time, so a 9:00 meeting stays at 9:00 across DST changes.
     */
    fun expand(
        startAt: Long,
        endAt: Long,
        recurrence: RecurrenceType,
        recurrenceUntil: Long?,
        allDay: Boolean,
        rangeStart: Long,
        rangeEnd: Long,
        zone: ZoneId = ZoneId.systemDefault()
    ): List<Occurrence> {
        val safeEnd = if (endAt > startAt) endAt else startAt + 1
        if (recurrence == RecurrenceType.NONE) {
            return if (startAt < rangeEnd && safeEnd > rangeStart) listOf(Occurrence(startAt, safeEnd)) else emptyList()
        }
        if (startAt >= rangeEnd) return emptyList()

        val base = Instant.ofEpochMilli(startAt).atZone(zone)
        val baseDate = base.toLocalDate()
        val baseEnd = Instant.ofEpochMilli(endAt).atZone(zone)
        val durationMillis = (safeEnd - startAt).coerceAtLeast(1L)
        val dayCount = if (allDay) {
            ChronoUnit.DAYS.between(baseDate, baseEnd.toLocalDate()).coerceAtLeast(1L)
        } else 0L

        val rangeStartLocal = Instant.ofEpochMilli(rangeStart).atZone(zone)
        val result = ArrayList<Occurrence>()

        var k = 0L
        when (recurrence) {
            RecurrenceType.DAILY -> {
                val diff = ChronoUnit.DAYS.between(baseDate, rangeStartLocal.toLocalDate()) - 1
                k = diff.coerceAtLeast(0)
            }
            RecurrenceType.WEEKLY -> {
                val days = ChronoUnit.DAYS.between(baseDate, rangeStartLocal.toLocalDate())
                k = ((days / 7) - 1).coerceAtLeast(0)
            }
            RecurrenceType.MONTHLY -> {
                val months = ChronoUnit.MONTHS.between(
                    baseDate.withDayOfMonth(1),
                    rangeStartLocal.toLocalDate().withDayOfMonth(1)
                )
                k = (months - 1).coerceAtLeast(0)
            }
            RecurrenceType.YEARLY -> {
                k = (rangeStartLocal.year - base.year - 1L).coerceAtLeast(0)
            }
            RecurrenceType.NONE -> return emptyList()
        }

        var produced = 0
        while (produced < MAX_OCCURRENCES) {
            val occStartZdt: ZonedDateTime = when (recurrence) {
                RecurrenceType.DAILY -> base.plusDays(k)
                RecurrenceType.WEEKLY -> base.plusWeeks(k)
                RecurrenceType.MONTHLY -> base.plusMonths(k)
                RecurrenceType.YEARLY -> base.plusYears(k)
                RecurrenceType.NONE -> break
            }
            val occStart = occStartZdt.toInstant().toEpochMilli()
            if (occStart >= rangeEnd) break
            if (recurrenceUntil != null && occStart > recurrenceUntil) break
            val occEnd = if (allDay) {
                occStartZdt.toLocalDate().plusDays(dayCount).atStartOfDay(zone).toInstant().toEpochMilli()
            } else {
                occStart + durationMillis
            }
            if (occStart < rangeEnd && occEnd > rangeStart) {
                result.add(Occurrence(occStart, occEnd))
                produced++
            }
            k++
            if (k > 200_000L) break
        }
        return result
    }

    fun occurrencesForDate(
        startAt: Long,
        endAt: Long,
        recurrence: RecurrenceType,
        recurrenceUntil: Long?,
        allDay: Boolean,
        date: LocalDate,
        zone: ZoneId = ZoneId.systemDefault()
    ): List<Occurrence> = expand(
        startAt = startAt,
        endAt = endAt,
        recurrence = recurrence,
        recurrenceUntil = recurrenceUntil,
        allDay = allDay,
        rangeStart = date.startMillis(zone),
        rangeEnd = date.endMillisExclusive(zone),
        zone = zone
    )

    fun nextOccurrenceAfter(
        startAt: Long,
        endAt: Long,
        recurrence: RecurrenceType,
        recurrenceUntil: Long?,
        allDay: Boolean,
        afterMillis: Long,
        zone: ZoneId = ZoneId.systemDefault()
    ): Occurrence? {
        if (startAt > afterMillis) {
            if (recurrenceUntil == null || startAt <= recurrenceUntil) return Occurrence(startAt, endAt.coerceAtLeast(startAt + 1))
            return null
        }
        val tenYears = 10L * 366L * 24L * 60L * 60L * 1000L
        val list = expand(
            startAt = startAt,
            endAt = endAt,
            recurrence = recurrence,
            recurrenceUntil = recurrenceUntil,
            allDay = allDay,
            rangeStart = afterMillis + 1,
            rangeEnd = maxOf(afterMillis + tenYears, startAt + tenYears),
            zone = zone
        )
        return list.firstOrNull()
    }
}
