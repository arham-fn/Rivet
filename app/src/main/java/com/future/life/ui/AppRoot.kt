package com.future.life.ui

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.animation.ExperimentalSharedTransitionApi
import androidx.compose.animation.SharedTransitionLayout
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.sizeIn
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Checklist
import androidx.compose.material.icons.rounded.EditNote
import androidx.compose.material.icons.rounded.Event
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Loop
import androidx.compose.material.icons.rounded.Repeat
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.ShowChart
import androidx.compose.material.icons.rounded.Spa
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.TrackChanges
import androidx.compose.material.icons.rounded.ViewAgenda
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.future.life.domain.AliyaEmotion
import com.future.life.domain.AliyaFace
import com.future.life.domain.Presets
import com.future.life.domain.QuickTaskParser
import com.future.life.ui.onboarding.RivetBootOverlay
import com.future.life.ui.calendar.CalendarScreen
import com.future.life.ui.calendar.EventEditorScreen
import com.future.life.ui.components.FutureDivider
import com.future.life.ui.components.FutureTextField
import com.future.life.ui.components.IconBadge
import com.future.life.ui.components.LocalAnimatedVisibilityScope
import com.future.life.ui.components.LocalSharedTransitionScope
import com.future.life.ui.components.PillChip
import com.future.life.ui.components.PrimaryButton
import com.future.life.ui.components.springPressScale
import com.future.life.ui.focus.FocusScreen
import com.future.life.ui.habits.HabitDetailScreen
import com.future.life.ui.habits.HabitEditorScreen
import com.future.life.ui.habits.HabitsScreen
import com.future.life.ui.home.HomeScreen
import com.future.life.ui.insights.InsightsScreen
import com.future.life.ui.life.GoalDetailScreen
import com.future.life.ui.life.GoalEditorScreen
import com.future.life.ui.life.LifeScreen
import com.future.life.ui.life.TrackerDetailScreen
import com.future.life.ui.life.TrackerEditorScreen
import com.future.life.ui.notes.NoteEditorScreen
import com.future.life.ui.notes.NotesScreen
import com.future.life.ui.onboarding.OnboardingScreen
import com.future.life.ui.planner.ActivityEditorScreen
import com.future.life.ui.planner.PlannerScreen
import com.future.life.ui.planner.RoutineEditorScreen
import com.future.life.ui.planner.RoutinesScreen
import com.future.life.ui.planner.TaskDetailScreen
import com.future.life.ui.planner.TaskEditorScreen
import com.future.life.ui.planner.TasksScreen
import com.future.life.ui.search.SearchScreen
import com.future.life.ui.settings.DesignGalleryScreen
import com.future.life.ui.settings.SettingsScreen
import com.future.life.ui.theme.FutureMotion
import com.future.life.ui.theme.FutureRadii
import com.future.life.ui.theme.FutureTheme
import com.future.life.ui.theme.LocalFutureIsDark
import com.future.life.ui.theme.LocalFutureReducedMotion
import com.future.life.ui.theme.hardOffsetShadow
import com.future.life.ui.theme.paperGrain
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.roundToInt

@Composable
fun FutureRoot(vm: FutureViewModel) {
    val prefs by vm.prefs.collectAsStateWithLifecycle()
    val p = prefs
    if (p == null) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background)
        )
        return
    }
    if (!p.onboardingComplete) {
        FutureTheme(p) {
            ApplySystemBars()
            OnboardingScreen(vm)
        }
        return
    }
    FutureTheme(p) {
        ApplySystemBars()
        var showBoot by remember { mutableStateOf(!vm.bootAnimationShown) }
        LaunchedEffect(showBoot) {
            if (showBoot) vm.markBootAnimationShown()
        }
        val aliyaFace = runCatching { AliyaFace.valueOf(p.aliyaFace) }.getOrDefault(AliyaFace.ORIGINAL)
        val aliyaMood = runCatching { AliyaEmotion.valueOf(p.aliyaMood) }.getOrDefault(AliyaEmotion.NEUTRAL)
        Box(Modifier.fillMaxSize()) {
            FutureAppContent(vm)
            if (showBoot) {
                RivetBootOverlay(
                    aliyaFace = aliyaFace,
                    aliyaMood = aliyaMood,
                    accent = MaterialTheme.colorScheme.primary,
                    onFinished = {
                        vm.markBootAnimationShown()
                        showBoot = false
                    }
                )
            }
        }
    }
}

@Composable
private fun ApplySystemBars() {
    val dark = LocalFutureIsDark.current
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val activity = view.context.findActivity() ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(activity.window, view)
            controller.isAppearanceLightStatusBars = !dark
            controller.isAppearanceLightNavigationBars = !dark
        }
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalSharedTransitionApi::class)
@Composable
private fun FutureAppContent(vm: FutureViewModel) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    var quickAddOpen by rememberSaveable { mutableStateOf(false) }
    var draftTaskTitle by rememberSaveable { mutableStateOf("") }
    var draftTaskCategory by rememberSaveable { mutableStateOf("Personal") }
    val reducedMotion = LocalFutureReducedMotion.current

    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val pagerState = rememberPagerState(pageCount = { Routes.tabs.size })
    val scope = rememberCoroutineScope()
    val onTab = currentRoute == Routes.HOME || currentRoute in Routes.tabs

    fun navigateTab(tab: String) {
        val index = Routes.tabs.indexOf(tab).coerceAtLeast(0)
        if (currentRoute != Routes.HOME) {
            navController.popBackStack(Routes.HOME, inclusive = false)
        }
        scope.launch {
            pagerState.animateScrollToPage(index)
        }
    }

    fun navigateTo(route: String) {
        if (route in Routes.tabs) {
            navigateTab(route)
        } else {
            navController.navigate(route) { launchSingleTop = true }
        }
    }

    LaunchedEffect(Unit) {
        launch {
            vm.messages.collect { message ->
                snackbarHostState.currentSnackbarData?.dismiss()
                snackbarHostState.showSnackbar(message)
            }
        }
        launch {
            vm.banners.collect { banner ->
                snackbarHostState.currentSnackbarData?.dismiss()
                val dismissJob = launch {
                    delay(6000L)
                    snackbarHostState.currentSnackbarData?.dismiss()
                }
                val result = snackbarHostState.showSnackbar(
                    message = banner.message,
                    actionLabel = banner.actionLabel,
                    duration = SnackbarDuration.Indefinite
                )
                dismissJob.cancel()
                if (result == SnackbarResult.ActionPerformed) {
                    banner.onAction?.invoke()
                }
            }
        }
    }

    val pendingRoute by vm.pendingRoute.collectAsStateWithLifecycle()
    LaunchedEffect(pendingRoute) {
        val route = pendingRoute
        if (route != null) {
            quickAddOpen = false
            navigateTo(route)
            vm.consumePendingRoute()
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        snackbarHost = {
            SnackbarHost(
                hostState = snackbarHostState,
                modifier = Modifier.navigationBarsPadding().padding(bottom = 8.dp)
            ) { data ->
                Snackbar(
                    snackbarData = data,
                    shape = RoundedCornerShape(16.dp),
                    containerColor = MaterialTheme.colorScheme.inverseSurface,
                    contentColor = MaterialTheme.colorScheme.inverseOnSurface
                )
            }
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .background(MaterialTheme.colorScheme.background)
                .statusBarsPadding()
                .navigationBarsPadding()
                .imePadding()
        ) {
            SharedTransitionLayout {
                CompositionLocalProvider(LocalSharedTransitionScope provides this) {
                    NavHost(
                        navController = navController,
                        startDestination = Routes.HOME,
                        modifier = Modifier.fillMaxSize(),
                        enterTransition = {
                            val tabSwitch = targetState.destination.route in Routes.tabs && initialState.destination.route in Routes.tabs
                            if (reducedMotion || tabSwitch) {
                                fadeIn(tween(FutureMotion.Fast, easing = FutureMotion.Enter))
                            } else {
                                fadeIn(tween(FutureMotion.Standard, easing = FutureMotion.Enter)) +
                                    slideInHorizontally(tween(FutureMotion.Standard, easing = FutureMotion.StandardEasing)) {
                                        (it * 0.08f).roundToInt()
                                    }
                            }
                        },
                        exitTransition = {
                            val tabSwitch = targetState.destination.route in Routes.tabs && initialState.destination.route in Routes.tabs
                            if (reducedMotion || tabSwitch) {
                                fadeOut(tween(FutureMotion.Fast, easing = FutureMotion.Exit))
                            } else {
                                fadeOut(tween(FutureMotion.Fast, easing = FutureMotion.Exit)) +
                                    slideOutHorizontally(tween(FutureMotion.Standard, easing = FutureMotion.StandardEasing)) {
                                        -(it * 0.05f).roundToInt()
                                    }
                            }
                        },
                        popEnterTransition = {
                            if (reducedMotion) {
                                fadeIn(tween(FutureMotion.Fast, easing = FutureMotion.Enter))
                            } else {
                                fadeIn(tween(FutureMotion.Standard, easing = FutureMotion.Enter)) +
                                    slideInHorizontally(tween(FutureMotion.Standard, easing = FutureMotion.StandardEasing)) {
                                        -(it * 0.05f).roundToInt()
                                    }
                            }
                        },
                        popExitTransition = {
                            if (reducedMotion) {
                                fadeOut(tween(FutureMotion.Fast, easing = FutureMotion.Exit))
                            } else {
                                fadeOut(tween(FutureMotion.Fast, easing = FutureMotion.Exit)) +
                                    slideOutHorizontally(tween(FutureMotion.Standard, easing = FutureMotion.StandardEasing)) {
                                        (it * 0.08f).roundToInt()
                                    }
                            }
                        }
                    ) {
                        composable(Routes.HOME) {
                            CompositionLocalProvider(LocalAnimatedVisibilityScope provides this) {
                                HorizontalPager(
                                    state = pagerState,
                                    beyondViewportPageCount = 1,
                                    modifier = Modifier.fillMaxSize()
                                ) { page ->
                                    when (Routes.tabs[page]) {
                                        Routes.HOME -> HomeScreen(vm, onNavigate = ::navigateTo)
                                        Routes.TASKS -> TasksScreen(vm, onNavigate = ::navigateTo)
                                        Routes.PLANNER -> PlannerScreen(vm, onNavigate = ::navigateTo)
                                        Routes.CALENDAR -> CalendarScreen(vm, onNavigate = ::navigateTo)
                                        Routes.HABITS -> HabitsScreen(vm, onNavigate = ::navigateTo)
                                        Routes.LIFE -> LifeScreen(vm, onNavigate = ::navigateTo)
                                    }
                                }
                            }
                        }
                        composable(Routes.PLANNER) {
                            CompositionLocalProvider(LocalAnimatedVisibilityScope provides this) {
                                PlannerScreen(vm, onNavigate = ::navigateTo)
                            }
                        }
                        composable(Routes.HABITS) {
                            CompositionLocalProvider(LocalAnimatedVisibilityScope provides this) {
                                HabitsScreen(vm, onNavigate = ::navigateTo)
                            }
                        }
                        composable(Routes.CALENDAR) {
                            CompositionLocalProvider(LocalAnimatedVisibilityScope provides this) {
                                CalendarScreen(vm, onNavigate = ::navigateTo)
                            }
                        }
                        composable(Routes.LIFE) {
                            CompositionLocalProvider(LocalAnimatedVisibilityScope provides this) {
                                LifeScreen(vm, onNavigate = ::navigateTo)
                            }
                        }

                        composable(Routes.TASKS) {
                            CompositionLocalProvider(LocalAnimatedVisibilityScope provides this) {
                                TasksScreen(vm, onNavigate = ::navigateTo, onBack = { navController.popBackStack() })
                            }
                        }
                        composable(Routes.SEARCH) {
                            SearchScreen(vm, onNavigate = ::navigateTo, onBack = { navController.popBackStack() })
                        }
                        composable(Routes.NOTES) {
                            NotesScreen(vm, onBack = { navController.popBackStack() })
                        }
                        composable(Routes.FOCUS) {
                            FocusScreen(vm, onBack = { navController.popBackStack() })
                        }
                        composable(Routes.INSIGHTS) {
                            InsightsScreen(vm, onBack = { navController.popBackStack() })
                        }
                        composable(Routes.SETTINGS) {
                            SettingsScreen(vm, onBack = { navController.popBackStack() }, onNavigate = ::navigateTo)
                        }
                        composable(Routes.DESIGN_GALLERY) {
                            DesignGalleryScreen(onBack = { navController.popBackStack() })
                        }
                        composable(Routes.ROUTINES) {
                            RoutinesScreen(vm, onBack = { navController.popBackStack() }, onNavigate = ::navigateTo)
                        }

                        composable(
                            route = "habit/{habitId}",
                            arguments = listOf(navArgument("habitId") { type = NavType.LongType })
                        ) { entry ->
                            CompositionLocalProvider(LocalAnimatedVisibilityScope provides this) {
                                HabitDetailScreen(
                                    vm = vm,
                                    habitId = entry.arguments?.getLong("habitId") ?: 0L,
                                    onNavigate = ::navigateTo,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                        }
                        composable(
                            route = "habit_edit/{habitId}",
                            arguments = listOf(navArgument("habitId") { type = NavType.LongType })
                        ) { entry ->
                            HabitEditorScreen(
                                vm = vm,
                                habitId = entry.arguments?.getLong("habitId") ?: 0L,
                                onBack = { navController.popBackStack() }
                            )
                        }
                        composable(
                            route = "task/{taskId}",
                            arguments = listOf(navArgument("taskId") { type = NavType.LongType })
                        ) { entry ->
                            CompositionLocalProvider(LocalAnimatedVisibilityScope provides this) {
                                TaskDetailScreen(
                                    vm = vm,
                                    taskId = entry.arguments?.getLong("taskId") ?: 0L,
                                    onNavigate = ::navigateTo,
                                    onBack = { navController.popBackStack() }
                                )
                            }
                        }
                composable(
                    route = "task_edit/{taskId}?date={date}",
                    arguments = listOf(
                        navArgument("taskId") { type = NavType.LongType },
                        navArgument("date") { type = NavType.LongType; defaultValue = -1L }
                    )
                ) { entry ->
                    TaskEditorScreen(
                        vm = vm,
                        taskId = entry.arguments?.getLong("taskId") ?: 0L,
                        dateEpoch = entry.arguments?.getLong("date") ?: -1L,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(
                    route = "event_edit/{eventId}?date={date}",
                    arguments = listOf(
                        navArgument("eventId") { type = NavType.LongType },
                        navArgument("date") { type = NavType.LongType; defaultValue = -1L }
                    )
                ) { entry ->
                    EventEditorScreen(
                        vm = vm,
                        eventId = entry.arguments?.getLong("eventId") ?: 0L,
                        dateEpoch = entry.arguments?.getLong("date") ?: -1L,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(
                    route = "activity_edit/{activityId}?date={date}",
                    arguments = listOf(
                        navArgument("activityId") { type = NavType.LongType },
                        navArgument("date") { type = NavType.LongType; defaultValue = -1L }
                    )
                ) { entry ->
                    ActivityEditorScreen(
                        vm = vm,
                        activityId = entry.arguments?.getLong("activityId") ?: 0L,
                        dateEpoch = entry.arguments?.getLong("date") ?: -1L,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(
                    route = "note_edit/{noteId}",
                    arguments = listOf(navArgument("noteId") { type = NavType.LongType })
                ) { entry ->
                    NoteEditorScreen(
                        vm = vm,
                        noteId = entry.arguments?.getLong("noteId") ?: 0L,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(
                    route = "goal/{goalId}",
                    arguments = listOf(navArgument("goalId") { type = NavType.LongType })
                ) { entry ->
                    GoalDetailScreen(
                        vm = vm,
                        goalId = entry.arguments?.getLong("goalId") ?: 0L,
                        onNavigate = ::navigateTo,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(
                    route = "goal_edit/{goalId}",
                    arguments = listOf(navArgument("goalId") { type = NavType.LongType })
                ) { entry ->
                    GoalEditorScreen(
                        vm = vm,
                        goalId = entry.arguments?.getLong("goalId") ?: 0L,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(
                    route = "tracker/{trackerId}",
                    arguments = listOf(navArgument("trackerId") { type = NavType.LongType })
                ) { entry ->
                    TrackerDetailScreen(
                        vm = vm,
                        trackerId = entry.arguments?.getLong("trackerId") ?: 0L,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(
                    route = "tracker_edit/{trackerId}",
                    arguments = listOf(navArgument("trackerId") { type = NavType.LongType })
                ) { entry ->
                    TrackerEditorScreen(
                        vm = vm,
                        trackerId = entry.arguments?.getLong("trackerId") ?: 0L,
                        onBack = { navController.popBackStack() }
                    )
                }
                composable(
                    route = "routine_edit/{routineId}",
                    arguments = listOf(navArgument("routineId") { type = NavType.LongType })
                ) { entry ->
                    RoutineEditorScreen(
                        vm = vm,
                        routineId = entry.arguments?.getLong("routineId") ?: 0L,
                        onBack = { navController.popBackStack() }
                    )
                }
            }
                }
            }

            if (onTab) {
                val activeTabRoute = Routes.tabs.getOrElse(pagerState.currentPage) { Routes.HOME }
                FutureNavDock(
                    currentRoute = activeTabRoute,
                    pageOffsetProvider = { pagerState.currentPage + pagerState.currentPageOffsetFraction },
                    onSelect = { navigateTab(it) },
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                )
                val fabInteraction = remember { MutableInteractionSource() }
                var fabOffsetX by remember { mutableFloatStateOf(0f) }
                var fabOffsetY by remember { mutableFloatStateOf(0f) }
                Surface(
                    onClick = { quickAddOpen = true },
                    interactionSource = fabInteraction,
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .padding(end = 16.dp, bottom = 92.dp)
                        .graphicsLayer {
                            translationX = fabOffsetX
                            translationY = fabOffsetY
                        }
                        .pointerInput(Unit) {
                            detectDragGestures { change, dragAmount ->
                                change.consume()
                                fabOffsetX = (fabOffsetX + dragAmount.x).coerceIn(-650f, 16f)
                                fabOffsetY = (fabOffsetY + dragAmount.y).coerceIn(-1100f, 60f)
                            }
                        }
                        .size(56.dp)
                        .springPressScale(fabInteraction)
                        .hardOffsetShadow(
                            color = MaterialTheme.colorScheme.secondary,
                            offsetX = 3.dp,
                            offsetY = 3.dp,
                            cornerRadius = FutureRadii.card
                        ),
                    shape = RoundedCornerShape(FutureRadii.card),
                    color = MaterialTheme.colorScheme.primary,
                    contentColor = MaterialTheme.colorScheme.onPrimary,
                    border = BorderStroke(2.dp, MaterialTheme.colorScheme.onBackground)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Rounded.Add, contentDescription = "Add something (hold and drag to move)")
                    }
                }
            }
        }
    }

    if (quickAddOpen) {
        QuickAddSheet(
            draftTitle = draftTaskTitle,
            onDraftTitleChange = { draftTaskTitle = it },
            draftCategory = draftTaskCategory,
            onDraftCategoryChange = { draftTaskCategory = it },
            onCreateTask = { title, dueAt, dueHasTime, recurrence, category ->
                vm.quickCreateTask(title, dueAt, dueHasTime, recurrence, category)
                draftTaskTitle = ""
                quickAddOpen = false
            },
            onDismiss = { quickAddOpen = false },
            onPick = { route ->
                quickAddOpen = false
                navigateTo(route)
            }
        )
    }
}

private data class TabItem(val route: String, val label: String, val icon: ImageVector)

private val tabItems = listOf(
    TabItem(Routes.HOME, "Home", Icons.Rounded.Home),
    TabItem(Routes.TASKS, "Tasks", Icons.Rounded.Checklist),
    TabItem(Routes.PLANNER, "Plan", Icons.Rounded.ViewAgenda),
    TabItem(Routes.CALENDAR, "Cal", Icons.Rounded.CalendarMonth),
    TabItem(Routes.HABITS, "Habits", Icons.Rounded.Loop),
    TabItem(Routes.LIFE, "Life", Icons.Rounded.Spa)
)

@Composable
private fun FutureNavDock(
    currentRoute: String?,
    pageOffsetProvider: () -> Float,
    onSelect: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier.hardOffsetShadow(
            color = MaterialTheme.colorScheme.primary.copy(alpha = 0.55f),
            offsetX = 0.dp,
            offsetY = 3.dp,
            cornerRadius = FutureRadii.dock
        ),
        shape = RoundedCornerShape(FutureRadii.dock),
        color = MaterialTheme.colorScheme.surface,
        contentColor = MaterialTheme.colorScheme.onSurface,
        border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f))
    ) {
        Box(Modifier.padding(horizontal = 6.dp, vertical = 6.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                tabItems.forEachIndexed { idx, item ->
                    val selected = currentRoute == item.route
                    val tabInteraction = remember { MutableInteractionSource() }
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center,
                        modifier = Modifier
                            .weight(1f)
                            .sizeIn(minWidth = 52.dp, minHeight = 48.dp)
                            .springPressScale(tabInteraction)
                            .clip(RoundedCornerShape(FutureRadii.control))
                            .clickable(interactionSource = tabInteraction, indication = null) { onSelect(item.route) }
                            .padding(horizontal = 6.dp, vertical = 6.dp)
                    ) {
                        Icon(
                            item.icon,
                            contentDescription = item.label,
                            tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(20.dp)
                        )
                        Spacer(Modifier.height(2.dp))
                        Text(
                            item.label,
                            style = MaterialTheme.typography.labelSmall,
                            color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center,
                            maxLines = 1
                        )
                    }
                }
            }
            // Sliding neon underline indicator tied directly to HorizontalPager offset
            Box(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .fillMaxWidth(1f / tabItems.size)
                    .height(2.5.dp)
                    .graphicsLayer {
                        translationX = pageOffsetProvider() * size.width
                    }
                    .padding(horizontal = 10.dp)
                    .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(2.dp))
            )
        }
    }
}

private data class QuickAddItem(val label: String, val hint: String, val icon: ImageVector, val route: String)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun QuickAddSheet(
    draftTitle: String,
    onDraftTitleChange: (String) -> Unit,
    draftCategory: String,
    onDraftCategoryChange: (String) -> Unit,
    onCreateTask: (String, Long?, Boolean, com.future.life.domain.RecurrenceType, String) -> Unit,
    onDismiss: () -> Unit,
    onPick: (String) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val focusRequester = remember { FocusRequester() }
    var ignoreParsedSchedule by remember { mutableStateOf(false) }
    val parsed = remember(draftTitle) { QuickTaskParser.parse(draftTitle) }

    LaunchedEffect(Unit) {
        focusRequester.requestFocus()
    }
    LaunchedEffect(draftTitle) {
        if (ignoreParsedSchedule && draftTitle.isBlank()) ignoreParsedSchedule = false
    }

    val shortcuts = listOf(
        QuickAddItem("Full task", "More options", Icons.Rounded.Checklist, Routes.taskEdit(0L)),
        QuickAddItem("Time block", "Plan part of day", Icons.Rounded.Schedule, Routes.activityEdit(0L)),
        QuickAddItem("Event", "Date on calendar", Icons.Rounded.Event, Routes.eventEdit(0L)),
        QuickAddItem("Habit", "Daily ritual", Icons.Rounded.TrackChanges, Routes.habitEdit(0L)),
        QuickAddItem("Note", "Thought to keep", Icons.Rounded.EditNote, Routes.noteEdit(0L)),
        QuickAddItem("Focus", "Start deep work", Icons.Rounded.Timer, Routes.FOCUS),
        QuickAddItem("Goal", "Direction", Icons.Rounded.Flag, Routes.goalEdit(0L)),
        QuickAddItem("Tracker", "Number to watch", Icons.Rounded.ShowChart, Routes.trackerEdit(0L)),
        QuickAddItem("Routine", "Sequence", Icons.Rounded.Repeat, Routes.routineEdit(0L))
    )
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = FutureRadii.dock, topEnd = FutureRadii.dock)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp)
                .padding(bottom = 24.dp)
        ) {
            Text("Quick add task", style = MaterialTheme.typography.headlineSmall, color = MaterialTheme.colorScheme.onSurface)
            Spacer(Modifier.height(2.dp))
            Text(
                "Try \"gym tomorrow 6pm\" or \"pay rent every 1st\". Drafts stay saved.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(10.dp))
            FutureTextField(
                value = draftTitle,
                onValueChange = onDraftTitleChange,
                label = "What needs doing?",
                placeholder = "e.g. Call mom fri",
                modifier = Modifier.focusRequester(focusRequester)
            )
            if (parsed.previewLabel != null && !ignoreParsedSchedule) {
                Spacer(Modifier.height(8.dp))
                PillChip(
                    text = "${parsed.previewLabel} (tap to clear)",
                    selected = true,
                    onClick = { ignoreParsedSchedule = true },
                    leadingIcon = Icons.Rounded.Schedule
                )
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Presets.taskCategories.forEach { cat ->
                    PillChip(
                        text = cat,
                        selected = draftCategory == cat,
                        onClick = { onDraftCategoryChange(cat) }
                    )
                }
            }
            Spacer(Modifier.height(12.dp))
            PrimaryButton(
                text = "Add task",
                enabled = draftTitle.isNotBlank(),
                icon = Icons.Rounded.Add,
                modifier = Modifier.fillMaxWidth(),
                onClick = {
                    if (ignoreParsedSchedule) {
                        onCreateTask(
                            draftTitle.trim(),
                            null,
                            false,
                            com.future.life.domain.RecurrenceType.NONE,
                            draftCategory
                        )
                    } else {
                        onCreateTask(
                            parsed.title,
                            parsed.dueAt,
                            parsed.dueHasTime,
                            parsed.recurrence,
                            draftCategory
                        )
                    }
                }
            )
            Spacer(Modifier.height(14.dp))
            FutureDivider()
            Spacer(Modifier.height(10.dp))
            Text("Or create something else", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
            Spacer(Modifier.height(8.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                shortcuts.forEach { item ->
                    PillChip(
                        text = item.label,
                        selected = false,
                        leadingIcon = item.icon,
                        onClick = { onPick(item.route) }
                    )
                }
            }
        }
    }
}
