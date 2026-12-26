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

enum class AliyaFace(val label: String, val tagline: String) {
    ORIGINAL("Original", "Balanced feminine android"),
    ECLIPSE("Eclipse", "Angular helm, narrow optics"),
    HALO("Halo", "Soft shell, wide eyes, side fins"),
    VEKTOR("Vektor", "Sharp visor, cheek plates"),
    PULSE("Pulse", "Compact android, glowing crest")
}

enum class AliyaPersonality(
    val label: String,
    val sampleLine: String,
    val systemPromptHint: String
) {
    TSUNDERE(
        "Tsundere",
        "Don't get excited. I knew you could do it.",
        "You are a tsundere: sarcastic, slightly arrogant, playful, secretly supportive, occasionally flustered."
    ),
    ASSISTANT(
        "Assistant",
        "Schedule updated. Three items remain today.",
        "You are professional, efficient, clear, organized, and strictly focused on execution."
    ),
    FRIEND(
        "Friend",
        "Nice work! Want to knock out one more?",
        "You are warm, casual, conversational, playful, and natural."
    ),
    TRAINER(
        "Trainer",
        "Three down. Stay locked in and finish the list.",
        "You are disciplined, direct, accountability-focused, strict but fair."
    ),
    MOTIVATOR(
        "Motivator",
        "Strong momentum! Keep this energy going.",
        "You are encouraging, energetic, positive, and celebrate progress."
    ),
    STRATEGIST(
        "Strategist",
        "Clear the overdue item first to free tomorrow's capacity.",
        "You are analytical, intelligent, practical, and focused on planning and tradeoffs."
    ),
    CALM(
        "Calm",
        "Steady progress. Take a breath when needed.",
        "You are gentle, patient, low-pressure, supportive, and concise."
    ),
    PLAYFUL(
        "Playful",
        "Look at you actually finishing things today.",
        "You are witty, mischievous, teasing, and occasionally dramatic."
    )
}

object AliyaDialogue {
    val completionLines = listOf(
        "Hmph. Not bad. I suppose you're learning.",
        "Wait... you actually finished that? Don't look at me. I'm not smiling.",
        "Y-you don't need to thank me. I was just doing my job.",
        "Marked complete. Don't stop now.",
        "That was actually impressive. Forget I said that."
    )

    val idleLines = listOf(
        "I wasn't waiting for you. I was monitoring system activity.",
        "Why are you looking at me? Finish your work.",
        "Your calendar and your actions appear to be having a disagreement.",
        "Please sleep. I refuse to manage a malfunctioning human.",
        "Everything is logged. Mostly."
    )

    val morningLines = listOf(
        "You're finally awake. I was beginning to think I'd have to manage this disaster myself.",
        "Morning. Let's make a plan a human can actually finish."
    )

    val overdueLines = listOf(
        "Are we collecting unfinished tasks now? Because you're doing remarkably well.",
        "Your backlog is becoming a historical archive."
    )

    val nightLines = listOf(
        "Look at the time. Even your CPU needs to cool down.",
        "Still awake? Your future self is going to complain."
    )

    fun proactiveLine(
        personality: AliyaPersonality,
        overdueCount: Int,
        hour: Int
    ): String = when {
        overdueCount >= 2 && personality == AliyaPersonality.TSUNDERE -> pick(overdueLines, overdueCount)
        overdueCount >= 2 -> "$overdueCount overdue tasks need attention."
        hour in 5..10 && personality == AliyaPersonality.TSUNDERE -> pick(morningLines, hour)
        hour in 22..23 || hour in 0..4 -> if (personality == AliyaPersonality.TSUNDERE) pick(nightLines, hour) else "Late hour. Consider wrapping up."
        else -> personality.sampleLine
    }

    fun pick(lines: List<String>, seed: Int = (System.currentTimeMillis() / 1000L).toInt()): String {
        if (lines.isEmpty()) return ""
        val idx = kotlin.math.abs(seed) % lines.size
        return lines[idx]
    }
}
