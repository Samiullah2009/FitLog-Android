package com.pacelog.fitness.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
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
import java.time.LocalDate

@Composable
fun DashboardScreen(
    profile: UserProfileEntity,
    workouts: List<WorkoutEntity>,
    onQuickLogToday: () -> Unit,
    onLogMissedDay: () -> Unit,
    onOpenWorkout: (WorkoutEntity) -> Unit,
    onOpenReports: () -> Unit
) {
    val todayStr = LocalDate.now().toString()
    val todayWorkout = remember(workouts, todayStr) { workouts.find { it.date == todayStr } }
    val nextDayNumber = remember(workouts, todayStr) {
        if (workouts.isEmpty()) 1 else workouts.count { it.date < todayStr } + 1
    }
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
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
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
                        "Outdoor %.2f km (%.1f min) · Gym ${t.totalGymSets} sets (${t.totalGymReps} reps)".format(
                            t.totalOutdoorDistanceKm, t.totalOutdoorTimeMin
                        ),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Button(onClick = onQuickLogToday, modifier = Modifier.weight(1f)) {
                        Text(if (todayWorkout != null) "View / Edit Today" else if (workouts.isEmpty()) "Start Day 1" else "Log Today")
                    }
                    if (workouts.isNotEmpty()) {
                        OutlinedButton(onClick = onLogMissedDay) {
                            Text("Missed Day")
                        }
                    }
                }
            }
        }

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("7-Day Progress", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
                    TextButton(onClick = onOpenReports) { Text("Reports & PDF") }
                }
                Text(
                    "${weekly.recordedDays} recorded days · Outdoor %.1f km · Gym ${weekly.totalGymSets} sets (${weekly.totalInclinedPushups + weekly.totalKneePushups} push-ups)"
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
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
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
