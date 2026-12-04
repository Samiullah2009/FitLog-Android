package com.pacelog.fitness.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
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
import androidx.compose.ui.graphics.Color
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
import com.pacelog.fitness.ui.theme.FitColors
import com.pacelog.fitness.ui.theme.LocalIsDarkTheme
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
    val isDark = LocalIsDarkTheme.current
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

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "actions", contentType = "actions") {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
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
            }
        }

        if (savedPdf != null) {
            item(key = "pdf_banner", contentType = "banner") {
                val pdf = savedPdf!!
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = if (isDark) FitColors.EmeraldSoftDark else FitColors.EmeraldSoft,
                    border = BorderStroke(1.dp, FitColors.EmeraldHero)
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
        }

        if (confirmDelete) {
            item(key = "confirm_delete", contentType = "confirm") {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, FitColors.RoseTest),
                    elevation = CardDefaults.cardElevation(0.dp)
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
                                colors = ButtonDefaults.buttonColors(containerColor = FitColors.RoseTest, contentColor = Color.White),
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                                modifier = Modifier.weight(1f)
                            ) { Text("Confirm", maxLines = 1, softWrap = false) }
                        }
                    }
                }
            }
        }

        item(key = "day_hero", contentType = "hero") {
            Card(
                shape = RoundedCornerShape(18.dp),
                colors = CardDefaults.cardColors(containerColor = FitColors.EmeraldHero),
                elevation = CardDefaults.cardElevation(0.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "Day ${migrated.dayNumber} — ${migrated.date}",
                        style = MaterialTheme.typography.headlineSmall,
                        color = Color.White,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        "%.2f km outdoor · %.1f min walk/jog/run · ${t.totalGymSets} gym sets · ${t.totalGymReps} reps · ${FitnessCalculations.formatDurationSeconds(t.totalGymHoldSeconds)} holds"
                            .format(t.totalOutdoorDistanceKm, t.totalOutdoorTimeMin),
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White
                    )
                }
            }
        }

        item(key = "outdoor_summary", contentType = "card") {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                elevation = CardDefaults.cardElevation(0.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isDark) FitColors.BlueSoftDark else FitColors.BlueSoft
                    ) {
                        Text(
                            "Session 1 — Outdoor Summary",
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = FitColors.BlueOutdoor
                        )
                    }
                    if (migrated.outdoorActivities.isEmpty()) {
                        Text("No outdoor activities recorded.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        migrated.outdoorActivities.forEachIndexed { idx, a ->
                            Text(FitnessCalculations.formatEntryLine(idx, a), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isDark) FitColors.SlateSoftDark else FitColors.SlateSoft
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("Total Cycling: ${FitnessCalculations.formatCompactNumber(t.cyclingKm, 3)} km", style = MaterialTheme.typography.bodySmall)
                            Text("Total Walking: ${FitnessCalculations.formatCompactNumber(t.walkingDistanceM, 2)} m · ${FitnessCalculations.formatCompactNumber(t.walkingTimeMin, 2)} min (${FitnessCalculations.formatPace(t.walkingPaceMinPerKm)})", style = MaterialTheme.typography.bodySmall)
                            Text("Total Jogging: ${FitnessCalculations.formatCompactNumber(t.joggingDistanceM, 2)} m · ${FitnessCalculations.formatCompactNumber(t.joggingTimeMin, 2)} min (${FitnessCalculations.formatPace(t.joggingPaceMinPerKm)})", style = MaterialTheme.typography.bodySmall)
                            Text("Total Running: ${FitnessCalculations.formatCompactNumber(t.runningDistanceM, 2)} m · ${FitnessCalculations.formatCompactNumber(t.runningTimeMin, 2)} min (${FitnessCalculations.formatPace(t.runningPaceMinPerKm)})", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        }

        item(key = "gym_summary", contentType = "card") {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                elevation = CardDefaults.cardElevation(0.dp)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (isDark) FitColors.AmberSoftDark else FitColors.AmberSoft
                    ) {
                        Text(
                            "Session 2 — Gym Summary",
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = FitColors.AmberGym
                        )
                    }
                    if (migrated.gymExercises.isEmpty()) {
                        Text("No gym exercises recorded.", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    } else {
                        migrated.gymExercises.forEachIndexed { idx, ex ->
                            val unit = if (ex.measurementType == GymMeasurementType.REPS) "reps" else "s"
                            Text("${idx + 1}. ${ex.name}: ${ex.sets.size} sets · ${ex.sets.sum()} $unit (${ex.sets.joinToString(", ")})", style = MaterialTheme.typography.bodySmall)
                        }
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = if (isDark) FitColors.SlateSoftDark else FitColors.SlateSoft
                    ) {
                        Column(modifier = Modifier.fillMaxWidth().padding(10.dp), verticalArrangement = Arrangement.spacedBy(3.dp)) {
                            Text("Inclined Push-ups: ${t.inclinedReps} reps", style = MaterialTheme.typography.bodySmall)
                            Text("Knee Push-ups: ${t.kneeReps} reps", style = MaterialTheme.typography.bodySmall)
                            Text("Plank: ${FitnessCalculations.formatDurationSeconds(t.plankSeconds)}", style = MaterialTheme.typography.bodySmall)
                            Text("Dead Hang (Normal): ${FitnessCalculations.formatDurationSeconds(t.normalHangSeconds)}", style = MaterialTheme.typography.bodySmall)
                            Text("Dead Hang (Wide): ${FitnessCalculations.formatDurationSeconds(t.wideHangSeconds)}", style = MaterialTheme.typography.bodySmall)
                            Text("Total Exercise Sets: ${t.totalGymSets}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                        }
                    }
                }
            }
        }
    }
}
