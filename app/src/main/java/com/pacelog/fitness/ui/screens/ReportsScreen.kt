package com.pacelog.fitness.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.material3.HorizontalDivider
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.pacelog.fitness.data.UserProfileEntity
import com.pacelog.fitness.data.WorkoutEntity
import com.pacelog.fitness.domain.CalorieRange
import com.pacelog.fitness.domain.FitnessCalculations
import com.pacelog.fitness.domain.PdfReportGenerator
import com.pacelog.fitness.domain.PdfSaveResult
import com.pacelog.fitness.domain.ReportPeriod
import com.pacelog.fitness.domain.ReportSummary
import com.pacelog.fitness.ui.components.CalorieRangeRow
import com.pacelog.fitness.ui.components.GlassCard
import com.pacelog.fitness.ui.components.GlassStatTile
import com.pacelog.fitness.ui.components.SectionHeader
import com.pacelog.fitness.ui.components.SimpleTrendCanvas
import com.pacelog.fitness.ui.components.TrendPoint
import com.pacelog.fitness.ui.theme.FitColors
import com.pacelog.fitness.ui.theme.LocalGlassPalette
import com.pacelog.fitness.ui.theme.LocalIsDarkTheme
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate

private data class ComputedReportBundle(
    val startDate: String,
    val endDate: String,
    val summary: ReportSummary,
    val caloriePoints: List<TrendPoint>,
    val walkPoints: List<TrendPoint>,
    val runPoints: List<TrendPoint>,
    val cyclePoints: List<TrendPoint>,
    val pushupPoints: List<TrendPoint>
)

@Composable
fun ReportsScreen(
    profile: UserProfileEntity,
    workouts: List<WorkoutEntity>,
    embeddedHeaderPadding: PaddingValues = PaddingValues(16.dp)
) {
    val isDark = LocalIsDarkTheme.current
    val glass = LocalGlassPalette.current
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

    val bundle by produceState<ComputedReportBundle?>(
        initialValue = null,
        workouts,
        startDate,
        endDate,
        profile.weightKg
    ) {
        value = withContext(Dispatchers.Default) {
            val report = FitnessCalculations.computeReport(workouts, startDate, endDate, profile.weightKg)
            val byDate = report.filteredWorkouts.associateBy { it.date }
            val start = LocalDate.parse(report.startDate)
            val end = LocalDate.parse(report.endDate)
            val calPts = mutableListOf<TrendPoint>()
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
                    val t = FitnessCalculations.computeDayTotals(w, profile.weightKg)
                    val midCal = (t.totalCalories.minKcal + t.totalCalories.maxKcal) / 2f
                    calPts.add(TrendPoint(label, midCal, true))
                    walkPts.add(TrendPoint(label, t.walkingDistanceM.toFloat(), true))
                    runPts.add(TrendPoint(label, (t.runningDistanceM + t.joggingDistanceM).toFloat(), true))
                    cyclePts.add(TrendPoint(label, t.cyclingKm.toFloat(), true))
                    pushPts.add(TrendPoint(label, t.totalPushups.toFloat(), true))
                } else {
                    calPts.add(TrendPoint(label, 0f, false))
                    walkPts.add(TrendPoint(label, 0f, false))
                    runPts.add(TrendPoint(label, 0f, false))
                    cyclePts.add(TrendPoint(label, 0f, false))
                    pushPts.add(TrendPoint(label, 0f, false))
                }
                d = d.plusDays(1)
            }
            ComputedReportBundle(startDate, endDate, report, calPts, walkPts, runPts, cyclePts, pushPts)
        }
    }

    fun performSavePeriodPdf() {
        if (isSavingPdf) return
        isSavingPdf = true
        val title = "StridePulse — ${period.label} Report"
        val slug = "stridepulse-${period.name.lowercase()}-$startDate-to-$endDate"
        scope.launch {
            val res = withContext(Dispatchers.IO) {
                PdfReportGenerator.savePeriodPdf(
                    context = context,
                    allWorkouts = workouts,
                    title = title,
                    startDate = startDate,
                    endDate = endDate,
                    slug = slug,
                    weightKg = profile.weightKg,
                    profileName = profile.profileName
                )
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
        contentPadding = embeddedHeaderPadding,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item(key = "section_rep_01", contentType = "section_label") {
            SectionHeader("01 · Performance Reports", trailing = profile.profileName)
        }
        item(key = "header", contentType = "header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Reports", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
                    Text(
                        "${profile.profileName} · ${"%.1f".format(profile.weightKg)} kg",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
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
                    color = glass.accentSoftBg,
                    border = BorderStroke(1.dp, glass.accentColor)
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

        item(key = "section_rep_02", contentType = "section_label") {
            SectionHeader("02 · Report Window", trailing = period.label)
        }
        item(key = "period_chips", contentType = "filters") {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ReportPeriod.entries.forEach { p ->
                    val sel = period == p
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (sel) glass.accentSoftBg else glass.glassFillTop,
                        border = BorderStroke(if (sel) 1.5.dp else 1.dp, if (sel) glass.accentColor else MaterialTheme.colorScheme.outline),
                        modifier = Modifier.clickable { period = p }
                    ) {
                        Text(
                            p.label,
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = if (sel) FontWeight.Bold else FontWeight.SemiBold,
                            color = if (sel) glass.accentColor else MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            maxLines = 1,
                            softWrap = false
                        )
                    }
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
            item(key = "section_rep_03", contentType = "section_label") {
                SectionHeader("03 · Burn & Session Breakdown", trailing = "${report.recordedDays}/${report.calendarDays} days")
            }
            item(key = "summary_card", contentType = "summary") {
                GlassCard {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("${report.startDate} to ${report.endDate}", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Text(
                            "${report.recordedDays}/${report.calendarDays} days",
                            style = MaterialTheme.typography.labelMedium,
                            color = glass.accentColor,
                            fontWeight = FontWeight.Bold
                        )
                    }

                    CalorieRangeRow(
                        title = "Total Active Calorie Burn",
                        range = CalorieRange(report.totalCaloriesMin, report.totalCaloriesMax),
                        subtitle = "Avg/day: ${report.avgCaloriesMinPerRecordedDay}–${report.avgCaloriesMaxPerRecordedDay} kcal · Peak: ${report.bestCaloriesDayMax} kcal",
                        accent = FitColors.AmberGym,
                        bg = if (isDark) FitColors.AmberSoftDark else FitColors.AmberSoft
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        GlassStatTile(
                            label = "Outdoor Total",
                            value = "${FitnessCalculations.formatCompactNumber(report.totalOutdoorDistanceKm, 2)} km",
                            bg = if (isDark) FitColors.BlueSoftDark else FitColors.BlueSoft,
                            accent = FitColors.BlueOutdoor,
                            modifier = Modifier.weight(1f)
                        )
                        GlassStatTile(
                            label = "Push-ups",
                            value = "${report.totalInclinedPushups + report.totalKneePushups} reps",
                            bg = if (isDark) FitColors.AmberSoftDark else FitColors.AmberSoft,
                            accent = FitColors.AmberGym,
                            modifier = Modifier.weight(1f)
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                    Column(modifier = Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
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

            item(key = "section_rep_04", contentType = "section_label") {
                SectionHeader("04 · Visual Progression")
            }
            item(key = "chart_calories", contentType = "chart") {
                SimpleTrendCanvas("Active Calorie Burn Trend", "kcal", b.caloriePoints, accentColor = FitColors.AmberGym)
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
