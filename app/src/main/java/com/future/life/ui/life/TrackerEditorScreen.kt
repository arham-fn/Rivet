package com.future.life.ui.life

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.text.KeyboardOptions
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.future.life.data.db.TrackerEntity
import com.future.life.domain.Presets
import com.future.life.domain.TrackerFrequency
import com.future.life.ui.FutureViewModel
import com.future.life.ui.components.ChipRow
import com.future.life.ui.components.ColorSwatch
import com.future.life.ui.components.FutureCard
import com.future.life.ui.components.FutureTextField
import com.future.life.ui.components.FutureTopBar
import com.future.life.ui.components.PillChip
import com.future.life.ui.components.PrimaryButton
import com.future.life.ui.components.SegmentedControl

@Composable
fun TrackerEditorScreen(vm: FutureViewModel, trackerId: Long, onBack: () -> Unit) {
    val trackers by vm.trackers.collectAsStateWithLifecycle()
    val existing = trackers.firstOrNull { it.id == trackerId }
    val isNew = trackerId == 0L

    var name by remember(trackerId) { mutableStateOf("") }
    var unit by remember(trackerId) { mutableStateOf("") }
    var targetText by remember(trackerId) { mutableStateOf("1") }
    var frequency by remember(trackerId) { mutableStateOf(TrackerFrequency.DAILY) }
    var color by remember(trackerId) { mutableStateOf(Color(Presets.artColors[5])) }
    var initialized by remember(trackerId) { mutableStateOf(isNew) }

    LaunchedEffect(existing?.id, trackerId) {
        if (!initialized && existing != null) {
            name = existing.name
            unit = existing.unit
            targetText = com.future.life.domain.HabitMath.formatValue(existing.targetValue)
            frequency = existing.frequency
            color = Color(existing.colorArgb)
            initialized = true
        }
    }

    if (!initialized) {
        Column(Modifier.fillMaxSize().padding(horizontal = 20.dp)) {
            FutureTopBar(title = "Edit tracker", onBack = onBack)
        }
        return
    }

    val target = targetText.trim().replace(',', '.').toDoubleOrNull()
    val valid = name.isNotBlank() && target != null && target > 0.0

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "top") {
            FutureTopBar(
                title = if (isNew) "New tracker" else "Edit tracker",
                subtitle = "Notice what matters, one number at a time",
                onBack = onBack
            )
        }

        item(key = "basics") {
            FutureCard {
                FutureTextField(value = name, onValueChange = { name = it }, label = "Tracker name", placeholder = "e.g. Water, Sleep, Reading")
                Spacer(Modifier.height(10.dp))
                FutureTextField(value = unit, onValueChange = { unit = it }, label = "Unit (optional)", placeholder = "e.g. glasses, hours, pages")
                Spacer(Modifier.height(10.dp))
                FutureTextField(
                    value = targetText,
                    onValueChange = { targetText = it },
                    label = "Target per period",
                    placeholder = "e.g. 8",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    isError = targetText.isNotBlank() && (target == null || target <= 0.0),
                    supportingText = if (targetText.isNotBlank() && (target == null || target <= 0.0)) "Enter a number greater than 0" else null
                )
                Spacer(Modifier.height(12.dp))
                Text("PERIOD", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(8.dp))
                SegmentedControl(
                    options = TrackerFrequency.entries.map { it.label },
                    selectedIndex = TrackerFrequency.entries.indexOf(frequency),
                    onSelect = { frequency = TrackerFrequency.entries[it] }
                )
                Spacer(Modifier.height(12.dp))
                Text("COLOUR", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.height(6.dp))
                ChipRow {
                    Presets.artColors.forEach { argb ->
                        ColorSwatch(color = Color(argb), selected = color.toArgb() == argb, onClick = { color = Color(argb) })
                    }
                }
                Spacer(Modifier.height(12.dp))
                FutureCard(
                    containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f),
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Text(
                        "Each day keeps one entry. Period totals reset automatically on the next day, week, or month. Archived trackers keep their history.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                }
            }
        }

        item(key = "save") {
            Column {
                PrimaryButton(
                    text = if (isNew) "Create tracker" else "Save changes",
                    enabled = valid,
                    onClick = {
                        val value = target ?: return@PrimaryButton
                        val base = existing ?: TrackerEntity(name = "")
                        vm.saveTracker(
                            base.copy(
                                name = name.trim(),
                                unit = unit.trim(),
                                targetValue = value,
                                frequency = frequency,
                                colorArgb = color.toArgb()
                            ),
                            successMessage = if (isNew) "Tracker added" else "Tracker updated"
                        )
                        onBack()
                    },
                    modifier = Modifier.fillMaxWidth()
                )
                if (!valid) {
                    Spacer(Modifier.height(6.dp))
                    Text("Add a name and a positive target to continue.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.error)
                }
            }
        }
    }
}
