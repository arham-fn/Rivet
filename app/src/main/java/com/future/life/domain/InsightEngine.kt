package com.future.life.domain

import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale
import kotlin.math.roundToInt

object InsightEngine {

    data class Facts(
        val daily: List<DailyMetric>,
        val planned30: Int,
        val completed30: Int,
        val focusByHour: List<FocusHourMetric>
    ) {
        val observedDays: Int
            get() = daily.count {
                it.habitsCompleted > 0 || it.habitsMissed > 0 || it.tasksCompleted > 0 || it.focusSeconds > 0
            }
    }

    data class Rule(
        val id: String,
        val minDataDays: Int,
        val evaluate: (Facts) -> String?
    )

    enum class FocusWindow(val label: String, val hours: IntRange) {
        MORNING("morning", 5..11),
        AFTERNOON("afternoon", 12..16),
        EVENING("evening", 17..21),
        NIGHT("night", 22..23),
        LATE_NIGHT("night", 0..4)
    }

    val rules: List<Rule> = listOf(
        Rule(id = "plan_gap", minDataDays = 14) { facts ->
            if (facts.observedDays < 14) return@Rule null
            if (facts.planned30 < 14) return@Rule null
            val rate = facts.completed30.toFloat() / facts.planned30.toFloat()
            if (rate > 0.65f || facts.planned30 - facts.completed30 < 5) return@Rule null
            val percent = (rate * 100f).roundToInt().coerceIn(0, 100)
            "So far you tend to finish about $percent% of what you plan. A shorter list may fit better."
        },
        Rule(id = "best_weekday", minDataDays = 14) { facts ->
            if (facts.observedDays < 14) return@Rule null
            val totals = facts.daily.groupBy { it.date.dayOfWeek }.mapValues { (_, days) ->
                val items = days.sumOf { it.habitsCompleted + it.tasksCompleted }
                if (days.isEmpty()) 0f else items.toFloat() / days.size.toFloat()
            }
            if (totals.isEmpty()) return@Rule null
            val ranked = totals.entries.sortedByDescending { it.value }
            val best = ranked.first()
            val second = ranked.getOrNull(1)?.value ?: 0f
            if (facts.daily.sumOf { it.habitsCompleted + it.tasksCompleted } < 12) return@Rule null
            if (best.value < 1f || best.value < second * 1.25f) return@Rule null
            val dayName = dayName(best.key).lowercase()
            "${dayName.capitalize()}s tend to be your strongest day so far — about ${oneDecimal(best.value)} completions."
        },
        Rule(id = "focus_window", minDataDays = 14) { facts ->
            if (facts.observedDays < 14) return@Rule null
            val total = facts.focusByHour.sumOf { it.seconds }
            if (total < 90 * 60) return@Rule null
            val buckets = FocusWindow.entries
                .groupBy { it.label }
                .map { (label, windows) ->
                    val hours = windows.flatMap { it.hours.toList() }.toSet()
                    label to facts.focusByHour.filter { it.hour in hours }.sumOf { it.seconds }
                }
            val best = buckets.maxByOrNull { it.second } ?: return@Rule null
            if (best.second < 60 * 60) return@Rule null
            val share = best.second.toFloat() / total.toFloat()
            if (share < 0.5f) return@Rule null
            "Most of your focus tends to land in the ${best.first} so far (${(share * 100).roundToInt()}%)."
        },
        Rule(id = "focus_day", minDataDays = 14) { facts ->
            if (facts.observedDays < 14) return@Rule null
            val totalSeconds = facts.daily.sumOf { it.focusSeconds }
            if (totalSeconds < 120 * 60) return@Rule null
            val averages = facts.daily.groupBy { it.date.dayOfWeek }.mapValues { (_, days) ->
                if (days.isEmpty()) 0f else days.sumOf { it.focusSeconds }.toFloat() / 60f / days.size.toFloat()
            }
            val ranked = averages.entries.sortedByDescending { it.value }
            val best = ranked.firstOrNull() ?: return@Rule null
            val second = ranked.getOrNull(1)?.value ?: 0f
            if (best.value < 5f || best.value < second * 1.5f) return@Rule null
            val dayName = dayName(best.key).lowercase().capitalize()
            "You tend to log the most focus on ${dayName}s so far — about ${oneDecimal(best.value)} minutes a day."
        },
        Rule(id = "recovery", minDataDays = 21) { facts ->
            if (facts.observedDays < 21) return@Rule null
            val daily = facts.daily.sortedBy { it.date }
            var gaps = 0
            var recovered = 0
            for (i in 0 until daily.lastIndex) {
                val day = daily[i]
                if (day.habitsMissed <= 0 || day.habitsCompleted > 0) continue
                gaps++
                val nextOne = daily.getOrNull(i + 1)
                val nextTwo = daily.getOrNull(i + 2)
                if ((nextOne?.habitsCompleted ?: 0) > 0 || (nextTwo?.habitsCompleted ?: 0) > 0) {
                    recovered++
                }
            }
            if (gaps < 3) return@Rule null
            val rate = recovered.toFloat() / gaps.toFloat()
            if (rate < 0.6f) return@Rule null
            "After a missed day, you tend to get back within two days so far."
        }
    )

    fun eligible(facts: Facts): List<DashboardInsight> =
        rules.mapNotNull { rule ->
            rule.evaluate(facts)?.let { text ->
                DashboardInsight(ruleId = rule.id, text = text, minDataDays = rule.minDataDays)
            }
        }

    fun insightFor(facts: Facts, today: LocalDate): DashboardInsight? {
        val eligible = eligible(facts)
        if (eligible.isEmpty()) return null
        val index = Math.floorMod(today.toEpochDay(), eligible.size.toLong()).toInt()
        return eligible[index]
    }

    private fun dayName(day: DayOfWeek): String =
        day.getDisplayName(TextStyle.FULL, Locale.getDefault())

    private fun String.capitalize(): String =
        if (isEmpty()) this else this[0].uppercaseChar() + substring(1)

    private fun oneDecimal(value: Float): String = "%.1f".format(value)
}
