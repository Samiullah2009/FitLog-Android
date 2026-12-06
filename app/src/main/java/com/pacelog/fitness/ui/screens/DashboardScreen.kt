package com.pacelog.fitness.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pacelog.fitness.data.UserProfileEntity
import com.pacelog.fitness.data.WorkoutEntity
import com.pacelog.fitness.domain.BmiCalculator
import com.pacelog.fitness.domain.CalorieRange
import com.pacelog.fitness.domain.FitnessCalculations
import com.pacelog.fitness.domain.ReportSummary
import com.pacelog.fitness.domain.ScheduleData
import com.pacelog.fitness.ui.WorkoutUiItem
import com.pacelog.fitness.ui.components.FitLogIcons
import com.pacelog.fitness.ui.components.GlassCard
import com.pacelog.fitness.ui.components.GlassHeroCard
import com.pacelog.fitness.ui.components.GlassStatTile
import com.pacelog.fitness.ui.theme.FitColors
import com.pacelog.fitness.ui.theme.LocalGlassPalette
import com.pacelog.fitness.ui.theme.LocalIsDarkTheme
import java.time.LocalDate
import kotlin.math.roundToInt

@Composable
fun DashboardScreen(
    profile: UserProfileEntity,
    profileCount: Int,
    workoutItems: List<WorkoutUiItem>,
    weeklySummary: ReportSummary,
    isClockActive: Boolean,
    onQuickLogToday: () -> Unit,
    onLogMissedDay: () -> Unit,
    onOpenTools: (FitnessToolTab) -> Unit,
    onOpenProfile: () -> Unit,
    onOpenWorkout: (WorkoutEntity) -> Unit,
    onOpenReports: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenSchedule: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    val glass = LocalGlassPalette.current
    val todayStr = remember { LocalDate.now().toString() }
    val todayItem = remember(workoutItems, todayStr) { workoutItems.find { it.workout.date == todayStr } }
    val nextDayNumber = remember(workoutItems, todayStr) {
        if (workoutItems.isEmpty()) 1 else workoutItems.count { it.workout.date < todayStr } + 1
    }
    val activeDayNum = todayItem?.workout?.dayNumber ?: nextDayNumber
    val todayPlan = remember(activeDayNum) { ScheduleData.days.find { it.day == activeDayNum } }
    val recent = remember(workoutItems) { workoutItems.sortedByDescending { it.workout.date }.take(4) }
    val bmi = remember(profile) {
        runCatching { BmiCalculator.calculate(profile.dateOfBirth, profile.weightKg, profile.heightCm, profile.sex) }.getOrNull()
    }
    val biometrics = remember(profile) { FitnessCalculations.computeProfileBiometrics(profile) }
    val todayActiveCal = todayItem?.totals?.totalCalories ?: CalorieRange(0, 0)
    val todayTde = remember(profile, todayActiveCal) {
        FitnessCalculations.computeTotalDailyExpenditureRange(profile, todayActiveCal)
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 1. Clean Today Hero Card (unboxed metadata, hairline metrics)
        item(key = "hero", contentType = "hero") {
            GlassHeroCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "$todayStr · ${profile.profileName}",
                        style = MaterialTheme.typography.labelMedium,
                        color = Color(0xFFE6FFFA),
                        fontWeight = FontWeight.SemiBold,
                        modifier = Modifier.clickable(onClick = onOpenProfile)
                    )
                    if (profileCount > 1) {
                        Text(
                            "Switch ▾",
                            style = MaterialTheme.typography.labelSmall,
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.clickable(onClick = onOpenProfile)
                        )
                    }
                }

                Text(
                    when {
                        todayItem != null -> "Day ${todayItem.workout.dayNumber}"
                        workoutItems.isEmpty() -> "Ready for Day 1"
                        else -> "Day $nextDayNumber"
                    },
                    style = MaterialTheme.typography.headlineMedium,
                    color = Color.White,
                    fontWeight = FontWeight.ExtraBold
                )

                Text(
                    if (todayItem != null) {
                        "${todayItem.outdoorSummaryLine} · ${todayItem.gymSummaryLine}"
                    } else if (workoutItems.isEmpty()) {
                        "Choose your Day 1 date and record Session 1 (Outdoor) + Session 2 (Gym)."
                    } else {
                        "Log today's Outdoor & Gym sessions · ${profile.fitnessGoal.label}"
                    },
                    style = MaterialTheme.typography.bodySmall,
                    color = Color(0xFFE6FFFA)
                )

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onQuickLogToday,
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = Color.White,
                            contentColor = FitColors.EmeraldInk
                        ),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 46.dp)
                    ) {
                        Text(
                            if (todayItem != null) "View / Edit Today"
                            else if (workoutItems.isEmpty()) "Start Day 1"
                            else "Log Today",
                            maxLines = 1,
                            softWrap = false,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (workoutItems.isNotEmpty()) {
                        OutlinedButton(
                            onClick = onLogMissedDay,
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, Color(0xAAFFFFFF)),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            modifier = Modifier.heightIn(min = 46.dp)
                        ) {
                            Text("Missed Day", maxLines = 1, softWrap = false, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }

                HorizontalDivider(color = Color(0x40FFFFFF))

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Active Burn Today", style = MaterialTheme.typography.labelSmall, color = Color(0xFFD1FAE5))
                        Text("${todayActiveCal.minKcal}–${todayActiveCal.maxKcal} kcal", style = MaterialTheme.typography.titleSmall, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Total Daily Burn", style = MaterialTheme.typography.labelSmall, color = Color(0xFFD1FAE5))
                        Text("${todayTde.minKcal}–${todayTde.maxKcal} kcal", style = MaterialTheme.typography.titleSmall, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        // 2. Unified Athlete Tools Hub Card
        item(key = "tools_hub_launcher", contentType = "tool_row") {
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(glass.accentSoftBg),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = FitLogIcons.Tools,
                                contentDescription = "Athlete Tools",
                                tint = glass.accentColor,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                        Column {
                            Text(
                                if (isClockActive) "Athlete Tools · Clock Running" else "Athlete Tools Hub",
                                style = MaterialTheme.typography.titleSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "8 tools: Pace, Stopwatch, HIIT, BMI, Macros, HR, VO2 & Sweat",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        FitnessToolTab.PACE to "Pace",
                        FitnessToolTab.TIMER to if (isClockActive) "Timer •" else "Timer",
                        FitnessToolTab.HIIT to "HIIT",
                        FitnessToolTab.BMI to "BMI",
                        FitnessToolTab.MACROS to "Macros",
                        FitnessToolTab.ZONES to "HR / 1RM",
                        FitnessToolTab.VO2 to "VO2 Max",
                        FitnessToolTab.HYDRATION to "Sweat"
                    ).forEach { (tab, label) ->
                        OutlinedButton(
                            onClick = { onOpenTools(tab) },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                        ) {
                            Text(label, style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold, maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }

        // 3. Today's Schedule Preview Card
        item(key = "schedule_preview", contentType = "card") {
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            if (todayPlan != null) "Day ${todayPlan.day} Schedule" else "25-Day Running Plan",
                            style = MaterialTheme.typography.labelSmall,
                            color = FitColors.BlueOutdoor,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            todayPlan?.sessionFocus ?: "1.6 km Running Test",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    TextButton(onClick = onOpenSchedule, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)) {
                        Text("Schedule →", maxLines = 1, softWrap = false, fontWeight = FontWeight.SemiBold)
                    }
                }

                if (todayPlan != null) {
                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                        todayPlan.warmUp?.let {
                            Text("Warm-up: $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text(todayPlan.mainWorkout, style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                        todayPlan.targetPace?.let {
                            Text("Target pace: $it", style = MaterialTheme.typography.bodySmall, color = FitColors.BlueOutdoor, fontWeight = FontWeight.Medium)
                        }
                    }
                } else {
                    Text(
                        "Days 3–25 countdown plan & 24-day breathing routine ready in Schedule.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 4. 7-Day Progress Glass Card
        item(key = "weekly_progress", contentType = "card") {
            val totalWalkJogRunM = (weeklySummary.totalWalkingDistanceM + weeklySummary.totalJoggingDistanceM + weeklySummary.totalRunningDistanceM).roundToInt()
            val totalPushups = weeklySummary.totalInclinedPushups + weeklySummary.totalKneePushups

            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("7-Day Progress", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "${weeklySummary.recordedDays} of 7 days · ${weeklySummary.totalCaloriesMin}–${weeklySummary.totalCaloriesMax} kcal",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    TextButton(onClick = onOpenReports, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)) {
                        Text("Reports →", maxLines = 1, softWrap = false, fontWeight = FontWeight.SemiBold)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    GlassStatTile(
                        label = "Outdoor Total",
                        value = "${FitnessCalculations.formatCompactNumber(weeklySummary.totalOutdoorDistanceKm, 2)} km",
                        bg = if (isDark) FitColors.BlueSoftDark else FitColors.BlueSoft,
                        accent = FitColors.BlueOutdoor,
                        modifier = Modifier.weight(1f)
                    )
                    GlassStatTile(
                        label = "Walk / Jog / Run",
                        value = "$totalWalkJogRunM m",
                        bg = if (isDark) FitColors.EmeraldSoftDark else FitColors.EmeraldSoft,
                        accent = FitColors.EmeraldHero,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                    GlassStatTile(
                        label = "Push-ups",
                        value = "$totalPushups reps",
                        bg = if (isDark) FitColors.AmberSoftDark else FitColors.AmberSoft,
                        accent = FitColors.AmberGym,
                        modifier = Modifier.weight(1f)
                    )
                    GlassStatTile(
                        label = "Gym Volume",
                        value = "${weeklySummary.totalGymSets} sets",
                        bg = if (isDark) FitColors.VioletSoftDark else FitColors.VioletSoft,
                        accent = FitColors.VioletAccent,
                        modifier = Modifier.weight(1f)
                    )
                }

                Text(
                    buildString {
                        append("%.1f kg · %.1f cm".format(profile.weightKg, profile.heightCm))
                        bmi?.let { append(" · BMI %.1f (%s)".format(it.bmi, it.category)) }
                        append(" · BMR ${biometrics.bmrKcal} kcal")
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 5. Recent Activity (Single clean card with hairline rows — zero pill soup)
        item(key = "recent_activity_card", contentType = "card") {
            GlassCard(contentPadding = 0.dp) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(start = 16.dp, end = 8.dp, top = 10.dp, bottom = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Recent Activity", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        TextButton(onClick = onOpenHistory, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)) {
                            Text("All History →", maxLines = 1, softWrap = false, fontWeight = FontWeight.SemiBold)
                        }
                    }

                    if (recent.isEmpty()) {
                        Text(
                            "No workouts logged for ${profile.profileName} yet. Tap Start Day 1 above to record your first session.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp)
                        )
                    } else {
                        recent.forEachIndexed { idx, item ->
                            if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenWorkout(item.workout) }
                                    .padding(horizontal = 16.dp, vertical = 12.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        "Day ${item.workout.dayNumber} · ${item.workout.date} · ${item.totals.totalCalories.format()}",
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.SemiBold
                                    )
                                    Text(
                                        "${item.outdoorSummaryLine} · ${item.gymSummaryLine}",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                Text("→", style = MaterialTheme.typography.titleSmall, color = glass.accentColor, fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                }
            }
        }
    }
}
