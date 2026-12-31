package com.pacelog.fitness.ui.screens

import android.os.SystemClock
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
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
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.pacelog.fitness.domain.AlarmSoundId
import com.pacelog.fitness.domain.ClockThemeStyle
import com.pacelog.fitness.domain.SfxKind
import com.pacelog.fitness.domain.SoundEffectsEngine
import com.pacelog.fitness.domain.TickSoundId
import com.pacelog.fitness.ui.theme.MonoFontFamily
import com.pacelog.fitness.ui.ClockSettingsState
import com.pacelog.fitness.ui.StopwatchLap
import com.pacelog.fitness.ui.StopwatchState
import com.pacelog.fitness.ui.TimerState
import com.pacelog.fitness.ui.components.FitLogIcons
import com.pacelog.fitness.ui.components.GlassCard
import com.pacelog.fitness.ui.theme.FitColors
import com.pacelog.fitness.ui.theme.LocalGlassPalette
import com.pacelog.fitness.ui.theme.LocalIsDarkTheme
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import java.util.Locale
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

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
    onStopAlarmAudio: () -> Unit,
    onBack: () -> Unit
) {
    StopwatchTimerContent(
        embedded = false,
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
        onBack = onBack
    )
}

@Composable
fun StopwatchTimerContent(
    embedded: Boolean,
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
    onStopAlarmAudio: () -> Unit,
    onBack: () -> Unit = {}
) {
    val isDark = LocalIsDarkTheme.current
    val glass = LocalGlassPalette.current
    val haptics = LocalHapticFeedback.current
    val lifecycleOwner = LocalLifecycleOwner.current
    var mode by remember { mutableIntStateOf(if (timer.isRunning && !stopwatch.isRunning) 1 else 0) }
    var nowMs by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    var lastCueSecond by remember { mutableIntStateOf(-1) }
    var lastStopwatchTickSec by remember { mutableIntStateOf(-1) }
    var lastTimerTickSec by remember { mutableIntStateOf(-1) }
    var showAlarmPicker by remember { mutableStateOf(false) }
    var showTickPicker by remember { mutableStateOf(false) }
    var showSecondsView by remember { mutableStateOf(false) }

    // Ultra-low-battery cadence: pauses completely on ON_STOP/screen-off; 100ms for tenths stopwatch, 250-500ms for timer
    val tickMs = when {
        stopwatch.isRunning -> 100L
        clockSettings.clockTheme == ClockThemeStyle.DIGITAL -> 500L
        else -> 250L
    }
    LaunchedEffect(
        lifecycleOwner,
        stopwatch.isRunning,
        timer.isRunning,
        tickMs,
        clockSettings.sfxEnabled,
        clockSettings.countdownBeep,
        clockSettings.tickSound
    ) {
        if (!stopwatch.isRunning && !timer.isRunning) {
            nowMs = SystemClock.elapsedRealtime()
            lastCueSecond = -1
            lastStopwatchTickSec = -1
            lastTimerTickSec = -1
            return@LaunchedEffect
        }
        lifecycleOwner.repeatOnLifecycle(Lifecycle.State.STARTED) {
            lastCueSecond = -1
            lastStopwatchTickSec = -1
            lastTimerTickSec = -1
            while (isActive && (stopwatch.isRunning || timer.isRunning)) {
                nowMs = SystemClock.elapsedRealtime()
                if (stopwatch.isRunning) {
                    val swSec = (stopwatch.currentElapsedMs(nowMs) / 1000L).toInt()
                    if (swSec >= 1 && swSec != lastStopwatchTickSec) {
                        lastStopwatchTickSec = swSec
                        SoundEffectsEngine.playTick(clockSettings.tickSound, swSec % 2 == 1, enabled = true)
                    }
                } else {
                    lastStopwatchTickSec = -1
                }

                if (timer.isRunning) {
                    val remMs = timer.currentRemainingMs(nowMs)
                    if (remMs <= 0L) {
                        lastCueSecond = -1
                        lastTimerTickSec = -1
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onMarkTimerFinished()
                    } else {
                        val wholeSec = ((remMs + 999L) / 1000L).toInt()
                        val isCue = wholeSec in 1..3 && clockSettings.sfxEnabled && clockSettings.countdownBeep
                        if (isCue && wholeSec != lastCueSecond) {
                            lastCueSecond = wholeSec
                            SoundEffectsEngine.playSfx(SfxKind.COUNTDOWN_PIP, enabled = true)
                        }
                        if (wholeSec >= 1 && wholeSec != lastTimerTickSec) {
                            lastTimerTickSec = wholeSec
                            if (!isCue) {
                                SoundEffectsEngine.playTick(clockSettings.tickSound, wholeSec % 2 == 1, enabled = true)
                            }
                        }
                    }
                } else {
                    lastCueSecond = -1
                    lastTimerTickSec = -1
                }
                delay(tickMs)
            }
            nowMs = SystemClock.elapsedRealtime()
        }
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
        verticalArrangement = Arrangement.spacedBy(12.dp)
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

        // Clock Face Theme + Sound Controls Bar
        item(key = "clock_style_audio_bar", contentType = "clock_controls") {
            GlassCard(contentPadding = 12.dp) {
                Column(
                    modifier = Modifier.fillMaxWidth().animateContentSize(tween(180)),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ClockThemeStyle.entries.forEach { style ->
                            FilterChip(
                                selected = clockSettings.clockTheme == style,
                                onClick = { onSetClockTheme(style) },
                                label = { Text(style.label, maxLines = 1, softWrap = false, fontWeight = FontWeight.SemiBold) }
                            )
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        FilterChip(
                            selected = clockSettings.sfxEnabled,
                            onClick = { onSetSfxEnabled(!clockSettings.sfxEnabled) },
                            leadingIcon = {
                                Icon(
                                    imageVector = if (clockSettings.sfxEnabled) FitLogIcons.VolumeUp else FitLogIcons.VolumeOff,
                                    contentDescription = "Sound Effects",
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = {
                                Text(
                                    if (clockSettings.sfxEnabled) "SFX On" else "Muted",
                                    maxLines = 1,
                                    softWrap = false,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        )
                        FilterChip(
                            selected = clockSettings.countdownBeep,
                            onClick = { onSetCountdownBeep(!clockSettings.countdownBeep) },
                            label = { Text("3-2-1 Beep", maxLines = 1, softWrap = false) }
                        )
                        FilterChip(
                            selected = showTickPicker || clockSettings.tickSound != TickSoundId.OFF,
                            onClick = {
                                showTickPicker = !showTickPicker
                                if (showTickPicker) showAlarmPicker = false
                            },
                            label = {
                                Text(
                                    "Tick: ${clockSettings.tickSound.title}",
                                    maxLines = 1,
                                    softWrap = false,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        )
                        FilterChip(
                            selected = showAlarmPicker,
                            onClick = {
                                showAlarmPicker = !showAlarmPicker
                                if (showAlarmPicker) showTickPicker = false
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = FitLogIcons.Bell,
                                    contentDescription = "Alarm Tone",
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            label = {
                                Text(
                                    clockSettings.alarmSound.title,
                                    maxLines = 1,
                                    softWrap = false,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }
                        )
                    }

                    AnimatedVisibility(visible = showTickPicker) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Tick-Tick Sound (Stopwatch & Timer)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                TextButton(
                                    onClick = { showTickPicker = false },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text("Done", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                }
                            }
                            TickSoundId.entries.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    pair.forEach { tick ->
                                        val selected = clockSettings.tickSound == tick
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (selected) glass.accentSoftBg else glass.innerWellBg,
                                            modifier = Modifier
                                                .weight(1f)
                                                .border(
                                                    width = if (selected) 1.5.dp else 1.dp,
                                                    color = if (selected) glass.accentColor else MaterialTheme.colorScheme.outline,
                                                    shape = RoundedCornerShape(12.dp)
                                                )
                                                .clickable { onSetTickSound(tick, true) }
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Text(
                                                    tick.title,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (selected) glass.accentColor else MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1
                                                )
                                                Text(
                                                    tick.tagline,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                    if (pair.size == 1) {
                                        Box(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }
                    }

                    AnimatedVisibility(visible = showAlarmPicker) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outline)
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    "Select & Preview Timer Alarm (8 Offline Tones)",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                TextButton(
                                    onClick = {
                                        onStopAlarmAudio()
                                        showAlarmPicker = false
                                    },
                                    contentPadding = PaddingValues(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text("Done", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                                }
                            }
                            AlarmSoundId.entries.chunked(2).forEach { pair ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    pair.forEach { sound ->
                                        val selected = clockSettings.alarmSound == sound
                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (selected) glass.accentSoftBg else glass.innerWellBg,
                                            modifier = Modifier
                                                .weight(1f)
                                                .border(
                                                    width = if (selected) 1.5.dp else 1.dp,
                                                    color = if (selected) glass.accentColor else MaterialTheme.colorScheme.outline,
                                                    shape = RoundedCornerShape(12.dp)
                                                )
                                                .clickable { onSetAlarmSound(sound, true) }
                                        ) {
                                            Column(
                                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
                                                verticalArrangement = Arrangement.spacedBy(2.dp)
                                            ) {
                                                Text(
                                                    sound.title,
                                                    style = MaterialTheme.typography.labelMedium,
                                                    fontWeight = FontWeight.Bold,
                                                    color = if (selected) glass.accentColor else MaterialTheme.colorScheme.onSurface,
                                                    maxLines = 1
                                                )
                                                Text(
                                                    sound.tagline,
                                                    style = MaterialTheme.typography.labelSmall,
                                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (mode == 0) {
            item(key = "stopwatch_face", contentType = "clock_face") {
                val elapsed = stopwatch.currentElapsedMs(nowMs)
                val lastLapTotal = stopwatch.laps.firstOrNull()?.totalElapsedMs ?: 0L
                val currentLapElapsed = (elapsed - lastLapTotal).coerceAtLeast(0L)
                val primaryText = formatStopwatchMs(elapsed)
                val subText = "Lap ${stopwatch.laps.size + 1} · ${formatStopwatchMs(currentLapElapsed)}"
                val accent = if (stopwatch.isRunning) FitColors.EmeraldHero else FitColors.BlueOutdoor

                GlassCard(
                    accentBorder = if (stopwatch.isRunning) FitColors.EmeraldHero else null,
                    contentPadding = 20.dp
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(18.dp)
                    ) {
                        when (clockSettings.clockTheme) {
                            ClockThemeStyle.ANALOG -> AnalogChronographClockFace(
                                ms = elapsed,
                                primaryReadout = primaryText,
                                secondaryLabel = subText,
                                accentColor = accent,
                                isRunning = stopwatch.isRunning,
                                isCountdown = false
                            )
                            ClockThemeStyle.DIGITAL -> DigitalClockFace(
                                primaryReadout = primaryText,
                                secondaryLabel = subText,
                                badge = if (stopwatch.isRunning) "LIVE CHRONOGRAPH" else "STANDBY",
                                accentColor = accent
                            )
                            ClockThemeStyle.LIQUID_RING -> LiquidRingClockFace(
                                fraction = (elapsed % 60_000L) / 60_000f,
                                primaryReadout = primaryText,
                                secondaryLabel = subText,
                                accentColor = accent,
                                isDark = isDark
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    if (stopwatch.isRunning) onLapStopwatch() else onResetStopwatch()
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

                        val clipboard = androidx.compose.ui.platform.LocalClipboardManager.current
                        var copiedSeconds by remember { mutableStateOf(false) }

                        OutlinedButton(
                            onClick = { showSecondsView = !showSecondsView },
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(
                                1.dp,
                                if (showSecondsView) glass.accentColor else MaterialTheme.colorScheme.outline
                            ),
                            modifier = Modifier.fillMaxWidth().heightIn(min = 44.dp)
                        ) {
                            Text(
                                if (showSecondsView) "Hide Seconds Conversion" else "Convert to Seconds",
                                color = if (showSecondsView) glass.accentColor else MaterialTheme.colorScheme.onSurface,
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }

                        AnimatedVisibility(visible = showSecondsView) {
                            val decimalSeconds = "%.1f".format(elapsed / 1000.0)
                            val wholeSeconds = kotlin.math.round(elapsed / 1000.0).toLong()
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = glass.innerWellBg,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(horizontal = 14.dp, vertical = 12.dp),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                        Text(
                                            "TOTAL IN SECONDS",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Row(
                                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                                            verticalAlignment = Alignment.Bottom
                                        ) {
                                            Text(
                                                "$decimalSeconds s",
                                                style = MaterialTheme.typography.headlineSmall,
                                                color = glass.accentColor,
                                                fontWeight = FontWeight.ExtraBold
                                            )
                                            Text(
                                                "($wholeSeconds s whole)",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant
                                            )
                                        }
                                    }
                                    TextButton(
                                        onClick = {
                                            clipboard.setText(androidx.compose.ui.text.AnnotatedString(decimalSeconds))
                                            copiedSeconds = true
                                        }
                                    ) {
                                        Text(
                                            if (copiedSeconds) "Copied" else "Copy",
                                            fontWeight = FontWeight.Bold,
                                            color = glass.accentColor
                                        )
                                    }
                                }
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
                            if (showSecondsView) "Split (s)  ·  Total (s)" else "Split  ·  Total",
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
                        isDark = isDark,
                        showSeconds = showSecondsView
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
                val readout = formatCountdownMs(remaining)
                val subLabel = "Target: ${formatCountdownMs(timer.presetDurationMs)}"

                GlassCard(
                    accentBorder = if (timer.finishedAlert) FitColors.RoseTest else null,
                    contentPadding = 20.dp
                ) {
                    Column(
                        modifier = Modifier.fillMaxWidth(),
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
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(
                                            "Time's Up!",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = FitColors.RoseTest,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Text(
                                            "Playing: ${clockSettings.alarmSound.title}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSurfaceVariant
                                        )
                                    }
                                    TextButton(onClick = onDismissTimerAlert) {
                                        Text("Stop Alarm", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }

                        when (clockSettings.clockTheme) {
                            ClockThemeStyle.ANALOG -> AnalogChronographClockFace(
                                ms = remaining,
                                primaryReadout = readout,
                                secondaryLabel = subLabel,
                                accentColor = ringColor,
                                isRunning = timer.isRunning,
                                isCountdown = true
                            )
                            ClockThemeStyle.DIGITAL -> DigitalClockFace(
                                primaryReadout = readout,
                                secondaryLabel = subLabel,
                                badge = if (timer.finishedAlert) "ALARM ACTIVE" else if (timer.isRunning) "COUNTDOWN" else "PAUSED",
                                accentColor = ringColor
                            )
                            ClockThemeStyle.LIQUID_RING -> LiquidRingClockFace(
                                fraction = fraction,
                                primaryReadout = readout,
                                secondaryLabel = subLabel,
                                accentColor = ringColor,
                                isDark = isDark
                            )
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
                GlassCard {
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

@Composable
private fun AnalogChronographClockFace(
    ms: Long,
    primaryReadout: String,
    secondaryLabel: String,
    accentColor: Color,
    isRunning: Boolean,
    isCountdown: Boolean
) {
    val isDark = LocalIsDarkTheme.current
    val onSurfaceColor = MaterialTheme.colorScheme.onSurface
    val mutedColor = MaterialTheme.colorScheme.onSurfaceVariant
    val outlineColor = MaterialTheme.colorScheme.outline

    var tickStepMode by remember { mutableStateOf(true) }

    val totalWholeSec = (ms / 1000L).toInt()
    val rawSecondDeg = ((ms % 60_000L) / 60_000f) * 360f
    // Track monotonic stepped angle so wrapping 59 -> 0 ticks forward instead of spinning backward
    val stepSecondDegTarget = if (isCountdown) {
        ((ms + 999L) / 1000L).toInt() * 6f
    } else {
        totalWholeSec * 6f
    }
    val steppedAnimatedDeg by animateFloatAsState(
        targetValue = stepSecondDegTarget,
        animationSpec = if (isRunning) {
            spring(dampingRatio = 0.48f, stiffness = 580f)
        } else {
            tween(durationMillis = 120)
        },
        label = "escapementTickStep"
    )
    val displaySecondDeg = if (tickStepMode) steppedAnimatedDeg else rawSecondDeg
    val activeTickIdx = (((displaySecondDeg % 360f) + 360f) % 360f / 6f).toInt() % 60

    val minuteProgress = ((ms % 1_800_000L) / 1_800_000f) * 360f

    // Single-shot micro pulse ripple synced to every second tick when running
    val tickPulse = remember { Animatable(0f) }
    LaunchedEffect(totalWholeSec, isRunning) {
        if (isRunning) {
            tickPulse.snapTo(0f)
            tickPulse.animateTo(1f, animationSpec = tween(380, easing = FastOutSlowInEasing))
        } else {
            tickPulse.snapTo(0f)
        }
    }

    val bezelHi = if (isDark) Color(0xFF64748B) else Color.White
    val bezelMid = if (isDark) Color(0xFF334155) else Color(0xFFCBD5E1)
    val bezelLo = if (isDark) Color(0xFF0F172A) else Color(0xFF94A3B8)
    val faceCenter = if (isDark) Color(0xFF1A2434) else Color.White
    val faceMid = if (isDark) Color(0xFF0D1420) else Color(0xFFF4F6F9)
    val faceEdge = if (isDark) Color(0xFF070B12) else Color(0xFFE2E8F0)
    val windowBg = if (isDark) Color(0xFF070B12) else Color(0xFFEEF2F6)
    val tickMajorColor = if (isDark) Color(0xFFF1F5F9) else Color(0xFF0F172A)

    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier.size(258.dp),
            contentAlignment = Alignment.Center
        ) {
            // Static brushed-steel bezel, crown, pushers, 120 fine ticks & recessed sub-dial
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .drawWithCache {
                        val center = Offset(size.width / 2f, size.height * 0.52f)
                        val radius = size.minDimension * 0.43f
                        val bezelBrush = Brush.linearGradient(
                            colors = listOf(bezelHi, bezelMid, bezelLo)
                        )
                        val innerRingBrush = Brush.linearGradient(
                            colors = listOf(bezelLo, bezelHi, bezelMid)
                        )
                        val dialBrush = Brush.radialGradient(
                            colors = listOf(faceCenter, faceMid, faceEdge),
                            center = Offset(center.x - radius * 0.16f, center.y - radius * 0.24f),
                            radius = radius * 1.4f
                        )
                        val tickOuter = radius * 0.90f
                        val tickSegments = List(120) { i ->
                            val angleRad = ((i * 3f) - 90f) * (PI / 180.0)
                            val isFive = i % 10 == 0
                            val isSecond = i % 2 == 0
                            val tickInner = when {
                                isFive -> tickOuter - radius * 0.13f
                                isSecond -> tickOuter - radius * 0.07f
                                else -> tickOuter - radius * 0.038f
                            }
                            val cosA = cos(angleRad).toFloat()
                            val sinA = sin(angleRad).toFloat()
                            val start = Offset(center.x + cosA * tickInner, center.y + sinA * tickInner)
                            val end = Offset(center.x + cosA * tickOuter, center.y + sinA * tickOuter)
                            val color = when {
                                isFive -> tickMajorColor
                                isSecond -> mutedColor.copy(alpha = 0.52f)
                                else -> mutedColor.copy(alpha = 0.24f)
                            }
                            val width = if (isFive) 4.4f else if (isSecond) 2.2f else 1.2f
                            Triple(start, end, color to width)
                        }
                        val subCenter = Offset(center.x, center.y - radius * 0.34f)
                        val subRadius = radius * 0.20f

                        onDrawBehind {
                            // Top mechanical stopwatch crown bow & neck
                            val crownY = center.y - radius - 14f
                            drawCircle(
                                color = bezelMid,
                                radius = 14f,
                                center = Offset(center.x, crownY - 10f),
                                style = Stroke(width = 5f)
                            )
                            drawRoundRect(
                                brush = bezelBrush,
                                topLeft = Offset(center.x - 18f, crownY - 4f),
                                size = androidx.compose.ui.geometry.Size(36f, 16f),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(5f, 5f)
                            )
                            // Angled left/right chronometer pushers
                            listOf(-32f, 32f).forEach { ang ->
                                val rad = ((ang - 90f) * PI / 180.0)
                                val p1 = Offset(
                                    center.x + (cos(rad) * (radius + 2f)).toFloat(),
                                    center.y + (sin(rad) * (radius + 2f)).toFloat()
                                )
                                val p2 = Offset(
                                    center.x + (cos(rad) * (radius + 22f)).toFloat(),
                                    center.y + (sin(rad) * (radius + 22f)).toFloat()
                                )
                                drawLine(
                                    brush = bezelBrush,
                                    start = p1,
                                    end = p2,
                                    strokeWidth = 18f,
                                    cap = StrokeCap.Round
                                )
                            }

                            // Outer brushed steel case + inner step ring + porcelain/obsidian face
                            drawCircle(brush = bezelBrush, radius = radius * 1.07f, center = center)
                            drawCircle(brush = innerRingBrush, radius = radius * 1.01f, center = center)
                            drawCircle(brush = dialBrush, radius = radius * 0.96f, center = center)
                            drawCircle(
                                color = outlineColor.copy(alpha = 0.45f),
                                radius = tickOuter,
                                center = center,
                                style = Stroke(width = 1.2f)
                            )

                            tickSegments.forEach { (start, end, stylePair) ->
                                drawLine(
                                    color = stylePair.first,
                                    start = start,
                                    end = end,
                                    strokeWidth = stylePair.second,
                                    cap = StrokeCap.Round
                                )
                            }

                            // Recessed 30-minute sub-dial with 12 ticks
                            drawCircle(color = windowBg, radius = subRadius, center = subCenter)
                            drawCircle(
                                color = outlineColor.copy(alpha = 0.55f),
                                radius = subRadius,
                                center = subCenter,
                                style = Stroke(width = 1.8f)
                            )
                            for (st in 0 until 12) {
                                val sRad = ((st * 30f) - 90f) * (PI / 180.0)
                                val major = st % 3 == 0
                                val rIn = subRadius * if (major) 0.68f else 0.78f
                                val rOut = subRadius * 0.92f
                                drawLine(
                                    color = if (major) tickMajorColor else mutedColor.copy(alpha = 0.6f),
                                    start = Offset(
                                        subCenter.x + (cos(sRad) * rIn).toFloat(),
                                        subCenter.y + (sin(sRad) * rIn).toFloat()
                                    ),
                                    end = Offset(
                                        subCenter.x + (cos(sRad) * rOut).toFloat(),
                                        subCenter.y + (sin(sRad) * rOut).toFloat()
                                    ),
                                    strokeWidth = if (major) 2.5f else 1.5f,
                                    cap = StrokeCap.Round
                                )
                            }
                        }
                    }
            )

            // Dynamic overlay: active tick flash, expanding pulse ring, 2 moving hands & sapphire highlight
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height * 0.52f)
                val radius = size.minDimension * 0.43f
                val subCenter = Offset(center.x, center.y - radius * 0.34f)
                val subRadius = radius * 0.20f

                // Active second tick highlight + expanding flash beacon
                if (isRunning) {
                    val activeRad = ((activeTickIdx * 6f) - 90f) * (PI / 180.0)
                    val tickOuter = radius * 0.90f
                    val tickInner = tickOuter - radius * 0.09f
                    drawLine(
                        color = accentColor,
                        start = Offset(
                            center.x + (cos(activeRad) * tickInner).toFloat(),
                            center.y + (sin(activeRad) * tickInner).toFloat()
                        ),
                        end = Offset(
                            center.x + (cos(activeRad) * tickOuter).toFloat(),
                            center.y + (sin(activeRad) * tickOuter).toFloat()
                        ),
                        strokeWidth = 5.4f,
                        cap = StrokeCap.Round
                    )
                    val dotPos = Offset(
                        center.x + (cos(activeRad) * (tickOuter - 6f)).toFloat(),
                        center.y + (sin(activeRad) * (tickOuter - 6f)).toFloat()
                    )
                    drawCircle(
                        color = accentColor.copy(alpha = (1f - tickPulse.value) * 0.42f),
                        radius = 5f + tickPulse.value * 11f,
                        center = dotPos
                    )
                    drawCircle(color = accentColor, radius = 4.2f, center = dotPos)

                    // Subtle center pinion escapement pulse ring
                    drawCircle(
                        color = accentColor.copy(alpha = (1f - tickPulse.value) * 0.45f),
                        radius = radius * (0.20f + tickPulse.value * 0.14f),
                        center = center,
                        style = Stroke(width = 2.4f)
                    )
                }

                // Sub-dial minute hand
                val minAngle = (minuteProgress - 90f) * (PI / 180.0)
                drawLine(
                    color = accentColor,
                    start = Offset(
                        subCenter.x - (cos(minAngle) * (subRadius * 0.18f)).toFloat(),
                        subCenter.y - (sin(minAngle) * (subRadius * 0.18f)).toFloat()
                    ),
                    end = Offset(
                        subCenter.x + (cos(minAngle) * (subRadius * 0.72f)).toFloat(),
                        subCenter.y + (sin(minAngle) * (subRadius * 0.72f)).toFloat()
                    ),
                    strokeWidth = 3.2f,
                    cap = StrokeCap.Round
                )
                drawCircle(color = onSurfaceColor, radius = 4f, center = subCenter)

                // Chronograph sweep hand with counterweight tail & spring recoil
                val secAngle = (displaySecondDeg - 90f) * (PI / 180.0)
                val tipLen = radius * 0.85f
                val tailLen = radius * 0.24f
                // Soft hand drop shadow
                drawLine(
                    color = Color.Black.copy(alpha = if (isDark) 0.42f else 0.16f),
                    start = Offset(
                        center.x - (cos(secAngle) * tailLen).toFloat(),
                        center.y - (sin(secAngle) * tailLen).toFloat() + 3f
                    ),
                    end = Offset(
                        center.x + (cos(secAngle) * tipLen).toFloat(),
                        center.y + (sin(secAngle) * tipLen).toFloat() + 3f
                    ),
                    strokeWidth = 5.4f,
                    cap = StrokeCap.Round
                )
                drawLine(
                    color = accentColor,
                    start = Offset(
                        center.x - (cos(secAngle) * tailLen).toFloat(),
                        center.y - (sin(secAngle) * tailLen).toFloat()
                    ),
                    end = Offset(
                        center.x + (cos(secAngle) * tipLen).toFloat(),
                        center.y + (sin(secAngle) * tipLen).toFloat()
                    ),
                    strokeWidth = 4.6f,
                    cap = StrokeCap.Round
                )
                drawCircle(
                    color = accentColor,
                    radius = 6.5f,
                    center = Offset(
                        center.x - (cos(secAngle) * (tailLen * 0.76f)).toFloat(),
                        center.y - (sin(secAngle) * (tailLen * 0.76f)).toFloat()
                    )
                )

                // Center pinion cap
                drawCircle(color = onSurfaceColor, radius = 10.5f, center = center)
                drawCircle(color = accentColor, radius = 10.5f, center = center, style = Stroke(width = 3.2f))
                drawCircle(color = if (isDark) Color(0xFF0F172A) else Color.White, radius = 3.4f, center = center)

                // Subtle domed sapphire glass sheen
                drawArc(
                    color = Color.White.copy(alpha = if (isDark) 0.045f else 0.34f),
                    startAngle = 205f,
                    sweepAngle = 130f,
                    useCenter = false,
                    topLeft = Offset(center.x - radius * 0.88f, center.y - radius * 0.88f),
                    size = androidx.compose.ui.geometry.Size(radius * 1.76f, radius * 1.76f),
                    style = Stroke(width = radius * 0.14f, cap = StrokeCap.Round)
                )
            }

            // Crisp recessed readout window at bottom half of dial
            Surface(
                shape = RoundedCornerShape(10.dp),
                color = windowBg,
                border = BorderStroke(1.dp, outlineColor.copy(alpha = 0.65f)),
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 52.dp)
            ) {
                Text(
                    text = primaryReadout,
                    style = MaterialTheme.typography.titleMedium,
                    fontFamily = MonoFontFamily,
                    fontWeight = FontWeight.ExtraBold,
                    color = if (isRunning) accentColor else onSurfaceColor,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }
        }

        // Tick-Step (realistic watch recoil) vs Smooth Sweep selector
        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            FilterChip(
                selected = tickStepMode,
                onClick = { tickStepMode = true },
                label = { Text("Tick-Step", maxLines = 1, softWrap = false) }
            )
            FilterChip(
                selected = !tickStepMode,
                onClick = { tickStepMode = false },
                label = { Text("Smooth Sweep", maxLines = 1, softWrap = false) }
            )
        }

        Text(
            text = if (isCountdown) "Analog Chrono · $secondaryLabel" else secondaryLabel,
            style = MaterialTheme.typography.labelLarge,
            color = accentColor,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun DigitalClockFace(
    primaryReadout: String,
    secondaryLabel: String,
    badge: String,
    accentColor: Color
) {
    val glass = LocalGlassPalette.current
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(18.dp))
            .background(glass.innerWellBg)
            .border(1.5.dp, accentColor.copy(alpha = 0.45f), RoundedCornerShape(18.dp))
            .padding(vertical = 26.dp, horizontal = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Text(
            text = badge,
            style = MaterialTheme.typography.labelSmall,
            color = accentColor,
            fontWeight = FontWeight.ExtraBold
        )
        Text(
            text = primaryReadout,
            style = MaterialTheme.typography.displayLarge,
            fontFamily = MonoFontFamily,
            fontWeight = FontWeight.Black,
            color = MaterialTheme.colorScheme.onSurface
        )
        Text(
            text = secondaryLabel,
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            fontWeight = FontWeight.SemiBold
        )
    }
}

@Composable
private fun LiquidRingClockFace(
    fraction: Float,
    primaryReadout: String,
    secondaryLabel: String,
    accentColor: Color,
    isDark: Boolean
) {
    val trackColor = MaterialTheme.colorScheme.outline
    Box(
        modifier = Modifier.size(220.dp),
        contentAlignment = Alignment.Center
    ) {
        Spacer(
            modifier = Modifier
                .fillMaxSize()
                .drawWithCache {
                    val glowBrush = Brush.radialGradient(
                        colors = listOf(
                            accentColor.copy(alpha = if (isDark) 0.22f else 0.12f),
                            Color.Transparent
                        )
                    )
                    val sweepBrush = Brush.sweepGradient(
                        colors = listOf(accentColor, FitColors.BlueOutdoor, accentColor)
                    )
                    val ringStroke = Stroke(width = 16f, cap = StrokeCap.Round)
                    val halfRadius = size.minDimension / 2f
                    onDrawBehind {
                        drawCircle(brush = glowBrush, radius = halfRadius)
                        drawArc(
                            color = trackColor,
                            startAngle = -90f,
                            sweepAngle = 360f,
                            useCenter = false,
                            style = ringStroke
                        )
                        drawArc(
                            brush = sweepBrush,
                            startAngle = -90f,
                            sweepAngle = fraction.coerceIn(0f, 1f) * 360f,
                            useCenter = false,
                            style = ringStroke
                        )
                    }
                }
        )
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = primaryReadout,
                style = MaterialTheme.typography.displayMedium,
                fontFamily = MonoFontFamily,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = secondaryLabel,
                style = MaterialTheme.typography.labelLarge,
                color = accentColor,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

@Composable
private fun LapRowCard(
    lap: StopwatchLap,
    isFastest: Boolean,
    isSlowest: Boolean,
    isDark: Boolean,
    showSeconds: Boolean = false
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

    Surface(
        shape = RoundedCornerShape(14.dp),
        color = badgeBg,
        border = BorderStroke(1.dp, border),
        modifier = Modifier.fillMaxWidth()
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
                    if (showSeconds) "+%.1f s".format(lap.lapDurationMs / 1000.0) else "+${formatStopwatchMs(lap.lapDurationMs)}",
                    style = MaterialTheme.typography.titleSmall,
                    color = FitColors.BlueOutdoor,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    if (showSeconds) "%.1f s".format(lap.totalElapsedMs / 1000.0) else formatStopwatchMs(lap.totalElapsedMs),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}
