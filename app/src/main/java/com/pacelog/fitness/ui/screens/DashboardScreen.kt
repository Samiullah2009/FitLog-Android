package com.pacelog.fitness.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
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
import com.pacelog.fitness.ui.components.SectionHeader
import com.pacelog.fitness.ui.theme.FitColors
import com.pacelog.fitness.ui.theme.LocalGlassPalette
import com.pacelog.fitness.ui.theme.LocalIsDarkTheme
import java.time.LocalDate
import kotlin.math.roundToInt

private data class DashboardToolCardSpec(
    val tab: FitnessToolTab,
    val title: String,
    val tagline: String,
    val accent: Color,
    val icon: ImageVector
)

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

    val rawWorkouts = remember(workoutItems) { workoutItems.map { it.workout } }
    val prs = remember(rawWorkouts, profile.weightKg, todayStr) {
        FitnessCalculations.computePersonalRecords(rawWorkouts, profile.weightKg)
    }
    val heatmapCells = remember(rawWorkouts, profile.weightKg, todayStr) {
        FitnessCalculations.computeConsistencyHeatmap(rawWorkouts, profile.weightKg, 28)
    }

    val toolCards = remember(isClockActive, glass.accentColor) {
        listOf(
            DashboardToolCardSpec(FitnessToolTab.PACE, "Pace & Splits", "400m & 1.6km cutoff", FitColors.EmeraldHero, FitLogIcons.Gauge),
            DashboardToolCardSpec(FitnessToolTab.TIMER, "Stopwatch & Alarms", if (isClockActive) "Running now" else "3 dials · 8 alarms", FitColors.CyanAccent, FitLogIcons.Timer),
            DashboardToolCardSpec(FitnessToolTab.CADENCE, "Cadence Pacer", "SPM + 3:2 breath", FitColors.BlueOutdoor, FitLogIcons.Wind),
            DashboardToolCardSpec(FitnessToolTab.READINESS, "Readiness & ACWR", "7d vs 28d load", FitColors.VioletAccent, FitLogIcons.ActivityPulse),
            DashboardToolCardSpec(FitnessToolTab.HIIT, "HIIT Builder", "Rounds & burn", FitColors.AmberGym, FitLogIcons.Bolt),
            DashboardToolCardSpec(FitnessToolTab.BMI, "BMI Calculator", "WHO & Asian cutoffs", glass.accentColor, FitLogIcons.Calculator),
            DashboardToolCardSpec(FitnessToolTab.MACROS, "Calories & Macros", "TDEE & meal split", FitColors.AmberGym, FitLogIcons.Flame),
            DashboardToolCardSpec(FitnessToolTab.ZONES, "HR Zones & 1RM", "Karvonen & strength", FitColors.RoseTest, FitLogIcons.HeartPulse),
            DashboardToolCardSpec(FitnessToolTab.VO2, "VO2 Max Lab", "Fitness age & paces", FitColors.VioletAccent, FitLogIcons.Wind),
            DashboardToolCardSpec(FitnessToolTab.HYDRATION, "Body & Sweat", "Navy BF% & Na+", FitColors.BlueOutdoor, FitLogIcons.WaterDrop)
        )
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // 01 · Today Overview Hero Card
        item(key = "section_today_header", contentType = "section_label") {
            SectionHeader("01 · Today Overview", trailing = "${profile.profileName} · $todayStr")
        }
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

        // 02 · Athlete Tools Card Deck
        item(key = "section_tools_label", contentType = "section_label") {
            SectionHeader("02 · Athlete Tools Deck (10)", trailing = if (isClockActive) "Clock Active" else "Tap card")
        }
        item(key = "tools_deck_header", contentType = "section_header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp), verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(glass.accentSoftBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = FitLogIcons.Tools,
                            contentDescription = "Athlete Tools",
                            tint = glass.accentColor,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    Column {
                        Text("Athlete Tools Deck (10)", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "Tap any card to open tool, chronograph, or ACWR lab",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                if (isClockActive) {
                    Text(
                        "Clock Active →",
                        style = MaterialTheme.typography.labelMedium,
                        color = glass.accentColor,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.clickable { onOpenTools(FitnessToolTab.TIMER) }
                    )
                }
            }
        }

        item(key = "tools_deck_grid", contentType = "tool_cards") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                toolCards.chunked(2).forEach { pair ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        pair.forEach { spec ->
                            val isActiveClock = spec.tab == FitnessToolTab.TIMER && isClockActive
                            GlassCard(
                                modifier = Modifier.weight(1f),
                                cornerRadius = 16.dp,
                                contentPadding = 12.dp,
                                accentBorder = if (isActiveClock) glass.accentColor else null,
                                onClick = { onOpenTools(spec.tab) }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(32.dp)
                                            .clip(RoundedCornerShape(10.dp))
                                            .background(glass.innerWellBg),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(
                                            imageVector = spec.icon,
                                            contentDescription = spec.title,
                                            tint = spec.accent,
                                            modifier = Modifier.size(17.dp)
                                        )
                                    }
                                    Text(
                                        "→",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = if (isActiveClock) glass.accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                    Text(
                                        spec.title,
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        spec.tagline,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (isActiveClock) glass.accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                                        fontWeight = if (isActiveClock) FontWeight.SemiBold else FontWeight.Normal,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        // 03 · Personal Records Vault
        item(key = "section_pr_label", contentType = "section_label") {
            SectionHeader("03 · Personal Records & Consistency", trailing = "${prs.currentStreakDays}d streak")
        }
        item(key = "pr_vault", contentType = "card") {
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            imageVector = FitLogIcons.Award,
                            contentDescription = "Records",
                            tint = FitColors.AmberGym,
                            modifier = Modifier.size(18.dp)
                        )
                        Text("Personal Records Vault", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Text(
                        "${prs.currentStreakDays}d streak",
                        style = MaterialTheme.typography.labelMedium,
                        color = glass.accentColor,
                        fontWeight = FontWeight.Bold
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    GlassStatTile(
                        label = "Peak Burn",
                        value = prs.bestBurnDay?.label ?: "—",
                        subtitle = prs.bestBurnDay?.let { "Day ${it.dayNumber}" },
                        bg = if (isDark) FitColors.AmberSoftDark else FitColors.AmberSoft,
                        accent = FitColors.AmberGym,
                        modifier = Modifier.weight(1f)
                    )
                    GlassStatTile(
                        label = "Run PR",
                        value = prs.fastestRunPace?.label ?: prs.longestRunDay?.label ?: "—",
                        subtitle = prs.longestRunDay?.let { "Longest ${it.label}" },
                        bg = if (isDark) FitColors.BlueSoftDark else FitColors.BlueSoft,
                        accent = FitColors.BlueOutdoor,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    GlassStatTile(
                        label = "Max Push-ups",
                        value = prs.maxPushupsDay?.label ?: "—",
                        subtitle = prs.longestPlankDay?.let { "Plank ${it.label}" },
                        bg = if (isDark) FitColors.EmeraldSoftDark else FitColors.EmeraldSoft,
                        accent = FitColors.EmeraldHero,
                        modifier = Modifier.weight(1f)
                    )
                    GlassStatTile(
                        label = "Active Streak",
                        value = "${prs.currentStreakDays}d",
                        subtitle = "Best ${prs.longestStreakDays}d · ${prs.totalWorkouts} logs",
                        bg = if (isDark) FitColors.VioletSoftDark else FitColors.VioletSoft,
                        accent = FitColors.VioletAccent,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        // 4. 28-Day Clickable Training Day Cards Heatmap
        item(key = "heatmap_28d", contentType = "card") {
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("28-Day Training Day Cards", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "Tap any day card to view summary or log a missed session",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text("4 wks", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                }

                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    heatmapCells.chunked(7).forEach { week ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            week.forEach { cell ->
                                val isToday = cell.date == todayStr
                                val bgColor = when (cell.intensity) {
                                    4 -> FitColors.EmeraldHero
                                    3 -> if (isDark) Color(0xFF0E6848) else Color(0xFFA7F3D0)
                                    2 -> if (isDark) Color(0xFF104935) else Color(0xFFD1FAE5)
                                    1 -> if (isDark) Color(0xFF123228) else Color(0xFFECFDF5)
                                    else -> glass.innerWellBg
                                }
                                val fgColor = if (cell.intensity >= 3 && (isDark || cell.intensity == 4)) {
                                    Color.White
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                }
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = bgColor,
                                    border = if (isToday) BorderStroke(1.5.dp, glass.accentColor) else BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline),
                                    modifier = Modifier
                                        .weight(1f)
                                        .clickable {
                                            val w = cell.workout
                                            when {
                                                w != null -> onOpenWorkout(w)
                                                isToday -> onQuickLogToday()
                                                else -> onLogMissedDay()
                                            }
                                        }
                                ) {
                                    Column(
                                        modifier = Modifier.padding(vertical = 6.dp, horizontal = 2.dp),
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        verticalArrangement = Arrangement.spacedBy(1.dp)
                                    ) {
                                        Text(
                                            cell.shortWeekday,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = fgColor.copy(alpha = 0.72f)
                                        )
                                        Text(
                                            cell.dayOfMonth,
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.ExtraBold,
                                            color = fgColor
                                        )
                                        Text(
                                            cell.workout?.let { "D${it.dayNumber}" } ?: "·",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = if (cell.workout != null) fgColor else fgColor.copy(alpha = 0.45f)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // 04 · Today's Schedule Preview Card
        item(key = "section_sched_label", contentType = "section_label") {
            SectionHeader("04 · Today's Training Plan")
        }
        item(key = "schedule_preview", contentType = "card") {
            GlassCard(onClick = onOpenSchedule) {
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

        // 05 · 7-Day Progress Glass Card
        item(key = "section_progress_label", contentType = "section_label") {
            SectionHeader("05 · Weekly Progress & Recent Days")
        }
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

        // 7. Recent Day Cards
        item(key = "recent_activity_card", contentType = "card") {
            GlassCard {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Recent Day Cards", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    TextButton(onClick = onOpenHistory, contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp)) {
                        Text("All History →", maxLines = 1, softWrap = false, fontWeight = FontWeight.SemiBold)
                    }
                }

                if (recent.isEmpty()) {
                    Text(
                        "No workouts logged for ${profile.profileName} yet. Tap Start Day 1 above to record your first session.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        recent.forEach { item ->
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = glass.innerWellBg,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onOpenWorkout(item.workout) }
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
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
}
