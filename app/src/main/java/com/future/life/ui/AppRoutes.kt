package com.future.life.ui

object Routes {
    const val HOME = "home"
    const val PLANNER = "planner"
    const val HABITS = "habits"
    const val CALENDAR = "calendar"
    const val LIFE = "life"

    const val TASKS = "tasks"
    const val NOTES = "notes"
    const val FOCUS = "focus"
    const val INSIGHTS = "insights"
    const val SETTINGS = "settings"
    const val ROUTINES = "routines"
    const val SEARCH = "search"
    const val DESIGN_GALLERY = "design_gallery"

    val tabs = listOf(HOME, TASKS, PLANNER, CALENDAR, HABITS, LIFE)

    fun habit(id: Long) = "habit/$id"
    fun habitEdit(id: Long) = "habit_edit/$id"
    fun task(id: Long) = "task/$id"
    fun taskEdit(id: Long, dateEpoch: Long = -1L) = "task_edit/$id?date=$dateEpoch"
    fun eventEdit(id: Long, dateEpoch: Long = -1L) = "event_edit/$id?date=$dateEpoch"
    fun activityEdit(id: Long, dateEpoch: Long = -1L) = "activity_edit/$id?date=$dateEpoch"
    fun noteEdit(id: Long) = "note_edit/$id"
    fun goal(id: Long) = "goal/$id"
    fun goalEdit(id: Long) = "goal_edit/$id"
    fun tracker(id: Long) = "tracker/$id"
    fun trackerEdit(id: Long) = "tracker_edit/$id"
    fun routineEdit(id: Long) = "routine_edit/$id"
}
