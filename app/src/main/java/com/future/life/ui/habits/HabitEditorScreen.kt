package com.future.life.ui.habits

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.future.life.data.db.HabitEntity
import com.future.life.domain.DayMask
import com.future.life.domain.DateUtils
import com.future.life.domain.FocusMode
import com.future.life.domain.HabitFrequency
import com.future.life.domain.HabitMath
import com.future.life.domain.HabitType
import com.future.life.domain.Presets
import com.future.life.ui.FutureViewModel
import com.future.life.ui.components.CategoryChip
import com.future.life.ui.components.ChipRow
import com.future.life.ui.components.ColorSwatch
import com.future.life.ui.components.FutureCard
import com.future.life.ui.components.FutureCheckbox
import com.future.life.ui.components.FutureTextField
import com.future.life.ui.components.FutureTopBar
import com.future.life.ui.components.PillChip
import com.future.life.ui.components.PrimaryButton
import com.future.life.ui.components.StepperRow
import com.future.life.ui.components.showTimePicker

@Composable
fun HabitEditorScreen(vm: FutureViewModel, habitId: Long, onBack: () -> Unit) {
    val habits by vm.habits.collectAsStateWithLifecycle()
    val existing = habits.firstOrNull { it.id == habitId }
    val isNew = habitId == 0L
    val context = LocalContext.current
    val today = remember { DateUtils.today() }

    var name by remember(habitId) { mutableStateOf("") }
    var description by remember(habitId) { mutableStateOf("") }
    var notes by remember(habitId) { mutableStateOf("") }
    var category by remember(habitId) { mutableStateOf("Health") }
    var type by remember(habitId) { mutableStateOf(HabitType.BOOLEAN) }
    var targetText by remember(habitId) { mutableStateOf("1") }
    var unit by remember(habitId) { mutableStateOf("") }
    var frequency by remember(habitId) { mutableStateOf(HabitFrequency.DAILY) }
    var daysMask by remember(habitId) { mutableIntStateOf(DayMask.ALL) }
    var timesPerWeek by remember(habitId) { mutableIntStateOf(3) }
    var colorArgb by remember(habitId) { mutableIntStateOf(Presets.artColors.first()) }
    var reminderEnabled by remember(habitId) { mutableStateOf(false) }
    var reminderMinute by remember(habitId) { mutableIntStateOf(9 * 60) }
    var initialized by remember(habitId) { mutableStateOf(isNew) }
    var autoUnit by remember(habitId) { mutableStateOf("") }

    LaunchedEffect(existing?.id, habitId) {
        if (!initialized && existing != null) {
            name = existing.name
            description = existing.description
            notes = existing.notes
            category = existing.category
            type = existing.type
            targetText = HabitMath.formatValue(existing.targetValue)
            unit = existing.unit
            frequency = existing.frequency
            daysMask = existing.daysMask.takeIf { it != 0 } ?: DayMask.ALL
            timesPerWeek = existing.timesPerWeek.coerceIn(1, 7)
            colorArgb = existing.colorArgb
            reminderEnabled = existing.reminderEnabled
            reminderMinute = existing.reminderMinute
            initialized = true
        }
    }

    if (!initialized) {
        Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
            FutureTopBar(title = "Edit habit", onBack = onBack)
        }
        return
    }

    val tint = Color(colorArgb)
    val targetValue = targetText.toDoubleOrNull()
    val validTarget = type == HabitType.BOOLEAN || (targetValue != null && targetValue > 0.0)
    val validDays = frequency != HabitFrequency.SPECIFIC_DAYS || daysMask != 0
    val canSave = name.isNotBlank() && validTarget && validDays
    val scheduleLabel = when (frequency) {
        HabitFrequency.DAILY -> "Every day"
        HabitFrequency.SPECIFIC_DAYS -> DayMask.summary(daysMask)
        HabitFrequency.TIMES_PER_WEEK -> "${timesPerWeek}× per week"
    }
    val previewTarget = when {
        type == HabitType.BOOLEAN -> "Complete once"
        else -> "${targetText.ifBlank { "—" }} ${unit.ifBlank { defaultUnit(type) }}".trim()
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "top") {
            FutureTopBar(
                title = if (isNew) "New habit" else "Edit habit",
                subtitle = "Design a ritual you can keep",
                onBack = onBack
            )
        }

        item(key = "preview") {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = tint.copy(alpha = 0.10f),
                border = BorderStroke(1.dp, tint.copy(alpha = 0.3f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                    FutureCheckbox(checked = false, onCheckedChange = {}, color = tint)
                    Spacer(Modifier.width(6.dp))
                    Column(Modifier.weight(1f)) {
                        Text(name.ifBlank { "Your new ritual" }, style = MaterialTheme.typography.titleLarge, color = MaterialTheme.colorScheme.onSurface)
                        Spacer(Modifier.height(2.dp))
                        Text("$scheduleLabel · $previewTarget", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    CategoryChip(category, tint)
                }
            }
        }

        item(key = "basics") {
            FutureCard {
                Text("THE BASICS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))
                FutureTextField(value = name, onValueChange = { name = it }, label = "Habit name", placeholder = "e.g. Read 10 pages")
                Spacer(Modifier.height(10.dp))
                FutureTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = "Short description (optional)",
                    placeholder = "Why does this matter to you?",
                    singleLine = false,
                    minLines = 2
                )
                Spacer(Modifier.height(10.dp))
                FutureTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = "Notes (optional)",
                    placeholder = "Anything that will help future you",
                    singleLine = false,
                    minLines = 2
                )
            }
        }

        item(key = "type") {
            FutureCard {
                Text("HOW DO YOU MEASURE IT?", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))
                ChipRow {
                    HabitType.values().forEach { option ->
                        PillChip(
                            text = option.label,
                            selected = type == option,
                            onClick = {
                                type = option
                                if (option == HabitType.BOOLEAN) {
                                    unit = ""
                                } else if (unit.isBlank() || unit == autoUnit) {
                                    unit = defaultUnit(option)
                                }
                                autoUnit = defaultUnit(option)
                            }
                        )
                    }
                }
                if (type != HabitType.BOOLEAN) {
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        FutureTextField(
                            value = targetText,
                            onValueChange = { input -> targetText = input.filter { it.isDigit() || it == '.' }.take(8) },
                            label = "Daily goal",
                            isError = !validTarget,
                            supportingText = if (!validTarget) "Enter a number above 0" else null,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            modifier = Modifier.weight(1f)
                        )
                        FutureTextField(
                            value = unit,
                            onValueChange = { unit = it.take(16) },
                            label = "Unit",
                            placeholder = defaultUnit(type).ifBlank { "times" },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        item(key = "schedule") {
            FutureCard {
                Text("SCHEDULE", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))
                ChipRow {
                    HabitFrequency.values().forEach { option ->
                        PillChip(text = option.label, selected = frequency == option, onClick = { frequency = option })
                    }
                }
                if (frequency == HabitFrequency.SPECIFIC_DAYS) {
                    Spacer(Modifier.height(14.dp))
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        DayMask.weekdays.forEach { (label, bit) ->
                            val selected = daysMask and bit != 0
                            Surface(
                                onClick = { daysMask = daysMask xor bit },
                                modifier = Modifier.weight(1f).height(42.dp),
                                shape = CircleShape,
                                color = if (selected) tint else MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                contentColor = if (selected) MaterialTheme.colorScheme.onPrimary else MaterialTheme.colorScheme.onSurfaceVariant
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(label.take(1), style = MaterialTheme.typography.labelLarge)
                                }
                            }
                        }
                    }
                    if (!validDays) {
                        Spacer(Modifier.height(6.dp))
                        Text("Choose at least one day.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                }
                if (frequency == HabitFrequency.TIMES_PER_WEEK) {
                    Spacer(Modifier.height(14.dp))
                    StepperRow(
                        value = timesPerWeek,
                        onDecrease = { timesPerWeek = (timesPerWeek - 1).coerceAtLeast(1) },
                        onIncrease = { timesPerWeek = (timesPerWeek + 1).coerceAtMost(7) },
                        label = "Times per week",
                        range = 1..7,
                        valueLabel = { "$it×" },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer(Modifier.height(4.dp))
                    Text("On weeks you meet the quota it leaves your daily list. Long rest weeks count as missed only when you mark them so.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
                Spacer(Modifier.height(16.dp))
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Gentle reminder", style = MaterialTheme.typography.titleMedium)
                        Text("A quiet nudge on scheduled days", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(
                        checked = reminderEnabled,
                        onCheckedChange = { reminderEnabled = it },
                        thumbContent = if (reminderEnabled) {
                            { Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(14.dp)) }
                        } else null
                    )
                }
                if (reminderEnabled) {
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        onClick = { showTimePicker(context, reminderMinute) { reminderMinute = it } },
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ) {
                        Row(Modifier.padding(horizontal = 14.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.NotificationsActive, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Remind me at ${DateUtils.formatMinuteOfDay(reminderMinute)}", style = MaterialTheme.typography.labelLarge)
                            Spacer(Modifier.width(10.dp))
                            Text("Change", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.primary)
                        }
                    }
                }
            }
        }

        item(key = "appearance") {
            FutureCard {
                Text("COLOUR", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                ChipRow {
                    Presets.artColors.forEach { argb ->
                        ColorSwatch(color = Color(argb), selected = colorArgb == argb, onClick = { colorArgb = argb })
                    }
                }
                Spacer(Modifier.height(10.dp))
                Text("CATEGORY", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(10.dp))
                ChipRow {
                    Presets.habitCategories.forEach { option ->
                        PillChip(text = option, selected = category == option, onClick = { category = option })
                    }
                }
                if (category == "Fitness") {
                    Spacer(Modifier.height(8.dp))
                    Text("Fitness habits count toward your exercise sessions in Insights.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }
            }
        }

        item(key = "save") {
            PrimaryButton(
                text = if (isNew) "Create habit" else "Save changes",
                enabled = canSave,
                onClick = {
                    val entity = HabitEntity(
                        id = existing?.id ?: 0L,
                        name = name.trim(),
                        description = description.trim(),
                        notes = notes.trim(),
                        category = category,
                        type = type,
                        targetValue = if (type == HabitType.BOOLEAN) 1.0 else (targetValue ?: 1.0).coerceAtLeast(0.01),
                        unit = if (type == HabitType.BOOLEAN) "" else unit.trim().ifBlank { defaultUnit(type) },
                        frequency = frequency,
                        daysMask = daysMask,
                        timesPerWeek = timesPerWeek.coerceIn(1, 7),
                        colorArgb = colorArgb,
                        icon = existing?.icon ?: "spark",
                        reminderEnabled = reminderEnabled,
                        reminderMinute = reminderMinute,
                        archived = existing?.archived ?: false,
                        archivedAt = existing?.archivedAt,
                        createdAt = existing?.createdAt ?: System.currentTimeMillis(),
                        sortOrder = existing?.sortOrder ?: 0
                    )
                    vm.saveHabit(entity, successMessage = if (isNew) "Habit created" else "Habit updated")
                    onBack()
                },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}

private fun defaultUnit(type: HabitType): String = when (type) {
    HabitType.DURATION -> "min"
    HabitType.REPETITION -> "reps"
    else -> ""
}
