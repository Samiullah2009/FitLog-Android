package com.pacelog.fitness.ui.screens

import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pacelog.fitness.domain.ScheduleData

@Composable
fun ScheduleScreen(
    currentDayNumber: Int,
    completedDays: Set<Int>,
    onToggleDay: (Int) -> Unit
) {
    var selectedPhase by remember { mutableIntStateOf(0) } // 0 = All, 1..4 = Phase
    var showBenchmarks by remember { mutableStateOf(false) }
    var showStrategy by remember { mutableStateOf(false) }

    val visibleDays = remember(selectedPhase) {
        if (selectedPhase == 0) ScheduleData.days
        else ScheduleData.days.filter { it.phaseNumber == selectedPhase }
    }
    val doneCount = completedDays.count { it in 3..25 }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "header") {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        ScheduleData.PLAN_SUBTITLE,
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        ScheduleData.PLAN_TITLE,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        ScheduleData.TARGET_STANDARD,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Progress: $doneCount / ${ScheduleData.days.size} sessions completed",
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Medium
                        )
                        if (currentDayNumber in 3..25) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = MaterialTheme.colorScheme.primaryContainer
                            ) {
                                Text(
                                    "Current: Day $currentDayNumber",
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }
                    }
                    LinearProgressIndicator(
                        progress = { doneCount / ScheduleData.days.size.toFloat() },
                        modifier = Modifier.fillMaxWidth()
                    )
                    Text(
                        ScheduleData.WARMUP_RULE,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        item(key = "benchmarks") {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.animateContentSize()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showBenchmarks = !showBenchmarks },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "1. Key Pace & Split Benchmarks",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        TextButton(onClick = { showBenchmarks = !showBenchmarks }) {
                            Text(if (showBenchmarks) "Hide" else "Show")
                        }
                    }
                    if (showBenchmarks) {
                        Text(
                            ScheduleData.BASELINE_NOTE,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        ScheduleData.benchmarks.forEachIndexed { i, b ->
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(b.metric, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.SemiBold)
                                Text("Min: ${b.requiredMinimum} · Target: ${b.targetBuffer}", style = MaterialTheme.typography.bodySmall)
                                Text("Track/Treadmill: ${b.trackEquivalent}", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.primary)
                            }
                            if (i < ScheduleData.benchmarks.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        }
                    }
                }
            }
        }

        item(key = "phase_filters") {
            Row(
                modifier = Modifier.horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    0 to "All (3–25)",
                    1 to "Phase 1 (3–7)",
                    2 to "Phase 2 (8–14)",
                    3 to "Phase 3 (15–20)",
                    4 to "Phase 4 (21–25)"
                ).forEach { (phase, label) ->
                    FilterChip(
                        selected = selectedPhase == phase,
                        onClick = { selectedPhase = phase },
                        label = { Text(label, maxLines = 1, softWrap = false) }
                    )
                }
            }
        }

        items(visibleDays, key = { it.day }) { item ->
            val isDone = completedDays.contains(item.day)
            val isCurrent = item.day == currentDayNumber
            val borderColor = when {
                isCurrent -> MaterialTheme.colorScheme.primary
                item.isTestDay -> MaterialTheme.colorScheme.error
                else -> MaterialTheme.colorScheme.outline
            }
            val containerColor = when {
                isCurrent -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.28f)
                item.isTestDay -> MaterialTheme.colorScheme.error.copy(alpha = 0.06f)
                else -> MaterialTheme.colorScheme.surface
            }

            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = containerColor),
                border = BorderStroke(if (isCurrent || item.isTestDay) 1.5.dp else 1.dp, borderColor),
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onToggleDay(item.day) }
            ) {
                Row(
                    modifier = Modifier.padding(14.dp),
                    verticalAlignment = Alignment.Top,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            item.phaseTitle,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "Day ${item.day} — ${item.sessionFocus}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = if (item.isTestDay) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Text(
                            item.prescription,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Checkbox(
                            checked = isDone,
                            onCheckedChange = { onToggleDay(item.day) }
                        )
                        Text(
                            if (isDone) "Done" else "Mark",
                            style = MaterialTheme.typography.labelSmall,
                            color = if (isDone) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        item(key = "strategy") {
            Card(
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.animateContentSize()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { showStrategy = !showStrategy },
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "3. Test Day Strategy & Essential Rules",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold
                        )
                        TextButton(onClick = { showStrategy = !showStrategy }) {
                            Text(if (showStrategy) "Hide" else "Show")
                        }
                    }
                    if (showStrategy) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = MaterialTheme.colorScheme.error.copy(alpha = 0.08f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.35f))
                        ) {
                            Text(
                                ScheduleData.FIRST_LAP_WARNING,
                                modifier = Modifier.padding(12.dp),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        ScheduleData.lapSplits.forEachIndexed { idx, lap ->
                            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                Text(
                                    "${lap.lap} · Split ${lap.targetSplit} · Total ${lap.cumulativeClock}",
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Text(lap.focus, style = MaterialTheme.typography.bodySmall)
                            }
                            if (idx < ScheduleData.lapSplits.lastIndex) HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        }
                        HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                        Text("Essential Rules", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                        ScheduleData.essentialRules.forEach { rule ->
                            Text("• $rule", style = MaterialTheme.typography.bodySmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                    }
                }
            }
        }
    }
}
