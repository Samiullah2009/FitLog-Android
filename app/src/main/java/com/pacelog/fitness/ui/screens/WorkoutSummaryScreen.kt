package com.pacelog.fitness.ui.screens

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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pacelog.fitness.data.GymMeasurementType
import com.pacelog.fitness.data.OutdoorActivityType
import com.pacelog.fitness.data.WorkoutEntity
import com.pacelog.fitness.data.migrateLegacyWorkout
import com.pacelog.fitness.domain.FitnessCalculations
import com.pacelog.fitness.domain.PdfReportGenerator

@Composable
fun WorkoutSummaryScreen(
    workout: WorkoutEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val migrated = remember(workout) { migrateLegacyWorkout(workout) }
    val t = remember(migrated) { FitnessCalculations.computeDayTotals(migrated) }
    var confirmDelete by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = onBack) { Text("Back") }
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedButton(onClick = {
                    val file = PdfReportGenerator.generateDayPdfFile(context, migrated)
                    PdfReportGenerator.sharePdfFile(context, file, "FitLog Day ${migrated.dayNumber}")
                }) { Text("Export PDF") }
                OutlinedButton(onClick = { confirmDelete = true }) { Text("Delete") }
                Button(onClick = onEdit) { Text("Edit") }
            }
        }

        if (confirmDelete) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Delete Day ${migrated.dayNumber} (${migrated.date})?", fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { confirmDelete = false }) { Text("Cancel") }
                        Button(onClick = onDelete) { Text("Confirm Delete") }
                    }
                }
            }
        }

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Day ${migrated.dayNumber} — ${migrated.date}", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(
                    "Overall: %.2f km outdoor (%.1f min) · ${t.totalGymSets} gym sets · ${t.totalGymReps} reps · ${FitnessCalculations.formatDurationSeconds(t.totalGymHoldSeconds)} holds"
                        .format(t.totalOutdoorDistanceKm, t.totalOutdoorTimeMin),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Session 1 — Outdoor Summary", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                migrated.outdoorActivities.forEachIndexed { idx, a ->
                    val line = when (a.type) {
                        OutdoorActivityType.CYCLING -> "${idx + 1}. Cycling — %.2f km".format(a.distanceKm ?: 0.0)
                        OutdoorActivityType.WALKING -> "${idx + 1}. Walking — %.0f m · %.1f min".format(a.distanceMeters ?: 0.0, a.durationMinutes ?: 0.0)
                        OutdoorActivityType.JOGGING -> "${idx + 1}. Jogging — %.0f m · %.1f min".format(a.distanceMeters ?: 0.0, a.durationMinutes ?: 0.0)
                        OutdoorActivityType.RUNNING -> "${idx + 1}. Running — %.0f m · %.1f min".format(a.distanceMeters ?: 0.0, a.durationMinutes ?: 0.0)
                    }
                    Text(line, style = MaterialTheme.typography.bodySmall)
                }
                Text("Total Cycling: %.2f km".format(t.cyclingKm))
                Text("Total Walking: %.0f m · %.1f min (${FitnessCalculations.formatPace(t.walkingPaceMinPerKm)})".format(t.walkingDistanceM, t.walkingTimeMin))
                Text("Total Jogging: %.0f m · %.1f min (${FitnessCalculations.formatPace(t.joggingPaceMinPerKm)})".format(t.joggingDistanceM, t.joggingTimeMin))
                Text("Total Running: %.0f m · %.1f min (${FitnessCalculations.formatPace(t.runningPaceMinPerKm)})".format(t.runningDistanceM, t.runningTimeMin))
            }
        }

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Session 2 — Gym Summary", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                migrated.gymExercises.forEachIndexed { idx, ex ->
                    val unit = if (ex.measurementType == GymMeasurementType.REPS) "reps" else "s"
                    Text("${idx + 1}. ${ex.name}: ${ex.sets.size} sets · ${ex.sets.sum()} $unit (${ex.sets.joinToString(", ")})", style = MaterialTheme.typography.bodySmall)
                }
                Text("Inclined Push-ups: ${t.inclinedReps} reps")
                Text("Knee Push-ups: ${t.kneeReps} reps")
                Text("Plank: ${FitnessCalculations.formatDurationSeconds(t.plankSeconds)}")
                Text("Dead Hang (Normal): ${FitnessCalculations.formatDurationSeconds(t.normalHangSeconds)}")
                Text("Dead Hang (Wide): ${FitnessCalculations.formatDurationSeconds(t.wideHangSeconds)}")
                Text("Total Exercise Sets: ${t.totalGymSets}")
            }
        }
    }
}
