package com.future.life.domain

/** For all-day event reminders: notify at 09:00 local time on the event day. */
const val EVENT_REMINDER_MORNING_OF = -1

enum class HabitType(val label: String) {
    BOOLEAN("Yes / No"),
    NUMERICAL("Quantity"),
    DURATION("Duration"),
    REPETITION("Repetitions")
}

enum class HabitFrequency(val label: String) {
    DAILY("Every day"),
    SPECIFIC_DAYS("Specific days"),
    TIMES_PER_WEEK("Times per week")
}

enum class Priority(val label: String) {
    NONE("None"),
    LOW("Low"),
    MEDIUM("Medium"),
    HIGH("High"),
    URGENT("Urgent")
}

enum class RecurrenceType(val label: String) {
    NONE("Does not repeat"),
    DAILY("Every day"),
    WEEKLY("Every week"),
    MONTHLY("Every month"),
    YEARLY("Every year")
}

enum class GoalStatus(val label: String) {
    ACTIVE("Active"),
    COMPLETED("Completed"),
    ARCHIVED("Archived")
}

enum class TrackerFrequency(val label: String, val unitLabel: String) {
    DAILY("Daily", "today"),
    WEEKLY("Weekly", "this week"),
    MONTHLY("Monthly", "this month")
}

enum class LinkType(val label: String) {
    TASK("Task"),
    HABIT("Habit"),
    EVENT("Event"),
    GOAL("Goal")
}

enum class FocusMode(val label: String) {
    FOCUS("Focus"),
    SHORT_BREAK("Short break"),
    LONG_BREAK("Long break")
}

object DayMask {
    const val MONDAY = 1
    const val TUESDAY = 1 shl 1
    const val WEDNESDAY = 1 shl 2
    const val THURSDAY = 1 shl 3
    const val FRIDAY = 1 shl 4
    const val SATURDAY = 1 shl 5
    const val SUNDAY = 1 shl 6
    const val ALL = 127

    val weekdays = listOf(
        "Mon" to MONDAY,
        "Tue" to TUESDAY,
        "Wed" to WEDNESDAY,
        "Thu" to THURSDAY,
        "Fri" to FRIDAY,
        "Sat" to SATURDAY,
        "Sun" to SUNDAY
    )

    fun forDayOfWeek(dayOfWeek: java.time.DayOfWeek): Int = 1 shl (dayOfWeek.value - 1)

    fun summary(mask: Int): String {
        if (mask == ALL) return "Every day"
        if (mask == 0) return "No days"
        val weekdaysMask = MONDAY or TUESDAY or WEDNESDAY or THURSDAY or FRIDAY
        if (mask == weekdaysMask) return "Weekdays"
        if (mask == SATURDAY or SUNDAY) return "Weekends"
        return weekdays.filter { mask and it.second != 0 }.joinToString(" ") { it.first }
    }
}

object Presets {
    val habitCategories = listOf("Health", "Fitness", "Mind", "Learning", "Work", "Home", "Social", "Finance", "Creative")
    val taskCategories = listOf("Personal", "Work", "Study", "Errands", "Health", "Home", "Finance", "Ideas")
    val eventCategories = listOf("Personal", "Birthday", "Anniversary", "Meeting", "Study", "Appointment", "Deadline")
    val activityCategories = listOf("Personal", "Study", "Work", "University", "Health", "Break", "Errand", "Social", "Creative")
    val goalCategories = listOf("Growth", "Career", "Health", "Finance", "Learning", "Relationships", "Creative")
    val noteCategories = listOf("General", "Idea", "Reflection", "Reminder", "Journal")
    val focusCategories = listOf("Study", "Work", "Learning", "Creative", "Other")

    val artColors: List<Int> = listOf(
        0xFF2F5D50.toInt(),
        0xFFB86B3D.toInt(),
        0xFF3F6C8E.toInt(),
        0xFF7B568A.toInt(),
        0xFFB18A2E.toInt(),
        0xFF3D7C7A.toInt(),
        0xFF9C4F5B.toInt(),
        0xFF59636E.toInt(),
        0xFF5E7A45.toInt(),
        0xFFA25B8D.toInt()
    )

    private val categoryColors = mapOf(
        "Personal" to 0xFF5B7C99.toInt(),
        "Health" to 0xFF3D7C7A.toInt(),
        "Mind" to 0xFF7B568A.toInt(),
        "Learning" to 0xFF3F6C8E.toInt(),
        "Study" to 0xFF3F6C8E.toInt(),
        "Work" to 0xFF59636E.toInt(),
        "University" to 0xFF3F5F8A.toInt(),
        "Home" to 0xFF9A7A3A.toInt(),
        "Social" to 0xFFA25B8D.toInt(),
        "Finance" to 0xFF5E7A45.toInt(),
        "Creative" to 0xFFB86B3D.toInt(),
        "Break" to 0xFFB18A2E.toInt(),
        "Errand" to 0xFF8A6A4F.toInt(),
        "Birthday" to 0xFFB86B3D.toInt(),
        "Anniversary" to 0xFF9C4F5B.toInt(),
        "Meeting" to 0xFF59636E.toInt(),
        "Appointment" to 0xFF3D7C7A.toInt(),
        "Deadline" to 0xFFB04E42.toInt(),
        "Growth" to 0xFF2F5D50.toInt(),
        "Career" to 0xFF3F6C8E.toInt(),
        "Relationships" to 0xFF9C4F5B.toInt(),
        "Errands" to 0xFF8A6A4F.toInt(),
        "Ideas" to 0xFFB18A2E.toInt()
    )

    fun colorForCategory(category: String): Int =
        categoryColors[category] ?: artColors[(category.hashCode() and 0x7fffffff) % artColors.size]
}
