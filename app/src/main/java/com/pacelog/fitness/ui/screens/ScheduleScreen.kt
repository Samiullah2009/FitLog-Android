package com.pacelog.fitness.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pacelog.fitness.domain.PlanCategory
import com.pacelog.fitness.domain.ScheduleData
import com.pacelog.fitness.domain.ScheduleDayPlan
import com.pacelog.fitness.ui.components.FitLogIcons
import com.pacelog.fitness.ui.theme.FitColors
import com.pacelog.fitness.ui.theme.LocalIsDarkTheme

@Composable
fun ScheduleScreen(
    currentDayNumber: Int,
    completedDays: Set<Int>,
    completedSchedule2Days: Set<Int>,
    onToggleDay: (Int) -> Unit,
    onToggleSchedule2Day: (Int) -> Unit,
    onOpenStopwatchTimer: () -> Unit
) {
    val isDark = LocalIsDarkTheme.current
    var activeSchedule by remember { mutableIntStateOf(1) } // 1 = 25-Day Plan, 2 = 24-Day Plan
    var selectedPhase by remember { mutableIntStateOf(0) }
    var selectedPhase2 by remember { mutableIntStateOf(0) }
    var showBenchmarks by remember { mutableStateOf(false) }
    var showStrategy by remember { mutableStateOf(false) }
    var showBreathingGuide by remember { mutableStateOf(false) }

    val visibleDays = remember(selectedPhase) {
        if (selectedPhase == 0) ScheduleData.days
        else ScheduleData.days.filter { it.phaseNumber == selectedPhase }
    }
    val doneCount = remember(completedDays) { completedDays.count { it in 3..25 } }
    val progressFraction = remember(doneCount) { doneCount / ScheduleData.days.size.toFloat() }

    val visibleDays2 = remember(selectedPhase2) {
        if (selectedPhase2 == 0) ScheduleData.days2
        else ScheduleData.days2.filter { it.phaseNumber == selectedPhase2 }
    }
    val doneCount2 = remember(completedSchedule2Days) { completedSchedule2Days.count { it in 1..24 } }
    val progressFraction2 = remember(doneCount2) { doneCount2 / ScheduleData.days2.size.toFloat() }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Schedule #1 / Schedule #2 Switcher + Quick Timer pill
        item(key = "schedule_switcher", contentType = "switcher") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                FilterChip(
                    selected = activeSchedule == 1,
                    onClick = { activeSchedule = 1 },
                    label = { Text("Schedule #1", maxLines = 1, softWrap = false, fontWeight = FontWeight.SemiBold) },
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = activeSchedule == 2,
                    onClick = { activeSchedule = 2 },
                    label = { Text("Schedule #2", maxLines = 1, softWrap = false, fontWeight = FontWeight.SemiBold) },
                    modifier = Modifier.weight(1f)
                )
                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = FitColors.VioletAccent,
                    modifier = Modifier.clickable(onClick = onOpenStopwatchTimer)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = FitLogIcons.Timer,
                            contentDescription = "Timer",
                            tint = Color.White,
                            modifier = Modifier.size(16.dp)
                        )
                        Text("Timer", style = MaterialTheme.typography.labelMedium, color = Color.White, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        if (activeSchedule == 2) {
            item(key = "header2", contentType = "hero") {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = FitColors.BlueOutdoor),
                    elevation = CardDefaults.cardElevation(0.dp)
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = FitColors.BlueSoftDark
                            ) {
                                Text(
                                    ScheduleData.PLAN2_SUBTITLE,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            if (currentDayNumber in 1..24) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color.White
                                ) {
                                    Text(
                                        "Active: Day $currentDayNumber",
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = FitColors.BlueOutdoor,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        Text(
                            ScheduleData.PLAN2_TITLE,
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            ScheduleData.PLAN2_GOAL,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White
                        )

                        // Key 4-metric strip (2x2 neat grid)
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            for (rowIndex in 0..1) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    for (colIndex in 0..1) {
                                        val metric = ScheduleData.plan2Metrics[rowIndex * 2 + colIndex]
                                        Surface(
                                            shape = RoundedCornerShape(10.dp),
                                            color = FitColors.BlueSoftDark,
                                            modifier = Modifier.weight(1f)
                                        ) {
                                            Column(modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)) {
                                                Text(
                                                    metric.label,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = FitColors.BlueSoft,
                                                    fontWeight = FontWeight.SemiBold
                                                )
                                                Text(
                                                    metric.value,
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = Color.White,
                                                    fontWeight = FontWeight.Bold
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    "Completed: $doneCount2 / ${ScheduleData.days2.size} days",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    "${(progressFraction2 * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            LinearProgressIndicator(
                                progress = { progressFraction2 },
                                color = Color.White,
                                trackColor = FitColors.BlueSoftDark,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = FitColors.BlueSoftDark
                        ) {
                            Text(
                                ScheduleData.PLAN2_DAILY_RULE,
                                modifier = Modifier.padding(10.dp),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White
                            )
                        }
                    }
                }
            }

            item(key = "breathing_guide", contentType = "accordion") {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    elevation = CardDefaults.cardElevation(0.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showBreathingGuide = !showBreathingGuide },
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                "How Not to Get Breathless After 400m",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = { showBreathingGuide = !showBreathingGuide }) {
                                Text(if (showBreathingGuide) "Hide" else "Show", maxLines = 1, softWrap = false)
                            }
                        }
                        if (showBreathingGuide) {
                            ScheduleData.plan2BreathingRules.forEach { rule ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isDark) FitColors.VioletSoftDark else FitColors.VioletSoft
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            rule.title,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = FitColors.VioletAccent
                                        )
                                        Text(
                                            rule.detail,
                                            style = MaterialTheme.typography.bodySmall,
                                            color = MaterialTheme.colorScheme.onSurface
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item(key = "phase2_filters", contentType = "filters") {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        0 to "All (1–24)",
                        1 to "Days 1–12 · Base",
                        2 to "Days 13–24 · Peak & Taper"
                    ).forEach { (phase, label) ->
                        FilterChip(
                            selected = selectedPhase2 == phase,
                            onClick = { selectedPhase2 = phase },
                            label = { Text(label, maxLines = 1, softWrap = false) }
                        )
                    }
                }
            }

            items(visibleDays2, key = { "s2_${it.day}" }, contentType = { "day_card" }) { item ->
                ScheduleDayCard(
                    item = item,
                    isDone = completedSchedule2Days.contains(item.day),
                    isCurrent = item.day == currentDayNumber,
                    isDark = isDark,
                    onToggle = { onToggleSchedule2Day(item.day) }
                )
            }
        } else {
            item(key = "header", contentType = "hero") {
                Card(
                    shape = RoundedCornerShape(20.dp),
                    colors = CardDefaults.cardColors(containerColor = FitColors.EmeraldHero),
                    elevation = CardDefaults.cardElevation(0.dp)
                ) {
                    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Surface(
                                shape = RoundedCornerShape(8.dp),
                                color = FitColors.EmeraldHeroDark
                            ) {
                                Text(
                                    ScheduleData.PLAN_SUBTITLE,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                            if (currentDayNumber in 3..25) {
                                Surface(
                                    shape = RoundedCornerShape(8.dp),
                                    color = Color.White
                                ) {
                                    Text(
                                        "Active: Day $currentDayNumber",
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = FitColors.EmeraldInk,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }

                        Text(
                            ScheduleData.PLAN_TITLE,
                            style = MaterialTheme.typography.titleLarge,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            ScheduleData.TARGET_STANDARD,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White
                        )

                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Text(
                                    "Completed: $doneCount / ${ScheduleData.days.size} sessions",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    "${(progressFraction * 100).toInt()}%",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = Color.White,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            LinearProgressIndicator(
                                progress = { progressFraction },
                                color = Color.White,
                                trackColor = FitColors.EmeraldHeroDark,
                                modifier = Modifier.fillMaxWidth()
                            )
                        }

                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = FitColors.EmeraldHeroDark
                        ) {
                            Text(
                                ScheduleData.WARMUP_RULE,
                                modifier = Modifier.padding(10.dp),
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White
                            )
                        }
                    }
                }
            }

            item(key = "benchmarks", contentType = "accordion") {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    elevation = CardDefaults.cardElevation(0.dp)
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
                                fontWeight = FontWeight.Bold
                            )
                            TextButton(onClick = { showBenchmarks = !showBenchmarks }) {
                                Text(if (showBenchmarks) "Hide" else "Show", maxLines = 1, softWrap = false)
                            }
                        }
                        if (showBenchmarks) {
                            Text(
                                ScheduleData.BASELINE_NOTE,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            ScheduleData.benchmarks.forEach { b ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isDark) FitColors.BlueSoftDark else FitColors.BlueSoft
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(b.metric, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                                        Text("Required: ${b.requiredMinimum}  ·  Buffer: ${b.targetBuffer}", style = MaterialTheme.typography.bodySmall)
                                        Text(
                                            b.trackEquivalent,
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.secondary,
                                            fontWeight = FontWeight.SemiBold
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            item(key = "phase_filters", contentType = "filters") {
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

            items(visibleDays, key = { "s1_${it.day}" }, contentType = { "day_card" }) { item ->
                ScheduleDayCard(
                    item = item,
                    isDone = completedDays.contains(item.day),
                    isCurrent = item.day == currentDayNumber,
                    isDark = isDark,
                    onToggle = { onToggleDay(item.day) }
                )
            }

            item(key = "strategy", contentType = "accordion") {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    elevation = CardDefaults.cardElevation(0.dp)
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
                                "3. Test Day Strategy & Rules",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            TextButton(onClick = { showStrategy = !showStrategy }) {
                                Text(if (showStrategy) "Hide" else "Show", maxLines = 1, softWrap = false)
                            }
                        }
                        if (showStrategy) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = if (isDark) FitColors.RoseSoftDark else FitColors.RoseSoft,
                                border = BorderStroke(1.dp, FitColors.RoseTest)
                            ) {
                                Text(
                                    ScheduleData.FIRST_LAP_WARNING,
                                    modifier = Modifier.padding(12.dp),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                            ScheduleData.lapSplits.forEach { lap ->
                                Surface(
                                    shape = RoundedCornerShape(10.dp),
                                    color = if (isDark) FitColors.EmeraldSoftDark else FitColors.EmeraldSoft
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth().padding(10.dp),
                                        verticalArrangement = Arrangement.spacedBy(2.dp)
                                    ) {
                                        Text(
                                            "${lap.lap} · Split ${lap.targetSplit} · Total ${lap.cumulativeClock}",
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(lap.focus, style = MaterialTheme.typography.bodySmall)
                                    }
                                }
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
}

@Composable
private fun ScheduleDayCard(
    item: ScheduleDayPlan,
    isDone: Boolean,
    isCurrent: Boolean,
    isDark: Boolean,
    onToggle: () -> Unit
) {
    val accentColor = when (item.category) {
        PlanCategory.INTERVALS -> FitColors.BlueOutdoor
        PlanCategory.RECOVERY -> FitColors.EmeraldHero
        PlanCategory.JOG -> FitColors.VioletAccent
        PlanCategory.REST -> MaterialTheme.colorScheme.onSurfaceVariant
        PlanCategory.TEST -> FitColors.RoseTest
    }
    val softBadgeBg = when (item.category) {
        PlanCategory.INTERVALS -> if (isDark) FitColors.BlueSoftDark else FitColors.BlueSoft
        PlanCategory.RECOVERY -> if (isDark) FitColors.EmeraldSoftDark else FitColors.EmeraldSoft
        PlanCategory.JOG -> if (isDark) FitColors.VioletSoftDark else FitColors.VioletSoft
        PlanCategory.REST -> if (isDark) FitColors.SlateSoftDark else FitColors.SlateSoft
        PlanCategory.TEST -> if (isDark) FitColors.RoseSoftDark else FitColors.RoseSoft
    }
    val borderColor = when {
        isCurrent -> FitColors.EmeraldHero
        item.isTestDay -> FitColors.RoseTest
        else -> MaterialTheme.colorScheme.outline
    }
    val cardBg = when {
        isCurrent -> if (isDark) FitColors.EmeraldSoftDark else FitColors.EmeraldSoft
        item.isTestDay -> if (isDark) FitColors.RoseSoftDark else FitColors.RoseSoft
        else -> MaterialTheme.colorScheme.surface
    }

    Card(
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = cardBg),
        border = BorderStroke(if (isCurrent || item.isTestDay) 1.5.dp else 1.dp, borderColor),
        elevation = CardDefaults.cardElevation(0.dp),
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onToggle)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = if (item.isTestDay) FitColors.RoseTest else if (isCurrent) FitColors.EmeraldHero else accentColor
                    ) {
                        Text(
                            "DAY ${item.day}",
                            modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelMedium,
                            color = Color.White,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(8.dp),
                        color = softBadgeBg
                    ) {
                        Text(
                            item.category.badgeLabel.uppercase(),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                            style = MaterialTheme.typography.labelSmall,
                            color = accentColor,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    if (isCurrent) {
                        Surface(
                            shape = RoundedCornerShape(8.dp),
                            color = FitColors.EmeraldHeroDark
                        ) {
                            Text(
                                "TODAY",
                                modifier = Modifier.padding(horizontal = 7.dp, vertical = 4.dp),
                                style = MaterialTheme.typography.labelSmall,
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                }

                Checkbox(
                    checked = isDone,
                    onCheckedChange = { onToggle() },
                    modifier = Modifier.size(28.dp)
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    item.sessionFocus,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = if (item.isTestDay) FitColors.RoseTest else MaterialTheme.colorScheme.onSurface
                )
                Text(
                    item.phaseTitle,
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Surface(
                shape = RoundedCornerShape(12.dp),
                color = if (isDark) FitColors.SlateSoftDark else Color.White,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth().padding(12.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    item.warmUp?.let {
                        PlanDetailRow(label = "Warm-up", value = it, accent = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                    PlanDetailRow(
                        label = "Workout",
                        value = item.mainWorkout,
                        accent = MaterialTheme.colorScheme.onSurface,
                        boldValue = true
                    )
                    item.targetPace?.let {
                        PlanDetailRow(label = "Target Pace", value = it, accent = accentColor, boldValue = true)
                    }
                    item.restOrNote?.let {
                        PlanDetailRow(label = if (item.isRestDay) "Focus" else "Rest / Tip", value = it, accent = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
            }
        }
    }
}

@Composable
private fun PlanDetailRow(
    label: String,
    value: String,
    accent: Color,
    boldValue: Boolean = false
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top
    ) {
        Box(
            modifier = Modifier
                .padding(top = 6.dp)
                .size(6.dp)
                .background(accent, RoundedCornerShape(3.dp))
        )
        Column(modifier = Modifier.weight(1f)) {
            Text(
                label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                value,
                style = MaterialTheme.typography.bodyMedium,
                color = if (boldValue) accent else MaterialTheme.colorScheme.onSurface,
                fontWeight = if (boldValue) FontWeight.SemiBold else FontWeight.Normal
            )
        }
    }
}
