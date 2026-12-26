package com.future.life.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.LocalTime
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class ParsedQuickTask(
    val title: String,
    val dueAt: Long?,
    val dueHasTime: Boolean,
    val recurrence: RecurrenceType,
    val previewLabel: String?
)

object QuickTaskParser {
    private val timeRegex = Regex("""\b(\d{1,2})(?::(\d{2}))?\s*(am|pm)\b|\b([01]?\d|2[0-3]):([0-5]\d)\b""", RegexOption.IGNORE_CASE)
    private val everyDayRegex = Regex("""\b(every\s+day|daily)\b""", RegexOption.IGNORE_CASE)
    private val everyWeekRegex = Regex("""\b(every\s+week|weekly)\b""", RegexOption.IGNORE_CASE)
    private val everyMonthOrdinalRegex = Regex("""\bevery\s+(\d{1,2})(?:st|nd|rd|th)?\b""", RegexOption.IGNORE_CASE)
    private val everyMonthRegex = Regex("""\b(every\s+month|monthly)\b""", RegexOption.IGNORE_CASE)
    private val everyYearRegex = Regex("""\b(every\s+year|yearly|annually)\b""", RegexOption.IGNORE_CASE)
    private val nextWeekRegex = Regex("""\bnext\s+week\b""", RegexOption.IGNORE_CASE)
    private val todayRegex = Regex("""\b(today|tod)\b""", RegexOption.IGNORE_CASE)
    private val tomorrowRegex = Regex("""\b(tomorrow|tmrw|tmr)\b""", RegexOption.IGNORE_CASE)
    private val weekdayRegex = Regex(
        """\b(mon|monday|tue|tues|tuesday|wed|wednesday|thu|thur|thurs|thursday|fri|friday|sat|saturday|sun|sunday)\b""",
        RegexOption.IGNORE_CASE
    )

    private val timeFormatter = DateTimeFormatter.ofPattern("h:mm a", Locale.US)

    fun parse(
        rawInput: String,
        today: LocalDate = LocalDate.now(),
        zone: ZoneId = ZoneId.systemDefault()
    ): ParsedQuickTask {
        var working = rawInput.trim()
        if (working.isEmpty()) {
            return ParsedQuickTask("", null, false, RecurrenceType.NONE, null)
        }

        var date: LocalDate? = null
        var time: LocalTime? = null
        var recurrence = RecurrenceType.NONE

        // 1. Recurrence
        everyMonthOrdinalRegex.find(working)?.let { match ->
            val day = match.groupValues[1].toIntOrNull()?.coerceIn(1, 28)
            if (day != null) {
                recurrence = RecurrenceType.MONTHLY
                val candidate = today.withDayOfMonth(day)
                date = if (!candidate.isBefore(today)) candidate else candidate.plusMonths(1)
                working = working.removeRange(match.range)
            }
        }
        if (recurrence == RecurrenceType.NONE) {
            when {
                everyDayRegex.containsMatchIn(working) -> {
                    recurrence = RecurrenceType.DAILY
                    date = today
                    working = everyDayRegex.replace(working, "")
                }
                everyWeekRegex.containsMatchIn(working) -> {
                    recurrence = RecurrenceType.WEEKLY
                    date = today
                    working = everyWeekRegex.replace(working, "")
                }
                everyMonthRegex.containsMatchIn(working) -> {
                    recurrence = RecurrenceType.MONTHLY
                    date = today
                    working = everyMonthRegex.replace(working, "")
                }
                everyYearRegex.containsMatchIn(working) -> {
                    recurrence = RecurrenceType.YEARLY
                    date = today
                    working = everyYearRegex.replace(working, "")
                }
            }
        }

        // 2. Date
        when {
            tomorrowRegex.containsMatchIn(working) -> {
                date = today.plusDays(1)
                working = tomorrowRegex.replace(working, "")
            }
            todayRegex.containsMatchIn(working) -> {
                date = today
                working = todayRegex.replace(working, "")
            }
            nextWeekRegex.containsMatchIn(working) -> {
                date = today.plusWeeks(1)
                working = nextWeekRegex.replace(working, "")
            }
            else -> {
                weekdayRegex.find(working)?.let { match ->
                    val targetDow = parseDayOfWeek(match.value)
                    if (targetDow != null) {
                        var delta = (targetDow.value - today.dayOfWeek.value + 7) % 7
                        if (delta == 0) delta = 7
                        date = today.plusDays(delta.toLong())
                        working = working.removeRange(match.range)
                    }
                }
            }
        }

        // 3. Time
        timeRegex.find(working)?.let { match ->
            val parsed = parseTime(match)
            if (parsed != null) {
                time = parsed
                if (date == null) date = today
                working = working.removeRange(match.range)
            }
        }

        val cleanTitle = working.replace(Regex("""\s{2,}"""), " ").trim()
        val finalTitle = cleanTitle.ifEmpty { rawInput.trim() }

        val dueHasTime = time != null
        val dueAt = date?.let { d ->
            val t = time ?: LocalTime.of(9, 0)
            LocalDateTime.of(d, t).atZone(zone).toInstant().toEpochMilli()
        }

        val preview = buildPreview(date, time, recurrence, today)
        return ParsedQuickTask(
            title = finalTitle,
            dueAt = dueAt,
            dueHasTime = dueHasTime,
            recurrence = recurrence,
            previewLabel = preview
        )
    }

    private fun parseDayOfWeek(token: String): DayOfWeek? = when (token.lowercase(Locale.US)) {
        "mon", "monday" -> DayOfWeek.MONDAY
        "tue", "tues", "tuesday" -> DayOfWeek.TUESDAY
        "wed", "wednesday" -> DayOfWeek.WEDNESDAY
        "thu", "thur", "thurs", "thursday" -> DayOfWeek.THURSDAY
        "fri", "friday" -> DayOfWeek.FRIDAY
        "sat", "saturday" -> DayOfWeek.SATURDAY
        "sun", "sunday" -> DayOfWeek.SUNDAY
        else -> null
    }

    private fun parseTime(match: MatchResult): LocalTime? {
        val amPm = match.groupValues[3].lowercase(Locale.US)
        return if (amPm.isNotEmpty()) {
            var hour = match.groupValues[1].toIntOrNull() ?: return null
            val minute = match.groupValues[2].toIntOrNull() ?: 0
            if (hour !in 1..12 || minute !in 0..59) return null
            if (amPm == "pm" && hour < 12) hour += 12
            if (amPm == "am" && hour == 12) hour = 0
            LocalTime.of(hour, minute)
        } else {
            val hour = match.groupValues[4].toIntOrNull() ?: return null
            val minute = match.groupValues[5].toIntOrNull() ?: return null
            if (hour !in 0..23 || minute !in 0..59) return null
            LocalTime.of(hour, minute)
        }
    }

    private fun buildPreview(
        date: LocalDate?,
        time: LocalTime?,
        recurrence: RecurrenceType,
        today: LocalDate
    ): String? {
        val parts = mutableListOf<String>()
        if (date != null) {
            parts += DateUtils.relativeDayLabel(date, today)
        }
        if (time != null) {
            parts += time.format(timeFormatter)
        }
        if (recurrence != RecurrenceType.NONE) {
            parts += recurrence.label
        }
        return if (parts.isEmpty()) null else parts.joinToString(" · ")
    }
}
