package com.pacelog.fitness.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.pacelog.fitness.data.ActivityLevel
import com.pacelog.fitness.data.BiologicalSex
import com.pacelog.fitness.data.UserProfileEntity
import com.pacelog.fitness.domain.CalorieGoalMode
import com.pacelog.fitness.domain.FitnessTools
import com.pacelog.fitness.ui.StopwatchState
import com.pacelog.fitness.ui.TimerState
import com.pacelog.fitness.ui.components.GlassCard
import com.pacelog.fitness.ui.theme.FitColors
import com.pacelog.fitness.ui.theme.LocalGlassPalette
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.abs

enum class FitnessToolTab(val label: String) {
    PACE("Pace & Splits"),
    TIMER("Stopwatch"),
    BMI("BMI Calc"),
    MACROS("Calories & Macros"),
    ZONES("HR & 1RM")
}

@Composable
fun ToolsHubScreen(
    profile: UserProfileEntity,
    initialTool: FitnessToolTab = FitnessToolTab.PACE,
    stopwatch: StopwatchState,
    timer: TimerState,
    onToggleStopwatch: () -> Unit,
    onLapStopwatch: () -> Unit,
    onResetStopwatch: () -> Unit,
    onSelectTimerPreset: (Long) -> Unit,
    onAdjustTimerSeconds: (Int) -> Unit,
    onToggleTimer: () -> Unit,
    onMarkTimerFinished: () -> Unit,
    onDismissTimerAlert: () -> Unit,
    onResetTimer: () -> Unit
) {
    val glass = LocalGlassPalette.current
    var activeTool by remember(initialTool) { mutableStateOf(initialTool) }
    val isClockActive = stopwatch.isRunning || timer.isRunning

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column {
                Text(
                    "Athlete Tools",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    "Offline training utilities · 0 background battery drain",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (isClockActive && activeTool != FitnessToolTab.TIMER) {
                Text(
                    "Clock Active",
                    style = MaterialTheme.typography.labelMedium,
                    color = glass.accentColor,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.clickable { activeTool = FitnessToolTab.TIMER }
                )
            }
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FitnessToolTab.entries.forEach { tab ->
                FilterChip(
                    selected = activeTool == tab,
                    onClick = { activeTool = tab },
                    label = {
                        Text(
                            if (tab == FitnessToolTab.TIMER && isClockActive) "${tab.label} •" else tab.label,
                            maxLines = 1,
                            softWrap = false,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                )
            }
        }

        AnimatedContent(
            targetState = activeTool,
            transitionSpec = {
                (fadeIn(animationSpec = tween(180)) +
                    slideInVertically(animationSpec = tween(180)) { it / 28 }) togetherWith
                    fadeOut(animationSpec = tween(110))
            },
            label = "tools_hub_switcher",
            modifier = Modifier.weight(1f).fillMaxWidth()
        ) { tab ->
            when (tab) {
                FitnessToolTab.PACE -> PaceCalculatorContent()
                FitnessToolTab.TIMER -> StopwatchTimerContent(
                    embedded = true,
                    stopwatch = stopwatch,
                    timer = timer,
                    onToggleStopwatch = onToggleStopwatch,
                    onLapStopwatch = onLapStopwatch,
                    onResetStopwatch = onResetStopwatch,
                    onSelectTimerPreset = onSelectTimerPreset,
                    onAdjustTimerSeconds = onAdjustTimerSeconds,
                    onToggleTimer = onToggleTimer,
                    onMarkTimerFinished = onMarkTimerFinished,
                    onDismissTimerAlert = onDismissTimerAlert,
                    onResetTimer = onResetTimer
                )
                FitnessToolTab.BMI -> BmiCalculatorContent(
                    embedded = true,
                    activeProfile = profile
                )
                FitnessToolTab.MACROS -> MacroPlannerContent(profile = profile)
                FitnessToolTab.ZONES -> HeartRateAnd1RmContent(profile = profile)
            }
        }
    }
}

@Composable
private fun PaceCalculatorContent() {
    val glass = LocalGlassPalette.current
    var distStr by remember { mutableStateOf("1600") }
    var minsStr by remember { mutableStateOf("7") }
    var secsStr by remember { mutableStateOf("45") }

    val analysis = remember(distStr, minsStr, secsStr) {
        val d = distStr.toDoubleOrNull()?.takeIf { it >= 100.0 } ?: 1600.0
        val m = minsStr.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 7.0
        val s = secsStr.toDoubleOrNull()?.coerceAtLeast(0.0) ?: 45.0
        FitnessTools.analyzePace(d, (m * 60.0 + s).coerceAtLeast(10.0))
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "pace_inputs") {
            GlassCard {
                Text("Pace & Track Split Calculator", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    listOf(
                        Triple("1.6km · 7:59", "1600", "7" to "59"),
                        Triple("1.6km · 7:40", "1600", "7" to "40"),
                        Triple("5.0km · 25:00", "5000", "25" to "00"),
                        Triple("800m · 3:55", "800", "3" to "55")
                    ).forEach { (lbl, d, ms) ->
                        OutlinedButton(
                            onClick = {
                                distStr = d
                                minsStr = ms.first
                                secsStr = ms.second
                            },
                            shape = RoundedCornerShape(10.dp),
                            contentPadding = PaddingValues(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(lbl, style = MaterialTheme.typography.labelSmall, maxLines = 1, softWrap = false)
                        }
                    }
                }

                OutlinedTextField(
                    value = distStr,
                    onValueChange = { distStr = it.replace(',', '.') },
                    label = { Text("Distance (meters)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedTextField(
                        value = minsStr,
                        onValueChange = { minsStr = it.filter { c -> c.isDigit() } },
                        label = { Text("Minutes") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = secsStr,
                        onValueChange = { secsStr = it.filter { c -> c.isDigit() } },
                        label = { Text("Seconds") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        "1.6 km Cutoff (7:59)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        if (analysis.passes1600mCutoff) {
                            "Pass · ${"%.1f".format(abs(analysis.deltaFrom759Sec))}s buffer"
                        } else {
                            "+${"%.1f".format(analysis.deltaFrom759Sec)}s over cutoff"
                        },
                        style = MaterialTheme.typography.labelLarge,
                        color = if (analysis.passes1600mCutoff) FitColors.EmeraldHero else FitColors.AmberGym,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        item(key = "pace_metrics") {
            GlassCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Pace / km", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(FitnessTools.formatMmSs(analysis.paceSecPerKm), style = MaterialTheme.typography.titleLarge, color = glass.accentColor, fontWeight = FontWeight.ExtraBold)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Speed", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${"%.2f".format(analysis.speedKmh)} km/h", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                    }
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("400m Lap Split", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(FitnessTools.formatMmSs(analysis.lap400mSec, true), style = MaterialTheme.typography.titleMedium, color = FitColors.BlueOutdoor, fontWeight = FontWeight.Bold)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Pace / mile", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(FitnessTools.formatMmSs(analysis.paceSecPerMile), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                Text("Track Splits", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
                analysis.splits.forEach { row ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(row.label, style = MaterialTheme.typography.bodySmall)
                        Text(FitnessTools.formatMmSs(row.timeSeconds, true), style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                Text("Riegel Race Predictions", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant, fontWeight = FontWeight.Bold)
                analysis.predictions.forEach { pred ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(pred.label, style = MaterialTheme.typography.bodySmall)
                        Text(FitnessTools.formatMmSs(pred.predictedSeconds), style = MaterialTheme.typography.bodySmall, color = glass.accentColor, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}

@Composable
private fun MacroPlannerContent(profile: UserProfileEntity) {
    val glass = LocalGlassPalette.current
    val profileAge = remember(profile.dateOfBirth) {
        runCatching {
            ChronoUnit.YEARS.between(LocalDate.parse(profile.dateOfBirth), LocalDate.now()).toInt()
        }.getOrDefault(25).coerceIn(10, 95)
    }

    var ageStr by remember(profile.id) { mutableStateOf(profileAge.toString()) }
    var sex by remember(profile.id) { mutableStateOf(profile.sex ?: BiologicalSex.MALE) }
    var weightStr by remember(profile.id) { mutableStateOf("%.1f".format(profile.weightKg)) }
    var heightStr by remember(profile.id) { mutableStateOf("%.1f".format(profile.heightCm)) }
    var activityLevel by remember(profile.id) { mutableStateOf(profile.activityLevel) }
    var goalMode by remember { mutableStateOf(CalorieGoalMode.MAINTENANCE) }

    val plan = remember(ageStr, sex, weightStr, heightStr, activityLevel, goalMode) {
        FitnessTools.calculateMacroPlan(
            ageYears = ageStr.toIntOrNull() ?: profileAge,
            sex = sex,
            weightKg = weightStr.toDoubleOrNull() ?: profile.weightKg,
            heightCm = heightStr.toDoubleOrNull() ?: profile.heightCm,
            activityLevel = activityLevel,
            goalMode = goalMode
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "macro_summary") {
            GlassCard(accentBorder = glass.accentColor) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("Daily Target", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${plan.targetKcal} kcal/day", style = MaterialTheme.typography.headlineSmall, color = glass.accentColor, fontWeight = FontWeight.ExtraBold)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("TDEE ${plan.tdeeKcal} kcal", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold)
                        Text("BMR ${plan.bmrKcal} · ${plan.hydrationLiters} L water", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp)),
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Box(modifier = Modifier.weight(plan.proteinPct.toFloat()).height(8.dp).background(FitColors.EmeraldHero))
                    Box(modifier = Modifier.weight(plan.carbsPct.toFloat()).height(8.dp).background(FitColors.BlueOutdoor))
                    Box(modifier = Modifier.weight(plan.fatPct.toFloat()).height(8.dp).background(FitColors.AmberGym))
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Protein (${plan.proteinPct}%)", style = MaterialTheme.typography.labelSmall, color = FitColors.EmeraldHero, fontWeight = FontWeight.Bold)
                        Text("${plan.proteinGrams}g", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Carbs (${plan.carbsPct}%)", style = MaterialTheme.typography.labelSmall, color = FitColors.BlueOutdoor, fontWeight = FontWeight.Bold)
                        Text("${plan.carbsGrams}g", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Fats (${plan.fatPct}%)", style = MaterialTheme.typography.labelSmall, color = FitColors.AmberGym, fontWeight = FontWeight.Bold)
                        Text("${plan.fatGrams}g", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.ExtraBold)
                    }
                }
            }
        }

        item(key = "macro_controls") {
            GlassCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Body & Activity Settings", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    TextButton(
                        onClick = {
                            ageStr = profileAge.toString()
                            sex = profile.sex ?: BiologicalSex.MALE
                            weightStr = "%.1f".format(profile.weightKg)
                            heightStr = "%.1f".format(profile.heightCm)
                            activityLevel = profile.activityLevel
                        },
                        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                    ) {
                        Text("Sync Profile", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.SemiBold)
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = ageStr,
                        onValueChange = { ageStr = it.filter { c -> c.isDigit() } },
                        label = { Text("Age") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = weightStr,
                        onValueChange = { weightStr = it.replace(',', '.') },
                        label = { Text("Weight (kg)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = heightStr,
                        onValueChange = { heightStr = it.replace(',', '.') },
                        label = { Text("Height (cm)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf(BiologicalSex.MALE to "Male", BiologicalSex.FEMALE to "Female").forEach { (s, lbl) ->
                        FilterChip(
                            selected = sex == s,
                            onClick = { sex = s },
                            label = { Text(lbl, maxLines = 1, softWrap = false) },
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Text("Goal Adjustment", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                CalorieGoalMode.entries.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        pair.forEach { gm ->
                            FilterChip(
                                selected = goalMode == gm,
                                onClick = { goalMode = gm },
                                label = { Text(gm.label, maxLines = 1, softWrap = false) },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }

                Text("Activity Baseline", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ActivityLevel.entries.forEach { lvl ->
                        FilterChip(
                            selected = activityLevel == lvl,
                            onClick = { activityLevel = lvl },
                            label = { Text(lvl.name.lowercase().replaceFirstChar { it.uppercase() }, maxLines = 1, softWrap = false) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HeartRateAnd1RmContent(profile: UserProfileEntity) {
    val glass = LocalGlassPalette.current
    val profileAge = remember(profile.dateOfBirth) {
        runCatching {
            ChronoUnit.YEARS.between(LocalDate.parse(profile.dateOfBirth), LocalDate.now()).toInt()
        }.getOrDefault(25).coerceIn(10, 95)
    }

    var ageStr by remember(profile.id) { mutableStateOf(profileAge.toString()) }
    var rhrStr by remember(profile.id) { mutableStateOf((profile.restingHrBpm ?: 62).toString()) }
    var liftKgStr by remember { mutableStateOf("60") }
    var liftRepsStr by remember { mutableStateOf("5") }

    val hrAnalysis = remember(ageStr, rhrStr) {
        FitnessTools.calculateHeartRateZones(
            ageYears = ageStr.toIntOrNull() ?: profileAge,
            restingHrBpm = rhrStr.toIntOrNull() ?: 62
        )
    }
    val strength = remember(liftKgStr, liftRepsStr) {
        FitnessTools.calculateStrength1Rm(
            weightKg = liftKgStr.toDoubleOrNull() ?: 60.0,
            reps = liftRepsStr.toIntOrNull() ?: 5
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "hr_zones_card") {
            GlassCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Heart Rate Training Zones", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("Max ${hrAnalysis.maxHrBpm} bpm", style = MaterialTheme.typography.labelLarge, color = FitColors.RoseTest, fontWeight = FontWeight.Bold)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = ageStr,
                        onValueChange = { ageStr = it.filter { c -> c.isDigit() } },
                        label = { Text("Age (yrs)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = rhrStr,
                        onValueChange = { rhrStr = it.filter { c -> c.isDigit() } },
                        label = { Text("Resting HR (bpm)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                hrAnalysis.zones.forEachIndexed { idx, z ->
                    if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    Row(
                        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Z${z.zone} · ${z.name} (${z.intensityLabel})", style = MaterialTheme.typography.bodyMedium, fontWeight = FontWeight.SemiBold)
                            Text(z.benefit, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        }
                        Text("${z.minBpm}–${z.maxBpm} bpm", style = MaterialTheme.typography.titleSmall, color = glass.accentColor, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item(key = "strength_1rm_card") {
            GlassCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Strength 1RM & Rep Loads", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    Text("1RM: ${"%.1f".format(strength.estimated1RmKg)} kg", style = MaterialTheme.typography.titleSmall, color = FitColors.AmberGym, fontWeight = FontWeight.ExtraBold)
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = liftKgStr,
                        onValueChange = { liftKgStr = it.replace(',', '.') },
                        label = { Text("Lift Weight (kg)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = liftRepsStr,
                        onValueChange = { liftRepsStr = it.filter { c -> c.isDigit() } },
                        label = { Text("Reps (1–20)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                strength.loads.forEachIndexed { idx, row ->
                    if (idx > 0) HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                    Row(modifier = Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("${row.pct}% · ${row.approxReps}", style = MaterialTheme.typography.bodySmall)
                        Text("${"%.1f".format(row.weightKg)} kg", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    }
}
