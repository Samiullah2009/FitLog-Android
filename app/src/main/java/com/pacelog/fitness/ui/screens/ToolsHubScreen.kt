package com.pacelog.fitness.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.togetherWith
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.pacelog.fitness.data.ActivityLevel
import com.pacelog.fitness.data.BiologicalSex
import com.pacelog.fitness.data.UserProfileEntity
import com.pacelog.fitness.data.WorkoutEntity
import com.pacelog.fitness.domain.AlarmSoundId
import com.pacelog.fitness.domain.CalorieGoalMode
import com.pacelog.fitness.domain.ClockThemeStyle
import com.pacelog.fitness.domain.FitnessTools
import com.pacelog.fitness.domain.SfxKind
import com.pacelog.fitness.domain.SoundEffectsEngine
import com.pacelog.fitness.domain.TickSoundId
import com.pacelog.fitness.ui.ClockSettingsState
import com.pacelog.fitness.ui.StopwatchState
import com.pacelog.fitness.ui.TimerState
import com.pacelog.fitness.ui.components.FitLogIcons
import com.pacelog.fitness.ui.components.GlassCard
import com.pacelog.fitness.ui.components.SectionHeader
import com.pacelog.fitness.ui.theme.FitColors
import com.pacelog.fitness.ui.theme.LocalGlassPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import kotlin.math.abs
import kotlin.math.roundToInt

enum class FitnessToolTab(val label: String, val tagline: String) {
    PACE("Pace & Splits", "400m & 1.6km"),
    TIMER("Stopwatch", "3 dials · 8 alarms"),
    CADENCE("Cadence Pacer", "SPM + 3:2 breath"),
    READINESS("Readiness ACWR", "7d vs 28d load"),
    HIIT("HIIT Builder", "Rounds & burn"),
    BMI("BMI Calc", "WHO & Asian"),
    MACROS("Macros & TDEE", "Daily nutrition"),
    ZONES("HR & 1RM", "Zones & loads"),
    VO2("VO2 Max", "Fitness age"),
    HYDRATION("Body & Sweat", "Navy BF% & Na+")
}

private fun toolIcon(tab: FitnessToolTab): ImageVector = when (tab) {
    FitnessToolTab.PACE -> FitLogIcons.Gauge
    FitnessToolTab.TIMER -> FitLogIcons.Timer
    FitnessToolTab.CADENCE -> FitLogIcons.Wind
    FitnessToolTab.READINESS -> FitLogIcons.ActivityPulse
    FitnessToolTab.HIIT -> FitLogIcons.Bolt
    FitnessToolTab.BMI -> FitLogIcons.Calculator
    FitnessToolTab.MACROS -> FitLogIcons.Flame
    FitnessToolTab.ZONES -> FitLogIcons.HeartPulse
    FitnessToolTab.VO2 -> FitLogIcons.Wind
    FitnessToolTab.HYDRATION -> FitLogIcons.WaterDrop
}

private fun toolAccent(tab: FitnessToolTab): Color = when (tab) {
    FitnessToolTab.PACE -> FitColors.EmeraldHero
    FitnessToolTab.TIMER -> FitColors.CyanAccent
    FitnessToolTab.CADENCE -> FitColors.BlueOutdoor
    FitnessToolTab.READINESS -> FitColors.VioletAccent
    FitnessToolTab.HIIT -> FitColors.AmberGym
    FitnessToolTab.BMI -> FitColors.EmeraldHero
    FitnessToolTab.MACROS -> FitColors.AmberGym
    FitnessToolTab.ZONES -> FitColors.RoseTest
    FitnessToolTab.VO2 -> FitColors.VioletAccent
    FitnessToolTab.HYDRATION -> FitColors.BlueOutdoor
}

@Composable
fun ToolsHubScreen(
    profile: UserProfileEntity,
    workouts: List<WorkoutEntity>,
    initialTool: FitnessToolTab? = null,
    deckResetKey: Int = 0,
    stopwatch: StopwatchState,
    timer: TimerState,
    clockSettings: ClockSettingsState,
    onToggleStopwatch: () -> Unit,
    onLapStopwatch: () -> Unit,
    onResetStopwatch: () -> Unit,
    onSelectTimerPreset: (Long) -> Unit,
    onAdjustTimerSeconds: (Int) -> Unit,
    onToggleTimer: () -> Unit,
    onMarkTimerFinished: () -> Unit,
    onDismissTimerAlert: () -> Unit,
    onResetTimer: () -> Unit,
    onSetClockTheme: (ClockThemeStyle) -> Unit,
    onSetSfxEnabled: (Boolean) -> Unit,
    onSetCountdownBeep: (Boolean) -> Unit,
    onSetAlarmSound: (AlarmSoundId, Boolean) -> Unit,
    onSetTickSound: (TickSoundId, Boolean) -> Unit,
    onStopAlarmAudio: () -> Unit
) {
    val glass = LocalGlassPalette.current
    var activeTool by remember(initialTool, deckResetKey) { mutableStateOf(initialTool) }
    val isClockActive = stopwatch.isRunning || timer.isRunning

    BackHandler(enabled = activeTool != null) {
        activeTool = null
    }

    AnimatedContent(
        targetState = activeTool,
        transitionSpec = {
            (fadeIn(animationSpec = tween(180)) +
                slideInVertically(animationSpec = tween(180)) { it / 28 }) togetherWith
                fadeOut(animationSpec = tween(110))
        },
        label = "tools_exclusive_switcher",
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) { tab ->
        if (tab == null) {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item(key = "section_tools_01") {
                    SectionHeader("01 · Athlete Toolkit", trailing = "10 offline tools")
                }
                item(key = "deck_header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                "Athlete Tools Deck",
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                "Tap any card to open that tool in full focus · 100% offline",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        if (isClockActive) {
                            Surface(
                                shape = RoundedCornerShape(10.dp),
                                color = glass.accentSoftBg,
                                border = BorderStroke(1.dp, glass.accentColor),
                                modifier = Modifier.clickable { activeTool = FitnessToolTab.TIMER }
                            ) {
                                Text(
                                    "Clock Active",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = glass.accentColor,
                                    fontWeight = FontWeight.Bold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp)
                                )
                            }
                        }
                    }
                }

                FitnessToolTab.entries.chunked(2).forEachIndexed { rowIdx, pair ->
                    item(key = "tool_deck_row_$rowIdx") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            pair.forEach { entry ->
                                val accent = toolAccent(entry)
                                val taglineText = if (entry == FitnessToolTab.TIMER && isClockActive) "Running now" else entry.tagline
                                GlassCard(
                                    accentBorder = if (entry == FitnessToolTab.TIMER && isClockActive) accent else null,
                                    onClick = { activeTool = entry },
                                    contentPadding = 14.dp,
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(34.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(glass.innerWellBg),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = toolIcon(entry),
                                                contentDescription = entry.label,
                                                tint = accent,
                                                modifier = Modifier.size(18.dp)
                                            )
                                        }
                                        Text(
                                            "Open →",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = accent,
                                            fontWeight = FontWeight.Bold
                                        )
                                    }
                                    Text(
                                        entry.label,
                                        style = MaterialTheme.typography.titleSmall,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        taglineText,
                                        style = MaterialTheme.typography.labelSmall,
                                        color = if (entry == FitnessToolTab.TIMER && isClockActive) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                            if (pair.size == 1) {
                                Box(modifier = Modifier.weight(1f))
                            }
                        }
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Exclusive Focused Single-Tool Header (Zero sibling cards above/below)
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = glass.innerWellBg,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.clickable { activeTool = null }
                    ) {
                        Text(
                            "← All Tools",
                            style = MaterialTheme.typography.labelMedium,
                            color = glass.accentColor,
                            fontWeight = FontWeight.Bold,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                            maxLines = 1,
                            softWrap = false
                        )
                    }

                    Column(
                        modifier = Modifier.weight(1f).padding(horizontal = 8.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            tab.label,
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            tab.tagline,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }

                    if (isClockActive && tab != FitnessToolTab.TIMER) {
                        Surface(
                            shape = RoundedCornerShape(10.dp),
                            color = glass.accentSoftBg,
                            border = BorderStroke(1.dp, glass.accentColor),
                            modifier = Modifier.clickable { activeTool = FitnessToolTab.TIMER }
                        ) {
                            Text(
                                "Timer",
                                style = MaterialTheme.typography.labelSmall,
                                color = glass.accentColor,
                                fontWeight = FontWeight.Bold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    } else {
                        Box(modifier = Modifier.width(64.dp))
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    when (tab) {
                        FitnessToolTab.PACE -> PaceCalculatorContent()
                        FitnessToolTab.TIMER -> StopwatchTimerContent(
                            embedded = true,
                            stopwatch = stopwatch,
                            timer = timer,
                            clockSettings = clockSettings,
                            onToggleStopwatch = onToggleStopwatch,
                            onLapStopwatch = onLapStopwatch,
                            onResetStopwatch = onResetStopwatch,
                            onSelectTimerPreset = onSelectTimerPreset,
                            onAdjustTimerSeconds = onAdjustTimerSeconds,
                            onToggleTimer = onToggleTimer,
                            onMarkTimerFinished = onMarkTimerFinished,
                            onDismissTimerAlert = onDismissTimerAlert,
                            onResetTimer = onResetTimer,
                            onSetClockTheme = onSetClockTheme,
                            onSetSfxEnabled = onSetSfxEnabled,
                            onSetCountdownBeep = onSetCountdownBeep,
                            onSetAlarmSound = onSetAlarmSound,
                            onSetTickSound = onSetTickSound,
                            onStopAlarmAudio = onStopAlarmAudio,
                            onBack = { activeTool = null }
                        )
                        FitnessToolTab.CADENCE -> CadencePacerContent()
                        FitnessToolTab.READINESS -> ReadinessAcwrContent(profile = profile, workouts = workouts)
                        FitnessToolTab.HIIT -> HiitBuilderContent(
                            profile = profile,
                            onLoadToTimer = { durationMs ->
                                onSelectTimerPreset(durationMs)
                                activeTool = FitnessToolTab.TIMER
                            }
                        )
                        FitnessToolTab.BMI -> BmiCalculatorContent(
                            embedded = true,
                            activeProfile = profile
                        )
                        FitnessToolTab.MACROS -> MacroPlannerContent(profile = profile)
                        FitnessToolTab.ZONES -> HeartRateAnd1RmContent(profile = profile)
                        FitnessToolTab.VO2 -> Vo2MaxContent(profile = profile)
                        FitnessToolTab.HYDRATION -> BodyHydrationContent(profile = profile)
                    }
                }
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
                val presets = listOf(
                    Triple("1.6km · 7:59", "1600", "7" to "59"),
                    Triple("1.6km · 7:40", "1600", "7" to "40"),
                    Triple("5.0km · 25:00", "5000", "25" to "00"),
                    Triple("800m · 3:55", "800", "3" to "55")
                )
                presets.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        pair.forEach { (lbl, d, ms) ->
                            val isSel = distStr == d && minsStr == ms.first && secsStr == ms.second
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isSel) glass.accentSoftBg else glass.innerWellBg,
                                border = BorderStroke(1.dp, if (isSel) glass.accentColor else MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        distStr = d
                                        minsStr = ms.first
                                        secsStr = ms.second
                                    }
                            ) {
                                Text(
                                    lbl,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (isSel) FontWeight.Bold else FontWeight.SemiBold,
                                    color = if (isSel) glass.accentColor else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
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
private fun CadencePacerContent() {
    val glass = LocalGlassPalette.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var spm by remember { mutableIntStateOf(178) }
    var strideCm by remember { mutableIntStateOf(118) }
    var breathMode by remember { mutableStateOf("3:2") }
    var isRunning by remember { mutableStateOf(false) }
    var soundEnabled by remember { mutableStateOf(true) }
    var stepCount by remember { mutableIntStateOf(0) }

    val analysis = remember(spm, strideCm) { FitnessTools.computeCadenceAnalysis(spm, strideCm) }
    val cycleLen = if (breathMode == "3:2") 5 else 3
    val inhaleSteps = if (breathMode == "3:2") 3 else 2

    LaunchedEffect(lifecycleOwner, isRunning, analysis.stepIntervalMs, breathMode, soundEnabled) {
        if (!isRunning) return@LaunchedEffect
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            while (isActive && isRunning) {
                stepCount += 1
                val posInCycle = ((stepCount - 1) % cycleLen)
                val isAccent = posInCycle == 0 || posInCycle == inhaleSteps
                if (soundEnabled) {
                    SoundEffectsEngine.playSfx(
                        if (isAccent) SfxKind.CADENCE_ACCENT else SfxKind.CADENCE_BEAT,
                        enabled = true
                    )
                }
                delay(analysis.stepIntervalMs)
            }
        }
    }

    DisposableEffect(Unit) {
        onDispose { isRunning = false }
    }

    val activeStep = if (stepCount == 0) 0 else ((stepCount - 1) % cycleLen) + 1
    val isInhale = activeStep == 0 || activeStep <= inhaleSteps

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "cadence_controls") {
            GlassCard(accentBorder = if (isRunning) FitColors.CyanAccent else null) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Cadence Metronome & Breath Pacer", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                        Text(
                            "Lock SPM cadence & 3:2/2:1 belly breathing to prevent 400m breathlessness",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(10.dp),
                        color = glass.innerWellBg,
                        modifier = Modifier.clickable { soundEnabled = !soundEnabled }
                    ) {
                        Icon(
                            imageVector = if (soundEnabled) FitLogIcons.VolumeUp else FitLogIcons.VolumeOff,
                            contentDescription = "Toggle audio beat",
                            tint = if (soundEnabled) glass.accentColor else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(8.dp).size(18.dp)
                        )
                    }
                }

                // Preset Selectable Cards
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf(
                        Triple("172 SPM", "Easy Base", 172 to 108),
                        Triple("180 SPM", "1.6km Test", 180 to 118),
                        Triple("188 SPM", "Fast Kick", 188 to 124)
                    ).forEach { (title, sub, vals) ->
                        val sel = spm == vals.first && strideCm == vals.second
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (sel) glass.accentSoftBg else glass.innerWellBg,
                            border = BorderStroke(1.dp, if (sel) FitColors.CyanAccent else MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .weight(1f)
                                .clickable {
                                    spm = vals.first
                                    strideCm = vals.second
                                }
                        ) {
                            Column(
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(title, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold, maxLines = 1, softWrap = false)
                                Text(sub, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant, maxLines = 1, softWrap = false)
                            }
                        }
                    }
                }

                Column {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Step Cadence", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${analysis.spm} SPM (${analysis.stepIntervalMs} ms)", style = MaterialTheme.typography.labelLarge, color = FitColors.CyanAccent, fontWeight = FontWeight.ExtraBold)
                    }
                    Slider(
                        value = spm.toFloat(),
                        onValueChange = { spm = it.roundToInt() },
                        valueRange = 140f..210f
                    )
                }

                Column {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text("Stride Length", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${analysis.strideLengthCm} cm", style = MaterialTheme.typography.labelLarge, color = glass.accentColor, fontWeight = FontWeight.ExtraBold)
                    }
                    Slider(
                        value = strideCm.toFloat(),
                        onValueChange = { strideCm = it.roundToInt() },
                        valueRange = 75f..160f
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf(
                        "3:2" to "3:2 Rhythm (Laps 1–3)",
                        "2:1" to "2:1 Kick (Final 400m)"
                    ).forEach { (mode, label) ->
                        val sel = breathMode == mode
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (sel) glass.accentSoftBg else glass.innerWellBg,
                            border = BorderStroke(1.dp, if (sel) glass.accentColor else MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { breathMode = mode }
                        ) {
                            Text(
                                label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (sel) FontWeight.Bold else FontWeight.SemiBold,
                                color = if (sel) glass.accentColor else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 10.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                Button(
                    onClick = {
                        if (isRunning) {
                            isRunning = false
                        } else {
                            stepCount = 0
                            isRunning = true
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = if (isRunning) FitColors.AmberGym else FitColors.EmeraldHero,
                        contentColor = Color.White
                    ),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        if (isRunning) "Pause Cadence Metronome" else "Start ${analysis.spm} SPM ($breathMode Breath)",
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        item(key = "cadence_visual") {
            GlassCard {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text("Live Footstrike & Breath Cue", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                    Text(
                        when {
                            !isRunning -> "Paused"
                            isInhale -> "INHALE ($activeStep/$inhaleSteps)"
                            else -> "EXHALE (${activeStep - inhaleSteps}/${cycleLen - inhaleSteps})"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        color = if (!isRunning) MaterialTheme.colorScheme.onSurfaceVariant else if (isInhale) FitColors.CyanAccent else FitColors.EmeraldHero,
                        fontWeight = FontWeight.ExtraBold
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    for (stepNum in 1..cycleLen) {
                        val isIn = stepNum <= inhaleSteps
                        val isActiveStep = isRunning && activeStep == stepNum
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = when {
                                isActiveStep && isIn -> FitColors.CyanAccent
                                isActiveStep && !isIn -> FitColors.EmeraldHero
                                else -> glass.innerWellBg
                            },
                            border = BorderStroke(
                                1.dp,
                                if (isActiveStep) Color.White else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier.weight(1f)
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 10.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(
                                    if (isIn) "IN" else "OUT",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = if (isActiveStep) Color.White else MaterialTheme.colorScheme.onSurfaceVariant,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    stepNum.toString(),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = if (isActiveStep) Color.White else MaterialTheme.colorScheme.onSurface,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            }
                        }
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline)

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Speed", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${"%.2f".format(analysis.speedKmh)} km/h", style = MaterialTheme.typography.titleMedium, color = FitColors.CyanAccent, fontWeight = FontWeight.ExtraBold)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Pace / km", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(FitnessTools.formatMmSs(analysis.paceSecPerKm), style = MaterialTheme.typography.titleMedium, color = glass.accentColor, fontWeight = FontWeight.ExtraBold)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("400m Lap", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(FitnessTools.formatMmSs(analysis.lap400mSec, true), style = MaterialTheme.typography.titleMedium, color = FitColors.BlueOutdoor, fontWeight = FontWeight.Bold)
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        "1.6 km Finish Projection",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Text(
                        "${FitnessTools.formatMmSs(analysis.time1600mSec)} (${if (analysis.passes1600mCutoff) "Passes 7:59" else "Below 7:59"})",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (analysis.passes1600mCutoff) FitColors.EmeraldHero else FitColors.AmberGym,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
private fun ReadinessAcwrContent(
    profile: UserProfileEntity,
    workouts: List<WorkoutEntity>
) {
    val glass = LocalGlassPalette.current
    var hrTodayStr by remember(profile.id) { mutableStateOf((profile.restingHrBpm ?: 62).toString()) }
    var sleepStr by remember { mutableStateOf("7.5") }
    var soreness by remember { mutableIntStateOf(2) }

    val res = remember(workouts, profile.weightKg, profile.restingHrBpm, hrTodayStr, sleepStr, soreness) {
        FitnessTools.computeTrainingReadiness(
            workouts = workouts,
            weightKg = profile.weightKg,
            restingHrBpm = hrTodayStr.toIntOrNull() ?: profile.restingHrBpm ?: 62,
            baselineHrBpm = profile.restingHrBpm ?: 60,
            sleepHours = sleepStr.toDoubleOrNull() ?: 7.5,
            sorenessLevel = soreness
        )
    }

    val scoreColor = when {
        res.readinessScore >= 80 -> FitColors.EmeraldHero
        res.readinessScore >= 60 -> FitColors.BlueOutdoor
        else -> FitColors.AmberGym
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "readiness_inputs") {
            GlassCard {
                Text("Run Readiness & ACWR Recovery Engine", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Text(
                    "Combines your logged 7-day vs 28-day workout load with today's sleep, resting HR, and soreness.",
                    style = MaterialTheme.typography.labelSmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = hrTodayStr,
                        onValueChange = { hrTodayStr = it.filter { c -> c.isDigit() } },
                        label = { Text("Today Resting HR") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = sleepStr,
                        onValueChange = { sleepStr = it.replace(',', '.') },
                        label = { Text("Sleep (hrs)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }

                Text("Muscle Soreness (1 Fresh – 5 Heavy)", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf(
                        1 to "Fresh",
                        2 to "Light",
                        3 to "Mod",
                        4 to "Sore",
                        5 to "Heavy"
                    ).forEach { (lvl, tag) ->
                        val sel = soreness == lvl
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (sel) glass.accentSoftBg else glass.innerWellBg,
                            border = BorderStroke(1.dp, if (sel) glass.accentColor else MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { soreness = lvl }
                        ) {
                            Column(
                                modifier = Modifier.padding(vertical = 8.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Text(lvl.toString(), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.ExtraBold, color = if (sel) glass.accentColor else MaterialTheme.colorScheme.onSurface)
                                Text(tag, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                            }
                        }
                    }
                }
            }
        }

        item(key = "readiness_score") {
            GlassCard(accentBorder = scoreColor) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("Daily Readiness Score", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${res.readinessScore} / 100", style = MaterialTheme.typography.headlineMedium, color = scoreColor, fontWeight = FontWeight.ExtraBold)
                        Text(res.recoveryLabel, style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text("ACWR Ratio", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${"%.2f".format(res.acwrRatio)}×", style = MaterialTheme.typography.titleLarge, color = FitColors.VioletAccent, fontWeight = FontWeight.ExtraBold)
                        Text(res.acwrZone, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }

                LinearProgressIndicator(
                    progress = { res.readinessScore / 100f },
                    color = scoreColor,
                    trackColor = glass.innerWellBg,
                    modifier = Modifier.fillMaxWidth().height(8.dp).clip(RoundedCornerShape(4.dp))
                )

                Row(horizontalArrangement = Arrangement.spacedBy(12.dp), modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("7-Day Acute Load", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${res.acuteLoad7d} pts", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("28-Day Chronic Avg/Wk", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${res.chronicWeeklyLoad28d} pts", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                }

                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                Text(
                    "Coach Guidance: ${res.recommendation}",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
            }
        }
    }
}

@Composable
private fun HiitBuilderContent(
    profile: UserProfileEntity,
    onLoadToTimer: (Long) -> Unit
) {
    val glass = LocalGlassPalette.current
    var warmupStr by remember { mutableStateOf("180") }
    var workStr by remember { mutableStateOf("40") }
    var restStr by remember { mutableStateOf("20") }
    var roundsStr by remember { mutableStateOf("8") }
    var cooldownStr by remember { mutableStateOf("120") }

    val plan = remember(warmupStr, workStr, restStr, roundsStr, cooldownStr, profile.weightKg) {
        FitnessTools.computeHiitPlan(
            warmupSec = warmupStr.toIntOrNull() ?: 180,
            workSec = workStr.toIntOrNull() ?: 40,
            restSec = restStr.toIntOrNull() ?: 20,
            rounds = roundsStr.toIntOrNull() ?: 8,
            cooldownSec = cooldownStr.toIntOrNull() ?: 120,
            weightKg = profile.weightKg
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "hiit_summary") {
            GlassCard(accentBorder = glass.accentColor) {
                Text("HIIT & Track Interval Builder", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                val templates = listOf(
                    "Tabata 20/10 × 8" to listOf("120", "20", "10", "8", "120"),
                    "400m Repeats × 6" to listOf("300", "115", "90", "6", "180"),
                    "EMOM Core × 10" to listOf("120", "45", "15", "10", "120"),
                    "Plank Ladder × 4" to listOf("60", "60", "30", "4", "60")
                )
                templates.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        pair.forEach { (lbl, vals) ->
                            val sel = workStr == vals[1] && restStr == vals[2] && roundsStr == vals[3]
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (sel) glass.accentSoftBg else glass.innerWellBg,
                                border = BorderStroke(1.dp, if (sel) FitColors.AmberGym else MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable {
                                        warmupStr = vals[0]
                                        workStr = vals[1]
                                        restStr = vals[2]
                                        roundsStr = vals[3]
                                        cooldownStr = vals[4]
                                    }
                            ) {
                                Text(
                                    lbl,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (sel) FontWeight.Bold else FontWeight.SemiBold,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Total Session", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(FitnessTools.formatMmSs(plan.totalSeconds.toDouble()), style = MaterialTheme.typography.headlineSmall, color = glass.accentColor, fontWeight = FontWeight.ExtraBold)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Work / Rest", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${FitnessTools.formatMmSs(plan.workSecondsTotal.toDouble())} / ${FitnessTools.formatMmSs(plan.restSecondsTotal.toDouble())}", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                    }
                }

                Text(
                    "Est. Burn Range (${profile.weightKg.toInt()} kg): ${plan.estimatedKcalMin}–${plan.estimatedKcalMax} kcal",
                    style = MaterialTheme.typography.bodySmall,
                    color = FitColors.AmberGym,
                    fontWeight = FontWeight.SemiBold
                )

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    OutlinedButton(
                        onClick = { onLoadToTimer((workStr.toLongOrNull() ?: 40L) * 1000L) },
                        shape = RoundedCornerShape(12.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Load 1 Work Set", maxLines = 1, softWrap = false)
                    }
                    Button(
                        onClick = { onLoadToTimer(plan.totalSeconds * 1000L) },
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = FitColors.EmeraldHero, contentColor = Color.White),
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Load Total Timer", maxLines = 1, softWrap = false, fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item(key = "hiit_fields") {
            GlassCard {
                Text("Custom Interval Parameters", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = warmupStr,
                        onValueChange = { warmupStr = it.filter { c -> c.isDigit() } },
                        label = { Text("Warm-up (s)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = cooldownStr,
                        onValueChange = { cooldownStr = it.filter { c -> c.isDigit() } },
                        label = { Text("Cooldown (s)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = workStr,
                        onValueChange = { workStr = it.filter { c -> c.isDigit() } },
                        label = { Text("Work (s)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = restStr,
                        onValueChange = { restStr = it.filter { c -> c.isDigit() } },
                        label = { Text("Rest (s)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = roundsStr,
                        onValueChange = { roundsStr = it.filter { c -> c.isDigit() } },
                        label = { Text("Rounds") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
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
                        val sel = sex == s
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (sel) glass.accentSoftBg else glass.innerWellBg,
                            border = BorderStroke(1.dp, if (sel) glass.accentColor else MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { sex = s }
                        ) {
                            Text(
                                lbl,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (sel) FontWeight.Bold else FontWeight.SemiBold,
                                color = if (sel) glass.accentColor else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(vertical = 10.dp, horizontal = 12.dp),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }

                Text("Goal Adjustment", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                CalorieGoalMode.entries.chunked(2).forEach { pair ->
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                        pair.forEach { gm ->
                            val sel = goalMode == gm
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (sel) glass.accentSoftBg else glass.innerWellBg,
                                border = BorderStroke(1.dp, if (sel) glass.accentColor else MaterialTheme.colorScheme.outline),
                                modifier = Modifier
                                    .weight(1f)
                                    .clickable { goalMode = gm }
                            ) {
                                Text(
                                    gm.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (sel) FontWeight.Bold else FontWeight.SemiBold,
                                    color = if (sel) glass.accentColor else MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 9.dp),
                                    maxLines = 1,
                                    softWrap = false
                                )
                            }
                        }
                    }
                }

                Text("Activity Baseline", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    ActivityLevel.entries.forEach { lvl ->
                        val sel = activityLevel == lvl
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (sel) glass.accentSoftBg else glass.innerWellBg,
                            border = BorderStroke(1.dp, if (sel) glass.accentColor else MaterialTheme.colorScheme.outline),
                            modifier = Modifier.clickable { activityLevel = lvl }
                        ) {
                            Text(
                                lvl.name.lowercase().replaceFirstChar { it.uppercase() },
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (sel) FontWeight.Bold else FontWeight.SemiBold,
                                color = if (sel) glass.accentColor else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                maxLines = 1,
                                softWrap = false
                            )
                        }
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

@Composable
private fun Vo2MaxContent(profile: UserProfileEntity) {
    val glass = LocalGlassPalette.current
    val profileAge = remember(profile.dateOfBirth) {
        runCatching {
            ChronoUnit.YEARS.between(LocalDate.parse(profile.dateOfBirth), LocalDate.now()).toInt()
        }.getOrDefault(24).coerceIn(12, 90)
    }
    var distStr by remember { mutableStateOf("1600") }
    var minsStr by remember { mutableStateOf("7") }
    var secsStr by remember { mutableStateOf("45") }

    val result = remember(distStr, minsStr, secsStr, profileAge, profile.sex) {
        val d = distStr.toDoubleOrNull() ?: 1600.0
        val totalSec = ((minsStr.toDoubleOrNull() ?: 7.0) * 60.0 + (secsStr.toDoubleOrNull() ?: 45.0)).coerceAtLeast(90.0)
        FitnessTools.estimateVo2Max(d, totalSec, profileAge, profile.sex ?: BiologicalSex.MALE)
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "vo2_inputs") {
            GlassCard {
                Text("VO2 Max & Aerobic Readiness", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    listOf(
                        "1.6km · 7:45" to Triple("1600", "7", "45"),
                        "1.6km · 6:50" to Triple("1600", "6", "50"),
                        "5km · 24:00" to Triple("5000", "24", "00")
                    ).forEach { (lbl, t) ->
                        val sel = distStr == t.first && minsStr == t.second && secsStr == t.third
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (sel) glass.accentSoftBg else glass.innerWellBg,
                            border = BorderStroke(1.dp, if (sel) glass.accentColor else MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { distStr = t.first; minsStr = t.second; secsStr = t.third }
                        ) {
                            Text(
                                lbl,
                                style = MaterialTheme.typography.labelSmall,
                                fontWeight = if (sel) FontWeight.Bold else FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
                OutlinedTextField(
                    value = distStr,
                    onValueChange = { distStr = it.replace(',', '.') },
                    label = { Text("Run Distance (meters)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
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
            }
        }

        item(key = "vo2_results") {
            GlassCard(accentBorder = glass.accentColor) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                    Column {
                        Text("Estimated VO2 Max", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${"%.1f".format(result.vo2Max)} mL/kg/min", style = MaterialTheme.typography.headlineSmall, color = glass.accentColor, fontWeight = FontWeight.ExtraBold)
                    }
                    Column(horizontalAlignment = Alignment.End) {
                        Text(result.category, style = MaterialTheme.typography.titleMedium, color = FitColors.EmeraldHero, fontWeight = FontWeight.Bold)
                        Text("Fitness Age: ${result.fitnessAgeYears} yrs", style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                Text("Prescribed Training Paces", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Easy Aerobic Pace", style = MaterialTheme.typography.bodySmall)
                    Text("${FitnessTools.formatMmSs(result.easyPaceSecKm.toDouble())} /km", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Lactate Tempo Pace", style = MaterialTheme.typography.bodySmall)
                    Text("${FitnessTools.formatMmSs(result.tempoPaceSecKm.toDouble())} /km", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("VO2 Interval Pace", style = MaterialTheme.typography.bodySmall)
                    Text("${FitnessTools.formatMmSs(result.intervalPaceSecKm.toDouble())} /km", style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.Bold)
                }
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("Projected 1.6 km Time", style = MaterialTheme.typography.bodySmall)
                    Text(FitnessTools.formatMmSs(result.predicted1600mSec.toDouble()), style = MaterialTheme.typography.bodySmall, color = FitColors.BlueOutdoor, fontWeight = FontWeight.ExtraBold)
                }
            }
        }
    }
}

@Composable
private fun BodyHydrationContent(profile: UserProfileEntity) {
    val glass = LocalGlassPalette.current
    var waistStr by remember(profile.id) { mutableStateOf((profile.waistCm ?: 80.0).toString()) }
    var neckStr by remember(profile.id) { mutableStateOf((profile.neckCm ?: 37.0).toString()) }
    var hipStr by remember(profile.id) { mutableStateOf((profile.hipCm ?: 92.0).toString()) }
    var minsStr by remember { mutableStateOf("45") }
    var climate by remember { mutableStateOf(FitnessTools.ClimateMode.MODERATE) }

    val result = remember(profile, waistStr, neckStr, hipStr, minsStr, climate) {
        FitnessTools.computeBodyAndHydration(
            weightKg = profile.weightKg,
            heightCm = profile.heightCm,
            sex = profile.sex ?: BiologicalSex.MALE,
            waistCm = waistStr.toDoubleOrNull() ?: 80.0,
            neckCm = neckStr.toDoubleOrNull() ?: 37.0,
            hipCm = hipStr.toDoubleOrNull() ?: 92.0,
            sessionMinutes = minsStr.toIntOrNull() ?: 45,
            climate = climate
        )
    }

    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        contentPadding = PaddingValues(bottom = 16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item(key = "hydration_inputs") {
            GlassCard {
                Text("Body Fat % & Sweat Hydration", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = waistStr,
                        onValueChange = { waistStr = it.replace(',', '.') },
                        label = { Text("Waist (cm)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = neckStr,
                        onValueChange = { neckStr = it.replace(',', '.') },
                        label = { Text("Neck (cm)") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    if (profile.sex == BiologicalSex.FEMALE) {
                        OutlinedTextField(
                            value = hipStr,
                            onValueChange = { hipStr = it.replace(',', '.') },
                            label = { Text("Hip (cm)") },
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                            singleLine = true,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
                OutlinedTextField(
                    value = minsStr,
                    onValueChange = { minsStr = it.filter { c -> c.isDigit() } },
                    label = { Text("Session Duration (minutes)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                    FitnessTools.ClimateMode.entries.forEach { mode ->
                        val sel = climate == mode
                        Surface(
                            shape = RoundedCornerShape(12.dp),
                            color = if (sel) glass.accentSoftBg else glass.innerWellBg,
                            border = BorderStroke(1.dp, if (sel) glass.accentColor else MaterialTheme.colorScheme.outline),
                            modifier = Modifier
                                .weight(1f)
                                .clickable { climate = mode }
                        ) {
                            Text(
                                mode.label,
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = if (sel) FontWeight.Bold else FontWeight.SemiBold,
                                color = if (sel) glass.accentColor else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 9.dp),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        item(key = "hydration_results") {
            GlassCard(accentBorder = glass.accentColor) {
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("US Navy Body Fat", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            result.navyBodyFatPct?.let { "${"%.1f".format(it)}%" } ?: "Check tape",
                            style = MaterialTheme.typography.headlineSmall,
                            color = glass.accentColor,
                            fontWeight = FontWeight.ExtraBold
                        )
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Lean / Fat Mass", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text(
                            if (result.leanMassKg != null && result.fatMassKg != null) "${"%.1f".format(result.leanMassKg)} / ${"%.1f".format(result.fatMassKg)} kg" else "—",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
                HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Sweat Loss", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${"%.2f".format(result.sweatLossLiters)} L", style = MaterialTheme.typography.titleLarge, color = FitColors.BlueOutdoor, fontWeight = FontWeight.ExtraBold)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Replenish Target", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${"%.2f".format(result.recommendedIntakeLiters)} L", style = MaterialTheme.typography.titleLarge, color = FitColors.EmeraldHero, fontWeight = FontWeight.ExtraBold)
                    }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Sodium", style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Text("${result.sodiumMg} mg", style = MaterialTheme.typography.titleLarge, color = FitColors.AmberGym, fontWeight = FontWeight.ExtraBold)
                    }
                }
                Text(
                    "WHO Healthy Weight Band (${profile.heightCm.toInt()} cm): ${"%.1f".format(result.idealWeightMinKg)} – ${"%.1f".format(result.idealWeightMaxKg)} kg",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
