package com.future.life.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

class InsightEngineTest {
    private val today: LocalDate = LocalDate.of(2026, 4, 15)
    private val dates: List<LocalDate> = (29 downTo 0).map { today.minusDays(it.toLong()) }

    private fun metric(
        date: LocalDate,
        habits: Int = 0,
        missed: Int = 0,
        tasks: Int = 0,
        focusSeconds: Int = 0
    ): DailyMetric = DailyMetric(
        date = date,
        habitsCompleted = habits,
        habitsMissed = missed,
        tasksCompleted = tasks,
        focusSeconds = focusSeconds
    )

    private fun insight(facts: InsightEngine.Facts, id: String): DashboardInsight? =
        InsightEngine.eligible(facts).firstOrNull { it.ruleId == id }

    private fun pluralDayName(day: DayOfWeek): String {
        val name = day.getDisplayName(TextStyle.FULL, Locale.getDefault()).lowercase()
        return (if (name.isEmpty()) name else name[0].uppercaseChar() + name.substring(1)) + "s"
    }

    @Test
    fun emptyFactsProduceNoInsight() {
        val facts = InsightEngine.Facts(
            daily = dates.map { metric(it) },
            planned30 = 0,
            completed30 = 0,
            focusByHour = emptyList()
        )
        assertTrue(InsightEngine.eligible(facts).isEmpty())
        assertNull(InsightEngine.insightFor(facts, today))
    }

    @Test
    fun planGapRequiresEnoughDataAndBelowThreshold() {
        val observed = dates.mapIndexed { index, date ->
            metric(date, tasks = if (index >= 16) 1 else 0)
        }
        val facts = InsightEngine.Facts(observed, planned30 = 20, completed30 = 10, focusByHour = emptyList())
        val rule = insight(facts, "plan_gap")
        assertNotNull(rule)
        assertTrue(rule!!.text.contains("50%"))
        assertTrue(rule.text.contains("tend"))

        assertNull(insight(facts.copy(completed30 = 14), "plan_gap"))
        assertNull(insight(facts.copy(planned30 = 10, completed30 = 5), "plan_gap"))

        val short = facts.copy(daily = dates.mapIndexed { index, date ->
            metric(date, tasks = if (index >= 17) 1 else 0)
        })
        assertNull(insight(short, "plan_gap"))
    }

    @Test
    fun bestWeekdayLearnsFromDailyAverages() {
        val mondays = dates.filter { it.dayOfWeek == DayOfWeek.MONDAY }.toSet()
        val others = dates.filter { it !in mondays }.take(10).toSet()
        val daily = dates.map { date ->
            metric(
                date = date,
                habits = when (date) {
                    in mondays -> 5
                    in others -> 1
                    else -> 0
                }
            )
        }
        val facts = InsightEngine.Facts(daily, planned30 = 0, completed30 = 0, focusByHour = emptyList())
        val rule = insight(facts, "best_weekday")
        assertNotNull(rule)
        val mondayName = pluralDayName(DayOfWeek.MONDAY)
        assertTrue("text=${rule!!.text}", rule.text.contains(mondayName))
        assertTrue(rule.text.contains("tend"))
    }

    @Test
    fun focusWindowCombinesNightBuckets() {
        val daily = dates.mapIndexed { index, date ->
            metric(date, habits = if (index >= 16) 1 else 0)
        }
        val facts = InsightEngine.Facts(
            daily = daily,
            planned30 = 0,
            completed30 = 0,
            focusByHour = listOf(
                FocusHourMetric(23, 40 * 60),
                FocusHourMetric(0, 30 * 60),
                FocusHourMetric(10, 20 * 60)
            )
        )
        val rule = insight(facts, "focus_window")
        assertNotNull(rule)
        assertTrue(rule!!.text.contains("night"))
        assertTrue(rule.text.contains("78%"))

        val split = facts.copy(
            focusByHour = listOf(
                FocusHourMetric(23, 20 * 60),
                FocusHourMetric(0, 20 * 60),
                FocusHourMetric(10, 50 * 60)
            )
        )
        assertNull(insight(split, "focus_window"))
    }

    @Test
    fun focusDayFindsStrongestWeekday() {
        val saturdays = dates.filter { it.dayOfWeek == DayOfWeek.SATURDAY }.toSet()
        val others = dates.filter { it !in saturdays }.take(10).toSet()
        val daily = dates.map { date ->
            val focus = when (date) {
                in saturdays -> 120 * 60
                in others -> 10 * 60
                else -> 0
            }
            metric(date, focusSeconds = focus)
        }
        val facts = InsightEngine.Facts(daily, planned30 = 0, completed30 = 0, focusByHour = emptyList())
        val rule = insight(facts, "focus_day")
        assertNotNull(rule)
        val saturdayName = pluralDayName(DayOfWeek.SATURDAY)
        assertTrue("text=${rule!!.text}", rule.text.contains(saturdayName))
        assertTrue(rule.text.contains("so far"))
    }

    @Test
    fun recoveryRuleRequiresAtLeastThreeGapsWithRecovery() {
        val gapDates = setOf(dates[2], dates[7], dates[12], dates[17], dates[22])
        val daily = dates.map { date ->
            if (date in gapDates) metric(date, missed = 1) else metric(date, habits = 1)
        }
        val facts = InsightEngine.Facts(daily, planned30 = 0, completed30 = 0, focusByHour = emptyList())
        val rule = insight(facts, "recovery")
        assertNotNull(rule)
        assertTrue(rule!!.text.contains("within two days"))
        assertTrue(rule.text.contains("so far"))

        val twoGapDates = setOf(dates[2], dates[7])
        val twoGaps = dates.map { date ->
            if (date in twoGapDates) metric(date, missed = 1) else metric(date, habits = 1)
        }
        assertNull(insight(facts.copy(daily = twoGaps), "recovery"))
    }

    @Test
    fun selectionIsDeterministicRotatesDailyAndStaysNonCausal() {
        val daily = dates.mapIndexed { index, date ->
            metric(date, habits = if (index >= 16) 1 else 0)
        }
        val facts = InsightEngine.Facts(
            daily = daily,
            planned30 = 20,
            completed30 = 10,
            focusByHour = listOf(
                FocusHourMetric(8, 100 * 60),
                FocusHourMetric(14, 20 * 60)
            )
        )
        val eligible = InsightEngine.eligible(facts)
        assertTrue(eligible.size >= 2)

        fun expected(date: LocalDate): DashboardInsight =
            eligible[Math.floorMod(date.toEpochDay(), eligible.size.toLong()).toInt()]

        val first = InsightEngine.insightFor(facts, today)
        val again = InsightEngine.insightFor(facts, today)
        val nextDay = InsightEngine.insightFor(facts, today.plusDays(1))
        assertEquals(expected(today), first)
        assertEquals(first, again)
        assertEquals(expected(today.plusDays(1)), nextDay)
        assertNotEquals(first!!.ruleId, nextDay!!.ruleId)

        eligible.forEach { rule ->
            val text = rule.text.lowercase()
            listOf("because", "cause", "causes", "due to", "makes you", "proves").forEach { term ->
                assertFalse("${rule.ruleId} contains causal wording: $term", text.contains(term))
            }
        }
    }
}
