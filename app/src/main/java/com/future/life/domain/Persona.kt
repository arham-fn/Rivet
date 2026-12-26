package com.future.life.domain

import java.time.DayOfWeek

enum class MascotMood { BRIGHT, LOW, COCKY, STILL, WIRED, CALM, HOT, EVEN }

enum class Persona(val label: String, val mood: MascotMood, val lines: List<String>) {
    SPARK(
        label = "Spark",
        mood = MascotMood.BRIGHT,
        lines = listOf(
            "Pick the next thing. Start small.",
            "Get one clear win on the board.",
            "Momentum starts with a single move."
        )
    ),
    DUSK(
        label = "Dusk",
        mood = MascotMood.LOW,
        lines = listOf(
            "The day is winding down. One clean finish.",
            "Close the loop, then call it.",
            "Keep the last step small."
        )
    ),
    SMUG(
        label = "Smug",
        mood = MascotMood.COCKY,
        lines = listOf(
            "You did the work. Let it count.",
            "Good day. No need to over-explain it.",
            "That was solid. Keep the standard."
        )
    ),
    QUIET(
        label = "Quiet",
        mood = MascotMood.STILL,
        lines = listOf(
            "Low day. Shrink the task, keep the thread.",
            "Do the smallest version. That still counts.",
            "Half a step is enough today."
        )
    ),
    WILD(
        label = "Wild",
        mood = MascotMood.WIRED,
        lines = listOf(
            "Open day. Use it your way.",
            "Nothing urgent. Make a move.",
            "Take the path with more signal."
        )
    ),
    ZEN(
        label = "Zen",
        mood = MascotMood.CALM,
        lines = listOf(
            "Nothing urgent. Keep it simple.",
            "Clear board. Stay deliberate.",
            "Less noise, better work."
        )
    ),
    EMBER(
        label = "Ember",
        mood = MascotMood.HOT,
        lines = listOf(
            "A few things are due. Pick the hottest one.",
            "Focus on the deadline, not the pile.",
            "One fire at a time."
        )
    ),
    STEADY(
        label = "Steady",
        mood = MascotMood.EVEN,
        lines = listOf(
            "One thing at a time. That's enough.",
            "Hold the line. Keep it plain.",
            "Do the next right thing."
        )
    )
}

data class PersonaState(
    val persona: Persona,
    val line: String
)

object PersonaEngine {
    fun current(
        hour: Int,
        dayOfWeek: DayOfWeek,
        completionRate: Float?,
        overdueCount: Int,
        missedRecent: Int,
        weeklyPercent: Int?,
        focusMinutesToday: Int,
        hasAnyData: Boolean
    ): PersonaState {
        val persona = when {
            hour >= 22 || hour < 5 -> Persona.DUSK
            completionRate != null && completionRate < 0.25f && (overdueCount >= 2 || missedRecent >= 2) -> Persona.QUIET
            overdueCount >= 3 || (overdueCount >= 1 && hour >= 17) -> Persona.EMBER
            completionRate != null && completionRate >= 0.8f && hasAnyData -> Persona.SMUG
            dayOfWeek == DayOfWeek.SATURDAY || dayOfWeek == DayOfWeek.SUNDAY -> {
                if (overdueCount == 0 && hour in 6..18) Persona.WILD else Persona.STEADY
            }
            hour in 5..11 -> Persona.SPARK
            focusMinutesToday >= 50 -> Persona.STEADY
            weeklyPercent != null && weeklyPercent >= 70 && overdueCount == 0 -> Persona.STEADY
            !hasAnyData || (completionRate == null && overdueCount == 0) -> Persona.ZEN
            else -> Persona.STEADY
        }
        val line = persona.lines[Math.floorMod(dayOfWeek.value, persona.lines.size)]
        return PersonaState(persona = persona, line = line)
    }
}
