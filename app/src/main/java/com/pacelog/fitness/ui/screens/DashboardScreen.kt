package com.pacelog.fitness.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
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
import com.pacelog.fitness.ui.components.CalorieRangeRow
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
    onOpenStopwatchTimer: () -> Unit,
    onOpenBmiCalculator: () -> Unit,
    onOpenProfile: () -> Unit,
    onOpenWorkout: (WorkoutEntity) -> Unit,
    onOpenReports: () -> Unit,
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
        // 1. Specular Glass Hero Card
        item(key = "hero", contentType = "hero") {
            GlassHeroCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color(0x2E000000)
                    ) {
                        Text(
                            todayStr,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = Color.White,
                        modifier = Modifier.clickable(onClick = onOpenProfile)
                    ) {
                        Text(
                            if (profileCount > 1) "${profile.profileName} ▾" else profile.profileName,
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = FitColors.EmeraldInk,
                            fontWeight = FontWeight.Bold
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

                if (todayItem != null) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0x28000000),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                todayItem.outdoorSummaryLine,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = Color(0x28000000),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text(
                                todayItem.gymSummaryLine,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                style = MaterialTheme.typography.labelMedium,
                                color = Color.White,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                } else {
                    Text(
                        if (workoutItems.isEmpty()) "Choose your Day 1 date and record Session 1 (Outdoor) + Session 2 (Gym)."
                        else "Log today's Outdoor & Gym sessions · Goal: ${profile.fitnessGoal.label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = Color(0xFFE6FFFA)
                    )
                }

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
                            border = BorderStroke(1.dp, Color.White),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = Color.White),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            modifier = Modifier.heightIn(min = 46.dp)
                        ) {
                            Text("Missed Day", maxLines = 1, softWrap = false, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }

        // 2. Daily Min–Max Calorie Burn & Expenditure Glass Card
        item(key = "calories_today", contentType = "calories") {
            GlassCard(accentBorder = FitColors.AmberGym) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = FitColors.AmberGym,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = FitLogIcons.Flame,
                                contentDescription = "Calorie expenditure",
                                tint = Color.White,
                                modifier = Modifier.padding(6.dp)
                            )
                        }
                        Column {
                            Text("Daily Calorie Range", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                            Text(
                                "Personalized for ${"%.1f".format(profile.weightKg)} kg · BMR ${biometrics.bmrKcal} kcal",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }

                CalorieRangeRow(
                    title = "Active Workout Burn Today",
                    range = todayActiveCal,
                    subtitle = if (todayItem != null) {
                        "Outdoor ${todayItem.totals.outdoorCalories.format()} · Gym ${todayItem.totals.gymCalories.format()}"
                    } else {
                        "Log today's session to calculate MET burn range"
                    },
                    accent = FitColors.AmberGym,
                    bg = if (isDark) FitColors.AmberSoftDark else FitColors.AmberSoft
                )

                CalorieRangeRow(
                    title = "Estimated Total Daily Burn",
                    range = todayTde,
                    subtitle = "Resting BMR + light daily movement + today's workout",
                    accent = glass.accentColor,
                    bg = glass.accentSoftBg
                )
            }
        }

        // 3. Quick Tools: Stopwatch & International WHO BMI Calculator
        item(key = "quick_tools", contentType = "tool_row") {
            Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                GlassCard(
                    accentBorder = FitColors.VioletAccent,
                    tintedFill = if (isDark) FitColors.VioletSoftDark else FitColors.VioletSoft,
                    onClick = onOpenStopwatchTimer,
                    contentPadding = 14.dp,
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = FitColors.VioletAccent,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = FitLogIcons.Timer,
                                contentDescription = "Stopwatch and Timer",
                                tint = Color.White,
                                modifier = Modifier.padding(7.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = if (isClockActive) FitColors.EmeraldHero else FitColors.VioletAccent
                        ) {
                            Text(
                                if (isClockActive) "ACTIVE" else "OPEN",
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Text("Stopwatch & Timer", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "Lap timer & rests",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                GlassCard(
                    accentBorder = FitColors.CyanAccent,
                    tintedFill = if (isDark) FitColors.CyanSoftDark else FitColors.BlueSoft,
                    onClick = onOpenBmiCalculator,
                    contentPadding = 14.dp,
                    modifier = Modifier.weight(1f)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = FitColors.CyanAccent,
                            modifier = Modifier.size(36.dp)
                        ) {
                            Icon(
                                imageVector = FitLogIcons.Calculator,
                                contentDescription = "International BMI Calculator",
                                tint = Color.White,
                                modifier = Modifier.padding(7.dp)
                            )
                        }
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = FitColors.CyanAccent
                        ) {
                            Text(
                                "WHO TOOL",
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Text("BMI Calculator", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "WHO Global & Asian",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // 4. Today's Schedule Preview Card
        item(key = "schedule_preview", contentType = "card") {
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = if (isDark) FitColors.BlueSoftDark else FitColors.BlueSoft
                        ) {
                            Text(
                                if (todayPlan != null) "DAY ${todayPlan.day} PLAN" else "25-DAY PLAN",
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = FitColors.BlueOutdoor,
                                fontWeight = FontWeight.Bold
                            )
                        }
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
                    Surface(
                        shape = RoundedCornerShape(12.dp),
                        color = glass.innerWellBg
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth().padding(10.dp),
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            todayPlan.warmUp?.let {
                                Text("Warm-up: $it", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                            Text("Workout: ${todayPlan.mainWorkout}", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            todayPlan.targetPace?.let {
                                Text("Pace: $it", style = MaterialTheme.typography.bodySmall, color = FitColors.BlueOutdoor, fontWeight = FontWeight.Medium)
                            }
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

        // 5. Vibrant 7-Day Progress Glass Card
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
                            "${weeklySummary.recordedDays} of 7 days · Burn: ${weeklySummary.totalCaloriesMin}–${weeklySummary.totalCaloriesMax} kcal",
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
                        bmi?.let { append(" · Personal BMI %.1f (%s)".format(it.bmi, it.category)) }
                    },
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        // 6. Recent Activity Header & Items
        item(key = "recent_header", contentType = "section_header") {
            Text(
                "Recent Activity",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(top = 2.dp)
            )
        }

        if (recent.isEmpty()) {
            item(key = "recent_empty", contentType = "empty") {
                GlassCard {
                    Text(
                        "No workouts logged for ${profile.profileName} yet. Tap Start Day 1 above to record your first session.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(recent, key = { it.workout.id }, contentType = { "recent_row" }) { item ->
                GlassCard(
                    cornerRadius = 16.dp,
                    contentPadding = 14.dp,
                    onClick = { onOpenWorkout(item.workout) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp), modifier = Modifier.weight(1f)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = glass.accentSoftBg
                                ) {
                                    Text(
                                        "DAY ${item.workout.dayNumber}",
                                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = glass.accentColor,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(item.workout.date, style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.SemiBold)
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = if (isDark) FitColors.AmberSoftDark else FitColors.AmberSoft
                                ) {
                                    Text(
                                        item.totals.totalCalories.format(),
                                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = FitColors.AmberGym,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Text(
                                "${item.outdoorSummaryLine} · ${item.gymSummaryLine}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        Text("Open →", style = MaterialTheme.typography.labelMedium, color = glass.accentColor, fontWeight = FontWeight.SemiBold)
                    }
                }
            }
        }
    }
}
