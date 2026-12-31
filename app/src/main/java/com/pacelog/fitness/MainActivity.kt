package com.pacelog.fitness

import android.os.Bundle
import android.os.Handler
import android.os.Looper
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import dagger.hilt.android.AndroidEntryPoint
import com.pacelog.fitness.data.DarkPaletteStyle
import com.pacelog.fitness.data.ThemeMode
import com.pacelog.fitness.domain.SoundEffectsEngine
import com.pacelog.fitness.ui.PaceLogViewModel
import com.pacelog.fitness.ui.ProfileUiState
import com.pacelog.fitness.ui.components.FitLogIcons
import com.pacelog.fitness.ui.screens.AuthAccountScreen
import com.pacelog.fitness.ui.screens.BmiCalculatorScreen
import com.pacelog.fitness.ui.screens.DashboardScreen
import com.pacelog.fitness.ui.screens.FitnessToolTab
import com.pacelog.fitness.ui.screens.HistoryScreen
import com.pacelog.fitness.ui.screens.OnboardingScreen
import com.pacelog.fitness.ui.screens.ProfileSettingsScreen
import com.pacelog.fitness.ui.screens.ReportsScreen
import com.pacelog.fitness.ui.screens.ScheduleScreen
import com.pacelog.fitness.ui.screens.StartupSplashScreen
import com.pacelog.fitness.ui.screens.StopwatchTimerScreen
import com.pacelog.fitness.ui.screens.ToolsHubScreen
import com.pacelog.fitness.ui.screens.WorkoutLoggerScreen
import com.pacelog.fitness.ui.screens.WorkoutSummaryScreen
import com.pacelog.fitness.ui.theme.LocalGlassPalette
import com.pacelog.fitness.ui.theme.PaceLogTheme
import java.time.LocalDate

private enum class NavTab { DASHBOARD, JOURNAL, SCHEDULE, TOOLS, PROFILE }

private sealed interface ScreenRoute {
    data class Tab(val tab: NavTab) : ScreenRoute
    data class Logger(val workoutId: String?, val isDay1: Boolean, val isMissed: Boolean) : ScreenRoute
    data class Summary(val workoutId: String) : ScreenRoute
    data class StopwatchTimer(val returnToTab: NavTab) : ScreenRoute
    data class BmiCalculator(val returnToTab: NavTab) : ScreenRoute
}

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    private val viewModel: PaceLogViewModel by viewModels()
    private val navHideHandler = Handler(Looper.getMainLooper())
    private val hideNavRunnable = Runnable { hideSystemNavigationBars() }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        SoundEffectsEngine.init(applicationContext)
        setupAutoHideNavigationBars()

        setContent {
            val profileState by viewModel.profileState.collectAsState()
            val accounts by viewModel.accounts.collectAsState()
            val activeAccount by viewModel.activeAccount.collectAsState()
            val accountProfiles by viewModel.accountProfiles.collectAsState()
            val workouts by viewModel.workouts.collectAsState()
            val workoutUiItems by viewModel.workoutUiItems.collectAsState()
            val weeklySummary by viewModel.weeklySummary.collectAsState()
            val completedPlanDays by viewModel.completedPlanDays.collectAsState()
            val completedPlan2Days by viewModel.completedPlan2Days.collectAsState()
            val stopwatchState by viewModel.stopwatchState.collectAsState()
            val timerState by viewModel.timerState.collectAsState()
            val clockSettings by viewModel.clockSettings.collectAsState()
            val lastSyncAt by viewModel.lastSyncAt.collectAsState()
            val cloudUserEmail by viewModel.cloudUserEmail.collectAsState()
            val isCloudSyncing by viewModel.isCloudSyncing.collectAsState()
            val cloudSyncMessage by viewModel.cloudSyncMessage.collectAsState()
            var route by remember { mutableStateOf<ScreenRoute>(ScreenRoute.Tab(NavTab.DASHBOARD)) }
            var journalMode by remember { mutableIntStateOf(0) } // 0 = History, 1 = Reports & PDF
            var selectedToolTab by remember { mutableStateOf<FitnessToolTab?>(null) }
            var toolDeckResetKey by remember { mutableIntStateOf(0) }
            var splashDone by remember { mutableStateOf(false) }

            val readyProfile = (profileState as? ProfileUiState.Ready)?.profile
            val activeTheme = readyProfile?.themeMode ?: ThemeMode.LIGHT
            val activeDarkPalette = readyProfile?.darkPalette ?: DarkPaletteStyle.OBSIDIAN_EMERALD
            val isClockActive = stopwatchState.isRunning || timerState.isRunning

            PaceLogTheme(themeMode = activeTheme, darkPaletteStyle = activeDarkPalette) {
                val glass = LocalGlassPalette.current
                Box(modifier = Modifier.fillMaxSize()) {
                    when (val state = profileState) {
                        ProfileUiState.Loading -> {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(MaterialTheme.colorScheme.background)
                            )
                        }
                        ProfileUiState.NeedsAuth -> {
                            Scaffold(
                                contentWindowInsets = WindowInsets.safeDrawing.only(
                                    WindowInsetsSides.Top + WindowInsetsSides.Horizontal
                                )
                            ) { innerPadding ->
                                Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                                    AuthAccountScreen(
                                        existingAccounts = accounts,
                                        isCloudSyncing = isCloudSyncing,
                                        onSignIn = { u, p, onErr -> viewModel.loginAccount(u, p, onErr) },
                                        onCreateAccount = { u, d, p, onErr -> viewModel.registerAccount(u, d, p, onErr) },
                                        onGmailSignIn = { onErr ->
                                            viewModel.signInWithGmailAndSync(
                                                activityContext = this@MainActivity,
                                                unlockAfterPull = true,
                                                onError = onErr
                                            )
                                        },
                                        onRestoreJson = { raw, cb ->
                                            viewModel.restoreFromAnyJson(raw, cb)
                                        }
                                    )
                                }
                            }
                        }
                        ProfileUiState.NeedsOnboarding -> {
                            Scaffold(
                                contentWindowInsets = WindowInsets.safeDrawing.only(
                                    WindowInsetsSides.Top + WindowInsetsSides.Horizontal
                                )
                            ) { innerPadding ->
                                Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                                    OnboardingScreen(
                                        accountDisplayName = activeAccount?.displayName ?: "My Profile",
                                        onComplete = { pName, dob, w, h, sex, goal, actLevel ->
                                            viewModel.completeOnboardingProfile(pName, dob, w, h, sex, goal, actLevel)
                                        }
                                    )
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
                                selectedIconColor = glass.accentColor,
                                selectedTextColor = glass.accentColor,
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
                                                selected = currentTab == NavTab.JOURNAL,
                                                onClick = { route = ScreenRoute.Tab(NavTab.JOURNAL) },
                                                icon = { Icon(FitLogIcons.Journal, contentDescription = "Journal") },
                                                label = { Text("Journal", maxLines = 1, softWrap = false) },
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
                                                selected = currentTab == NavTab.TOOLS,
                                                onClick = {
                                                    selectedToolTab = null
                                                    toolDeckResetKey += 1
                                                    route = ScreenRoute.Tab(NavTab.TOOLS)
                                                },
                                                icon = { Icon(FitLogIcons.Tools, contentDescription = "Tools") },
                                                label = { Text(if (isClockActive) "Tools •" else "Tools", maxLines = 1, softWrap = false) },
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
                                // Hardware-friendly fade + gentle vertical settle transition
                                AnimatedContent(
                                    targetState = route,
                                    transitionSpec = {
                                        (fadeIn(animationSpec = tween(180)) +
                                            slideInVertically(animationSpec = tween(180)) { it / 32 }) togetherWith
                                            fadeOut(animationSpec = tween(120))
                                    },
                                    label = "route_transition",
                                    modifier = Modifier.fillMaxSize().padding(innerPadding)
                                ) { r ->
                                    when (r) {
                                        is ScreenRoute.StopwatchTimer -> {
                                            StopwatchTimerScreen(
                                                stopwatch = stopwatchState,
                                                timer = timerState,
                                                clockSettings = clockSettings,
                                                onToggleStopwatch = { viewModel.toggleStopwatch() },
                                                onLapStopwatch = { viewModel.lapStopwatch() },
                                                onResetStopwatch = { viewModel.resetStopwatch() },
                                                onSelectTimerPreset = { viewModel.selectTimerPreset(it) },
                                                onAdjustTimerSeconds = { viewModel.adjustTimerSeconds(it) },
                                                onToggleTimer = { viewModel.toggleTimer() },
                                                onMarkTimerFinished = { viewModel.markTimerFinished() },
                                                onDismissTimerAlert = { viewModel.dismissTimerAlert() },
                                                onResetTimer = { viewModel.resetTimer() },
                                                onSetClockTheme = { viewModel.setClockTheme(it) },
                                                onSetSfxEnabled = { viewModel.setSfxEnabled(it) },
                                                onSetCountdownBeep = { viewModel.setCountdownBeep(it) },
                                                onSetAlarmSound = { s, p -> viewModel.setAlarmSound(s, p) },
                                                onSetTickSound = { s, p -> viewModel.setTickSound(s, p) },
                                                onStopAlarmAudio = { viewModel.stopAlarmAudio() },
                                                onBack = { route = ScreenRoute.Tab(r.returnToTab) }
                                            )
                                        }
                                        is ScreenRoute.BmiCalculator -> {
                                            BmiCalculatorScreen(
                                                activeProfile = activeProfile,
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
                                                allWorkouts = workouts,
                                                weightKg = activeProfile.weightKg,
                                                onSave = { entity, onError ->
                                                    viewModel.saveWorkout(entity, onError) { saved ->
                                                        route = ScreenRoute.Summary(saved.id)
                                                    }
                                                },
                                                onSwitchToWorkout = { targetId ->
                                                    route = ScreenRoute.Logger(targetId, isDay1 = false, isMissed = false)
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
                                                    profile = activeProfile,
                                                    workout = w,
                                                    onEdit = { route = ScreenRoute.Logger(w.id, isDay1 = false, isMissed = false) },
                                                    onDelete = {
                                                        viewModel.deleteWorkout(w.id)
                                                        journalMode = 0
                                                        route = ScreenRoute.Tab(NavTab.JOURNAL)
                                                    },
                                                    onBack = { route = ScreenRoute.Tab(NavTab.DASHBOARD) }
                                                )
                                            }
                                        }
                                        is ScreenRoute.Tab -> when (r.tab) {
                                            NavTab.DASHBOARD -> DashboardScreen(
                                                profile = activeProfile,
                                                profileCount = accountProfiles.size,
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
                                                onOpenTools = { tab ->
                                                    selectedToolTab = tab
                                                    route = ScreenRoute.Tab(NavTab.TOOLS)
                                                },
                                                onOpenProfile = {
                                                    route = ScreenRoute.Tab(NavTab.PROFILE)
                                                },
                                                onOpenWorkout = { route = ScreenRoute.Summary(it.id) },
                                                onOpenReports = {
                                                    journalMode = 1
                                                    route = ScreenRoute.Tab(NavTab.JOURNAL)
                                                },
                                                onOpenHistory = {
                                                    journalMode = 0
                                                    route = ScreenRoute.Tab(NavTab.JOURNAL)
                                                },
                                                onOpenSchedule = { route = ScreenRoute.Tab(NavTab.SCHEDULE) }
                                            )
                                            NavTab.JOURNAL -> Column(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .background(MaterialTheme.colorScheme.background)
                                            ) {
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .padding(horizontal = 16.dp, vertical = 10.dp),
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    listOf(
                                                        Triple(0, "History", FitLogIcons.History),
                                                        Triple(1, "Reports & PDF", FitLogIcons.BarChart)
                                                    ).forEach { (idx, title, ic) ->
                                                        val sel = journalMode == idx
                                                        Surface(
                                                            shape = RoundedCornerShape(14.dp),
                                                            color = if (sel) glass.accentSoftBg else glass.innerWellBg,
                                                            border = BorderStroke(
                                                                if (sel) 1.5.dp else 1.dp,
                                                                if (sel) glass.accentColor else MaterialTheme.colorScheme.outline
                                                            ),
                                                            modifier = Modifier
                                                                .weight(1f)
                                                                .clickable { journalMode = idx }
                                                        ) {
                                                            Row(
                                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                            ) {
                                                                Icon(
                                                                    imageVector = ic,
                                                                    contentDescription = title,
                                                                    tint = if (sel) glass.accentColor else MaterialTheme.colorScheme.onSurfaceVariant
                                                                )
                                                                Text(
                                                                    title,
                                                                    style = MaterialTheme.typography.labelLarge,
                                                                    fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                                                                    color = if (sel) glass.accentColor else MaterialTheme.colorScheme.onSurface,
                                                                    maxLines = 1,
                                                                    softWrap = false
                                                                )
                                                            }
                                                        }
                                                    }
                                                }
                                                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                                                AnimatedContent(
                                                    targetState = journalMode,
                                                    transitionSpec = {
                                                        fadeIn(tween(150)) togetherWith fadeOut(tween(100))
                                                    },
                                                    label = "journal_tab_switch",
                                                    modifier = Modifier.weight(1f).fillMaxWidth()
                                                ) { mode ->
                                                    if (mode == 0) {
                                                        HistoryScreen(
                                                            profile = activeProfile,
                                                            workoutItems = workoutUiItems,
                                                            onOpenWorkout = { route = ScreenRoute.Summary(it.id) },
                                                            onLogMissedDay = {
                                                                route = ScreenRoute.Logger(null, isDay1 = workouts.isEmpty(), isMissed = true)
                                                            },
                                                            embeddedHeaderPadding = PaddingValues(16.dp)
                                                        )
                                                    } else {
                                                        ReportsScreen(
                                                            profile = activeProfile,
                                                            workouts = workouts,
                                                            embeddedHeaderPadding = PaddingValues(16.dp)
                                                        )
                                                    }
                                                }
                                            }
                                            NavTab.SCHEDULE -> ScheduleScreen(
                                                currentDayNumber = nextDayNum,
                                                completedDays = completedPlanDays,
                                                completedSchedule2Days = completedPlan2Days,
                                                onToggleDay = { viewModel.togglePlanDay(it) },
                                                onToggleSchedule2Day = { viewModel.togglePlan2Day(it) },
                                                onOpenStopwatchTimer = {
                                                    selectedToolTab = FitnessToolTab.TIMER
                                                    route = ScreenRoute.Tab(NavTab.TOOLS)
                                                }
                                            )
                                            NavTab.TOOLS -> ToolsHubScreen(
                                                profile = activeProfile,
                                                workouts = workouts,
                                                initialTool = selectedToolTab,
                                                deckResetKey = toolDeckResetKey,
                                                stopwatch = stopwatchState,
                                                timer = timerState,
                                                clockSettings = clockSettings,
                                                onToggleStopwatch = { viewModel.toggleStopwatch() },
                                                onLapStopwatch = { viewModel.lapStopwatch() },
                                                onResetStopwatch = { viewModel.resetStopwatch() },
                                                onSelectTimerPreset = { viewModel.selectTimerPreset(it) },
                                                onAdjustTimerSeconds = { viewModel.adjustTimerSeconds(it) },
                                                onToggleTimer = { viewModel.toggleTimer() },
                                                onMarkTimerFinished = { viewModel.markTimerFinished() },
                                                onDismissTimerAlert = { viewModel.dismissTimerAlert() },
                                                onResetTimer = { viewModel.resetTimer() },
                                                onSetClockTheme = { viewModel.setClockTheme(it) },
                                                onSetSfxEnabled = { viewModel.setSfxEnabled(it) },
                                                onSetCountdownBeep = { viewModel.setCountdownBeep(it) },
                                                onSetAlarmSound = { s, p -> viewModel.setAlarmSound(s, p) },
                                                onSetTickSound = { s, p -> viewModel.setTickSound(s, p) },
                                                onStopAlarmAudio = { viewModel.stopAlarmAudio() }
                                            )
                                            NavTab.PROFILE -> ProfileSettingsScreen(
                                                account = activeAccount,
                                                profiles = accountProfiles,
                                                profile = activeProfile,
                                                clockSettings = clockSettings,
                                                onSwitchProfile = { viewModel.switchProfile(it) },
                                                onCreateProfile = { n, d, w, h, s, g, a, done ->
                                                    viewModel.createAdditionalProfile(n, d, w, h, s, g, a, done)
                                                },
                                                onDeleteProfile = { pid, err -> viewModel.deleteProfile(pid, err) },
                                                onSetAccountPassword = { p, err, ok -> viewModel.setAccountPassword(p, err, ok) },
                                                onLockOrSwitchAccount = {
                                                    route = ScreenRoute.Tab(NavTab.DASHBOARD)
                                                    viewModel.lockOrSwitchAccount()
                                                },
                                                onSaveDetailedProfile = { viewModel.saveDetailedProfile(it) },
                                                onSetTheme = { viewModel.setThemeMode(it) },
                                                onSetDarkPalette = { viewModel.setDarkPalette(it) },
                                                onSetClockTheme = { viewModel.setClockTheme(it) },
                                                onSetSfxEnabled = { viewModel.setSfxEnabled(it) },
                                                onSetCountdownBeep = { viewModel.setCountdownBeep(it) },
                                                onSetAlarmSound = { s, p -> viewModel.setAlarmSound(s, p) },
                                                onSetTickSound = { s, p -> viewModel.setTickSound(s, p) },
                                                onOpenBmiCalculator = {
                                                    selectedToolTab = FitnessToolTab.BMI
                                                    route = ScreenRoute.Tab(NavTab.TOOLS)
                                                },
                                                onExportJson = { viewModel.exportJson() },
                                                onExportCsv = { viewModel.exportCsv() },
                                                onRestoreBackup = { viewModel.restoreBackup(it) },
                                                lastSyncAt = lastSyncAt,
                                                cloudUserEmail = cloudUserEmail,
                                                isCloudSyncing = isCloudSyncing,
                                                cloudSyncMessage = cloudSyncMessage,
                                                onGmailSignIn = { onErr ->
                                                    viewModel.signInWithGmailAndSync(
                                                        activityContext = this@MainActivity,
                                                        unlockAfterPull = false,
                                                        onError = onErr
                                                    )
                                                },
                                                onSyncCloudNow = {
                                                    viewModel.syncWithCloudNow(quiet = false, unlockAfterPull = false)
                                                },
                                                onSignOutCloud = { viewModel.signOutCloud() },
                                                onRestoreFullJson = { raw, cb ->
                                                    viewModel.restoreFromAnyJson(raw, cb)
                                                },
                                                onPrepareSyncBundle = { cb -> viewModel.prepareSyncBundleFile(this@MainActivity, cb) },
                                                onMergeSyncBundle = { raw, cb -> viewModel.mergeIncomingSyncBundle(raw, cb) }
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
        scheduleHideNavigationBars(1200L)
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
            scheduleHideNavigationBars(900L)
        } else {
            navHideHandler.removeCallbacks(hideNavRunnable)
        }
    }

    override fun onStart() {
        super.onStart()
        viewModel.onAppForeground()
    }

    override fun onPause() {
        super.onPause()
        navHideHandler.removeCallbacks(hideNavRunnable)
    }

    override fun onStop() {
        super.onStop()
        navHideHandler.removeCallbacks(hideNavRunnable)
        SoundEffectsEngine.releaseTransientAudio()
    }

    override fun onDestroy() {
        super.onDestroy()
        navHideHandler.removeCallbacks(hideNavRunnable)
        SoundEffectsEngine.releaseTransientAudio()
    }
}
