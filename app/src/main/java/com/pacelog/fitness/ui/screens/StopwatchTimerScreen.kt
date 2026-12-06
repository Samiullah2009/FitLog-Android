package com.pacelog.fitness.ui.screens

import android.media.AudioManager
import android.media.ToneGenerator
import android.os.SystemClock
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.pacelog.fitness.ui.StopwatchLap
import com.pacelog.fitness.ui.StopwatchState
import com.pacelog.fitness.ui.TimerState
import com.pacelog.fitness.ui.theme.FitColors
import com.pacelog.fitness.ui.theme.LocalIsDarkTheme
import kotlinx.coroutines.delay
import java.util.Locale

private fun formatStopwatchMs(ms: Long): String {
    val clamped = ms.coerceAtLeast(0L)
    val totalTenths = clamped / 100L
    val tenths = (totalTenths % 10L).toInt()
    val totalSec = totalTenths / 10L
    val sec = (totalSec % 60L).toInt()
    val min = (totalSec / 60L).toInt()
    return String.format(Locale.US, "%02d:%02d.%d", min, sec, tenths)
}

private fun formatCountdownMs(ms: Long): String {
    val clamped = ((ms + 999L) / 1000L).coerceAtLeast(0L)
    val min = (clamped / 60L).toInt()
    val sec = (clamped % 60L).toInt()
    return String.format(Locale.US, "%02d:%02d", min, sec)
}

private data class TimerPreset(val label: String, val durationMs: Long)

private val WORKOUT_PRESETS = listOf(
    TimerPreset("45s Plank", 45_000L),
    TimerPreset("60s Hang", 60_000L),
    TimerPreset("90s Rest", 90_000L),
    TimerPreset("2m Rest", 120_000L),
    TimerPreset("5m Warm-up", 300_000L),
    TimerPreset("7:59 Test", 479_000L)
)

@Composable
fun StopwatchTimerScreen(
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
    onResetTimer: () -> Unit,
    onBack: () -> Unit
) {
    StopwatchTimerContent(
        embedded = false,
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
        onResetTimer = onResetTimer,
        onBack = onBack
    )
}

@Composable
fun StopwatchTimerContent(
    embedded: Boolean,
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
    onResetTimer: () -> Unit,
    onBack: () -> Unit = {}
) {
    val isDark = LocalIsDarkTheme.current
    val haptics = LocalHapticFeedback.current
    var mode by remember { mutableIntStateOf(if (timer.isRunning && !stopwatch.isRunning) 1 else 0) }
    var nowMs by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }

    // Ultra-lightweight 100ms tick ONLY while this screen is visible AND a clock is actively running
    LaunchedEffect(stopwatch.isRunning, timer.isRunning) {
        while (stopwatch.isRunning || timer.isRunning) {
            nowMs = SystemClock.elapsedRealtime()
            if (timer.isRunning && timer.currentRemainingMs(nowMs) <= 0L) {
                onMarkTimerFinished()
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                runCatching {
                    val tone = ToneGenerator(AudioManager.STREAM_NOTIFICATION, 75)
                    tone.startTone(ToneGenerator.TONE_PROP_BEEP2, 350)
                    delay(380L)
                    tone.release()
                }
            }
            delay(100L)
        }
        nowMs = SystemClock.elapsedRealtime()
    }

    val fastestLapNumber = remember(stopwatch.laps) {
        if (stopwatch.laps.size < 2) null
        else stopwatch.laps.minByOrNull { it.lapDurationMs }?.lapNumber
    }
    val slowestLapNumber = remember(stopwatch.laps) {
        if (stopwatch.laps.size < 2) null
        else stopwatch.laps.maxByOrNull { it.lapDurationMs }?.lapNumber
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        contentPadding = PaddingValues(if (embedded) 0.dp else 16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (!embedded) {
            item(key = "top_bar", contentType = "top_bar") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = onBack,
                        contentPadding = PaddingValues(horizontal = 8.dp, vertical = 6.dp)
                    ) {
                        Text("← Back", maxLines = 1, softWrap = false)
                    }
                    Text(
                        "Stopwatch & Timer",
                        style = MaterialTheme.typography.titleLarge,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        if (stopwatch.isRunning || timer.isRunning) "Running" else "Ready",
                        style = MaterialTheme.typography.labelMedium,
                        color = if (stopwatch.isRunning || timer.isRunning) FitColors.EmeraldHero else MaterialTheme.colorScheme.onSurfaceVariant,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }

        item(key = "mode_switch", contentType = "mode_switch") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                FilterChip(
                    selected = mode == 0,
                    onClick = { mode = 0 },
                    label = { Text("Stopwatch & Laps", maxLines = 1, softWrap = false, fontWeight = FontWeight.SemiBold) },
                    modifier = Modifier.weight(1f)
                )
                FilterChip(
                    selected = mode == 1,
                    onClick = { mode = 1 },
                    label = { Text("Countdown Timer", maxLines = 1, softWrap = false, fontWeight = FontWeight.SemiBold) },
                    modifier = Modifier.weight(1f)
                )
            }
        }

        if (mode == 0) {
            item(key = "stopwatch_face", contentType = "clock_face") {
                val elapsed = stopwatch.currentElapsedMs(nowMs)
                val lastLapTotal = stopwatch.laps.firstOrNull()?.totalElapsedMs ?: 0L
                val currentLapElapsed = (elapsed - lastLapTotal).coerceAtLeast(0L)
                val sweep = ((elapsed % 60_000L) / 60_000f) * 360f
                val trackColor = MaterialTheme.colorScheme.outline

                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    elevation = CardDefaults.cardElevation(0.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        Box(
                            modifier = Modifier.size(216.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawArc(
                                    color = trackColor,
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    style = Stroke(width = 14f, cap = StrokeCap.Round)
                                )
                                drawArc(
                                    color = if (stopwatch.isRunning) FitColors.EmeraldHero else FitColors.BlueOutdoor,
                                    startAngle = -90f,
                                    sweepAngle = sweep,
                                    useCenter = false,
                                    style = Stroke(width = 14f, cap = StrokeCap.Round)
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = formatStopwatchMs(elapsed),
                                    style = MaterialTheme.typography.displayMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "Lap ${stopwatch.laps.size + 1} · ${formatStopwatchMs(currentLapElapsed)}",
                                    style = MaterialTheme.typography.labelLarge,
                                    color = FitColors.BlueOutdoor,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    if (stopwatch.isRunning || elapsed > 0L) {
                                        if (stopwatch.isRunning) onLapStopwatch() else onResetStopwatch()
                                    }
                                },
                                enabled = elapsed > 0L,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 50.dp)
                            ) {
                                Text(
                                    if (stopwatch.isRunning) "Lap" else "Reset",
                                    maxLines = 1,
                                    softWrap = false,
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Button(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleStopwatch()
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (stopwatch.isRunning) FitColors.AmberGym else FitColors.EmeraldHero,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier.weight(1.4f).heightIn(min = 50.dp)
                            ) {
                                Text(
                                    when {
                                        stopwatch.isRunning -> "Pause"
                                        elapsed > 0L -> "Resume"
                                        else -> "Start"
                                    },
                                    maxLines = 1,
                                    softWrap = false,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }

                        if (!stopwatch.isRunning && elapsed > 0L) {
                            TextButton(onClick = onLapStopwatch) {
                                Text("+ Record Current Lap Split", fontWeight = FontWeight.SemiBold)
                            }
                        }
                    }
                }
            }

            if (stopwatch.laps.isNotEmpty()) {
                item(key = "laps_header", contentType = "section_header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            "Laps (${stopwatch.laps.size})",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            "Split  ·  Total",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }

                items(stopwatch.laps, key = { it.lapNumber }, contentType = { "lap_row" }) { lap ->
                    LapRowCard(
                        lap = lap,
                        isFastest = lap.lapNumber == fastestLapNumber,
                        isSlowest = lap.lapNumber == slowestLapNumber,
                        isDark = isDark
                    )
                }
            }
        } else {
            item(key = "timer_face", contentType = "clock_face") {
                val remaining = timer.currentRemainingMs(nowMs)
                val fraction = if (timer.presetDurationMs > 0L) {
                    (remaining.toFloat() / timer.presetDurationMs.toFloat()).coerceIn(0f, 1f)
                } else 0f
                val ringColor = when {
                    timer.finishedAlert -> FitColors.RoseTest
                    remaining <= 10_000L && timer.isRunning -> FitColors.AmberGym
                    else -> FitColors.EmeraldHero
                }
                val trackColor = MaterialTheme.colorScheme.outline

                Card(
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    elevation = CardDefaults.cardElevation(0.dp)
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth().padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(16.dp)
                    ) {
                        if (timer.finishedAlert) {
                            Surface(
                                shape = RoundedCornerShape(12.dp),
                                color = if (isDark) FitColors.RoseSoftDark else FitColors.RoseSoft,
                                border = BorderStroke(1.dp, FitColors.RoseTest),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier.padding(12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text(
                                        "Time's Up!",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = FitColors.RoseTest,
                                        fontWeight = FontWeight.Bold
                                    )
                                    TextButton(onClick = onDismissTimerAlert) {
                                        Text("Reset", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        Box(
                            modifier = Modifier.size(216.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Canvas(modifier = Modifier.fillMaxSize()) {
                                drawArc(
                                    color = trackColor,
                                    startAngle = -90f,
                                    sweepAngle = 360f,
                                    useCenter = false,
                                    style = Stroke(width = 14f, cap = StrokeCap.Round)
                                )
                                drawArc(
                                    color = ringColor,
                                    startAngle = -90f,
                                    sweepAngle = fraction * 360f,
                                    useCenter = false,
                                    style = Stroke(width = 14f, cap = StrokeCap.Round)
                                )
                            }
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = formatCountdownMs(remaining),
                                    style = MaterialTheme.typography.displayMedium,
                                    fontWeight = FontWeight.Bold,
                                    color = if (timer.finishedAlert) FitColors.RoseTest else MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Target: ${formatCountdownMs(timer.presetDurationMs)}",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            listOf(-60 to "-1m", -15 to "-15s", 15 to "+15s", 60 to "+1m").forEach { (sec, label) ->
                                OutlinedButton(
                                    onClick = { onAdjustTimerSeconds(sec) },
                                    enabled = !timer.isRunning,
                                    shape = RoundedCornerShape(10.dp),
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 8.dp),
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text(label, maxLines = 1, softWrap = false, fontWeight = FontWeight.SemiBold)
                                }
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onResetTimer()
                                },
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.weight(1f).heightIn(min = 50.dp)
                            ) {
                                Text("Reset", maxLines = 1, softWrap = false, fontWeight = FontWeight.Bold)
                            }
                            Button(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onToggleTimer()
                                },
                                shape = RoundedCornerShape(14.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (timer.isRunning) FitColors.AmberGym else FitColors.EmeraldHero,
                                    contentColor = Color.White
                                ),
                                modifier = Modifier.weight(1.4f).heightIn(min = 50.dp)
                            ) {
                                Text(
                                    if (timer.isRunning) "Pause" else "Start Timer",
                                    maxLines = 1,
                                    softWrap = false,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                        }
                    }
                }
            }

            item(key = "presets", contentType = "presets") {
                Card(
                    shape = RoundedCornerShape(16.dp),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                    elevation = CardDefaults.cardElevation(0.dp)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text("Workout & Rest Presets", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            WORKOUT_PRESETS.forEach { preset ->
                                FilterChip(
                                    selected = timer.presetDurationMs == preset.durationMs,
                                    onClick = { onSelectTimerPreset(preset.durationMs) },
                                    label = { Text(preset.label, maxLines = 1, softWrap = false) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LapRowCard(
    lap: StopwatchLap,
    isFastest: Boolean,
    isSlowest: Boolean,
    isDark: Boolean
) {
    val badgeBg = when {
        isFastest -> if (isDark) FitColors.EmeraldSoftDark else FitColors.EmeraldSoft
        isSlowest -> if (isDark) FitColors.AmberSoftDark else FitColors.AmberSoft
        else -> MaterialTheme.colorScheme.surface
    }
    val border = when {
        isFastest -> FitColors.EmeraldHero
        isSlowest -> FitColors.AmberGym
        else -> MaterialTheme.colorScheme.outline
    }

    Card(
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = badgeBg),
        border = BorderStroke(1.dp, border),
        elevation = CardDefaults.cardElevation(0.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "Lap ${lap.lapNumber}",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
                if (isFastest) {
                    Text(
                        "· Fastest",
                        style = MaterialTheme.typography.labelSmall,
                        color = FitColors.EmeraldHero,
                        fontWeight = FontWeight.Bold
                    )
                } else if (isSlowest) {
                    Text(
                        "· Slowest",
                        style = MaterialTheme.typography.labelSmall,
                        color = FitColors.AmberGym,
                        fontWeight = FontWeight.Bold
                    )
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(14.dp), verticalAlignment = Alignment.CenterVertically) {
                Text(
                    "+${formatStopwatchMs(lap.lapDurationMs)}",
                    style = MaterialTheme.typography.titleSmall,
                    color = FitColors.BlueOutdoor,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    formatStopwatchMs(lap.totalElapsedMs),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}
