package com.future.life.domain

import java.time.DayOfWeek
import java.time.Instant
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.temporal.ChronoUnit
import java.util.Locale

object DateUtils {
    fun zone(): ZoneId = ZoneId.systemDefault()

    fun today(): LocalDate = LocalDate.now(zone())

    fun nowMillis(): Long = System.currentTimeMillis()

    fun epochDayToDate(epochDay: Long): LocalDate = LocalDate.ofEpochDay(epochDay)

    fun startOfWeek(date: LocalDate): LocalDate =
        date.minusDays((date.dayOfWeek.value - 1).toLong())

    fun startOfMonth(date: LocalDate): LocalDate = date.withDayOfMonth(1)

    fun endOfMonth(date: LocalDate): LocalDate = date.withDayOfMonth(date.lengthOfMonth())

    fun startOfDayMillis(date: LocalDate): Long = date.startMillis()

    fun formatFullDate(date: LocalDate, locale: Locale = Locale.getDefault()): String =
        date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.FULL).withLocale(locale))

    fun formatLongDate(date: LocalDate, locale: Locale = Locale.getDefault()): String =
        date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.LONG).withLocale(locale))

    fun formatMediumDate(date: LocalDate, locale: Locale = Locale.getDefault()): String =
        date.format(DateTimeFormatter.ofLocalizedDate(FormatStyle.MEDIUM).withLocale(locale))

    fun formatMonthYear(date: LocalDate, locale: Locale = Locale.getDefault()): String =
        date.format(DateTimeFormatter.ofPattern("MMMM yyyy", locale))

    fun formatMonthDay(date: LocalDate, locale: Locale = Locale.getDefault()): String =
        date.format(DateTimeFormatter.ofPattern("MMM d", locale))

    fun formatWeekdayShort(date: LocalDate, locale: Locale = Locale.getDefault()): String =
        date.format(DateTimeFormatter.ofPattern("EEE", locale))

    fun formatWeekdayNarrow(date: LocalDate, locale: Locale = Locale.getDefault()): String =
        date.dayOfWeek.getDisplayName(java.time.format.TextStyle.NARROW, locale)

    fun formatDayNumber(date: LocalDate): String = date.dayOfMonth.toString()

    fun formatTime(millis: Long, zone: ZoneId = zone(), locale: Locale = Locale.getDefault()): String =
        millis.toLocalTime(zone).format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale))

    fun formatDateTime(millis: Long, zone: ZoneId = zone(), locale: Locale = Locale.getDefault()): String {
        val dateTime = millis.toLocalDateTime(zone)
        return dateTime.format(DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM, FormatStyle.SHORT).withLocale(locale))
    }

    fun formatMinuteOfDay(minuteOfDay: Int, locale: Locale = Locale.getDefault()): String {
        if (minuteOfDay >= 1440) return "24:00"
        val normalized = ((minuteOfDay % 1440) + 1440) % 1440
        val time = LocalTime.of(normalized / 60, normalized % 60)
        return time.format(DateTimeFormatter.ofLocalizedTime(FormatStyle.SHORT).withLocale(locale))
    }

    fun formatMinuteRange(startMinute: Int, endMinute: Int, locale: Locale = Locale.getDefault()): String =
        "${formatMinuteOfDay(startMinute, locale)} – ${formatMinuteOfDay(endMinute, locale)}"

    fun humanDuration(totalMinutes: Int): String {
        val m = totalMinutes.coerceAtLeast(0)
        val h = m / 60
        val min = m % 60
        return when {
            h == 0 -> "${min}m"
            min == 0 -> "${h}h"
            else -> "${h}h ${min}m"
        }
    }

    fun humanDurationFromSeconds(seconds: Long): String {
        val mins = (seconds / 60).toInt()
        return humanDuration(mins)
    }

    fun formatTimer(seconds: Long): String {
        val s = seconds.coerceAtLeast(0)
        val h = s / 3600
        val m = (s % 3600) / 60
        val sec = s % 60
        return if (h > 0) "%d:%02d:%02d".format(h, m, sec) else "%02d:%02d".format(m, sec)
    }

    fun relativeDayLabel(date: LocalDate, today: LocalDate = today()): String = when (date) {
        today -> "Today"
        today.plusDays(1) -> "Tomorrow"
        today.minusDays(1) -> "Yesterday"
        else -> formatMediumDate(date)
    }

    fun dueLabel(dueAt: Long, hasTime: Boolean, today: LocalDate = today(), zone: ZoneId = zone()): String {
        val date = dueAt.toLocalDate(zone)
        val day = relativeDayLabel(date, today)
        return if (hasTime) "$day · ${formatTime(dueAt, zone)}" else day
    }

    fun isSameDay(a: Long, b: Long, zone: ZoneId = zone()): Boolean =
        a.toLocalDate(zone) == b.toLocalDate(zone)

    fun daysUntil(date: LocalDate, from: LocalDate = today()): Long = ChronoUnit.DAYS.between(from, date)

    fun monthGridDates(month: LocalDate): List<LocalDate> {
        val first = startOfMonth(month)
        val gridStart = startOfWeek(first)
        return (0L until 42L).map { gridStart.plusDays(it) }
    }

    fun minuteOfDay(millis: Long, zone: ZoneId = zone()): Int {
        val time = millis.toLocalTime(zone)
        return time.hour * 60 + time.minute
    }
}

fun Long.toLocalDate(zone: ZoneId = DateUtils.zone()): LocalDate =
    Instant.ofEpochMilli(this).atZone(zone).toLocalDate()

fun Long.toLocalDateTime(zone: ZoneId = DateUtils.zone()): LocalDateTime =
    Instant.ofEpochMilli(this).atZone(zone).toLocalDateTime()

fun Long.toLocalTime(zone: ZoneId = DateUtils.zone()): LocalTime =
    Instant.ofEpochMilli(this).atZone(zone).toLocalTime()

fun LocalDate.startMillis(zone: ZoneId = DateUtils.zone()): Long =
    atStartOfDay(zone).toInstant().toEpochMilli()

fun LocalDate.endMillisExclusive(zone: ZoneId = DateUtils.zone()): Long =
    plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()

fun LocalDate.atMinute(minuteOfDay: Int, zone: ZoneId = DateUtils.zone()): Long {
    val clamped = minuteOfDay.coerceIn(0, 1439)
    return atStartOfDay(zone).plusMinutes(clamped.toLong()).toInstant().toEpochMilli()
}

fun LocalDate.atMinuteOrNextDay(minuteOfDay: Int, zone: ZoneId = DateUtils.zone()): Long {
    return if (minuteOfDay >= 1440) plusDays(1).atStartOfDay(zone).toInstant().toEpochMilli()
    else atMinute(minuteOfDay, zone)
}

fun LocalDate.toEpochDayLong(): Long = toEpochDay()

fun LocalDateTime.toMillis(zone: ZoneId = DateUtils.zone()): Long =
    atZone(zone).toInstant().toEpochMilli()

fun dayOfWeekBit(dayOfWeek: DayOfWeek): Int = 1 shl (dayOfWeek.value - 1)
