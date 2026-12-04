package com.pacelog.fitness.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pacelog.fitness.data.UserProfileEntity
import com.pacelog.fitness.data.WorkoutEntity
import com.pacelog.fitness.domain.FitnessCalculations
import com.pacelog.fitness.domain.ReportPeriod
import com.pacelog.fitness.domain.ScheduleData
import java.time.LocalDate

@Composable
fun DashboardScreen(
    profile: UserProfileEntity,
    workouts: List<WorkoutEntity>,
    onQuickLogToday: () -> Unit,
    onLogMissedDay: () -> Unit,
    onOpenWorkout: (WorkoutEntity) -> Unit,
    onOpenReports: () -> Unit,
    onOpenSchedule: () -> Unit
) {
    val todayStr = LocalDate.now().toString()
    val todayWorkout = remember(workouts, todayStr) { workouts.find { it.date == todayStr } }
    val nextDayNumber = remember(workouts, todayStr) {
        if (workouts.isEmpty()) 1 else workouts.count { it.date < todayStr } + 1
    }
    val activeDayNum = todayWorkout?.dayNumber ?: nextDayNumber
    val todayPlan = remember(activeDayNum) { ScheduleData.days.find { it.day == activeDayNum } }
    val weekly = remember(workouts, todayStr) {
        val (s, e) = FitnessCalculations.resolvePeriod(ReportPeriod.WEEKLY, "", "")
        FitnessCalculations.computeReport(workouts, s, e)
    }
    val recent = remember(workouts) { workouts.sortedByDescending { it.date }.take(4) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(todayStr, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Text(
                    when {
                        todayWorkout != null -> "Day ${todayWorkout.dayNumber}"
                        workouts.isEmpty() -> "Ready for Day 1"
                        else -> "Day $nextDayNumber"
                    },
                    style = MaterialTheme.typography.headlineMedium,
                    fontWeight = FontWeight.Bold
                )
                if (todayWorkout != null) {
                    val t = FitnessCalculations.computeDayTotals(todayWorkout)
                    Text(
                        "Outdoor ${FitnessCalculations.formatCompactNumber(t.totalOutdoorDistanceKm, 2)} km · Gym ${t.totalGymSets} sets (${t.totalGymReps} reps)",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    Button(
                        onClick = onQuickLogToday,
                        shape = RoundedCornerShape(12.dp),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        modifier = Modifier.weight(1f).heightIn(min = 46.dp)
                    ) {
                        Text(
                            if (todayWorkout != null) "View / Edit Today"
                            else if (workouts.isEmpty()) "Start Day 1"
                            else "Log Today",
                            maxLines = 1,
                            softWrap = false
                        )
                    }
                    if (workouts.isNotEmpty()) {
                        OutlinedButton(
                            onClick = onLogMissedDay,
                            shape = RoundedCornerShape(12.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                            modifier = Modifier.heightIn(min = 46.dp)
                        ) {
                            Text("Missed Day", maxLines = 1, softWrap = false)
                        }
                    }
                }
            }
        }

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        if (todayPlan != null) "Schedule · Day ${todayPlan.day}" else "25-Day Running Schedule",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                    TextButton(onClick = onOpenSchedule) {
                        Text("Open Schedule", maxLines = 1, softWrap = false)
                    }
                }
                if (todayPlan != null) {
                    Text(todayPlan.sessionFocus, style = MaterialTheme.typography.labelLarge, color = MaterialTheme.colorScheme.primary)
                    Text(todayPlan.prescription, style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    Text(
                        "1.6 km Running Test Plan (Days 3–25) · Target cutoff < 7:59",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("7-Day Progress", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    TextButton(onClick = onOpenReports) { Text("Reports & PDF", maxLines = 1, softWrap = false) }
                }
                Text(
                    "${weekly.recordedDays} recorded days · Outdoor %.2f km · Gym ${weekly.totalGymSets} sets (${weekly.totalInclinedPushups + weekly.totalKneePushups} push-ups)"
                        .format(weekly.totalOutdoorDistanceKm),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Text(
                    "Profile: %.1f kg · %.1f cm".format(profile.weightKg, profile.heightCm),
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Recent Activity", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                if (recent.isEmpty()) {
                    Text("No workouts logged yet.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    recent.forEachIndexed { idx, w ->
                        val t = FitnessCalculations.computeDayTotals(w)
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenWorkout(w) }
                                .padding(vertical = 8.dp)
                        ) {
                            Text("Day ${w.dayNumber} · ${w.date}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Medium)
                            Text(
                                "Outdoor %.2f km · Gym ${t.totalGymSets} sets".format(t.totalOutdoorDistanceKm),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (idx < recent.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    }
                }
            }
        }
    }
}
