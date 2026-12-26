package com.future.life.ui.life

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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.future.life.data.db.GoalEntity
import com.future.life.domain.DateUtils
import com.future.life.domain.Presets
import com.future.life.ui.FutureViewModel
import com.future.life.ui.components.ChipRow
import com.future.life.ui.components.ColorSwatch
import com.future.life.ui.components.FutureCard
import com.future.life.ui.components.FutureTextField
import com.future.life.ui.components.FutureTopBar
import com.future.life.ui.components.PillChip
import com.future.life.ui.components.PrimaryButton
import com.future.life.ui.components.pickDate
import java.time.LocalDate

@Composable
fun GoalEditorScreen(vm: FutureViewModel, goalId: Long, onBack: () -> Unit) {
    val goals by vm.goals.collectAsStateWithLifecycle()
    val existing = goals.firstOrNull { it.id == goalId }
    val isNew = goalId == 0L
    val context = LocalContext.current
    val today = remember { LocalDate.now() }

    var title by remember(goalId) { mutableStateOf("") }
    var description by remember(goalId) { mutableStateOf("") }
    var category by remember(goalId) { mutableStateOf("Growth") }
    var hasTarget by remember(goalId) { mutableStateOf(false) }
    var targetDate by remember(goalId) { mutableStateOf(today.plusDays(30)) }
    var color by remember(goalId) { mutableStateOf(Color(Presets.artColors.first())) }
    var reminderEnabled by remember(goalId) { mutableStateOf(false) }
    var initialized by remember(goalId) { mutableStateOf(isNew) }

    LaunchedEffect(existing?.id, goalId) {
        if (!initialized && existing != null) {
            title = existing.title
            description = existing.description
            category = existing.category
            if (existing.targetDate != null) {
                hasTarget = true
                targetDate = LocalDate.ofEpochDay(existing.targetDate)
            }
            color = Color(existing.colorArgb)
            reminderEnabled = existing.reminderEnabled
            initialized = true
        }
    }

    if (!initialized) {
        Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
            FutureTopBar(title = "Edit goal", onBack = onBack)
        }
        return
    }

    val valid = title.isNotBlank()

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "top") {
            FutureTopBar(
                title = if (isNew) "New goal" else "Edit goal",
                subtitle = "Name the direction, then take the next step",
                onBack = onBack
            )
        }

        item(key = "basics") {
            FutureCard {
                FutureTextField(value = title, onValueChange = { title = it }, label = "Goal title", placeholder = "e.g. Read 12 books this year")
                Spacer(Modifier.height(10.dp))
                FutureTextField(
                    value = description,
                    onValueChange = { description = it },
                    label = "Why it matters (optional)",
                    placeholder = "What will this make possible?",
                    singleLine = false,
                    minLines = 2
                )
                Spacer(Modifier.height(12.dp))
                Text("CATEGORY", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                ChipRow {
                    Presets.goalCategories.forEach { option ->
                        PillChip(text = option, selected = category == option, onClick = { category = option }, dotColor = Color(Presets.colorForCategory(option)))
                    }
                }
                Spacer(Modifier.height(12.dp))
                Text("COLOUR", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                ChipRow {
                    Presets.artColors.forEach { argb ->
                        ColorSwatch(color = Color(argb), selected = color.toArgb() == argb, onClick = { color = Color(argb) })
                    }
                }
            }
        }

        item(key = "target") {
            FutureCard {
                Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Target date", style = MaterialTheme.typography.titleMedium)
                        Text("Target deadline for this goal", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    Switch(checked = hasTarget, onCheckedChange = {
                        hasTarget = it
                        if (!it) reminderEnabled = false
                    })
                }
                if (hasTarget) {
                    Spacer(Modifier.height(10.dp))
                    Surface(
                        onClick = { pickDate(context, targetDate) { targetDate = it } },
                        shape = MaterialTheme.shapes.small,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer
                    ) {
                        Row(Modifier.padding(horizontal = 14.dp, vertical = 10.dp), verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("${DateUtils.relativeDayLabel(targetDate, today)} · ${DateUtils.formatMediumDate(targetDate)}", style = MaterialTheme.typography.labelLarge)
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text("Remind me", style = MaterialTheme.typography.titleSmall)
                            Text("One reminder at 9:00 AM on the target date", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Switch(checked = reminderEnabled, onCheckedChange = { reminderEnabled = it })
                    }
                    if (reminderEnabled && targetDate.isBefore(today)) {
                        Spacer(Modifier.height(6.dp))
                        Text("This date is in the past, so no reminder will be scheduled.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                    }
                    Spacer(Modifier.height(8.dp))
                    Text(
                        "Reminders fire while the goal is active and are re-armed whenever RIVET opens.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item(key = "progress_note") {
            Surface(
                shape = MaterialTheme.shapes.medium,
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(Modifier.padding(16.dp)) {
                    Text("How progress works", style = MaterialTheme.typography.titleSmall)
                    Spacer(Modifier.height(4.dp))
                    Text(
                        "Add milestones on the goal page and progress is calculated from them automatically. Until then, you can set progress manually with a slider. Reaching 100% marks the goal complete.",
                        style = MaterialTheme.typography.bodySmall
                    )
                }
            }
        }

        item(key = "save") {
            Column {
                PrimaryButton(
                    text = if (isNew) "Create goal" else "Save changes",
                    enabled = valid,
                    onClick = {
                        val base = existing ?: GoalEntity(title = "")
                        val entity = base.copy(
                            title = title.trim(),
                            description = description.trim(),
                            category = category,
                            targetDate = if (hasTarget) targetDate.toEpochDay() else null,
                            colorArgb = color.toArgb(),
                            reminderEnabled = hasTarget && reminderEnabled
                        )
                        vm.saveGoal(entity, successMessage = if (isNew) "Goal added" else "Goal updated")
                        onBack()
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                if (!valid) {
                    Spacer(Modifier.height(6.dp))
                    Text("Give your goal a title to continue.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}
