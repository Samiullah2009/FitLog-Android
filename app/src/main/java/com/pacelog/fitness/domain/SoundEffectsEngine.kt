package com.pacelog.fitness.domain

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

enum class ClockThemeStyle(val label: String, val subtitle: String) {
    ANALOG("Analog", "Classic chronograph dial"),
    DIGITAL("Digital", "Crisp precision numeric"),
    LIQUID_RING("Liquid Ring", "Luminous glass halo")
}

enum class TickSoundId(val title: String, val tagline: String) {
    OFF("Off", "Silent chronograph seconds"),
    MECHANICAL_WATCH("Mechanical Watch", "Crisp tick-tock escapement"),
    QUARTZ_CHRONO("Quartz Chrono", "Sharp Swiss step pulse"),
    SOFT_WOOD("Soft Woodblock", "Warm acoustic tempo tap"),
    DIGITAL_PIP("Digital Micro-Pip", "Clean short quartz pip"),
    TACTILE_CLICK("Tactile Switch", "Crisp hardware detent click"),
    ANALOG_SUBTICK("Analog Pendulum", "Studio alternating pendulum")
}

enum class AlarmSoundId(val title: String, val tagline: String) {
    CRYSTAL_CHIME("Crystal Chime", "Pure layered harmonic bells"),
    BOXING_BELL("Gym Ring Bell", "Crisp metallic interval strike"),
    COACH_WHISTLE("Track Whistle", "Bright trill athletic whistle"),
    SONAR_PULSE("Sonar Pulse", "Clean ascending radar triad"),
    ZEN_BOWL("Zen Resonance", "Warm singing bowl shimmer"),
    SUNRISE_MARIMBA("Sunrise Marimba", "Uplifting pentatonic cadence"),
    SPRINT_CADENCE("Sprint Starter", "Sharp triple race cue"),
    MIDNIGHT_BEACON("Midnight Beacon", "Soft dual-oscillator chord")
}

enum class SfxKind {
    START,
    PAUSE,
    LAP,
    RESET,
    COUNTDOWN_PIP,
    CADENCE_BEAT,
    CADENCE_ACCENT
}

private data class ToneNote(
    val startSec: Double,
    val durSec: Double,
    val startHz: Double,
    val endHz: Double = startHz,
    val amp: Double = 0.35,
    val harmonic2: Double = 0.0
)

/**
 * Lightweight zero-asset PCM AudioTrack synthesizer for Stopwatch/Timer SFX and 8 rich Alarm tones.
 * Allocates tiny short buffers only while actively playing and releases cleanly to avoid idle battery drain.
 */
object SoundEffectsEngine {
    private const val SAMPLE_RATE = 22050
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)

    @Volatile
    private var activeSfxTrack: AudioTrack? = null

    @Volatile
    private var activeAlarmJob: Job? = null

    @Volatile
    private var activeAlarmTrack: AudioTrack? = null

    private val tickPcmCache = ConcurrentHashMap<Pair<TickSoundId, Boolean>, ShortArray>()

    fun playTick(style: TickSoundId, isAltBeat: Boolean = false, enabled: Boolean = true) {
        if (!enabled || style == TickSoundId.OFF) return
        scope.launch {
            val pcm = tickPcmCache.getOrPut(style to isAltBeat) {
                buildTickBuffer(style, isAltBeat)
            }
            playPcmOneShot(pcm, isAlarm = false)
        }
    }

    private fun buildTickBuffer(style: TickSoundId, isAltBeat: Boolean): ShortArray {
        val notes = when (style) {
            TickSoundId.OFF -> emptyList()
            TickSoundId.MECHANICAL_WATCH -> listOf(
                ToneNote(0.0, 0.018, if (isAltBeat) 1820.0 else 2240.0, if (isAltBeat) 1200.0 else 1480.0, amp = 0.28, harmonic2 = 0.45),
                ToneNote(0.0, 0.010, if (isAltBeat) 420.0 else 520.0, amp = 0.16)
            )
            TickSoundId.QUARTZ_CHRONO -> listOf(
                ToneNote(0.0, 0.022, if (isAltBeat) 2750.0 else 3100.0, 2100.0, amp = 0.24, harmonic2 = 0.22)
            )
            TickSoundId.SOFT_WOOD -> listOf(
                ToneNote(0.0, 0.036, if (isAltBeat) 880.0 else 1040.0, if (isAltBeat) 790.0 else 920.0, amp = 0.30, harmonic2 = 0.14)
            )
            TickSoundId.DIGITAL_PIP -> listOf(
                ToneNote(0.0, 0.026, if (isAltBeat) 1320.0 else 1560.0, amp = 0.22)
            )
            TickSoundId.TACTILE_CLICK -> listOf(
                ToneNote(0.0, 0.016, if (isAltBeat) 1600.0 else 1920.0, 950.0, amp = 0.30, harmonic2 = 0.35)
            )
            TickSoundId.ANALOG_SUBTICK -> listOf(
                ToneNote(0.0, 0.028, if (isAltBeat) 1180.0 else 1480.0, if (isAltBeat) 860.0 else 1120.0, amp = 0.28, harmonic2 = 0.25)
            )
        }
        return renderNotes(notes, totalSec = 0.048)
    }

    fun playSfx(kind: SfxKind, enabled: Boolean = true) {
        if (!enabled) return
        val notes = when (kind) {
            SfxKind.START -> listOf(
                ToneNote(0.0, 0.075, 660.0, 880.0, amp = 0.34, harmonic2 = 0.15),
                ToneNote(0.055, 0.09, 990.0, amp = 0.28)
            )
            SfxKind.PAUSE -> listOf(
                ToneNote(0.0, 0.09, 620.0, 415.0, amp = 0.30, harmonic2 = 0.12)
            )
            SfxKind.LAP -> listOf(
                ToneNote(0.0, 0.06, 1046.5, amp = 0.34),
                ToneNote(0.06, 0.11, 1318.5, amp = 0.32)
            )
            SfxKind.RESET -> listOf(
                ToneNote(0.0, 0.08, 392.0, 293.6, amp = 0.28)
            )
            SfxKind.COUNTDOWN_PIP -> listOf(
                ToneNote(0.0, 0.085, 880.0, amp = 0.34)
            )
            SfxKind.CADENCE_BEAT -> listOf(
                ToneNote(0.0, 0.032, 920.0, amp = 0.22)
            )
            SfxKind.CADENCE_ACCENT -> listOf(
                ToneNote(0.0, 0.048, 1380.0, amp = 0.34, harmonic2 = 0.14)
            )
        }
        val dur = if (kind == SfxKind.CADENCE_BEAT || kind == SfxKind.CADENCE_ACCENT) 0.07 else 0.24
        scope.launch {
            val pcm = renderNotes(notes, totalSec = dur)
            playPcmOneShot(pcm, isAlarm = false)
        }
    }

    fun previewAlarm(sound: AlarmSoundId) {
        stopAlarm()
        activeAlarmJob = scope.launch {
            val (pcm, _) = buildAlarmBuffer(sound)
            playPcmOneShot(pcm, isAlarm = true)
        }
    }

    fun startAlarmLoop(sound: AlarmSoundId) {
        stopAlarm()
        activeAlarmJob = scope.launch {
            val (pcm, durationMs) = buildAlarmBuffer(sound)
            val startedAt = System.currentTimeMillis()
            // Play up to 16 seconds automatically, or until user dismisses
            while (isActive && System.currentTimeMillis() - startedAt < 16_000L) {
                playPcmOneShot(pcm, isAlarm = true)
                delay((durationMs + 280L).coerceAtLeast(700L))
            }
        }
    }

    fun stopAlarm() {
        activeAlarmJob?.cancel()
        activeAlarmJob = null
        runCatching {
            activeAlarmTrack?.let { tr ->
                if (tr.playState == AudioTrack.PLAYSTATE_PLAYING) tr.stop()
                tr.release()
            }
        }
        activeAlarmTrack = null
    }

    private fun buildAlarmBuffer(sound: AlarmSoundId): Pair<ShortArray, Long> {
        val (notes, totalSec) = when (sound) {
            AlarmSoundId.CRYSTAL_CHIME -> listOf(
                ToneNote(0.00, 0.55, 784.0, amp = 0.38, harmonic2 = 0.22),
                ToneNote(0.16, 0.55, 987.8, amp = 0.38, harmonic2 = 0.20),
                ToneNote(0.32, 0.68, 1174.7, amp = 0.40, harmonic2 = 0.20),
                ToneNote(0.48, 0.80, 1568.0, amp = 0.36, harmonic2 = 0.15)
            ) to 1.35
            AlarmSoundId.BOXING_BELL -> listOf(
                ToneNote(0.00, 0.45, 680.0, amp = 0.45, harmonic2 = 0.55),
                ToneNote(0.00, 0.32, 2040.0, amp = 0.22),
                ToneNote(0.36, 0.50, 680.0, amp = 0.45, harmonic2 = 0.55),
                ToneNote(0.36, 0.35, 2040.0, amp = 0.22)
            ) to 0.95
            AlarmSoundId.COACH_WHISTLE -> listOf(
                ToneNote(0.00, 0.18, 2680.0, 2940.0, amp = 0.36, harmonic2 = 0.18),
                ToneNote(0.06, 0.14, 2820.0, 2580.0, amp = 0.22),
                ToneNote(0.28, 0.20, 2720.0, 2960.0, amp = 0.36, harmonic2 = 0.18)
            ) to 0.56
            AlarmSoundId.SONAR_PULSE -> listOf(
                ToneNote(0.00, 0.22, 587.3, amp = 0.38),
                ToneNote(0.18, 0.22, 880.0, amp = 0.38),
                ToneNote(0.36, 0.46, 1174.7, amp = 0.42, harmonic2 = 0.15)
            ) to 0.90
            AlarmSoundId.ZEN_BOWL -> listOf(
                ToneNote(0.00, 1.30, 396.0, amp = 0.44, harmonic2 = 0.30),
                ToneNote(0.04, 1.05, 1188.0, amp = 0.14)
            ) to 1.38
            AlarmSoundId.SUNRISE_MARIMBA -> listOf(
                ToneNote(0.00, 0.24, 523.25, amp = 0.38, harmonic2 = 0.16),
                ToneNote(0.11, 0.24, 659.25, amp = 0.38, harmonic2 = 0.16),
                ToneNote(0.22, 0.24, 783.99, amp = 0.38, harmonic2 = 0.16),
                ToneNote(0.33, 0.28, 1046.5, amp = 0.40, harmonic2 = 0.14),
                ToneNote(0.44, 0.40, 1318.5, amp = 0.36)
            ) to 0.92
            AlarmSoundId.SPRINT_CADENCE -> listOf(
                ToneNote(0.00, 0.12, 740.0, amp = 0.36, harmonic2 = 0.40),
                ToneNote(0.22, 0.12, 740.0, amp = 0.36, harmonic2 = 0.40),
                ToneNote(0.45, 0.38, 1108.7, amp = 0.44, harmonic2 = 0.25)
            ) to 0.90
            AlarmSoundId.MIDNIGHT_BEACON -> listOf(
                ToneNote(0.00, 0.56, 440.0, amp = 0.35),
                ToneNote(0.00, 0.56, 554.37, amp = 0.30),
                ToneNote(0.22, 0.62, 659.25, amp = 0.36, harmonic2 = 0.12)
            ) to 0.92
        }
        return renderNotes(notes, totalSec) to (totalSec * 1000).toLong()
    }

    private fun renderNotes(notes: List<ToneNote>, totalSec: Double): ShortArray {
        val count = (totalSec * SAMPLE_RATE).toInt().coerceAtLeast(256)
        val mix = DoubleArray(count)
        for (note in notes) {
            val startIdx = (note.startSec * SAMPLE_RATE).toInt().coerceIn(0, count - 1)
            val lenSamples = (note.durSec * SAMPLE_RATE).toInt().coerceAtLeast(1)
            val endIdx = (startIdx + lenSamples).coerceAtMost(count)
            var phase = 0.0
            var phase2 = 0.0
            for (i in startIdx until endIdx) {
                val tRel = (i - startIdx).toDouble() / lenSamples
                val freq = note.startHz + (note.endHz - note.startHz) * tRel
                val attack = ((i - startIdx) / (0.012 * SAMPLE_RATE)).coerceIn(0.0, 1.0)
                val decay = exp(-3.6 * tRel)
                val env = attack * decay
                phase += (2.0 * PI * freq) / SAMPLE_RATE
                phase2 += (2.0 * PI * (freq * 2.0)) / SAMPLE_RATE
                val sample = (sin(phase) + note.harmonic2 * sin(phase2)) * note.amp * env
                mix[i] = mix[i] + sample
            }
        }
        return ShortArray(count) { idx ->
            (mix[idx].coerceIn(-0.95, 0.95) * Short.MAX_VALUE).toInt().toShort()
        }
    }

    private fun playPcmOneShot(pcm: ShortArray, isAlarm: Boolean) {
        val byteCount = pcm.size * 2
        val usage = if (isAlarm) AudioAttributes.USAGE_ALARM else AudioAttributes.USAGE_ASSISTANCE_SONIFICATION
        val contentType = if (isAlarm) AudioAttributes.CONTENT_TYPE_SONIFICATION else AudioAttributes.CONTENT_TYPE_SONIFICATION
        runCatching {
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(usage)
                        .setContentType(contentType)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setTransferMode(AudioTrack.MODE_STATIC)
                .setBufferSizeInBytes(byteCount)
                .build()

            if (isAlarm) {
                activeAlarmTrack?.let { prev ->
                    runCatching {
                        if (prev.playState == AudioTrack.PLAYSTATE_PLAYING) prev.stop()
                        prev.release()
                    }
                }
                activeAlarmTrack = track
            } else {
                activeSfxTrack?.let { prev ->
                    runCatching {
                        if (prev.playState == AudioTrack.PLAYSTATE_PLAYING) prev.stop()
                        prev.release()
                    }
                }
                activeSfxTrack = track
            }

            track.write(pcm, 0, pcm.size)
            track.play()
        }
    }
}
