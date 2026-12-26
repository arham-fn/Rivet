package com.future.life.ui.planner

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.future.life.data.db.RoutineEntity
import com.future.life.data.db.RoutineItemEntity
import com.future.life.domain.DateUtils
import com.future.life.domain.DayMask
import com.future.life.domain.Presets
import com.future.life.ui.FutureViewModel
import com.future.life.ui.components.CategoryChip
import com.future.life.ui.components.ChipRow
import com.future.life.ui.components.ColorSwatch
import com.future.life.ui.components.ConfirmDialog
import com.future.life.ui.components.FutureCard
import com.future.life.ui.components.FutureIconButton
import com.future.life.ui.components.FutureTextField
import com.future.life.ui.components.FutureTopBar
import com.future.life.ui.components.PillChip
import com.future.life.ui.components.PrimaryButton
import com.future.life.ui.components.SecondaryButton
import com.future.life.ui.components.showTimePicker
import java.time.LocalDate

private data class DraftItem(
    val id: Long = 0,
    val title: String,
    val startMinute: Int,
    val endMinute: Int,
    val category: String,
    val linkedHabitId: Long? = null
)

@Composable
fun RoutineEditorScreen(vm: FutureViewModel, routineId: Long, onBack: () -> Unit) {
    val routines by vm.routines.collectAsStateWithLifecycle()
    val allItems by vm.routineItems.collectAsStateWithLifecycle()
    val habits by vm.habits.collectAsStateWithLifecycle()
    val existing = routines.firstOrNull { it.id == routineId }
    val isNew = routineId == 0L
    val context = LocalContext.current

    var name by remember(routineId) { mutableStateOf("") }
    var description by remember(routineId) { mutableStateOf("") }
    var daysMask by remember(routineId) { mutableIntStateOf(DayMask.ALL) }
    var color by remember(routineId) { mutableStateOf(Color(Presets.artColors.first())) }
    val drafts = remember(routineId) { mutableStateListOf<DraftItem>() }
    var initialized by remember(routineId) { mutableStateOf(isNew) }
    var editIndex by remember(routineId) { mutableStateOf<Int?>(null) }
    var itemTitle by remember(routineId) { mutableStateOf("") }
    var itemStart by remember(routineId) { mutableIntStateOf(9 * 60) }
    var itemEnd by remember(routineId) { mutableIntStateOf(10 * 60) }
    var itemCategory by remember(routineId) { mutableStateOf("Personal") }
    var itemHabitId by remember(routineId) { mutableStateOf<Long?>(null) }
    var showDelete by remember { mutableStateOf(false) }

    LaunchedEffect(existing?.id, routineId) {
        if (!initialized && existing != null) {
            name = existing.name
            description = existing.description
            daysMask = existing.daysMask
            color = Color(existing.colorArgb)
            drafts.clear()
            allItems.filter { it.routineId == routineId }.sortedBy { it.startMinute }.forEach { item ->
                drafts.add(DraftItem(item.id, item.title, item.startMinute, item.endMinute, item.category, item.linkedHabitId))
            }
            initialized = true
        }
    }

    if (!initialized) {
        Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
            FutureTopBar(title = "Edit routine", onBack = onBack)
        }
        return
    }

    if (showDelete && existing != null) {
        ConfirmDialog(
            title = "Delete \"${existing.name}\"?",
            message = "The routine template will be removed. Blocks already placed on your Planner will stay.",
            onConfirm = {
                vm.deleteRoutine(existing.id)
                onBack()
            },
            onDismiss = { showDelete = false }
        )
    }

    val activeHabits = habits.filter { !it.archived }
    val canSave = name.isNotBlank() && daysMask != 0
    val itemValid = itemTitle.isNotBlank() && itemEnd > itemStart

    fun openEditor(index: Int) {
        editIndex = index
        if (index == -1) {
            val suggestedStart = drafts.maxOfOrNull { it.endMinute }?.coerceAtMost(22 * 60) ?: (9 * 60)
            itemTitle = ""
            itemStart = suggestedStart
            itemEnd = (suggestedStart + 60).coerceAtMost(1439)
            itemCategory = "Personal"
            itemHabitId = null
        } else {
            val d = drafts[index]
            itemTitle = d.title
            itemStart = d.startMinute
            itemEnd = d.endMinute
            itemCategory = d.category
            itemHabitId = d.linkedHabitId
        }
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "top") {
            FutureTopBar(
                title = if (isNew) "New routine" else "Edit routine",
                subtitle = "A template you can drop onto any matching day",
                onBack = onBack
            )
        }

        item(key = "details") {
            FutureCard {
                FutureTextField(value = name, onValueChange = { name = it }, label = "Routine name", placeholder = "e.g. Slow morning")
                Spacer(Modifier.height(10.dp))
                FutureTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = "Description (optional)",
                    placeholder = "What is this routine for?",
                    singleLine = false,
                    minLines = 2
                )
                Spacer(Modifier.height(14.dp))
                Text("WHICH DAYS?", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                ChipRow {
                    DayMask.weekdays.forEach { (label, bit) ->
                        PillChip(
                            text = label,
                            selected = daysMask and bit != 0,
                            onClick = { daysMask = if (daysMask and bit != 0) daysMask and bit.inv() else daysMask or bit }
                        )
                    }
                }
                Spacer(Modifier.height(8.dp))
                ChipRow {
                    PillChip(text = "Every day", selected = daysMask == DayMask.ALL, onClick = { daysMask = DayMask.ALL })
                    PillChip(text = "Weekdays", selected = daysMask == 31, onClick = { daysMask = 31 })
                    PillChip(text = "Weekends", selected = daysMask == 96, onClick = { daysMask = 96 })
                }
                if (daysMask == 0) {
                    Spacer(Modifier.height(6.dp))
                    Text("Pick at least one day for this routine.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
                Spacer(Modifier.height(14.dp))
                Text("COLOUR", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                ChipRow {
                    Presets.artColors.forEach { argb ->
                        val option = Color(argb)
                        ColorSwatch(color = option, selected = color.toArgb() == argb, onClick = { color = option })
                    }
                }
            }
        }

        item(key = "items_header") {
            Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Column(Modifier.weight(1f)) {
                    Text("Blocks", style = MaterialTheme.typography.titleLarge)
                    Text(
                        if (drafts.isEmpty()) "Add the time blocks this routine places on your day" else "${drafts.size} block${if (drafts.size == 1) "" else "s"} · ${DateUtils.humanDuration(drafts.sumOf { (it.endMinute - it.startMinute).coerceAtLeast(0) })}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                PillChip(text = "Add block", selected = true, leadingIcon = Icons.Rounded.Add, onClick = { openEditor(-1) })
            }
        }

        if (editIndex != null) {
            item(key = "item_editor") {
                FutureCard(containerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.45f)) {
                    Text(if (editIndex == -1) "New block" else "Edit block", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    FutureTextField(value = itemTitle, onValueChange = { itemTitle = it }, label = "Block title", placeholder = "e.g. Review notes")
                    Spacer(Modifier.height(10.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Surface(
                            onClick = {
                                showTimePicker(context, itemStart) { picked ->
                                    itemStart = picked
                                    if (itemEnd <= picked) itemEnd = (picked + 60).coerceAtMost(1439)
                                }
                            },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(Modifier.padding(horizontal = 12.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(6.dp))
                                Column {
                                    Text("STARTS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(DateUtils.formatMinuteOfDay(itemStart), style = MaterialTheme.typography.titleSmall)
                                }
                            }
                        }
                        Surface(
                            onClick = {
                                showTimePicker(context, if (itemEnd >= 1440) 0 else itemEnd) { picked ->
                                    itemEnd = if (picked == 0) 1440 else picked
                                }
                            },
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surface,
                            contentColor = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        ) {
                            Row(Modifier.padding(horizontal = 12.dp, vertical = 9.dp), verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Schedule, contentDescription = null, modifier = Modifier.size(15.dp))
                                Spacer(Modifier.width(6.dp))
                                Column {
                                    Text("ENDS", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    Text(DateUtils.formatMinuteOfDay(itemEnd), style = MaterialTheme.typography.titleSmall)
                                }
                            }
                        }
                    }
                    if (itemEnd <= itemStart) {
                        Spacer(Modifier.height(6.dp))
                        Text("The end time must be after the start time. Pick 12:00 AM for midnight.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("CATEGORY", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(6.dp))
                    ChipRow {
                        Presets.activityCategories.forEach { option ->
                            PillChip(text = option, selected = itemCategory == option, onClick = { itemCategory = option })
                        }
                    }
                    Spacer(Modifier.height(10.dp))
                    Text("LINK A HABIT (OPTIONAL)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    Spacer(Modifier.height(6.dp))
                    ChipRow {
                        PillChip(text = "None", selected = itemHabitId == null, onClick = { itemHabitId = null })
                        activeHabits.forEach { habit ->
                            PillChip(text = habit.name, selected = itemHabitId == habit.id, onClick = { itemHabitId = habit.id })
                        }
                    }
                    if (activeHabits.isEmpty()) {
                        Spacer(Modifier.height(4.dp))
                        Text("Create a habit to link it to routine blocks.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        SecondaryButton(text = "Cancel", onClick = { editIndex = null }, modifier = Modifier.weight(1f))
                        PrimaryButton(
                            text = if (editIndex == -1) "Add block" else "Update block",
                            enabled = itemValid,
                            onClick = {
                                val idx = editIndex ?: -1
                                val draft = if (idx == -1) {
                                    DraftItem(id = 0, title = itemTitle.trim(), startMinute = itemStart, endMinute = itemEnd, category = itemCategory, linkedHabitId = itemHabitId)
                                } else {
                                    drafts[idx].copy(title = itemTitle.trim(), startMinute = itemStart, endMinute = itemEnd, category = itemCategory, linkedHabitId = itemHabitId)
                                }
                                if (idx == -1) drafts.add(draft) else drafts[idx] = draft
                                val sorted = drafts.sortedBy { it.startMinute }.toList()
                                drafts.clear()
                                drafts.addAll(sorted)
                                editIndex = null
                            },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }

        if (drafts.isEmpty() && editIndex == null) {
            item(key = "no_items") {
                FutureCard {
                    Text(
                        "No blocks yet. A routine can hold as many blocks as you like — each one becomes a checkbox on your Planner.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(10.dp))
                    PillChip(text = "Add first block", selected = true, leadingIcon = Icons.Rounded.Add, onClick = { openEditor(-1) })
                }
            }
        } else {
            items(drafts.size, key = { index -> "draft_${drafts[index].id}_$index" }) { index ->
                val draft = drafts[index]
                val linkedHabit = activeHabits.firstOrNull { it.id == draft.linkedHabitId }
                FutureCard(contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp), onClick = { openEditor(index) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(draft.title, style = MaterialTheme.typography.titleMedium, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Spacer(Modifier.height(2.dp))
                            Text(
                                DateUtils.formatMinuteRange(draft.startMinute, draft.endMinute) + (linkedHabit?.let { " · ${it.name}" } ?: ""),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(6.dp))
                            CategoryChip(draft.category, Color(Presets.colorForCategory(draft.category)))
                        }
                        FutureIconButton(Icons.Rounded.Edit, "Edit block", onClick = { openEditor(index) })
                        FutureIconButton(Icons.Rounded.Delete, "Remove block", tint = MaterialTheme.colorScheme.error, onClick = {
                            drafts.removeAt(index)
                            if (editIndex == index) editIndex = null
                        })
                    }
                }
            }
        }

        item(key = "save") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                PrimaryButton(
                    text = if (isNew) "Create routine" else "Save changes",
                    icon = Icons.Rounded.Repeat,
                    enabled = canSave,
                    onClick = {
                        val base = existing ?: RoutineEntity(name = "")
                        val entity = base.copy(
                            name = name.trim(),
                            description = description.trim(),
                            daysMask = daysMask,
                            colorArgb = color.toArgb()
                        )
                        val entities = drafts.mapIndexed { idx, d ->
                            RoutineItemEntity(
                                id = d.id,
                                routineId = routineId,
                                title = d.title.trim(),
                                startMinute = d.startMinute,
                                endMinute = d.endMinute,
                                category = d.category,
                                linkedHabitId = d.linkedHabitId,
                                sortOrder = idx
                            )
                        }
                        vm.saveRoutine(entity, entities)
                        onBack()
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                if (!canSave) {
                    Text(
                        when {
                            name.isBlank() -> "Give the routine a name to continue."
                            else -> "Choose at least one day for this routine."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error
                    )
                }
                if (existing != null) {
                    SecondaryButton(
                        text = "Delete routine",
                        icon = Icons.Rounded.Delete,
                        contentColor = MaterialTheme.colorScheme.error,
                        onClick = { showDelete = true },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }
    }
}
