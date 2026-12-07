package com.pacelog.fitness.ui.screens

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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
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
import com.pacelog.fitness.data.UserProfileEntity
import com.pacelog.fitness.data.WorkoutEntity
import com.pacelog.fitness.domain.PdfReportGenerator
import com.pacelog.fitness.domain.PdfSaveResult
import com.pacelog.fitness.ui.WorkoutUiItem
import com.pacelog.fitness.ui.components.GlassCard
import com.pacelog.fitness.ui.components.SectionHeader
import com.pacelog.fitness.ui.theme.FitColors
import com.pacelog.fitness.ui.theme.LocalGlassPalette
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@Composable
fun HistoryScreen(
    profile: UserProfileEntity,
    workoutItems: List<WorkoutUiItem>,
    onOpenWorkout: (WorkoutEntity) -> Unit,
    onLogMissedDay: () -> Unit,
    embeddedHeaderPadding: PaddingValues = PaddingValues(16.dp)
) {
    val glass = LocalGlassPalette.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var query by remember { mutableStateOf("") }
    var selectedDayId by remember { mutableStateOf<String?>(null) }
    var savedPdf by remember { mutableStateOf<PdfSaveResult?>(null) }

    val sortedNewest = remember(workoutItems) {
        workoutItems.sortedByDescending { it.workout.date }
    }

    val filtered = remember(sortedNewest, query, selectedDayId) {
        if (selectedDayId != null) {
            sortedNewest.filter { it.workout.id == selectedDayId }
        } else {
            val q = query.trim().lowercase()
            sortedNewest.filter { item ->
                q.isEmpty() || "day ${item.workout.dayNumber}".contains(q) || item.workout.date.contains(q)
            }
        }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = embeddedHeaderPadding,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "section_hist_01", contentType = "section_label") {
            SectionHeader("01 · Workout Journal", trailing = "${workoutItems.size} logged")
        }
        item(key = "header", contentType = "header") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column {
                    Text("Workout History", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
                    Text(
                        "${profile.profileName} · ${workoutItems.size} logged days",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                Button(
                    onClick = onLogMissedDay,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp)
                ) {
                    Text(if (workoutItems.isEmpty()) "Create Day 1" else "+ Missed Day", maxLines = 1, softWrap = false)
                }
            }
        }

        if (savedPdf != null) {
            item(key = "pdf_banner", contentType = "banner") {
                val pdf = savedPdf!!
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = glass.accentSoftBg,
                    border = BorderStroke(1.dp, glass.accentColor)
                ) {
                    Column(modifier = Modifier.fillMaxWidth().padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Text(
                            "Saved: ${pdf.displayLocation}",
                            style = MaterialTheme.typography.bodySmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.align(Alignment.Start)
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            Button(
                                onClick = { PdfReportGenerator.openPdfUri(context, pdf.contentUri) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) { Text("Open", maxLines = 1, softWrap = false) }
                            OutlinedButton(
                                onClick = { PdfReportGenerator.sharePdfUri(context, pdf.contentUri, pdf.fileName) },
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 6.dp)
                            ) { Text("Share", maxLines = 1, softWrap = false) }
                            TextButton(onClick = { savedPdf = null }) { Text("Dismiss", maxLines = 1, softWrap = false) }
                        }
                    }
                }
            }
        }

        // Scrollable Card-Based Day Selector Strip
        if (sortedNewest.isNotEmpty()) {
            item(key = "section_hist_02", contentType = "section_label") {
                SectionHeader("02 · Filter & Day Quick-Jump", trailing = "${filtered.size} shown")
            }
            item(key = "day_cards_strip", contentType = "day_strip") {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    val allSelected = selectedDayId == null
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = if (allSelected) glass.accentSoftBg else glass.glassFillTop,
                        border = BorderStroke(if (allSelected) 1.5.dp else 1.dp, if (allSelected) glass.accentColor else MaterialTheme.colorScheme.outline),
                        modifier = Modifier.clickable { selectedDayId = null }
                    ) {
                        Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                            Text("All Days", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = if (allSelected) glass.accentColor else MaterialTheme.colorScheme.onSurface)
                            Text("${sortedNewest.size} logged", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }

                    sortedNewest.take(14).forEach { item ->
                        val sel = selectedDayId == item.workout.id
                        Surface(
                            shape = RoundedCornerShape(14.dp),
                            color = if (sel) glass.accentSoftBg else glass.innerWellBg,
                            border = BorderStroke(if (sel) 1.5.dp else 1.dp, if (sel) glass.accentColor else MaterialTheme.colorScheme.outline),
                            modifier = Modifier.clickable {
                                selectedDayId = if (sel) null else item.workout.id
                            }
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)) {
                                Text("Day ${item.workout.dayNumber}", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold, color = if (sel) glass.accentColor else MaterialTheme.colorScheme.onSurface)
                                Text(item.workout.date.substring(5), style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }

        item(key = "search", contentType = "search") {
            OutlinedTextField(
                value = query,
                onValueChange = {
                    selectedDayId = null
                    query = it
                },
                label = { Text("Search by Day # or YYYY-MM-DD") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        }

        item(key = "section_hist_03", contentType = "section_label") {
            SectionHeader("03 · Recorded Days (${filtered.size})", trailing = "Tap card to open")
        }
        if (filtered.isEmpty()) {
            item(key = "empty", contentType = "empty") {
                GlassCard {
                    Text(
                        if (workoutItems.isEmpty()) "No workouts logged for ${profile.profileName} yet." else "No matching workout days.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        } else {
            items(filtered, key = { it.workout.id }, contentType = { "history_row" }) { item ->
                GlassCard(
                    cornerRadius = 16.dp,
                    contentPadding = 14.dp,
                    onClick = { onOpenWorkout(item.workout) }
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalAlignment = Alignment.CenterVertically) {
                                Text("Day ${item.workout.dayNumber}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                                Text("· ${item.workout.date}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                                Text("· ${item.totals.totalCalories.format()}", style = MaterialTheme.typography.labelMedium, color = FitColors.AmberGym, fontWeight = FontWeight.Bold)
                            }
                            Text(
                                "${item.outdoorSummaryLine} · ${item.gymSummaryLine}",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        TextButton(
                            onClick = {
                                scope.launch {
                                    savedPdf = withContext(Dispatchers.IO) {
                                        PdfReportGenerator.saveDayPdf(context, item.workout, profile.weightKg, profile.profileName)
                                    }
                                }
                            },
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                        ) { Text("PDF", maxLines = 1, softWrap = false, fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }
    }
}
