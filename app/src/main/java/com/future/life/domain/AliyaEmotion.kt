package com.future.life.domain

/**
 * Aliya's 24 distinguishable robotic facial expressions.
 * Communicated strictly through eye shape, eyelids, pupil direction,
 * brightness, asymmetry, antenna angle, and subtle posture — never written labels.
 */
enum class AliyaEmotion {
    NEUTRAL,
    HAPPY,
    PROUD,
    SMUG,
    ANNOYED,
    IRRITATED,
    FLUSTERED,
    EMBARRASSED,
    SUSPICIOUS,
    DISAPPOINTED,
    POUTING,
    SLEEPY,
    BORED,
    CURIOUS,
    CONFUSED,
    EXCITED,
    RELIEVED,
    WORRIED,
    GENTLE,
    MISCHIEVOUS,
    FOCUSED,
    DETERMINED,
    PLAYFULLY_AFFECTIONATE,
    QUIETLY_SATISFIED
}

object AliyaDialogue {
    val completionLines = listOf(
        "Don't get excited. I knew you could do it.",
        "Hmph. Acceptable execution.",
        "That was actually impressive. Forget I said that.",
        "Marked complete. Don't stop now.",
        "I wasn't worried. Obviously."
    )

    val idleLines = listOf(
        "I wasn't waiting for you. I was monitoring system activity.",
        "Why are you looking at me? Finish your work.",
        "Your calendar and your actions appear to be having a disagreement.",
        "Please sleep. I refuse to manage a malfunctioning human.",
        "Everything is logged. Mostly."
    )

    val breakLines = listOf(
        "You're taking a break? ...Fine. I wasn't worried.",
        "Rest logged. Don't mistake this for softness.",
        "Take five. Efficiency drops when you run on fumes."
    )

    fun pick(lines: List<String>, seed: Int = (System.currentTimeMillis() / 1000L).toInt()): String {
        if (lines.isEmpty()) return ""
        val idx = kotlin.math.abs(seed) % lines.size
        return lines[idx]
    }
}
