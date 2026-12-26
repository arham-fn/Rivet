package com.future.life.domain

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.DayOfWeek

class PersonaEngineTest {
    @Test
    fun quietDataGivesGentleProblemsAndEmptyDataIsZen() {
        val empty = PersonaEngine.current(
            hour = 14,
            dayOfWeek = DayOfWeek.WEDNESDAY,
            completionRate = null,
            overdueCount = 0,
            missedRecent = 0,
            weeklyPercent = null,
            focusMinutesToday = 0,
            hasAnyData = false
        )
        assertEquals(Persona.ZEN, empty.persona)
        assertTrue(empty.line.isNotBlank())
    }

    @Test
    fun nightAlwaysUsesDusk() {
        val late = PersonaEngine.current(
            hour = 23,
            dayOfWeek = DayOfWeek.WEDNESDAY,
            completionRate = 1f,
            overdueCount = 0,
            missedRecent = 0,
            weeklyPercent = 100,
            focusMinutesToday = 100,
            hasAnyData = true
        )
        val early = PersonaEngine.current(
            hour = 4,
            dayOfWeek = DayOfWeek.WEDNESDAY,
            completionRate = null,
            overdueCount = 0,
            missedRecent = 0,
            weeklyPercent = null,
            focusMinutesToday = 0,
            hasAnyData = false
        )
        assertEquals(Persona.DUSK, late.persona)
        assertEquals(Persona.DUSK, early.persona)
    }

    @Test
    fun lowMomentumGivesQuietBeforeEmber() {
        val low = PersonaEngine.current(
            hour = 14,
            dayOfWeek = DayOfWeek.WEDNESDAY,
            completionRate = 0.1f,
            overdueCount = 3,
            missedRecent = 2,
            weeklyPercent = 10,
            focusMinutesToday = 0,
            hasAnyData = true
        )
        assertEquals(Persona.QUIET, low.persona)
        assertEquals(MascotMood.STILL, low.persona.mood)
    }

    @Test
    fun overdueEveningGivesEmberAndStrongDayGivesSmug() {
        val ember = PersonaEngine.current(
            hour = 18,
            dayOfWeek = DayOfWeek.WEDNESDAY,
            completionRate = 0.5f,
            overdueCount = 1,
            missedRecent = 0,
            weeklyPercent = 50,
            focusMinutesToday = 10,
            hasAnyData = true
        )
        assertEquals(Persona.EMBER, ember.persona)

        val smug = PersonaEngine.current(
            hour = 14,
            dayOfWeek = DayOfWeek.WEDNESDAY,
            completionRate = 0.9f,
            overdueCount = 0,
            missedRecent = 0,
            weeklyPercent = 90,
            focusMinutesToday = 20,
            hasAnyData = true
        )
        assertEquals(Persona.SMUG, smug.persona)
    }

    @Test
    fun weekendsAndFocusMinutesPickWildAndSteady() {
        val wild = PersonaEngine.current(
            hour = 10,
            dayOfWeek = DayOfWeek.SATURDAY,
            completionRate = null,
            overdueCount = 0,
            missedRecent = 0,
            weeklyPercent = null,
            focusMinutesToday = 0,
            hasAnyData = false
        )
        assertEquals(Persona.WILD, wild.persona)

        val steady = PersonaEngine.current(
            hour = 14,
            dayOfWeek = DayOfWeek.WEDNESDAY,
            completionRate = null,
            overdueCount = 0,
            missedRecent = 0,
            weeklyPercent = null,
            focusMinutesToday = 60,
            hasAnyData = true
        )
        assertEquals(Persona.STEADY, steady.persona)
    }

    @Test
    fun allPersonasHaveDryNonEmptyLines() {
        Persona.entries.forEach { persona ->
            assertFalse(persona.label.isBlank())
            assertTrue(persona.lines.isNotEmpty())
            assertTrue(persona.lines.all { it.isNotBlank() })
        }
    }
}
