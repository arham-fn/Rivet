package com.future.life.ui.focus

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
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
import androidx.compose.material.icons.rounded.AccessTime
import androidx.compose.material.icons.rounded.NotificationsOff
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.future.life.data.prefs.TimerState
import com.future.life.domain.DateUtils
import com.future.life.domain.FocusMode
import com.future.life.domain.Presets
import com.future.life.domain.toLocalDate
import com.future.life.ui.FutureViewModel
import com.future.life.ui.components.CategoryChip
import com.future.life.ui.components.ChipRow
import com.future.life.ui.components.ConfirmDialog
import com.future.life.ui.components.EmptyState
import com.future.life.ui.components.FutureCard
import com.future.life.ui.components.FutureTextField
import com.future.life.ui.components.FutureTopBar
import com.future.life.ui.components.PillChip
import com.future.life.ui.components.PrimaryButton
import com.future.life.ui.components.ProgressRing
import com.future.life.ui.components.SectionHeader
import com.future.life.ui.components.SecondaryButton
import com.future.life.ui.components.SegmentedControl
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.time.LocalDate

@Composable
fun FocusScreen(vm: FutureViewModel, onBack: () -> Unit) {
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val tasks by vm.tasks.collectAsStateWithLifecycle()
    val focusSessions by vm.focusSessions.collectAsStateWithLifecycle()
    val p = prefs
    val context = LocalContext.current

    var mode by remember { mutableStateOf(FocusMode.FOCUS) }
    var label by remember { mutableStateOf("") }
    var category by remember { mutableStateOf("Study") }
    var taskId by remember { mutableStateOf<Long?>(null) }
    var seeded by remember { mutableStateOf(false) }
    var now by remember { mutableStateOf(System.currentTimeMillis()) }
    var showDiscard by remember { mutableStateOf(false) }
    var exactAllowed by remember { mutableStateOf(vm.canScheduleExactAlarms()) }
    val notificationsAllowed = remember {
        Build.VERSION.SDK_INT < 33 ||
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
    }

    LaunchedEffect(p?.focusLabel, p?.focusCategory, p?.focusDurationMin) {
        if (!seeded && p != null) {
            label = p.focusLabel
            category = p.focusCategory
            seeded = true
        }
    }

    val active = p != null && p.timerState != TimerState.IDLE
    val running = p?.timerState == TimerState.RUNNING

    LaunchedEffect(p?.timerState, p?.timerEndAt) {
        if (p?.timerState == TimerState.RUNNING) {
            while (isActive) {
                now = System.currentTimeMillis()
                delay(250)
            }
        } else {
            now = System.currentTimeMillis()
        }
    }

    val remaining = when {
        p == null -> 0
        p.timerState == TimerState.RUNNING -> ((p.timerEndAt - now + 999L) / 1000L).toInt().coerceAtLeast(0)
        p.timerState == TimerState.PAUSED -> p.timerRemainingSec.coerceAtLeast(0)
        else -> 0
    }

    LaunchedEffect(remaining, running) {
        if (running && remaining <= 0) {
            vm.finalizeTimerIfDue()
        }
    }

    LaunchedEffect(p?.timerState) {
        exactAllowed = vm.canScheduleExactAlarms()
    }

    if (showDiscard) {
        ConfirmDialog(
            title = "Discard this session?",
            message = "Nothing will be saved to your focus history.",
            confirmLabel = "Discard",
            onConfirm = {
                showDiscard = false
                vm.discardTimer()
            },
            onDismiss = { showDiscard = false }
        )
    }

    val today = remember { LocalDate.now() }
    val todaySessions = focusSessions.filter { it.mode == FocusMode.FOCUS && it.startedAt.toLocalDate() == today }
    val todayFocusedSeconds = todaySessions.sumOf { it.focusedSeconds.toLong() }
    val activeTaskTitle = p?.timerTaskId?.let { id -> tasks.firstOrNull { it.id == id }?.title }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 6.dp, bottom = 32.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        item(key = "top") {
            FutureTopBar(
                title = "Focus",
                subtitle = "A single task, a quiet timer, a clean finish",
                onBack = onBack
            )
        }

        if (!notificationsAllowed || !exactAllowed) {
            item(key = "alerts") {
                FutureCard(containerColor = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.6f)) {
                    Row(verticalAlignment = Alignment.Top) {
                        androidx.compose.material3.Icon(
                            Icons.Rounded.NotificationsOff,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        Column(Modifier.weight(1f)) {
                            Text("Make sure finishes reach you", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onSecondaryContainer)
                            Spacer(Modifier.height(2.dp))
                            Text(
                                buildString {
                                    if (!notificationsAllowed) append("Notifications are off, so RIVET cannot alert you when a session ends. ")
                                    if (!exactAllowed) append("Exact alarms are not allowed, so reminders may arrive a little late.")
                                },
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer
                            )
                            Spacer(Modifier.height(4.dp))
                            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                                if (!notificationsAllowed) {
                                    TextButton(onClick = {
                                        val intent = Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS)
                                            .putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                                        runCatching { context.startActivity(intent) }
                                    }) { Text("Notification settings") }
                                }
                                if (!exactAllowed) {
                                    TextButton(onClick = {
                                        val intent = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                                            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, Uri.parse("package:${context.packageName}"))
                                        } else {
                                            Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:${context.packageName}"))
                                        }
                                        runCatching { context.startActivity(intent) }
                                    }) { Text("Alarm settings") }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (active && p != null) {
            item(key = "timer") {
                val planned = p.timerPlannedSec.coerceAtLeast(1)
                val progress = ((planned - remaining).toFloat() / planned).coerceIn(0f, 1f)
                val ringColor = when (p.timerMode) {
                    FocusMode.FOCUS -> MaterialTheme.colorScheme.primary
                    FocusMode.SHORT_BREAK -> Color(0xFF3D7C7A)
                    FocusMode.LONG_BREAK -> Color(0xFF7B568A)
                }
                FutureCard {
                    Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(p.timerMode.label, style = MaterialTheme.typography.labelLarge, color = ringColor)
                        Spacer(Modifier.height(14.dp))
                        ProgressRing(progress = progress, modifier = Modifier.size(230.dp), strokeWidth = 14.dp, color = ringColor) {
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    DateUtils.formatTimer(remaining.toLong()),
                                    style = MaterialTheme.typography.displaySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(Modifier.height(4.dp))
                                Text(
                                    if (p.timerMode == FocusMode.FOCUS) "Focusing" else "Recharging",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                        Text(
                            if (p.timerLabel.isNotBlank()) p.timerLabel else p.timerMode.label,
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                        if (activeTaskTitle != null) {
                            Spacer(Modifier.height(2.dp))
                            Text(activeTaskTitle, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, overflow = TextOverflow.Ellipsis)
                        }
                        Spacer(Modifier.height(6.dp))
                        Text(
                            when (p.timerState) {
                                TimerState.RUNNING -> "Ends at ${DateUtils.formatTime(p.timerEndAt)} · ${DateUtils.humanDuration((p.timerPlannedSec + 59) / 60)} planned"
                                TimerState.PAUSED -> "Paused with ${DateUtils.formatTimer(remaining.toLong())} left"
                                else -> ""
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(Modifier.height(16.dp))
                        if (p.timerState == TimerState.PAUSED) {
                            PrimaryButton(text = "Resume", onClick = { vm.resumeTimer() }, modifier = Modifier.fillMaxWidth())
                        } else {
                            PrimaryButton(text = "Pause", onClick = { vm.pauseTimer() }, modifier = Modifier.fillMaxWidth())
                        }
                        Spacer(Modifier.height(8.dp))
                        SecondaryButton(
                            text = "Finish early",
                            icon = Icons.Rounded.Timer,
                            onClick = { vm.finishTimerEarly() },
                            modifier = Modifier.fillMaxWidth()
                        )
                        Spacer(Modifier.height(4.dp))
                        TextButton(onClick = { showDiscard = true }) {
                            Text("Discard session", color = MaterialTheme.colorScheme.error)
                        }
                        Spacer(Modifier.height(2.dp))
                        Text(
                            "Finishing early saves the session only after at least one focused minute. A natural finish records the full planned time.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        } else {
            item(key = "setup") {
                FutureCard {
                    Text("Start a session", style = MaterialTheme.typography.titleMedium)
                    Spacer(Modifier.height(10.dp))
                    SegmentedControl(
                        options = FocusMode.entries.map { it.label },
                        selectedIndex = FocusMode.entries.indexOf(mode),
                        onSelect = { mode = FocusMode.entries[it] }
                    )
                    Spacer(Modifier.height(10.dp))
                    val minutes = when (mode) {
                        FocusMode.FOCUS -> p?.focusDurationMin ?: 25
                        FocusMode.SHORT_BREAK -> p?.shortBreakMin ?: 5
                        FocusMode.LONG_BREAK -> p?.longBreakMin ?: 15
                    }
                    Text(
                        "${DateUtils.humanDuration(minutes)} ${if (mode == FocusMode.FOCUS) "of focus" else "of rest"}. Durations can be changed in Settings.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    if (mode == FocusMode.FOCUS) {
                        Spacer(Modifier.height(12.dp))
                        FutureTextField(value = label, onValueChange = { label = it }, label = "What are you focusing on?", placeholder = "e.g. Review chapter 4")
                        Spacer(Modifier.height(10.dp))
                        Text("CATEGORY", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.height(6.dp))
                        ChipRow {
                            Presets.focusCategories.forEach { option ->
                                PillChip(text = option, selected = category == option, onClick = { category = option })
                            }
                        }
                        val activeTasks = tasks.filter { !it.completed && !it.archived }
                        if (activeTasks.isNotEmpty()) {
                            Spacer(Modifier.height(10.dp))
                            Text("LINK A TASK (OPTIONAL)", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            Spacer(Modifier.height(6.dp))
                            ChipRow {
                                activeTasks.take(12).forEach { task ->
                                    PillChip(
                                        text = task.title,
                                        selected = taskId == task.id,
                                        onClick = {
                                            taskId = if (taskId == task.id) null else task.id
                                            if (taskId == task.id && label.isBlank()) label = task.title
                                        }
                                    )
                                }
                            }
                        }
                    } else {
                        Spacer(Modifier.height(8.dp))
                        Text(
                            "Breaks are meant for stepping away: water, a stretch, a look out the window.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.height(14.dp))
                    PrimaryButton(
                        text = when (mode) {
                            FocusMode.FOCUS -> "Begin focus"
                            FocusMode.SHORT_BREAK -> "Start short break"
                            FocusMode.LONG_BREAK -> "Start long break"
                        },
                        icon = Icons.Rounded.AccessTime,
                        onClick = {
                            vm.startTimer(
                                mode = mode,
                                taskId = if (mode == FocusMode.FOCUS) taskId else null,
                                labelOverride = if (mode == FocusMode.FOCUS) label else null,
                                categoryOverride = if (mode == FocusMode.FOCUS) category else null,
                                persistDefaults = mode == FocusMode.FOCUS
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        item(key = "today_summary") {
            FutureCard(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("Today", style = MaterialTheme.typography.titleSmall, color = MaterialTheme.colorScheme.onPrimaryContainer)
                        Text(
                            if (todaySessions.isEmpty()) "No focus sessions yet today" else "${DateUtils.humanDurationFromSeconds(todayFocusedSeconds)} across ${todaySessions.size} session${if (todaySessions.size == 1) "" else "s"}",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onPrimaryContainer
                        )
                    }
                }
            }
        }

        item(key = "history_header") {
            SectionHeader(
                title = "Recent sessions",
                subtitle = when {
                    focusSessions.isEmpty() -> "Finished sessions appear here"
                    focusSessions.size > 12 -> "Latest 12 of ${focusSessions.size}"
                    else -> "${focusSessions.size} recorded"
                }
            )
        }

        if (focusSessions.isEmpty()) {
            item(key = "history_empty") {
                EmptyState(
                    icon = Icons.Rounded.Timer,
                    title = "Nothing here yet",
                    message = "Start a focus session above. Completed and early-finished sessions (over a minute) will be listed here with their times."
                )
            }
        } else {
            val recent = focusSessions.sortedByDescending { it.startedAt }.take(12)
            items(recent.size, key = { "focus_${recent[it].id}" }) { index ->
                val session = recent[index]
                FutureCard(contentPadding = PaddingValues(14.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                session.label.ifBlank { session.mode.label },
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Spacer(Modifier.height(3.dp))
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                CategoryChip(text = session.mode.label, color = if (session.mode == FocusMode.FOCUS) MaterialTheme.colorScheme.primary else Color(0xFF3D7C7A))
                                Spacer(Modifier.width(6.dp))
                                if (session.mode == FocusMode.FOCUS) {
                                    CategoryChip(text = session.category, color = Color(Presets.colorForCategory(session.category)))
                                }
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "${DateUtils.relativeDayLabel(session.startedAt.toLocalDate(), today)} · ${DateUtils.formatTime(session.startedAt)}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Column(horizontalAlignment = Alignment.End) {
                            Text(
                                DateUtils.humanDurationFromSeconds(session.focusedSeconds.toLong()),
                                style = MaterialTheme.typography.titleMedium,
                                color = if (session.completed) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
                            )
                            Text(
                                if (session.completed) "Completed" else "Ended early",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }
    }
}
