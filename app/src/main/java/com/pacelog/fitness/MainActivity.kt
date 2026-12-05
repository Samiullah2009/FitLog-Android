package com.pacelog.fitness

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import com.pacelog.fitness.data.ThemeMode
import com.pacelog.fitness.ui.PaceLogViewModel
import com.pacelog.fitness.ui.ProfileUiState
import com.pacelog.fitness.ui.components.FitLogIcons
import com.pacelog.fitness.ui.screens.DashboardScreen
import com.pacelog.fitness.ui.screens.HistoryScreen
import com.pacelog.fitness.ui.screens.OnboardingScreen
import com.pacelog.fitness.ui.screens.ProfileSettingsScreen
import com.pacelog.fitness.ui.screens.ReportsScreen
import com.pacelog.fitness.ui.screens.ScheduleScreen
import com.pacelog.fitness.ui.screens.StartupSplashScreen
import com.pacelog.fitness.ui.screens.StopwatchTimerScreen
import com.pacelog.fitness.ui.screens.WorkoutLoggerScreen
import com.pacelog.fitness.ui.screens.WorkoutSummaryScreen
import com.pacelog.fitness.ui.theme.FitColors
import com.pacelog.fitness.ui.theme.PaceLogTheme
import java.time.LocalDate

private enum class NavTab { DASHBOARD, HISTORY, SCHEDULE, REPORTS, PROFILE }

private sealed interface ScreenRoute {
    data class Tab(val tab: NavTab) : ScreenRoute
    data class Logger(val workoutId: String?, val isDay1: Boolean, val isMissed: Boolean) : ScreenRoute
    data class Summary(val workoutId: String) : ScreenRoute
    data class StopwatchTimer(val returnToTab: NavTab) : ScreenRoute
}

class MainActivity : ComponentActivity() {
    private val viewModel: PaceLogViewModel by viewModels()
    private val navHideHandler = Handler(Looper.getMainLooper())
    private val hideNavRunnable = Runnable { hideSystemNavigationBars() }
    private var lastHideRequestedAt = 0L

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setupAutoHideNavigationBars()

        setContent {
            val profileState by viewModel.profileState.collectAsState()
            val workouts by viewModel.workouts.collectAsState()
            val workoutUiItems by viewModel.workoutUiItems.collectAsState()
            val weeklySummary by viewModel.weeklySummary.collectAsState()
            val completedPlanDays by viewModel.completedPlanDays.collectAsState()
            val completedPlan2Days by viewModel.completedPlan2Days.collectAsState()
            val stopwatchState by viewModel.stopwatchState.collectAsState()
            val timerState by viewModel.timerState.collectAsState()
            var route by remember { mutableStateOf<ScreenRoute>(ScreenRoute.Tab(NavTab.DASHBOARD)) }
            var splashDone by remember { mutableStateOf(false) }

            val activeTheme = (profileState as? ProfileUiState.Ready)?.profile?.themeMode ?: ThemeMode.LIGHT
            val isClockActive = stopwatchState.isRunning || timerState.isRunning

            PaceLogTheme(themeMode = activeTheme) {
                Box(modifier = Modifier.fillMaxSize()) {
                    when (val state = profileState) {
                        ProfileUiState.Loading -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(MaterialTheme.colorScheme.background)
                            )
                        }
                        ProfileUiState.NeedsOnboarding -> {
                            Scaffold(
                                contentWindowInsets = WindowInsets.safeDrawing.only(
                                    WindowInsetsSides.Top + WindowInsetsSides.Horizontal
                                )
                            ) { innerPadding ->
                                Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                                    OnboardingScreen(onComplete = { dob, w, h, sex ->
                                        viewModel.saveProfile(dob, w, h, sex)
                                    })
                                }
                            }
                        }
                        is ProfileUiState.Ready -> {
                            val activeProfile = state.profile
                            val todayStr = remember { LocalDate.now().toString() }
                            val nextDayNum = remember(workouts, todayStr) {
                                if (workouts.isEmpty()) 1 else workouts.count { it.date < todayStr } + 1
                            }
                            val navItemColors = NavigationBarItemDefaults.colors(
                                selectedIconColor = FitColors.EmeraldHero,
                                selectedTextColor = FitColors.EmeraldHero,
                                indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                            )

                            Scaffold(
                                contentWindowInsets = WindowInsets.safeDrawing.only(
                                    WindowInsetsSides.Top + WindowInsetsSides.Horizontal
                                ),
                                bottomBar = {
                                    if (route is ScreenRoute.Tab) {
                                        val currentTab = (route as ScreenRoute.Tab).tab
                                        NavigationBar(
                                            containerColor = MaterialTheme.colorScheme.surface,
                                            tonalElevation = 0.dp
                                        ) {
                                            NavigationBarItem(
                                                selected = currentTab == NavTab.DASHBOARD,
                                                onClick = { route = ScreenRoute.Tab(NavTab.DASHBOARD) },
                                                icon = { Icon(Icons.Default.Home, contentDescription = "Home") },
                                                label = { Text("Home", maxLines = 1, softWrap = false) },
                                                colors = navItemColors
                                            )
                                            NavigationBarItem(
                                                selected = currentTab == NavTab.HISTORY,
                                                onClick = { route = ScreenRoute.Tab(NavTab.HISTORY) },
                                                icon = { Icon(FitLogIcons.History, contentDescription = "History") },
                                                label = { Text("History", maxLines = 1, softWrap = false) },
                                                colors = navItemColors
                                            )
                                            NavigationBarItem(
                                                selected = currentTab == NavTab.SCHEDULE,
                                                onClick = { route = ScreenRoute.Tab(NavTab.SCHEDULE) },
                                                icon = { Icon(FitLogIcons.Schedule, contentDescription = "Schedule") },
                                                label = { Text("Schedule", maxLines = 1, softWrap = false) },
                                                colors = navItemColors
                                            )
                                            NavigationBarItem(
                                                selected = currentTab == NavTab.REPORTS,
                                                onClick = { route = ScreenRoute.Tab(NavTab.REPORTS) },
                                                icon = { Icon(FitLogIcons.BarChart, contentDescription = "Reports") },
                                                label = { Text("Reports", maxLines = 1, softWrap = false) },
                                                colors = navItemColors
                                            )
                                            NavigationBarItem(
                                                selected = currentTab == NavTab.PROFILE,
                                                onClick = { route = ScreenRoute.Tab(NavTab.PROFILE) },
                                                icon = { Icon(Icons.Default.Person, contentDescription = "Profile") },
                                                label = { Text("Profile", maxLines = 1, softWrap = false) },
                                                colors = navItemColors
                                            )
                                        }
                                    }
                                }
                            ) { innerPadding ->
                                // Lightweight fade route transition (zero GPU overdraw on 1GB RAM)
                                AnimatedContent(
                                    targetState = route,
                                    transitionSpec = {
                                        fadeIn(animationSpec = tween(150)) togetherWith fadeOut(animationSpec = tween(100))
                                    },
                                    label = "route_transition",
                                    modifier = Modifier.fillMaxSize().padding(innerPadding)
                                ) { r ->
                                    when (r) {
                                        is ScreenRoute.StopwatchTimer -> {
                                            StopwatchTimerScreen(
                                                stopwatch = stopwatchState,
                                                timer = timerState,
                                                onToggleStopwatch = { viewModel.toggleStopwatch() },
                                                onLapStopwatch = { viewModel.lapStopwatch() },
                                                onResetStopwatch = { viewModel.resetStopwatch() },
                                                onSelectTimerPreset = { viewModel.selectTimerPreset(it) },
                                                onAdjustTimerSeconds = { viewModel.adjustTimerSeconds(it) },
                                                onToggleTimer = { viewModel.toggleTimer() },
                                                onMarkTimerFinished = { viewModel.markTimerFinished() },
                                                onDismissTimerAlert = { viewModel.dismissTimerAlert() },
                                                onResetTimer = { viewModel.resetTimer() },
                                                onBack = { route = ScreenRoute.Tab(r.returnToTab) }
                                            )
                                        }
                                        is ScreenRoute.Logger -> {
                                            val existing = r.workoutId?.let { id -> workouts.find { it.id == id } }
                                            WorkoutLoggerScreen(
                                                existing = existing,
                                                isDay1Setup = r.isDay1,
                                                isMissedDay = r.isMissed,
                                                nextDayNumber = nextDayNum,
                                                onSave = { entity, onError ->
                                                    viewModel.saveWorkout(entity, onError) { saved ->
                                                        route = ScreenRoute.Summary(saved.id)
                                                    }
                                                },
                                                onCancel = {
                                                    route = existing?.let { ScreenRoute.Summary(it.id) }
                                                        ?: ScreenRoute.Tab(NavTab.DASHBOARD)
                                                }
                                            )
                                        }
                                        is ScreenRoute.Summary -> {
                                            val w = workouts.find { it.id == r.workoutId }
                                            if (w != null) {
                                                WorkoutSummaryScreen(
                                                    workout = w,
                                                    onEdit = { route = ScreenRoute.Logger(w.id, isDay1 = false, isMissed = false) },
                                                    onDelete = {
                                                        viewModel.deleteWorkout(w.id)
                                                        route = ScreenRoute.Tab(NavTab.HISTORY)
                                                    },
                                                    onBack = { route = ScreenRoute.Tab(NavTab.DASHBOARD) }
                                                )
                                            }
                                        }
                                        is ScreenRoute.Tab -> when (r.tab) {
                                            NavTab.DASHBOARD -> DashboardScreen(
                                                profile = activeProfile,
                                                workoutItems = workoutUiItems,
                                                weeklySummary = weeklySummary,
                                                isClockActive = isClockActive,
                                                onQuickLogToday = {
                                                    if (workouts.isEmpty()) {
                                                        route = ScreenRoute.Logger(null, isDay1 = true, isMissed = false)
                                                    } else {
                                                        val todayW = workouts.find { it.date == todayStr }
                                                        route = if (todayW != null) ScreenRoute.Summary(todayW.id)
                                                        else ScreenRoute.Logger(null, isDay1 = false, isMissed = false)
                                                    }
                                                },
                                                onLogMissedDay = {
                                                    route = ScreenRoute.Logger(null, isDay1 = workouts.isEmpty(), isMissed = true)
                                                },
                                                onOpenStopwatchTimer = {
                                                    route = ScreenRoute.StopwatchTimer(NavTab.DASHBOARD)
                                                },
                                                onOpenWorkout = { route = ScreenRoute.Summary(it.id) },
                                                onOpenReports = { route = ScreenRoute.Tab(NavTab.REPORTS) },
                                                onOpenSchedule = { route = ScreenRoute.Tab(NavTab.SCHEDULE) }
                                            )
                                            NavTab.HISTORY -> HistoryScreen(
                                                workoutItems = workoutUiItems,
                                                onOpenWorkout = { route = ScreenRoute.Summary(it.id) },
                                                onLogMissedDay = {
                                                    route = ScreenRoute.Logger(null, isDay1 = workouts.isEmpty(), isMissed = true)
                                                }
                                            )
                                            NavTab.SCHEDULE -> ScheduleScreen(
                                                currentDayNumber = nextDayNum,
                                                completedDays = completedPlanDays,
                                                completedSchedule2Days = completedPlan2Days,
                                                onToggleDay = { viewModel.togglePlanDay(it) },
                                                onToggleSchedule2Day = { viewModel.togglePlan2Day(it) },
                                                onOpenStopwatchTimer = {
                                                    route = ScreenRoute.StopwatchTimer(NavTab.SCHEDULE)
                                                }
                                            )
                                            NavTab.REPORTS -> ReportsScreen(workouts = workouts)
                                            NavTab.PROFILE -> ProfileSettingsScreen(
                                                profile = activeProfile,
                                                onSaveProfile = { dob, w, h, sex -> viewModel.saveProfile(dob, w, h, sex) },
                                                onSetTheme = { viewModel.setThemeMode(it) },
                                                onExportJson = { viewModel.exportJson() },
                                                onExportCsv = { viewModel.exportCsv() },
                                                onRestoreBackup = { viewModel.restoreBackup(it) }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // Smooth startup splash overlay (~650ms once on cold launch, then cleanly removed from composition)
                    AnimatedVisibility(
                        visible = !splashDone,
                        exit = fadeOut(animationSpec = tween(220))
                    ) {
                        StartupSplashScreen(onFinished = { splashDone = true })
                    }
                }
            }
        }
    }

    private fun setupAutoHideNavigationBars() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE

        ViewCompat.setOnApplyWindowInsetsListener(window.decorView) { view, insets ->
            val navVisible = insets.isVisible(WindowInsetsCompat.Type.navigationBars())
            val imeVisible = insets.isVisible(WindowInsetsCompat.Type.ime())
            val now = SystemClock.uptimeMillis()
            if (navVisible && !imeVisible && hasWindowFocus() && now - lastHideRequestedAt > 1200L) {
                lastHideRequestedAt = now
                scheduleHideNavigationBars(2500L)
            }
            ViewCompat.onApplyWindowInsets(view, insets)
        }
        scheduleHideNavigationBars(2000L)
    }

    private fun scheduleHideNavigationBars(delayMs: Long) {
        navHideHandler.removeCallbacks(hideNavRunnable)
        navHideHandler.postDelayed(hideNavRunnable, delayMs)
    }

    private fun hideSystemNavigationBars() {
        if (!hasWindowFocus()) return
        val controller = WindowCompat.getInsetsController(window, window.decorView)
        controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller.hide(WindowInsetsCompat.Type.navigationBars())
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) {
            scheduleHideNavigationBars(1800L)
        } else {
            navHideHandler.removeCallbacks(hideNavRunnable)
        }
    }

    override fun onPause() {
        super.onPause()
        navHideHandler.removeCallbacks(hideNavRunnable)
    }

    override fun onDestroy() {
        super.onDestroy()
        navHideHandler.removeCallbacks(hideNavRunnable)
    }
}
