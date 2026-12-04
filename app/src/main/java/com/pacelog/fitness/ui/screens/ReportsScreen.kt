package com.pacelog.fitness.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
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
import androidx.compose.runtime.produceState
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
import com.pacelog.fitness.data.WorkoutEntity
import com.pacelog.fitness.domain.FitnessCalculations
import com.pacelog.fitness.domain.PdfReportGenerator
import com.pacelog.fitness.domain.PdfSaveResult
import com.pacelog.fitness.domain.ReportPeriod
import com.pacelog.fitness.domain.ReportSummary
import com.pacelog.fitness.ui.components.SimpleTrendCanvas
import com.pacelog.fitness.ui.components.TrendPoint
import com.pacelog.fitness.ui.theme.FitColors
import com.pacelog.fitness.ui.theme.LocalIsDarkTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

private data class ComputedReportBundle(
    val startDate: String,
    val endDate: String,
    val summary: ReportSummary,
    val walkPoints: List<TrendPoint>,
    val runPoints: List<TrendPoint>,
    val cyclePoints: List<TrendPoint>,
    val pushupPoints: List<TrendPoint>
)

@Composable
fun ReportsScreen(workouts: List<WorkoutEntity>) {
    val isDark = LocalIsDarkTheme.current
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

    // Off-UI-thread computation keeps frame times smooth on 2GB devices
    val bundle by produceState<ComputedReportBundle?>(
        initialValue = null,
        workouts,
        startDate,
        endDate
    ) {
        value = withContext(Dispatchers.Default) {
            val report = FitnessCalculations.computeReport(workouts, startDate, endDate)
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
            ComputedReportBundle(startDate, endDate, report, walkPts, runPts, cyclePts, pushPts)
        }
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

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "header", contentType = "header") {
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
        }

        item(key = "period_chips", contentType = "filters") {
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
        }

        if (period == ReportPeriod.CUSTOM) {
            item(key = "custom_dates", contentType = "custom_dates") {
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
        }

        bundle?.let { b ->
            val report = b.summary
            item(key = "summary_card", contentType = "summary") {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    elevation = CardDefaults.cardElevation(0.dp)
                ) {
                    Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("${report.startDate} to ${report.endDate}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = if (isDark) FitColors.EmeraldSoftDark else FitColors.EmeraldSoft
                            ) {
                                Text(
                                    "${report.recordedDays}/${report.calendarDays} days",
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = FitColors.EmeraldHero,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                            ReportMiniTile(
                                title = "Outdoor Total",
                                detail = "${FitnessCalculations.formatCompactNumber(report.totalOutdoorDistanceKm, 2)} km",
                                bg = if (isDark) FitColors.BlueSoftDark else FitColors.BlueSoft,
                                accent = FitColors.BlueOutdoor,
                                modifier = Modifier.weight(1f)
                            )
                            ReportMiniTile(
                                title = "Push-ups",
                                detail = "${report.totalInclinedPushups + report.totalKneePushups} reps",
                                bg = if (isDark) FitColors.AmberSoftDark else FitColors.AmberSoft,
                                accent = FitColors.AmberGym,
                                modifier = Modifier.weight(1f)
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (isDark) FitColors.SlateSoftDark else FitColors.SlateSoft
                        ) {
                            Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                Text("Cycling: %.2f km (avg %.2f km/day)".format(report.totalCyclingKm, report.avgCyclingKmPerRecordedDay), style = MaterialTheme.typography.bodySmall)
                                Text("Walking: %.0f m · %.1f min".format(report.totalWalkingDistanceM, report.totalWalkingTimeMin), style = MaterialTheme.typography.bodySmall)
                                Text("Jogging: %.0f m · %.1f min".format(report.totalJoggingDistanceM, report.totalJoggingTimeMin), style = MaterialTheme.typography.bodySmall)
                                Text("Running: %.0f m · %.1f min".format(report.totalRunningDistanceM, report.totalRunningTimeMin), style = MaterialTheme.typography.bodySmall)
                                Text("Inclined: ${report.totalInclinedPushups} · Knee: ${report.totalKneePushups}", style = MaterialTheme.typography.bodySmall)
                                Text("Plank: ${FitnessCalculations.formatDurationSeconds(report.totalPlankSeconds)} (${report.totalPlankSets} sets)", style = MaterialTheme.typography.bodySmall)
                                Text("Dead Hang Normal: ${FitnessCalculations.formatDurationSeconds(report.totalNormalHangSeconds)} · Wide: ${FitnessCalculations.formatDurationSeconds(report.totalWideHangSeconds)}", style = MaterialTheme.typography.bodySmall)
                                Text("Total Gym Sets: ${report.totalGymSets}", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            item(key = "chart_walk", contentType = "chart") {
                SimpleTrendCanvas("Walking Progression", "m", b.walkPoints, accentColor = FitColors.BlueOutdoor)
            }
            item(key = "chart_run", contentType = "chart") {
                SimpleTrendCanvas("Jogging & Running Progression", "m", b.runPoints, accentColor = FitColors.EmeraldHero)
            }
            item(key = "chart_cycle", contentType = "chart") {
                SimpleTrendCanvas("Cycling Progression", "km", b.cyclePoints, decimals = 2, accentColor = FitColors.VioletAccent)
            }
            item(key = "chart_push", contentType = "chart") {
                SimpleTrendCanvas("Push-up Progression", "reps", b.pushupPoints, accentColor = FitColors.AmberGym)
            }
        }
    }
}

@Composable
private fun ReportMiniTile(
    title: String,
    detail: String,
    bg: Color,
    accent: Color,
    modifier: Modifier = Modifier
) {
    Surface(shape = RoundedCornerShape(10.dp), color = bg, modifier = modifier) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(2.dp)) {
            Text(title, style = MaterialTheme.typography.labelSmall, color = accent, fontWeight = FontWeight.SemiBold)
            Text(detail, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
        }
    }
}
