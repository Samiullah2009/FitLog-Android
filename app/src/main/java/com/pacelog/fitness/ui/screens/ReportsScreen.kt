package com.pacelog.fitness.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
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
import com.pacelog.fitness.data.WorkoutEntity
import com.pacelog.fitness.domain.FitnessCalculations
import com.pacelog.fitness.domain.PdfReportGenerator
import com.pacelog.fitness.domain.PdfSaveResult
import com.pacelog.fitness.domain.ReportPeriod
import com.pacelog.fitness.ui.components.SimpleTrendCanvas
import com.pacelog.fitness.ui.components.TrendPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

@Composable
fun ReportsScreen(workouts: List<WorkoutEntity>) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var period by remember { mutableStateOf(ReportPeriod.WEEKLY) }
    var customStart by remember { mutableStateOf(LocalDate.now().minusDays(13).toString()) }
    var customEnd by remember { mutableStateOf(LocalDate.now().toString()) }
    var savedPdf by remember { mutableStateOf<PdfSaveResult?>(null) }
    var isSavingPdf by remember { mutableStateOf(false) }

    val (startDate, endDate) = remember(period, customStart, customEnd) {
        FitnessCalculations.resolvePeriod(period, customStart, customEnd)
    }
    val report = remember(workouts, startDate, endDate) {
        FitnessCalculations.computeReport(workouts, startDate, endDate)
    }

    fun performSavePeriodPdf() {
        if (isSavingPdf) return
        isSavingPdf = true
        val title = "FitLog — ${period.label} Report"
        val slug = "fitlog-${period.name.lowercase()}-$startDate-to-$endDate"
        scope.launch {
            val res = withContext(Dispatchers.IO) {
                PdfReportGenerator.savePeriodPdf(context, workouts, title, startDate, endDate, slug)
            }
            savedPdf = res
            isSavingPdf = false
        }
    }

    val legacyPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) {
        performSavePeriodPdf()
    }

    val chartPoints = remember(report) {
        val byDate = report.filteredWorkouts.associateBy { it.date }
        val start = LocalDate.parse(report.startDate)
        val end = LocalDate.parse(report.endDate)
        val walkPts = mutableListOf<TrendPoint>()
        val runPts = mutableListOf<TrendPoint>()
        val cyclePts = mutableListOf<TrendPoint>()
        val pushPts = mutableListOf<TrendPoint>()

        var d = start
        while (!d.isAfter(end)) {
            val key = d.toString()
            val w = byDate[key]
            val label = key.substring(5)
            if (w != null) {
                val t = FitnessCalculations.computeDayTotals(w)
                walkPts.add(TrendPoint(label, t.walkingDistanceM.toFloat(), true))
                runPts.add(TrendPoint(label, (t.runningDistanceM + t.joggingDistanceM).toFloat(), true))
                cyclePts.add(TrendPoint(label, t.cyclingKm.toFloat(), true))
                pushPts.add(TrendPoint(label, t.totalPushups.toFloat(), true))
            } else {
                walkPts.add(TrendPoint(label, 0f, false))
                runPts.add(TrendPoint(label, 0f, false))
                cyclePts.add(TrendPoint(label, 0f, false))
                pushPts.add(TrendPoint(label, 0f, false))
            }
            d = d.plusDays(1)
        }
        listOf(walkPts, runPts, cyclePts, pushPts)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text("Reports", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Button(
                onClick = {
                    if (Build.VERSION.SDK_INT <= Build.VERSION_CODES.P &&
                        ContextCompat.checkSelfPermission(context, Manifest.permission.WRITE_EXTERNAL_STORAGE) != PackageManager.PERMISSION_GRANTED
                    ) {
                        legacyPermLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                    } else {
                        performSavePeriodPdf()
                    }
                },
                enabled = !isSavingPdf,
                shape = RoundedCornerShape(12.dp),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Text(if (isSavingPdf) "Saving..." else "Save PDF", maxLines = 1, softWrap = false)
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
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp)
                        ) { Text("Open PDF", maxLines = 1, softWrap = false) }
                        OutlinedButton(
                            onClick = { PdfReportGenerator.sharePdfUri(context, pdf.contentUri, pdf.fileName) },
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

        Row(
            modifier = Modifier.horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            ReportPeriod.entries.forEach { p ->
                FilterChip(
                    selected = period == p,
                    onClick = { period = p },
                    label = { Text(p.label, maxLines = 1, softWrap = false) }
                )
            }
        }

        if (period == ReportPeriod.CUSTOM) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = customStart,
                    onValueChange = { customStart = it },
                    label = { Text("Start (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = customEnd,
                    onValueChange = { customEnd = it },
                    label = { Text("End (YYYY-MM-DD)") },
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text("${report.startDate} to ${report.endDate}", style = MaterialTheme.typography.labelLarge)
                Text("${report.recordedDays} recorded days of ${report.calendarDays} calendar days", fontWeight = FontWeight.SemiBold)
                Text("Outdoor Cycling: %.2f km (avg %.2f km/day)".format(report.totalCyclingKm, report.avgCyclingKmPerRecordedDay))
                Text("Outdoor Walking: %.0f m · %.1f min".format(report.totalWalkingDistanceM, report.totalWalkingTimeMin))
                Text("Outdoor Jogging: %.0f m · %.1f min".format(report.totalJoggingDistanceM, report.totalJoggingTimeMin))
                Text("Outdoor Running: %.0f m · %.1f min".format(report.totalRunningDistanceM, report.totalRunningTimeMin))
                Text("Gym Inclined Push-ups: ${report.totalInclinedPushups} · Knee Push-ups: ${report.totalKneePushups}")
                Text("Gym Plank: ${FitnessCalculations.formatDurationSeconds(report.totalPlankSeconds)} (${report.totalPlankSets} sets)")
                Text("Gym Dead Hang Normal: ${FitnessCalculations.formatDurationSeconds(report.totalNormalHangSeconds)} · Wide: ${FitnessCalculations.formatDurationSeconds(report.totalWideHangSeconds)}")
                Text("Total Gym Sets: ${report.totalGymSets}")
            }
        }

        SimpleTrendCanvas("Walking Progression", "m", chartPoints[0])
        SimpleTrendCanvas("Jogging & Running Progression", "m", chartPoints[1])
        SimpleTrendCanvas("Cycling Progression", "km", chartPoints[2], decimals = 2)
        SimpleTrendCanvas("Push-up Progression", "reps", chartPoints[3])
    }
}
