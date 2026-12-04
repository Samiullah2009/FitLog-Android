package com.pacelog.fitness.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.pacelog.fitness.data.GymMeasurementType
import com.pacelog.fitness.data.WorkoutEntity
import com.pacelog.fitness.data.migrateLegacyWorkout
import com.pacelog.fitness.domain.FitnessCalculations
import com.pacelog.fitness.domain.PdfReportGenerator
import com.pacelog.fitness.domain.PdfSaveResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun WorkoutSummaryScreen(
    workout: WorkoutEntity,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onBack: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val migrated = remember(workout) { migrateLegacyWorkout(workout) }
    val t = remember(migrated) { FitnessCalculations.computeDayTotals(migrated) }
    var confirmDelete by remember { mutableStateOf(false) }
    var savedPdf by remember { mutableStateOf<PdfSaveResult?>(null) }
    var isSavingPdf by remember { mutableStateOf(false) }

    fun performSavePdf() {
        if (isSavingPdf) return
        isSavingPdf = true
        scope.launch {
            val res = withContext(Dispatchers.IO) {
                PdfReportGenerator.saveDayPdf(context, migrated)
            }
            savedPdf = res
            isSavingPdf = false
        }
    }

    val legacyPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        performSavePdf()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // Row 1: Clean Back + Edit (never squashes "Edit")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            TextButton(
                onClick = onBack,
                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
            ) {
                Text("← Back", maxLines = 1, softWrap = false)
            }
            Button(
                onClick = onEdit,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                modifier = Modifier.heightIn(min = 42.dp)
            ) {
                Text("Edit", maxLines = 1, softWrap = false)
            }
        }

        // Row 2: Dedicated equal-width Save PDF + Delete buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = {
                    if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P &&
                        ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED
                    ) {
                        legacyPermLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                    } else {
                        performSavePdf()
                    }
                },
                enabled = !isSavingPdf,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 11.dp),
                modifier = Modifier.weight(1f).heightIn(min = 44.dp)
            ) {
                Text(if (isSavingPdf) "Saving PDF..." else "Save PDF", maxLines = 1, softWrap = false)
            }
            OutlinedButton(
                onClick = { confirmDelete = true },
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 11.dp),
                modifier = Modifier.weight(1f).heightIn(min = 44.dp)
            ) {
                Text("Delete", maxLines = 1, softWrap = false, color = MaterialTheme.colorScheme.error)
            }
        }

        savedPdf?.let { pdf ->
            Surface(
                shape = RoundedCornerShape(14.dp),
                color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("PDF Saved to Phone", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(pdf.displayLocation, style = MaterialTheme.typography.bodySmall)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        Button(
                            onClick = { PdfReportGenerator.openPdfUri(context, pdf.contentUri) },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                        ) { Text("Open PDF", maxLines = 1, softWrap = false) }
                        OutlinedButton(
                            onClick = { PdfReportGenerator.sharePdfUri(context, pdf.contentUri, "FitLog Day ${migrated.dayNumber}") },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                        ) { Text("Share", maxLines = 1, softWrap = false) }
                    }
                    if (!pdf.usedExactFolder && !PdfReportGenerator.hasAllFilesAccess()) {
                        TextButton(
                            onClick = {
                                PdfReportGenerator.createAllFilesAccessIntent(context)?.let { context.startActivity(it) }
                            },
                            contentPadding = PaddingValues(0.dp)
                        ) {
                            Text("Allow direct /fitness log/pdf folder access →", style = MaterialTheme.typography.labelMedium)
                        }
                    }
                }
            }
        }

        if (confirmDelete) {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.error)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Delete Day ${migrated.dayNumber} (${migrated.date})?", fontWeight = FontWeight.SemiBold)
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = { confirmDelete = false },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            modifier = Modifier.weight(1f)
                        ) { Text("Cancel", maxLines = 1, softWrap = false) }
                        Button(
                            onClick = onDelete,
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                            modifier = Modifier.weight(1f)
                        ) { Text("Confirm", maxLines = 1, softWrap = false) }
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
                Text("Day ${migrated.dayNumber} — ${migrated.date}", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                Text(
                    "Overall: %.2f km outdoor (%.1f min walk/jog/run) · ${t.totalGymSets} gym sets · ${t.totalGymReps} reps · ${FitnessCalculations.formatDurationSeconds(t.totalGymHoldSeconds)} holds"
                        .format(t.totalOutdoorDistanceKm, t.totalOutdoorTimeMin),
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Session 1 — Outdoor Summary", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                if (migrated.outdoorActivities.isEmpty()) {
                    Text("No outdoor activities recorded.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    migrated.outdoorActivities.forEachIndexed { idx, a ->
                        Text(FitnessCalculations.formatEntryLine(idx, a), style = MaterialTheme.typography.bodySmall)
                    }
                }
                Text("Total Cycling: ${FitnessCalculations.formatCompactNumber(t.cyclingKm, 3)} km")
                Text("Total Walking: ${FitnessCalculations.formatCompactNumber(t.walkingDistanceM, 2)} m · ${FitnessCalculations.formatCompactNumber(t.walkingTimeMin, 2)} min (${FitnessCalculations.formatPace(t.walkingPaceMinPerKm)})")
                Text("Total Jogging: ${FitnessCalculations.formatCompactNumber(t.joggingDistanceM, 2)} m · ${FitnessCalculations.formatCompactNumber(t.joggingTimeMin, 2)} min (${FitnessCalculations.formatPace(t.joggingPaceMinPerKm)})")
                Text("Total Running: ${FitnessCalculations.formatCompactNumber(t.runningDistanceM, 2)} m · ${FitnessCalculations.formatCompactNumber(t.runningTimeMin, 2)} min (${FitnessCalculations.formatPace(t.runningPaceMinPerKm)})")
            }
        }

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("Session 2 — Gym Summary", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = MaterialTheme.colorScheme.primary)
                if (migrated.gymExercises.isEmpty()) {
                    Text("No gym exercises recorded.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                } else {
                    migrated.gymExercises.forEachIndexed { idx, ex ->
                        val unit = if (ex.measurementType == GymMeasurementType.REPS) "reps" else "s"
                        Text("${idx + 1}. ${ex.name}: ${ex.sets.size} sets · ${ex.sets.sum()} $unit (${ex.sets.joinToString(", ")})", style = MaterialTheme.typography.bodySmall)
                    }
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
