package com.future.life.ui.home

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.pulltorefresh.PullToRefreshBox
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.future.life.data.db.TaskEntity
import com.future.life.domain.AliyaDialogue
import com.future.life.domain.AliyaEmotion
import com.future.life.domain.AliyaFace
import com.future.life.domain.AliyaPersonality
import com.future.life.domain.ConsistencySnapshot
import com.future.life.domain.DashboardEvent
import com.future.life.domain.DashboardInsight
import com.future.life.domain.DashboardState
import com.future.life.domain.DateUtils
import com.future.life.domain.HeatDay
import com.future.life.domain.LifeLogSeries
import com.future.life.domain.MascotMood
import com.future.life.domain.NextAction
import com.future.life.domain.NextActionKind
import com.future.life.domain.Presets
import com.future.life.domain.Priority
import com.future.life.domain.RealitySnapshot
import com.future.life.domain.RealityWindow
import com.future.life.domain.RecoveryStep
import com.future.life.domain.TodaySnapshot
import com.future.life.domain.toLocalDate
import com.future.life.ui.FutureViewModel
import com.future.life.ui.Routes
import com.future.life.ui.aliya.AliyaAvatar
import com.future.life.ui.aliya.AliyaChatSheet
import com.future.life.ui.components.BarChart
import com.future.life.ui.components.FutureCheckbox
import com.future.life.ui.components.FutureIconButton
import com.future.life.ui.components.RollingCounter
import com.future.life.ui.components.SecondaryButton
import com.future.life.ui.components.SwipeActionRow
import com.future.life.ui.components.futureSharedElement
import com.future.life.ui.components.springPressScale
import com.future.life.ui.components.staggeredEntrance
import com.future.life.ui.theme.FutureMotion
import com.future.life.ui.theme.FutureRadii
import com.future.life.ui.theme.FutureSpacing
import com.future.life.ui.theme.LocalFutureChartColors
import com.future.life.ui.theme.LocalFutureIsDark
import com.future.life.ui.theme.LocalFutureOneHanded
import com.future.life.ui.theme.LocalFutureReducedMotion
import com.future.life.ui.theme.contrastOn
import com.future.life.ui.theme.ensureContrast
import com.future.life.ui.theme.hardOffsetShadow
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeScreen(vm: FutureViewModel, onNavigate: (String) -> Unit) {
    val state by vm.dashboard.collectAsStateWithLifecycle()
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val allTasks by vm.tasks.collectAsStateWithLifecycle()
    val name = prefs?.userName?.trim().orEmpty()
    val today = if (state.loaded) state.today else LocalDate.now()
    val zone = ZoneId.systemDefault()
    var entrancePlayed by rememberSaveable { mutableStateOf(false) }
    LaunchedEffect(Unit) { entrancePlayed = true }
    val openTasks = remember(allTasks, today) {
        allTasks
            .filter { !it.archived && !it.completed }
            .sortedWith(
                compareBy<TaskEntity>(
                    { task ->
                        val due = task.dueAt?.toLocalDate(zone)
                        when {
                            due != null && due.isBefore(today) -> 0
                            due == today -> 1
                            due != null -> 2
                            else -> 3
                        }
                    },
                    { task ->
                        when (task.priority) {
                            Priority.URGENT -> 0
                            Priority.HIGH -> 1
                            Priority.MEDIUM -> 2
                            Priority.LOW -> 3
                            Priority.NONE -> 4
                        }
                    },
                    { it.dueAt ?: Long.MAX_VALUE },
                    { it.id }
                )
            )
    }

    val oneHanded = LocalFutureOneHanded.current
    val scope = rememberCoroutineScope()
    var refreshing by remember { mutableStateOf(false) }
    var aliyaOpen by remember { mutableStateOf(false) }
    var bubbleDismissed by rememberSaveable { mutableStateOf(false) }

    val aliyaName = prefs?.aliyaName ?: "Aliya"
    val aliyaFace = runCatching { AliyaFace.valueOf(prefs?.aliyaFace ?: "ORIGINAL") }.getOrDefault(AliyaFace.ORIGINAL)
    val aliyaPersonality = runCatching { AliyaPersonality.valueOf(prefs?.aliyaPersonality ?: "TSUNDERE") }.getOrDefault(AliyaPersonality.TSUNDERE)
    val aliyaMood = runCatching { AliyaEmotion.valueOf(prefs?.aliyaMood ?: "NEUTRAL") }.getOrDefault(AliyaEmotion.NEUTRAL)
    val overdueCount = openTasks.count { it.dueAt?.toLocalDate(zone)?.isBefore(today) == true }
    val currentHour = remember { LocalTime.now().hour }
    val proactiveText = remember(aliyaPersonality, overdueCount, currentHour) {
        AliyaDialogue.proactiveLine(aliyaPersonality, overdueCount, currentHour)
    }

    LaunchedEffect(state.loaded, overdueCount, openTasks.size, currentHour) {
        if (!state.loaded) return@LaunchedEffect
        val habitsDone = state.todaySnapshot?.habitsDone ?: 0
        val habitsDue = state.todaySnapshot?.habitsDue ?: 0
        val allHabitsDone = habitsDue > 0 && habitsDone >= habitsDue
        val autoMood = when {
            currentHour in 0..4 -> AliyaEmotion.SLEEPY
            overdueCount >= 4 -> AliyaEmotion.IRRITATED
            overdueCount in 2..3 -> AliyaEmotion.ANNOYED
            overdueCount == 1 -> AliyaEmotion.WORRIED
            openTasks.isEmpty() && allHabitsDone && currentHour >= 20 -> AliyaEmotion.QUIETLY_SATISFIED
            openTasks.isEmpty() && allHabitsDone -> AliyaEmotion.PROUD
            currentHour in 5..11 && openTasks.size >= 5 -> AliyaEmotion.DETERMINED
            allHabitsDone -> AliyaEmotion.EXCITED
            else -> null
        }
        if (autoMood != null && autoMood != aliyaMood) {
            vm.setAliyaMood(autoMood.name)
        }
    }

    if (aliyaOpen) {
        val contextSummary = buildString {
            appendLine("Companion name: $aliyaName")
            appendLine("Personality: ${aliyaPersonality.systemPromptHint}")
            appendLine("Date: $today")
            appendLine("Open tasks: ${openTasks.size} (overdue: $overdueCount)")
            openTasks.take(8).forEach { t ->
                appendLine("- [${t.priority}] ${t.title}")
            }
            state.todaySnapshot?.let { snap ->
                appendLine("Habits: ${snap.habitsDone}/${snap.habitsDue} done today")
                appendLine("Time blocks remaining: ${snap.blocksRemaining}")
            }
        }
        AliyaChatSheet(
            apiKey = prefs?.geminiApiKey.orEmpty(),
            model = prefs?.geminiModel ?: "gemini-3.5-flash-lite",
            contextSummary = contextSummary,
            initialEmotion = aliyaMood,
            onMoodChange = { vm.setAliyaMood(it.name) },
            onDismiss = { aliyaOpen = false }
        )
    }

    PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = {
            refreshing = true
            vm.onAppForeground()
            scope.launch {
                delay(280L)
                refreshing = false
            }
        },
        modifier = Modifier.fillMaxSize()
    ) {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = FutureSpacing.gutter,
                end = FutureSpacing.gutter,
                top = if (oneHanded) 72.dp else 6.dp,
                bottom = FutureSpacing.bottomClearance
            ),
            verticalArrangement = Arrangement.spacedBy(FutureSpacing.sectionGap())
        ) {
        item(key = "header") {
            DashboardHeader(
                today = today,
                aliyaName = aliyaName,
                aliyaFace = aliyaFace,
                aliyaMood = aliyaMood,
                proactiveMessage = if (prefs?.aliyaProactiveEnabled == true && !bubbleDismissed) proactiveText else null,
                onDismissBubble = { bubbleDismissed = true },
                onAliya = { aliyaOpen = true },
                onSearch = { onNavigate(Routes.SEARCH) },
                onSettings = { onNavigate(Routes.SETTINGS) }
            )
        }

        if (!state.loaded) {
            item(key = "loading") {
                BoardCard(index = "00", title = "Reading the room") {
                    Text(
                        "Getting today's board ready.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            val s = state
            item(key = "hero") {
                BentoTopDeck(
                    tasks = allTasks,
                    todaySnapshot = s.todaySnapshot,
                    today = s.today,
                    zone = zone,
                    onTasks = { onNavigate(Routes.TASKS) },
                    onHabits = { onNavigate(Routes.HABITS) },
                    onPlanner = { onNavigate(Routes.PLANNER) }
                )
            }
            item(key = "next_op") {
                HeroCard(
                    state = s,
                    name = name,
                    onComplete = { action ->
                        when (action.kind) {
                            NextActionKind.TASK -> action.task?.let { vm.toggleTask(it) }
                            NextActionKind.HABIT -> action.habit?.let { vm.toggleHabit(it, s.today) }
                            NextActionKind.ACTIVITY -> action.activity?.let { vm.toggleActivity(it) }
                            NextActionKind.NONE -> Unit
                        }
                    },
                    onOpen = { action ->
                        when (action.kind) {
                            NextActionKind.TASK -> action.task?.let { onNavigate(Routes.task(it.id)) }
                            NextActionKind.HABIT -> action.habit?.let { onNavigate(Routes.habit(it.id)) }
                            NextActionKind.ACTIVITY -> onNavigate(Routes.PLANNER)
                            NextActionKind.NONE -> Unit
                        }
                    },
                    onAddTask = { onNavigate(Routes.taskEdit(0L)) },
                    onPlan = { onNavigate(Routes.PLANNER) }
                )
            }
            s.todaySnapshot?.let { snapshot ->
                item(key = "today") {
                    Box(Modifier.staggeredEntrance(1, entrancePlayed)) {
                        TodayModule(
                            snapshot = snapshot,
                            today = s.today,
                            zone = zone,
                            onPlanner = { onNavigate(Routes.PLANNER) }
                        )
                    }
                }
            }
            item(key = "tasks_front") {
                Box(Modifier.staggeredEntrance(2, entrancePlayed)) {
                    TasksBoardModule(
                        tasks = openTasks,
                        today = s.today,
                        zone = zone,
                        onToggle = {
                            if (!it.completed) {
                                val nextMood = if (openTasks.size <= 1) AliyaEmotion.PROUD else AliyaEmotion.HAPPY
                                vm.setAliyaMood(nextMood.name)
                            }
                            vm.toggleTask(it)
                        },
                        onSnoozeTomorrow = { task ->
                            vm.setAliyaMood(AliyaEmotion.SUSPICIOUS.name)
                            val tomorrow9am = java.time.LocalDateTime.of(s.today.plusDays(1), LocalTime.of(9, 0))
                                .atZone(zone).toInstant().toEpochMilli()
                            vm.snoozeTask(task, tomorrow9am, newDueHasTime = false, label = "Moved to tomorrow")
                        },
                        onOpenTask = { onNavigate(Routes.task(it.id)) },
                        onAllTasks = { onNavigate(Routes.TASKS) },
                        onAddTask = { onNavigate(Routes.taskEdit(0L)) }
                    )
                }
            }
            item(key = "telemetry") {
                Box(Modifier.staggeredEntrance(3, entrancePlayed)) {
                    TelemetryModule(
                        tasks = allTasks,
                        consistency = s.consistency,
                        today = s.today,
                        zone = zone,
                        onInsights = { onNavigate(Routes.INSIGHTS) },
                        onTasks = { onNavigate(Routes.TASKS) }
                    )
                }
            }
            s.consistency?.let { consistency ->
                item(key = "consistency") {
                    ConsistencyModule(
                        snapshot = consistency,
                        onInsights = { onNavigate(Routes.INSIGHTS) }
                    )
                }
            }
            s.reality?.let { reality ->
                item(key = "reality") {
                    RealityModule(reality)
                }
            }
            s.lifeLog?.let { lifeLog ->
                item(key = "life_log") {
                    LifeLogModule(
                        series = lifeLog,
                        onOpen = { onNavigate(Routes.LIFE) }
                    )
                }
            }
            s.insight?.let { insight ->
                item(key = "insight") {
                    InsightModule(
                        insight = insight,
                        onAllInsights = { onNavigate(Routes.INSIGHTS) }
                    )
                }
            }
        }

        item(key = "footer") {
            Row(
                modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(13.dp)
                )
                Spacer(Modifier.width(6.dp))
                Text(
                    "Private & offline · saved only on this device",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
    }
}

@Composable
private fun DashboardHeader(
    today: LocalDate,
    aliyaName: String,
    aliyaFace: AliyaFace,
    aliyaMood: AliyaEmotion,
    proactiveMessage: String?,
    onDismissBubble: () -> Unit,
    onAliya: () -> Unit,
    onSearch: () -> Unit,
    onSettings: () -> Unit
) {
    Column(Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            AliyaAvatar(
                emotion = aliyaMood,
                face = aliyaFace,
                accent = MaterialTheme.colorScheme.primary,
                casing = MaterialTheme.colorScheme.surfaceVariant,
                visor = MaterialTheme.colorScheme.background,
                border = MaterialTheme.colorScheme.outline,
                size = 46.dp,
                onClick = onAliya
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    DateUtils.formatFullDate(today).uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    letterSpacing = 1.5.sp,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    aliyaName.uppercase(),
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 1.dp)
                )
            }
            FutureIconButton(
                icon = Icons.Rounded.Search,
                contentDescription = "Search",
                onClick = onSearch
            )
            FutureIconButton(
                icon = Icons.Rounded.Settings,
                contentDescription = "Settings",
                onClick = onSettings
            )
        }
        if (proactiveMessage != null) {
            Spacer(Modifier.height(8.dp))
            Surface(
                onClick = onAliya,
                shape = RoundedCornerShape(FutureRadii.card),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f)),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        proactiveMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        "×",
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .clickable { onDismissBubble() }
                            .padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun HeroCard(
    state: DashboardState,
    name: String,
    onComplete: (NextAction) -> Unit,
    onOpen: (NextAction) -> Unit,
    onAddTask: () -> Unit,
    onPlan: () -> Unit
) {
    val dark = LocalFutureIsDark.current
    val heroBg = if (dark) MaterialTheme.colorScheme.surfaceContainerHigh else MaterialTheme.colorScheme.inverseSurface
    val heroFg = if (dark) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.inverseOnSurface
    val accent = ensureContrast(MaterialTheme.colorScheme.primary, heroBg, 4.5f, dark)
    val onAccent = contrastOn(accent)
    val shape = RoundedCornerShape(8.dp)
    val action = state.hero
    val persona = state.persona
    val statusTag = when {
        action == null || action.kind == NextActionKind.NONE -> "READY"
        else -> "ACTIVE OP"
    }
    val greetingLine = if (action == null || action.kind == NextActionKind.NONE) {
        if (name.isNotBlank()) "READY, ${name.uppercase()}." else "READY."
    } else {
        if (name.isNotBlank()) "SYSTEM LIVE // ${name.uppercase()}" else "SYSTEM LIVE."
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .hardOffsetShadow(
                color = accent.copy(alpha = 0.92f),
                offsetX = 5.dp,
                offsetY = 5.dp,
                cornerRadius = FutureRadii.card
            ),
        shape = RoundedCornerShape(FutureRadii.card),
        color = heroBg,
        contentColor = heroFg,
        border = BorderStroke(2.dp, heroFg.copy(alpha = 0.86f))
    ) {
            Column(Modifier.padding(18.dp)) {
                Row(verticalAlignment = Alignment.Top) {
                    Column(Modifier.weight(1f)) {
                        Text(
                            "TODAY / ${DateUtils.formatWeekdayShort(state.today).uppercase()}",
                            style = MaterialTheme.typography.labelSmall,
                            letterSpacing = 1.4.sp,
                            color = accent
                        )
                        if (persona != null) {
                            Text(
                                "NUB / ${persona.persona.label.uppercase()}",
                                style = MaterialTheme.typography.labelSmall,
                                color = heroFg.copy(alpha = 0.62f),
                                modifier = Modifier.padding(top = 2.dp)
                            )
                        }
                    }
                    NubMark(
                        mood = persona?.persona?.mood ?: MascotMood.EVEN,
                        accent = accent,
                        metal = heroFg,
                        modifier = Modifier.size(62.dp).rotate(-6f)
                    )
                }
                Spacer(Modifier.height(12.dp))
                Text(
                    greetingLine,
                    style = MaterialTheme.typography.headlineLarge,
                    color = heroFg
                )
                if (persona != null) {
                    Spacer(Modifier.height(4.dp))
                    Text(
                        persona.line,
                        style = MaterialTheme.typography.bodyMedium,
                        color = heroFg.copy(alpha = 0.78f)
                    )
                }
                Spacer(Modifier.height(16.dp))
                if (action != null) {
                    Text(
                        "NEXT ACTION",
                        style = MaterialTheme.typography.labelSmall,
                        letterSpacing = 1.3.sp,
                        color = accent
                    )
                    Spacer(Modifier.height(5.dp))
                    Text(
                        action.title,
                        style = MaterialTheme.typography.headlineSmall,
                        color = heroFg,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        action.meta,
                        style = MaterialTheme.typography.bodySmall,
                        color = heroFg.copy(alpha = 0.74f),
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(13.dp))
                    FlowRow(
                        horizontalArrangement = Arrangement.spacedBy(9.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        if (action.kind == NextActionKind.NONE) {
                            HardButton("Add a task", accent, onAccent, onAddTask)
                            GhostButton("Plan day", heroFg, onPlan)
                        } else {
                            HardButton("Mark done", accent, onAccent) { onComplete(action) }
                            GhostButton("Open", heroFg) { onOpen(action) }
                        }
                    }
                }
            }
        }
}

@Composable
private fun HardButton(text: String, background: Color, content: Color, onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    val haptic = LocalHapticFeedback.current
    Surface(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            onClick()
        },
        interactionSource = interactionSource,
        modifier = Modifier.springPressScale(interactionSource),
        shape = RoundedCornerShape(FutureRadii.control),
        color = background,
        contentColor = content,
        border = BorderStroke(1.dp, content.copy(alpha = 0.5f))
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 15.dp, vertical = 12.dp)
        )
    }
}

@Composable
private fun GhostButton(text: String, content: Color, onClick: () -> Unit) {
    val interactionSource = remember { MutableInteractionSource() }
    Surface(
        onClick = onClick,
        interactionSource = interactionSource,
        modifier = Modifier.springPressScale(interactionSource),
        shape = RoundedCornerShape(FutureRadii.control),
        color = Color.Transparent,
        contentColor = content,
        border = BorderStroke(1.dp, content.copy(alpha = 0.48f))
    ) {
        Text(
            text,
            style = MaterialTheme.typography.labelLarge,
            modifier = Modifier.padding(horizontal = 15.dp, vertical = 12.dp)
        )
    }
}

@Composable
private fun NubMark(
    mood: MascotMood,
    accent: Color,
    metal: Color,
    modifier: Modifier = Modifier
) {
    val reducedMotion = LocalFutureReducedMotion.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var active by remember { mutableStateOf(true) }
    androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) active = true
            else if (event == Lifecycle.Event.ON_PAUSE) active = false
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val breathe = remember { Animatable(1f) }
    var blinked by remember { mutableStateOf(false) }
    var lookOffset by remember { mutableStateOf(0f) }

    LaunchedEffect(active, reducedMotion) {
        // Static clean pose on idle — avoids constant GPU invalidation / frame jank.
        breathe.snapTo(1f)
        blinked = false
        lookOffset = 0f
    }

    val moodList = MascotMood.entries
    var moodOverrideIndex by remember { mutableStateOf<Int?>(null) }
    val activeMood = moodOverrideIndex?.let { moodList[it % moodList.size] } ?: mood
    val pop = remember { Animatable(1f) }
    val scope = rememberCoroutineScope()

    Canvas(
        modifier
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) {
                val baseIdx = moodOverrideIndex ?: moodList.indexOf(mood).coerceAtLeast(0)
                moodOverrideIndex = (baseIdx + 1) % moodList.size
                scope.launch {
                    pop.snapTo(0.84f)
                    pop.animateTo(1.12f, FutureMotion.snappy())
                    pop.animateTo(1f, FutureMotion.expressive())
                }
            }
            .graphicsLayer {
                scaleX = pop.value
                scaleY = pop.value
            }
    ) {
        val cx = size.width / 2f
        val cy = size.height / 2f
        val radius = min(size.width, size.height) * 0.43f
        val stroke = 2.3.dp.toPx()
        val points = List(6) { index ->
            val angle = Math.toRadians((-90 + index * 60).toDouble())
            Offset(cx + (cos(angle) * radius).toFloat(), cy + (sin(angle) * radius).toFloat())
        }
        val hex = Path().apply {
            moveTo(points[0].x, points[0].y)
            for (i in 1 until points.size) lineTo(points[i].x, points[i].y)
            close()
        }
        drawPath(hex, color = metal.copy(alpha = 0.85f), style = Stroke(width = stroke, join = StrokeJoin.Miter))
        val chip = Path().apply {
            moveTo(points[0].x, points[0].y)
            lineTo(points[1].x, points[1].y)
            lineTo(cx + radius * 0.34f, cy - radius * 0.12f)
            lineTo(cx - radius * 0.12f, cy - radius * 0.34f)
            close()
        }
        drawPath(chip, color = accent)
        val eyeY = cy - radius * 0.08f
        val shift = lookOffset.dp.toPx()
        val leftX = cx - radius * 0.25f + shift
        val rightX = cx + radius * 0.25f + shift
        if (blinked || activeMood == MascotMood.LOW || activeMood == MascotMood.STILL || activeMood == MascotMood.CALM) {
            drawLine(metal, Offset(leftX - 2.5.dp.toPx(), eyeY), Offset(leftX + 2.5.dp.toPx(), eyeY), strokeWidth = 1.9.dp.toPx(), cap = StrokeCap.Square)
            drawLine(metal, Offset(rightX - 2.5.dp.toPx(), eyeY), Offset(rightX + 2.5.dp.toPx(), eyeY), strokeWidth = 1.9.dp.toPx(), cap = StrokeCap.Square)
        } else if (activeMood == MascotMood.COCKY) {
            drawLine(metal, Offset(leftX - 2.5.dp.toPx(), eyeY + 1.2.dp.toPx()), Offset(leftX + 2.5.dp.toPx(), eyeY - 1.2.dp.toPx()), strokeWidth = 1.9.dp.toPx(), cap = StrokeCap.Square)
            drawLine(metal, Offset(rightX - 2.5.dp.toPx(), eyeY - 1.2.dp.toPx()), Offset(rightX + 2.5.dp.toPx(), eyeY + 1.2.dp.toPx()), strokeWidth = 1.9.dp.toPx(), cap = StrokeCap.Square)
        } else if (activeMood == MascotMood.WIRED || activeMood == MascotMood.HOT) {
            drawCircle(accent, radius = 2.4.dp.toPx(), center = Offset(leftX, eyeY))
            drawCircle(accent, radius = 2.4.dp.toPx(), center = Offset(rightX, eyeY))
        } else {
            drawCircle(metal, radius = 1.8.dp.toPx(), center = Offset(leftX, eyeY))
            drawCircle(metal, radius = 1.8.dp.toPx(), center = Offset(rightX, eyeY))
        }
        val mouthTilt = when (activeMood) {
            MascotMood.COCKY -> -1.6.dp.toPx()
            MascotMood.HOT, MascotMood.WIRED -> 0f
            else -> 0.7.dp.toPx()
        }
        val mouthY = cy + radius * 0.28f
        drawLine(
            color = metal,
            start = Offset(cx - radius * 0.16f, mouthY),
            end = Offset(cx + radius * 0.16f, mouthY + mouthTilt),
            strokeWidth = 1.9.dp.toPx(),
            cap = StrokeCap.Square
        )
    }
}

@Composable
private fun BentoTopDeck(
    tasks: List<TaskEntity>,
    todaySnapshot: TodaySnapshot?,
    today: LocalDate,
    zone: ZoneId,
    onTasks: () -> Unit,
    onHabits: () -> Unit,
    onPlanner: () -> Unit
) {
    val active = tasks.filter { !it.archived }
    val done = active.count { it.completed }
    val overdue = active.count { !it.completed && it.dueAt?.toLocalDate(zone)?.isBefore(today) == true }
    val pct = if (active.isEmpty()) 0 else (done * 100) / active.size
    val habitsDone = todaySnapshot?.habitsDone ?: 0
    val habitsDue = todaySnapshot?.habitsDue ?: 0
    val blocksLeft = todaySnapshot?.blocksRemaining ?: 0
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Surface(
            onClick = onTasks,
            modifier = Modifier.weight(1.15f).height(148.dp),
            shape = RoundedCornerShape(14.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, primary.copy(alpha = 0.5f))
        ) {
            Row(
                modifier = Modifier.padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Box(Modifier.size(74.dp), contentAlignment = Alignment.Center) {
                    Canvas(Modifier.fillMaxSize()) {
                        val sw = 9.dp.toPx()
                        val inset = sw / 2f
                        val arcSize = Size(size.width - sw, size.height - sw)
                        drawArc(
                            color = primary.copy(alpha = 0.16f),
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = sw, cap = StrokeCap.Round)
                        )
                        drawArc(
                            color = primary,
                            startAngle = -90f,
                            sweepAngle = 360f * (pct / 100f),
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = sw, cap = StrokeCap.Round)
                        )
                    }
                    Text("$pct%", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                }
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("READINESS", style = MaterialTheme.typography.labelSmall, color = primary, letterSpacing = 1.sp)
                    Text("${active.size - done}", style = MaterialTheme.typography.headlineMedium, color = MaterialTheme.colorScheme.onSurface)
                    Text(
                        if (overdue > 0) "$overdue overdue" else "open tasks",
                        style = MaterialTheme.typography.bodySmall,
                        color = if (overdue > 0) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
        Column(
            modifier = Modifier.weight(0.85f).height(148.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Surface(
                onClick = onHabits,
                modifier = Modifier.fillMaxWidth().weight(1f),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, secondary.copy(alpha = 0.45f))
            ) {
                Row(
                    Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("PROTOCOLS", style = MaterialTheme.typography.labelSmall, color = secondary)
                    Text("$habitsDone/$habitsDue", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                }
            }
            Surface(
                onClick = onPlanner,
                modifier = Modifier.fillMaxWidth().weight(1f),
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, tertiary.copy(alpha = 0.45f))
            ) {
                Row(
                    Modifier.padding(horizontal = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("BLOCKS", style = MaterialTheme.typography.labelSmall, color = tertiary)
                    Text("$blocksLeft left", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.onSurface)
                }
            }
        }
    }
}

@Composable
private fun BoardCard(
    index: String,
    title: String,
    subtitle: String? = null,
    actionLabel: String? = null,
    onAction: (() -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(6.dp),
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(2.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.62f))
    ) {
        Column(Modifier.padding(16.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(27.dp)
                        .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(3.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        index,
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimary
                    )
                }
                Spacer(Modifier.width(9.dp))
                Column(Modifier.weight(1f)) {
                    Text(title, style = MaterialTheme.typography.titleLarge)
                    if (subtitle != null) {
                        Text(
                            subtitle,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (actionLabel != null && onAction != null) {
                    TextButton(onClick = onAction, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)) {
                        Text(actionLabel, style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
            Spacer(Modifier.height(12.dp))
            content()
        }
    }
}

@Composable
private fun TodayModule(
    snapshot: TodaySnapshot,
    today: LocalDate,
    zone: ZoneId,
    onPlanner: () -> Unit
) {
    BoardCard(
        index = "01",
        title = "Today",
        subtitle = "The actual load on the table",
        actionLabel = "Planner",
        onAction = onPlanner
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            CountTile(
                label = "TASKS",
                value = snapshot.tasksRemaining.toString(),
                caption = "${snapshot.tasksDone} done",
                modifier = Modifier.weight(1f),
                highlight = snapshot.tasksRemaining > 0
            )
            CountTile(
                label = "HABITS",
                value = (snapshot.habitsDue - snapshot.habitsDone).coerceAtLeast(0).toString(),
                caption = if (snapshot.habitsDue == 0) "none due" else "${snapshot.habitsDone} of ${snapshot.habitsDue} done",
                modifier = Modifier.weight(1f),
                highlight = snapshot.habitsDue > snapshot.habitsDone
            )
            CountTile(
                label = "BLOCKS",
                value = snapshot.blocksRemaining.toString(),
                caption = "left today",
                modifier = Modifier.weight(1f),
                highlight = snapshot.blocksRemaining > 0
            )
        }
        Spacer(Modifier.height(12.dp))
        if (snapshot.events.isEmpty()) {
            Text(
                "No events next up.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                snapshot.events.forEach { event -> EventRow(event, today, zone) }
            }
        }
    }
}

@Composable
private fun CountTile(
    label: String,
    value: String,
    caption: String,
    modifier: Modifier = Modifier,
    highlight: Boolean
) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(4.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f))
    ) {
        Column(Modifier.padding(horizontal = 9.dp, vertical = 10.dp)) {
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                letterSpacing = 0.9.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            RollingCounter(
                value = value,
                style = MaterialTheme.typography.headlineMedium,
                color = if (highlight) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface
            )
            Text(
                caption,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun EventRow(event: DashboardEvent, today: LocalDate, zone: ZoneId) {
    val date = event.startAt.toLocalDate(zone)
    val dayLabel = DateUtils.relativeDayLabel(date, today)
    val timeLabel = if (event.allDay) "All day" else DateUtils.formatTime(event.startAt, zone)
    val marker = Color(Presets.colorForCategory(event.category))
    Row(verticalAlignment = Alignment.CenterVertically) {
        Box(
            Modifier
                .size(9.dp)
                .background(marker, RoundedCornerShape(1.dp))
        )
        Spacer(Modifier.width(9.dp))
        Column(Modifier.weight(1f)) {
            Text(
                event.title,
                style = MaterialTheme.typography.titleSmall,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                listOfNotNull(dayLabel, timeLabel, event.category.takeIf { it.isNotBlank() }).joinToString(" · "),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun TasksBoardModule(
    tasks: List<TaskEntity>,
    today: LocalDate,
    zone: ZoneId,
    onToggle: (TaskEntity) -> Unit,
    onSnoozeTomorrow: (TaskEntity) -> Unit,
    onOpenTask: (TaskEntity) -> Unit,
    onAllTasks: () -> Unit,
    onAddTask: () -> Unit
) {
    val visible = tasks.take(5)
    BoardCard(
        index = "02",
        title = "Tasks",
        subtitle = if (tasks.isEmpty()) "Queue is clear" else "${tasks.size} open across your lists",
        actionLabel = "All tasks",
        onAction = onAllTasks
    ) {
        if (visible.isEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    "No open tasks right now.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.weight(1f)
                )
                Spacer(Modifier.width(8.dp))
                SecondaryButton(text = "Add task", onClick = onAddTask, icon = Icons.Rounded.Add)
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                visible.forEach { task ->
                    val dueDate = task.dueAt?.toLocalDate(zone)
                    val overdue = dueDate != null && dueDate.isBefore(today)
                    val dueLabel = when {
                        dueDate == null -> "No due date"
                        overdue -> "Overdue · ${DateUtils.relativeDayLabel(dueDate, today)}"
                        task.dueHasTime && task.dueAt != null ->
                            "${DateUtils.relativeDayLabel(dueDate, today)} · ${DateUtils.formatTime(task.dueAt, zone)}"
                        else -> DateUtils.relativeDayLabel(dueDate, today)
                    }
                    val feedbackCtx = androidx.compose.ui.platform.LocalContext.current
                    val feedbackHaptics = com.future.life.ui.theme.LocalFutureHaptics.current
                    val feedbackSounds = com.future.life.ui.theme.LocalFutureSounds.current
                    SwipeActionRow(
                        onSwipeRight = {
                            com.future.life.ui.components.FeedbackEngine.play(
                                feedbackCtx,
                                if (task.completed) com.future.life.ui.components.FeedbackEngine.Cue.TICK else com.future.life.ui.components.FeedbackEngine.Cue.COMPLETE,
                                feedbackHaptics,
                                feedbackSounds
                            )
                            onToggle(task)
                        },
                        swipeRightLabel = "Complete ${task.title}",
                        onSwipeLeft = {
                            com.future.life.ui.components.FeedbackEngine.play(
                                feedbackCtx,
                                com.future.life.ui.components.FeedbackEngine.Cue.SNOOZE,
                                feedbackHaptics,
                                feedbackSounds
                            )
                            onSnoozeTomorrow(task)
                        },
                        swipeLeftLabel = "Snooze ${task.title} to tomorrow",
                        background = { offsetPx, committed ->
                            val isRight = offsetPx > 0f
                            val bg = if (isRight) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.secondaryContainer
                            val fg = if (isRight) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSecondaryContainer
                            Row(
                                modifier = Modifier
                                    .matchParentSize()
                                    .clip(RoundedCornerShape(FutureRadii.control))
                                    .background(if (committed) bg else bg.copy(alpha = 0.5f))
                                    .padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = if (isRight) Arrangement.Start else Arrangement.End
                            ) {
                                Icon(
                                    if (isRight) Icons.Rounded.Check else Icons.Rounded.Schedule,
                                    contentDescription = null,
                                    tint = fg,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(
                                    if (isRight) "Complete" else "Tomorrow",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = fg
                                )
                            }
                        }
                    ) {
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .futureSharedElement("task_${task.id}")
                                .clip(RoundedCornerShape(FutureRadii.control))
                                .clickable { onOpenTask(task) },
                            shape = RoundedCornerShape(FutureRadii.control),
                            color = MaterialTheme.colorScheme.surfaceVariant,
                            border = BorderStroke(
                                1.dp,
                                if (overdue) MaterialTheme.colorScheme.error.copy(alpha = 0.55f)
                                else MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f)
                            )
                        ) {
                            Row(
                                modifier = Modifier.padding(end = 12.dp, top = 4.dp, bottom = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                FutureCheckbox(
                                    checked = task.completed,
                                    onCheckedChange = { onToggle(task) },
                                    shapeCircle = false
                                )
                                Column(Modifier.weight(1f).padding(vertical = 6.dp)) {
                                    Text(
                                        task.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        if (overdue) {
                                            Icon(
                                                Icons.Rounded.WarningAmber,
                                                contentDescription = "Overdue",
                                                tint = MaterialTheme.colorScheme.error,
                                                modifier = Modifier.size(13.dp)
                                            )
                                        }
                                        Text(
                                            listOfNotNull(dueLabel, task.category.takeIf { it.isNotBlank() }).joinToString(" · "),
                                            style = MaterialTheme.typography.bodySmall,
                                            color = if (overdue) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
                if (tasks.size > visible.size) {
                    TextButton(
                        onClick = onAllTasks,
                        modifier = Modifier.align(Alignment.End),
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)
                    ) {
                        Text("View all ${tasks.size} tasks", style = MaterialTheme.typography.labelMedium)
                    }
                }
            }
        }
    }
}

@Composable
private fun TelemetryModule(
    tasks: List<TaskEntity>,
    consistency: ConsistencySnapshot?,
    today: LocalDate,
    zone: ZoneId,
    onInsights: () -> Unit,
    onTasks: () -> Unit = {}
) {
    val active = tasks.filter { !it.archived }
    val doneCount = active.count { it.completed }
    val overdueCount = active.count { !it.completed && it.dueAt?.toLocalDate(zone)?.isBefore(today) == true }
    val dueTodayCount = active.count { !it.completed && it.dueAt?.toLocalDate(zone) == today }
    val otherOpenCount = (active.size - doneCount - overdueCount - dueTodayCount).coerceAtLeast(0)

    val chartColors = LocalFutureChartColors.current
    val slices = listOf(
        Triple("DONE", doneCount, chartColors.getOrElse(1) { MaterialTheme.colorScheme.secondary }),
        Triple("OVERDUE", overdueCount, MaterialTheme.colorScheme.error),
        Triple("TODAY", dueTodayCount, MaterialTheme.colorScheme.primary),
        Triple("QUEUE", otherOpenCount, chartColors.getOrElse(2) { MaterialTheme.colorScheme.tertiary })
    )
    val total = active.size.coerceAtLeast(1)
    val reducedMotion = LocalFutureReducedMotion.current
    val sweep = remember { Animatable(if (reducedMotion) 1f else 0f) }
    LaunchedEffect(active.size, doneCount, overdueCount, reducedMotion) {
        if (reducedMotion) sweep.snapTo(1f)
        else {
            sweep.snapTo(0f)
            sweep.animateTo(1f, tween(FutureMotion.Slow, easing = FutureMotion.Enter))
        }
    }

    BoardCard(
        index = "03",
        title = "Telemetry",
        subtitle = "Task split & 7-day execution",
        actionLabel = "Insights",
        onAction = onInsights
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            Box(Modifier.size(104.dp), contentAlignment = Alignment.Center) {
                Canvas(Modifier.fillMaxSize()) {
                    val strokeWidth = 14.dp.toPx()
                    val inset = strokeWidth / 2f
                    val arcSize = Size(size.width - strokeWidth, size.height - strokeWidth)
                    if (active.isEmpty()) {
                        drawArc(
                            color = chartColors.first().copy(alpha = 0.25f),
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            topLeft = Offset(inset, inset),
                            size = arcSize,
                            style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                        )
                    } else {
                        var startAngle = -90f
                        slices.forEach { (_, count, sliceColor) ->
                            if (count > 0) {
                                val angle = (count.toFloat() / total) * 360f * sweep.value
                                drawArc(
                                    color = sliceColor,
                                    startAngle = startAngle,
                                    sweepAngle = angle,
                                    useCenter = false,
                                    topLeft = Offset(inset, inset),
                                    size = arcSize,
                                    style = Stroke(width = strokeWidth, cap = StrokeCap.Butt)
                                )
                                startAngle += angle
                            }
                        }
                    }
                }
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    val pct = if (active.isEmpty()) 0 else (doneCount * 100) / active.size
                    Text(
                        "$pct%",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        "READY",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                slices.forEach { (label, count, color) ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(4.dp))
                            .clickable { onTasks() }
                            .padding(vertical = 2.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(Modifier.size(8.dp).background(color, RoundedCornerShape(2.dp)))
                            Spacer(Modifier.width(6.dp))
                            Text(label, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(count.toString(), style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.onSurface)
                    }
                }
            }
        }
        val last7 = consistency?.heatmap?.filter { !it.isFuture }?.takeLast(7).orEmpty()
        if (last7.isNotEmpty()) {
            val pctValues = last7.map { (it.ratio * 100f).coerceAtLeast(if (it.missed > 0) 8f else 0f) }
            val avg = pctValues.average().toInt()
            val best = pctValues.maxOrNull()?.toInt() ?: 0
            val activeDays = last7.count { it.ratio > 0f }
            Spacer(Modifier.height(14.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("7D EXECUTION", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    "AVG $avg% · BEST $best% · $activeDays/7 ACTIVE",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.primary
                )
            }
            Spacer(Modifier.height(8.dp))
            BarChart(
                values = pctValues,
                labels = last7.map { DateUtils.formatWeekdayNarrow(it.date) },
                height = 84.dp,
                color = MaterialTheme.colorScheme.primary,
                highlightIndex = last7.lastIndex
            )
        }
    }
}

@Composable
private fun ConsistencyModule(
    snapshot: ConsistencySnapshot,
    onInsights: () -> Unit
) {
    BoardCard(
        index = "03",
        title = "Consistency",
        subtitle = "Steady beats perfect",
        actionLabel = "Insights",
        onAction = onInsights
    ) {
        Row(verticalAlignment = Alignment.Bottom) {
            Column(Modifier.weight(1f)) {
                Text(
                    snapshot.weeklyPercent?.let { "$it%" } ?: "—",
                    style = MaterialTheme.typography.headlineLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    "this week",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Column(Modifier.weight(1f)) {
                Text(
                    snapshot.fourWeekPercent?.let { "$it%" } ?: "—",
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.primary
                )
                Text(
                    "4-week average",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        Spacer(Modifier.height(12.dp))
        Heatmap(snapshot.heatmap)
        Spacer(Modifier.height(8.dp))
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            Box(
                Modifier
                    .size(9.dp)
                    .clip(RoundedCornerShape(1.dp))
                    .background(MaterialTheme.colorScheme.primary)
            )
            Text("done", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.width(6.dp))
            Box(
                Modifier
                    .size(3.dp)
                    .background(MaterialTheme.colorScheme.onSurfaceVariant, CircleShape)
            )
            Text("missed · neutral, never red", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
        }
        if (!snapshot.hasData) {
            Spacer(Modifier.height(8.dp))
            Text(
                "Consistency builds after a few days of check-ins. Nothing to judge yet.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        snapshot.recovery?.let { step ->
            Spacer(Modifier.height(10.dp))
            RecoveryCallout(step)
        }
    }
}

@Composable
private fun Heatmap(days: List<HeatDay>) {
    val weeks = days.chunked(7)
    val empty = MaterialTheme.colorScheme.surfaceVariant
    val done = MaterialTheme.colorScheme.primary
    val borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.7f)
    val neutral = MaterialTheme.colorScheme.onSurfaceVariant
    val labels = listOf("M", "", "W", "", "F", "", "")
    Row(verticalAlignment = Alignment.CenterVertically) {
        Column(
            modifier = Modifier.padding(end = 6.dp),
            verticalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            labels.forEach { label ->
                Box(Modifier.size(width = 11.dp, height = 11.dp), contentAlignment = Alignment.CenterStart) {
                    if (label.isNotEmpty()) {
                        Text(
                            label,
                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 8.sp, lineHeight = 9.sp),
                            color = neutral
                        )
                    }
                }
            }
        }
        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
            weeks.forEach { week ->
                Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                    week.forEach { day ->
                        val fill = when {
                            day.isFuture -> empty.copy(alpha = 0.35f)
                            day.ratio > 0f -> lerp(empty, done, 0.34f + 0.66f * day.ratio)
                            else -> empty
                        }
                        Box(
                            Modifier
                                .size(11.dp)
                                .clip(RoundedCornerShape(1.dp))
                                .background(fill)
                                .border(0.5.dp, borderColor, RoundedCornerShape(1.dp)),
                            contentAlignment = Alignment.Center
                        ) {
                            if (day.missed > 0 && day.ratio == 0f && !day.isFuture) {
                                Box(Modifier.size(3.dp).background(neutral, CircleShape))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RecoveryCallout(step: RecoveryStep) {
    Surface(
        shape = RoundedCornerShape(4.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.8f))
    ) {
        Row(Modifier.fillMaxWidth().padding(10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(
                Modifier
                    .width(4.dp)
                    .height(38.dp)
                    .background(MaterialTheme.colorScheme.tertiary, RoundedCornerShape(1.dp))
            )
            Spacer(Modifier.width(10.dp))
            Column(Modifier.weight(1f)) {
                Text(
                    "SMALLER STEP",
                    style = MaterialTheme.typography.labelSmall,
                    letterSpacing = 1.0.sp,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(step.habitName, style = MaterialTheme.typography.titleSmall)
                Text(
                    "${step.tinyStep} — after a gap, a smaller version counts.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun RealityModule(reality: RealitySnapshot) {
    BoardCard(
        index = "04",
        title = "Reality check",
        subtitle = "Plans vs what actually happened"
    ) {
        if (!reality.hasData) {
            Text(
                "No plans or completions logged in the last 30 days yet.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(10.dp))
        }
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            RealityWindowBlock(
                label = "7 days",
                window = reality.week,
                modifier = Modifier.weight(1f)
            )
            RealityWindowBlock(
                label = "30 days",
                window = reality.month,
                modifier = Modifier.weight(1f)
            )
        }
        Spacer(Modifier.height(12.dp))
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(9.dp)) {
            CapacityTile(
                label = "REALISTIC PACE",
                value = formatOneDecimal(reality.capacityItemsPerDay),
                caption = "items / day · 30-day average",
                modifier = Modifier.weight(1f)
            )
            val time = reality.time
            if (time != null) {
                CapacityTile(
                    label = "FOCUS TIME",
                    value = "${formatOneDecimal(time.actualMinPerDay)}m",
                    caption = "actual/day · ${formatOneDecimal(time.plannedMinPerDay)}m planned · ${time.sessions} sessions",
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

@Composable
private fun RealityWindowBlock(label: String, window: RealityWindow, modifier: Modifier = Modifier) {
    Column(modifier) {
        Text(
            label.uppercase(),
            style = MaterialTheme.typography.labelSmall,
            letterSpacing = 0.9.sp,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Text(
            if (window.planned > 0) "${window.completed} / ${window.planned}" else "—",
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            if (window.planned > 0) "done / planned" else "nothing planned",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(5.dp))
        Box(
            Modifier
                .fillMaxWidth()
                .height(7.dp)
                .background(MaterialTheme.colorScheme.surfaceVariant, RoundedCornerShape(1.dp))
        ) {
            val rate = window.rate
            if (rate != null && rate > 0f) {
                Box(
                    Modifier
                        .fillMaxWidth(rate.coerceIn(0f, 1f))
                        .height(7.dp)
                        .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(1.dp))
                )
            }
        }
    }
}

@Composable
private fun CapacityTile(label: String, value: String, caption: String, modifier: Modifier = Modifier) {
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(4.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.75f))
    ) {
        Column(Modifier.padding(10.dp)) {
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                letterSpacing = 0.8.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                value,
                style = MaterialTheme.typography.titleLarge,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                caption,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun LifeLogModule(series: LifeLogSeries, onOpen: () -> Unit) {
    BoardCard(
        index = "05",
        title = "Life log",
        subtitle = series.title,
        actionLabel = "Open",
        onAction = onOpen
    ) {
        Text(
            series.subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        Spacer(Modifier.height(8.dp))
        if (!series.hasData) {
            Box(
                modifier = Modifier.fillMaxWidth().height(58.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    "No entries yet. Log a tracker, focus session, or task to build a trend.",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
            }
        } else {
            Sparkline(points = series.points, modifier = Modifier.fillMaxWidth().height(62.dp))
            Spacer(Modifier.height(5.dp))
            Row(Modifier.fillMaxWidth()) {
                Text("14 days ago", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Spacer(Modifier.weight(1f))
                Text("Today", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
            }
        }
    }
}

@Composable
private fun Sparkline(points: List<com.future.life.domain.LifeLogPoint>, modifier: Modifier = Modifier) {
    val line = MaterialTheme.colorScheme.primary
    val dot = MaterialTheme.colorScheme.secondary
    val grid = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f)
    Canvas(modifier) {
        val width = size.width
        val height = size.height
        val pad = 4.dp.toPx()
        val values = points.mapNotNull { it.value }
        drawLine(
            color = grid,
            start = Offset(0f, height - pad),
            end = Offset(width, height - pad),
            strokeWidth = 1.dp.toPx()
        )
        if (values.isEmpty()) return@Canvas
        val minV = values.minOrNull() ?: 0f
        val maxV = values.maxOrNull() ?: 0f
        val span = (maxV - minV).takeIf { it > 0.0001f } ?: 1f
        val flat = maxV == minV
        val steps = if (points.size > 1) points.size - 1 else 1
        val xStep = (width - pad * 2f) / steps.toFloat()
        fun xAt(index: Int): Float = pad + index * xStep
        fun yAt(value: Float): Float =
            if (flat) height / 2f else pad + (height - pad * 2f) * (1f - (value - minV) / span)

        val path = Path()
        var penDown = false
        points.forEachIndexed { index, point ->
            val value = point.value
            if (value == null) {
                penDown = false
            } else {
                val x = xAt(index)
                val y = yAt(value)
                if (penDown) path.lineTo(x, y) else {
                    path.moveTo(x, y)
                    penDown = true
                }
            }
        }
        drawPath(
            path = path,
            color = line,
            style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Square, join = StrokeJoin.Miter)
        )
        val half = 1.8.dp.toPx()
        points.forEachIndexed { index, point ->
            val value = point.value
            if (value != null) {
                val x = xAt(index)
                val y = yAt(value)
                drawRect(
                    color = if (index == points.lastIndex) line else dot,
                    topLeft = Offset(x - half, y - half),
                    size = Size(half * 2f, half * 2f)
                )
            }
        }
    }
}

@Composable
private fun InsightModule(insight: DashboardInsight, onAllInsights: () -> Unit) {
    BoardCard(
        index = "06",
        title = "Insight",
        subtitle = "One thing worth noticing today",
        actionLabel = "All",
        onAction = onAllInsights
    ) {
        Row(verticalAlignment = Alignment.Top) {
            Box(
                Modifier
                    .width(5.dp)
                    .height(58.dp)
                    .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(1.dp))
            )
            Spacer(Modifier.width(11.dp))
            Text(
                insight.text,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface,
                lineHeight = 22.sp
            )
        }
        Spacer(Modifier.height(8.dp))
        Text(
            "Rule-based pattern from your last 30 days · patterns, not causes.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

private fun formatOneDecimal(value: Float): String = "%.1f".format(value)
