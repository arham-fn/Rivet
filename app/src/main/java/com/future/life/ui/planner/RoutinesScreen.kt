package com.future.life.ui.planner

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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Delete
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.future.life.data.db.RoutineEntity
import com.future.life.data.db.RoutineItemEntity
import com.future.life.domain.DateUtils
import com.future.life.domain.DayMask
import com.future.life.ui.FutureViewModel
import com.future.life.ui.Routes
import com.future.life.ui.components.CategoryChip
import com.future.life.ui.components.ConfirmDialog
import com.future.life.ui.components.EmptyState
import com.future.life.ui.components.FutureCard
import com.future.life.ui.components.FutureIconButton
import com.future.life.ui.components.FutureTopBar
import com.future.life.ui.components.IconBadge
import com.future.life.ui.components.PillChip
import com.future.life.ui.components.PrimaryButton
import java.time.LocalDate

@Composable
fun RoutinesScreen(vm: FutureViewModel, onBack: () -> Unit, onNavigate: (String) -> Unit) {
    val routines by vm.routines.collectAsStateWithLifecycle()
    val items by vm.routineItems.collectAsStateWithLifecycle()
    val today = remember { LocalDate.now() }
    val todayBit = 1 shl (today.dayOfWeek.value - 1)
    var deleteTarget by remember { mutableStateOf<RoutineEntity?>(null) }

    deleteTarget?.let { routine ->
        ConfirmDialog(
            title = "Delete \"${routine.name}\"?",
            message = "The routine template will be removed. Blocks already placed on your Planner will stay.",
            onConfirm = { vm.deleteRoutine(routine.id) },
            onDismiss = { deleteTarget = null }
        )
    }

    val itemsByRoutine = remember(items) { items.groupBy { it.routineId } }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "top") {
            FutureTopBar(
                title = "Routines",
                subtitle = "Repeatable days, built once",
                onBack = onBack,
                actions = {
                    FutureIconButton(Icons.Rounded.Add, "New routine", onClick = { onNavigate(Routes.routineEdit(0L)) })
                }
            )
        }

        if (routines.isEmpty()) {
            item(key = "empty") {
                FutureCard {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.fillMaxWidth().padding(vertical = 6.dp)) {
                        IconBadge(Icons.Rounded.Repeat, tint = MaterialTheme.colorScheme.primary, size = 56.dp)
                        Spacer(Modifier.height(12.dp))
                        Text("Build a rhythm you can keep", style = MaterialTheme.typography.titleLarge)
                        Spacer(Modifier.height(6.dp))
                        Text(
                            "A routine is a template of time blocks. Apply it to any matching day and it drops into your Planner without overwriting blocks you've already completed.",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                        Spacer(Modifier.height(16.dp))
                        PrimaryButton(
                            text = "Add starter routines",
                            icon = Icons.Rounded.Repeat,
                            onClick = { vm.createStarterRoutines() },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Includes Morning reset, Deep study, and Evening wind-down — edit or delete them freely.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = androidx.compose.ui.text.style.TextAlign.Center
                        )
                    }
                }
            }
            item(key = "empty_create") {
                EmptyState(
                    icon = Icons.Rounded.Add,
                    title = "Or start from scratch",
                    message = "Create a routine with exactly the blocks you want.",
                    actionLabel = "New routine",
                    onAction = { onNavigate(Routes.routineEdit(0L)) }
                )
            }
        } else {
            items(routines) { routine ->
                val routineItems = (itemsByRoutine[routine.id] ?: emptyList()).sortedBy { it.startMinute }
                val totalMinutes = routineItems.sumOf { (it.endMinute - it.startMinute).coerceAtLeast(0) }
                val scheduledToday = routine.daysMask and todayBit != 0
                FutureCard(onClick = { onNavigate(Routes.routineEdit(routine.id)) }) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Surface(shape = MaterialTheme.shapes.small, color = Color(routine.colorArgb), modifier = Modifier.width(5.dp).height(42.dp)) {}
                        Spacer(Modifier.width(12.dp))
                        Column(Modifier.weight(1f)) {
                            Text(routine.name, style = MaterialTheme.typography.titleLarge, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                DayMask.summary(routine.daysMask) + (if (routineItems.isNotEmpty()) " · ${routineItems.size} block${if (routineItems.size == 1) "" else "s"} · ${DateUtils.humanDuration(totalMinutes)}" else " · no blocks yet"),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        FutureIconButton(Icons.Rounded.Edit, "Edit routine", onClick = { onNavigate(Routes.routineEdit(routine.id)) })
                        FutureIconButton(Icons.Rounded.Delete, "Delete routine", tint = MaterialTheme.colorScheme.error, onClick = { deleteTarget = routine })
                    }
                    if (routine.description.isNotBlank()) {
                        Spacer(Modifier.height(8.dp))
                        Text(routine.description, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurface)
                    }
                    if (routineItems.isNotEmpty()) {
                        Spacer(Modifier.height(10.dp))
                        routineItems.take(3).forEach { item ->
                            Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    DateUtils.formatMinuteRange(item.startMinute, item.endMinute),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.width(112.dp),
                                    maxLines = 1
                                )
                                Text(item.title, style = MaterialTheme.typography.bodyMedium, modifier = Modifier.weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis)
                                CategoryChip(item.category, Color(com.future.life.domain.Presets.colorForCategory(item.category)))
                            }
                        }
                        if (routineItems.size > 3) {
                            Text("+${routineItems.size - 3} more", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, modifier = Modifier.padding(start = 112.dp, top = 2.dp))
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (scheduledToday) {
                            PillChip(
                                text = if (routineItems.isEmpty()) "Add blocks first" else "Apply to today",
                                selected = true,
                                leadingIcon = Icons.Rounded.PlayArrow,
                                onClick = { if (routineItems.isNotEmpty()) vm.applyRoutine(routine.id, today) }
                            )
                        } else {
                            Text(
                                "Not scheduled for ${today.dayOfWeek.getDisplayName(java.time.format.TextStyle.FULL, java.util.Locale.getDefault())}",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.weight(1f))
                        if (scheduledToday) {
                            CategoryChip("On today's plan", MaterialTheme.colorScheme.secondary)
                        }
                    }
                }
            }

            item(key = "tip") {
                Surface(
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(Modifier.padding(16.dp)) {
                        Text("How routines work", style = MaterialTheme.typography.titleSmall)
                        Spacer(Modifier.height(4.dp))
                        Text(
                            "Applying a routine copies its blocks onto that date in your Planner. Re-applying refreshes unfinished blocks in place, so completed blocks are never overwritten. You can remove routine blocks for a day from the Planner editor.",
                            style = MaterialTheme.typography.bodySmall
                        )
                    }
                }
            }
        }
    }
}
