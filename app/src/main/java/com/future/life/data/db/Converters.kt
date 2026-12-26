package com.future.life.data.db

import androidx.room.TypeConverter
import com.future.life.domain.FocusMode
import com.future.life.domain.GoalStatus
import com.future.life.domain.HabitFrequency
import com.future.life.domain.HabitType
import com.future.life.domain.LinkType
import com.future.life.domain.Priority
import com.future.life.domain.RecurrenceType
import com.future.life.domain.TrackerFrequency

class Converters {
    @TypeConverter fun habitTypeToString(v: HabitType): String = v.name
    @TypeConverter fun stringToHabitType(v: String): HabitType = runCatching { HabitType.valueOf(v) }.getOrDefault(HabitType.BOOLEAN)

    @TypeConverter fun habitFrequencyToString(v: HabitFrequency): String = v.name
    @TypeConverter fun stringToHabitFrequency(v: String): HabitFrequency = runCatching { HabitFrequency.valueOf(v) }.getOrDefault(HabitFrequency.DAILY)

    @TypeConverter fun priorityToString(v: Priority): String = v.name
    @TypeConverter fun stringToPriority(v: String): Priority = runCatching { Priority.valueOf(v) }.getOrDefault(Priority.MEDIUM)

    @TypeConverter fun recurrenceToString(v: RecurrenceType): String = v.name
    @TypeConverter fun stringToRecurrence(v: String): RecurrenceType = runCatching { RecurrenceType.valueOf(v) }.getOrDefault(RecurrenceType.NONE)

    @TypeConverter fun goalStatusToString(v: GoalStatus): String = v.name
    @TypeConverter fun stringToGoalStatus(v: String): GoalStatus = runCatching { GoalStatus.valueOf(v) }.getOrDefault(GoalStatus.ACTIVE)

    @TypeConverter fun trackerFrequencyToString(v: TrackerFrequency): String = v.name
    @TypeConverter fun stringToTrackerFrequency(v: String): TrackerFrequency = runCatching { TrackerFrequency.valueOf(v) }.getOrDefault(TrackerFrequency.WEEKLY)

    @TypeConverter fun linkTypeToString(v: LinkType?): String? = v?.name
    @TypeConverter fun stringToLinkType(v: String?): LinkType? = v?.let { runCatching { LinkType.valueOf(it) }.getOrNull() }

    @TypeConverter fun focusModeToString(v: FocusMode): String = v.name
    @TypeConverter fun stringToFocusMode(v: String): FocusMode = runCatching { FocusMode.valueOf(v) }.getOrDefault(FocusMode.FOCUS)
}
