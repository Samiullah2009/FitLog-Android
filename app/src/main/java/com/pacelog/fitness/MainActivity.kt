package com.pacelog.fitness

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.pacelog.fitness.data.ThemeMode
import com.pacelog.fitness.ui.PaceLogViewModel
import com.pacelog.fitness.ui.screens.DashboardScreen
import com.pacelog.fitness.ui.screens.HistoryScreen
import com.pacelog.fitness.ui.screens.OnboardingScreen
import com.pacelog.fitness.ui.screens.ProfileSettingsScreen
import com.pacelog.fitness.ui.screens.ReportsScreen
import com.pacelog.fitness.ui.screens.WorkoutLoggerScreen
import com.pacelog.fitness.ui.screens.WorkoutSummaryScreen
import com.pacelog.fitness.ui.theme.PaceLogTheme
import java.time.LocalDate

private enum class NavTab { DASHBOARD, HISTORY, REPORTS, PROFILE }

private sealed interface ScreenRoute {
    data class Tab(val tab: NavTab) : ScreenRoute
    data class Logger(val workoutId: String?, val isDay1: Boolean, val isMissed: Boolean) : ScreenRoute
    data class Summary(val workoutId: String) : ScreenRoute
}

class MainActivity : ComponentActivity() {
    private val viewModel: PaceLogViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val profile by viewModel.profile.collectAsState()
            val workouts by viewModel.workouts.collectAsState()
            var route by remember { mutableStateOf<ScreenRoute>(ScreenRoute.Tab(NavTab.DASHBOARD)) }

            PaceLogTheme(themeMode = profile?.themeMode ?: ThemeMode.SYSTEM) {
                val activeProfile = profile
                if (activeProfile == null) {
                    OnboardingScreen(onComplete = { dob, w, h, sex ->
                        viewModel.saveProfile(dob, w, h, sex)
                    })
                } else {
                    val todayStr = LocalDate.now().toString()
                    val nextDayNum = if (workouts.isEmpty()) 1 else workouts.count { it.date < todayStr } + 1

                    Scaffold(
                        bottomBar = {
                            if (route is ScreenRoute.Tab) {
                                val currentTab = (route as ScreenRoute.Tab).tab
                                NavigationBar {
                                    NavigationBarItem(
                                        selected = currentTab == NavTab.DASHBOARD,
                                        onClick = { route = ScreenRoute.Tab(NavTab.DASHBOARD) },
                                        icon = { Icon(Icons.Default.Home, contentDescription = "Dashboard") },
                                        label = { Text("Dashboard") }
                                    )
                                    NavigationBarItem(
                                        selected = currentTab == NavTab.HISTORY,
                                        onClick = { route = ScreenRoute.Tab(NavTab.HISTORY) },
                                        icon = { Icon(Icons.Default.History, contentDescription = "History") },
                                        label = { Text("History") }
                                    )
                                    NavigationBarItem(
                                        selected = currentTab == NavTab.REPORTS,
                                        onClick = { route = ScreenRoute.Tab(NavTab.REPORTS) },
                                        icon = { Icon(Icons.Default.BarChart, contentDescription = "Reports") },
                                        label = { Text("Reports") }
                                    )
                                    NavigationBarItem(
                                        selected = currentTab == NavTab.PROFILE,
                                        onClick = { route = ScreenRoute.Tab(NavTab.PROFILE) },
                                        icon = { Icon(Icons.Default.Person, contentDescription = "Profile") },
                                        label = { Text("Profile") }
                                    )
                                }
                            }
                        }
                    ) { innerPadding ->
                        Box(modifier = Modifier.fillMaxSize().padding(innerPadding)) {
                            when (val r = route) {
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
                                            route = existing?.let { ScreenRoute.Summary(it.id) } ?: ScreenRoute.Tab(NavTab.DASHBOARD)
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
                                        workouts = workouts,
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
                                        onOpenWorkout = { route = ScreenRoute.Summary(it.id) },
                                        onOpenReports = { route = ScreenRoute.Tab(NavTab.REPORTS) }
                                    )
                                    NavTab.HISTORY -> HistoryScreen(
                                        workouts = workouts,
                                        onOpenWorkout = { route = ScreenRoute.Summary(it.id) },
                                        onLogMissedDay = {
                                            route = ScreenRoute.Logger(null, isDay1 = workouts.isEmpty(), isMissed = true)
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
        }
    }
}
