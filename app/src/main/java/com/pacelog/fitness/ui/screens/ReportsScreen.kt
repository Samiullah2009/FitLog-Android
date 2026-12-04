package com.pacelog.fitness.ui.screens

import androidx.compose.foundation.horizontalScroll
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pacelog.fitness.data.WorkoutEntity
import com.pacelog.fitness.domain.FitnessCalculations
import com.pacelog.fitness.domain.PdfReportGenerator
import com.pacelog.fitness.domain.ReportPeriod
import com.pacelog.fitness.ui.components.SimpleTrendCanvas
import com.pacelog.fitness.ui.components.TrendPoint
import java.time.LocalDate

@Composable
fun ReportsScreen(workouts: List<WorkoutEntity>) {
    val context = LocalContext.current
    var period by remember { mutableStateOf(ReportPeriod.WEEKLY) }
    var customStart by remember { mutableStateOf(LocalDate.now().minusDays(13).toString()) }
    var customEnd by remember { mutableStateOf(LocalDate.now().toString()) }

    val (startDate, endDate) = remember(period, customStart, customEnd) {
        FitnessCalculations.resolvePeriod(period, customStart, customEnd)
    }
    val report = remember(workouts, startDate, endDate) {
        FitnessCalculations.computeReport(workouts, startDate, endDate)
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
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Text("Performance Reports", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Button(onClick = {
                val title = "FitLog — ${period.label} Report"
                val slug = "fitlog-${period.name.lowercase()}-$startDate-to-$endDate"
                val file = PdfReportGenerator.generatePeriodPdfFile(context, workouts, title, startDate, endDate, slug)
                PdfReportGenerator.sharePdfFile(context, file, title)
            }) {
                Text("Export PDF")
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
                    label = { Text(p.label) }
                )
            }
        }

        if (period == ReportPeriod.CUSTOM) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = customStart,
                    onValueChange = { customStart = it },
                    label = { Text("Start (YYYY-MM-DD)") },
                    modifier = Modifier.weight(1f)
                )
                OutlinedTextField(
                    value = customEnd,
                    onValueChange = { customEnd = it },
                    label = { Text("End (YYYY-MM-DD)") },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Card(
            shape = RoundedCornerShape(16.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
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
