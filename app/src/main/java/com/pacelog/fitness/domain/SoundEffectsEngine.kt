package com.pacelog.fitness.domain

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.media.SoundPool
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.io.File
import java.io.FileOutputStream
import java.nio.ByteBuffer
import java.nio.ByteOrder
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
 * Ultra-low-battery zero-asset PCM synthesizer.
 * Uses a pooled SoundPool (~2KB cached WAV clips) for recurring ticks & UI SFX so seconds never churn AudioTrack IPC,
 * auto-releases idle audio resources after 4s or immediately on app background (ON_STOP) for 0% idle drain.
 */
object SoundEffectsEngine {
    private const val SAMPLE_RATE = 22050
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Default)
    private val poolLock = Any()

    @Volatile
    private var appContext: Context? = null

    @Volatile
    private var soundPool: SoundPool? = null

    @Volatile
    private var pendingSampleId: Int = -1

    @Volatile
    private var idleReleaseJob: Job? = null

    private val loadedSampleIds = ConcurrentHashMap<String, Int>()
    private val loadingSampleKeys = ConcurrentHashMap.newKeySet<String>()

    @Volatile
    private var activeSfxTrack: AudioTrack? = null

    @Volatile
    private var sfxReleaseJob: Job? = null

    @Volatile
    private var activeAlarmJob: Job? = null

    @Volatile
    private var activeAlarmTrack: AudioTrack? = null

    fun init(context: Context) {
        appContext = context.applicationContext
    }

    fun playTick(style: TickSoundId, isAltBeat: Boolean = false, enabled: Boolean = true) {
        if (!enabled || style == TickSoundId.OFF) return
        val key = "tick_v7_${style.name}_${if (isAltBeat) 1 else 0}"
        scope.launch {
            playShortClip(key) { buildTickBuffer(style, isAltBeat) }
        }
    }

    private fun buildTickBuffer(style: TickSoundId, isAltBeat: Boolean): ShortArray {
        val totalSec = 0.052
        val notes = when (style) {
            TickSoundId.OFF -> emptyList()
            TickSoundId.MECHANICAL_WATCH -> listOf(
                // Pallet unlock impulse + jewel lock 3.8ms later + damped hairspring ping
                ToneNote(0.0, 0.015, if (isAltBeat) 1880.0 else 2340.0, if (isAltBeat) 880.0 else 1120.0, amp = 0.28, harmonic2 = 0.42),
                ToneNote(0.0038, 0.013, if (isAltBeat) 3350.0 else 3980.0, if (isAltBeat) 2600.0 else 3100.0, amp = 0.16),
                ToneNote(0.0, 0.010, if (isAltBeat) 420.0 else 510.0, amp = 0.14)
            )
            TickSoundId.QUARTZ_CHRONO -> listOf(
                ToneNote(0.0, 0.018, if (isAltBeat) 1480.0 else 1640.0, if (isAltBeat) 980.0 else 1090.0, amp = 0.28, harmonic2 = 0.24),
                ToneNote(0.002, 0.014, if (isAltBeat) 760.0 else 840.0, amp = 0.15)
            )
            TickSoundId.SOFT_WOOD -> listOf(
                ToneNote(0.0, 0.036, if (isAltBeat) 590.0 else 695.0, if (isAltBeat) 410.0 else 485.0, amp = 0.34, harmonic2 = 0.18),
                ToneNote(0.0, 0.016, if (isAltBeat) 1180.0 else 1390.0, amp = 0.12)
            )
            TickSoundId.DIGITAL_PIP -> listOf(
                ToneNote(0.0, 0.022, if (isAltBeat) 1080.0 else 1220.0, amp = 0.24)
            )
            TickSoundId.TACTILE_CLICK -> listOf(
                ToneNote(0.0, 0.013, if (isAltBeat) 2450.0 else 2920.0, 860.0, amp = 0.30, harmonic2 = 0.36),
                ToneNote(0.006, 0.010, 1780.0, 920.0, amp = 0.16)
            )
            TickSoundId.ANALOG_SUBTICK -> listOf(
                ToneNote(0.0, 0.028, if (isAltBeat) 720.0 else 940.0, if (isAltBeat) 490.0 else 660.0, amp = 0.28, harmonic2 = 0.22),
                ToneNote(0.003, 0.016, if (isAltBeat) 1420.0 else 1780.0, amp = 0.14)
            )
        }
        val basePcm = renderNotes(notes, totalSec = totalSec)
        if (style == TickSoundId.OFF) return basePcm
        return overlayEscapementTransients(basePcm, style, isAltBeat)
    }

    /**
     * Adds ultra-short damped impulse click bursts (deterministic seeded PRNG) so cached
     * SoundPool ticks sound like real mechanical watch escapements, quartz steps, and wood taps.
     */
    private fun overlayEscapementTransients(
        pcm: ShortArray,
        style: TickSoundId,
        isAltBeat: Boolean
    ): ShortArray {
        val out = pcm.copyOf()
        val (primaryGain, primaryLenMs, lpAlpha, doubleImpulseGain) = when (style) {
            TickSoundId.MECHANICAL_WATCH -> listOf(0.42, 7.5, if (isAltBeat) 0.42 else 0.52, 0.24)
            TickSoundId.QUARTZ_CHRONO -> listOf(0.32, 5.5, 0.44, 0.0)
            TickSoundId.SOFT_WOOD -> listOf(0.24, 9.0, 0.18, 0.0)
            TickSoundId.DIGITAL_PIP -> listOf(0.10, 3.0, 0.55, 0.0)
            TickSoundId.TACTILE_CLICK -> listOf(0.44, 6.0, 0.54, 0.22)
            TickSoundId.ANALOG_SUBTICK -> listOf(0.28, 8.5, 0.30, 0.0)
            TickSoundId.OFF -> return out
        }
        var seed = if (isAltBeat) 0x51A7BEEF else 0x2F6E2B1
        var prev = 0.0
        val primaryLen = ((primaryLenMs / 1000.0) * SAMPLE_RATE).toInt().coerceAtLeast(8)
        val secondOffset = ((0.0038) * SAMPLE_RATE).toInt()
        for (i in out.indices) {
            var impulse = 0.0
            if (i < primaryLen) {
                seed = seed * 1664525 + 1013904223
                val raw = ((seed ushr 16) and 0xFFFF) / 32768.0 - 1.0
                val filtered = prev + lpAlpha * (raw - prev)
                prev = filtered
                val env = exp(-i / (primaryLen * 0.22))
                impulse += (raw - filtered * 0.55) * env * primaryGain
            }
            if (doubleImpulseGain > 0.0 && i in secondOffset until (secondOffset + primaryLen)) {
                val j = i - secondOffset
                seed = seed * 1664525 + 1013904223
                val raw2 = ((seed ushr 16) and 0xFFFF) / 32768.0 - 1.0
                val env2 = exp(-j / (primaryLen * 0.20))
                impulse += raw2 * env2 * doubleImpulseGain
            }
            val mixed = (out[i] / Short.MAX_VALUE.toDouble()) + impulse
            out[i] = (mixed.coerceIn(-0.96, 0.96) * Short.MAX_VALUE).toInt().toShort()
        }
        return out
    }

    fun playSfx(kind: SfxKind, enabled: Boolean = true) {
        if (!enabled) return
        val key = "sfx_${kind.name}"
        scope.launch {
            playShortClip(key) { buildSfxBuffer(kind) }
        }
    }

    private fun buildSfxBuffer(kind: SfxKind): ShortArray {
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
        return renderNotes(notes, totalSec = dur)
    }

    private fun ensureSoundPoolLocked(): SoundPool {
        soundPool?.let { return it }
        val pool = SoundPool.Builder()
            .setMaxStreams(2)
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ASSISTANCE_SONIFICATION)
                    .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                    .build()
            )
            .build()
        pool.setOnLoadCompleteListener { sp, sampleId, status ->
            if (status == 0 && pendingSampleId == sampleId) {
                pendingSampleId = -1
                runCatching { sp.play(sampleId, 1f, 1f, 1, 0, 1f) }
            }
        }
        soundPool = pool
        return pool
    }

    private fun scheduleIdlePoolRelease() {
        idleReleaseJob?.cancel()
        idleReleaseJob = scope.launch {
            delay(4_500L)
            releaseSoundPoolOnly()
        }
    }

    private fun playShortClip(key: String, buildPcm: () -> ShortArray) {
        val ctx = appContext
        if (ctx == null) {
            val pcm = buildPcm()
            val durMs = ((pcm.size * 1000L) / SAMPLE_RATE).coerceAtLeast(50L)
            playPcmOneShot(pcm, isAlarm = false, autoReleaseAfterMs = durMs + 90L)
            return
        }

        val existingSampleId = loadedSampleIds[key]
        val poolSnapshot = soundPool
        if (existingSampleId != null && poolSnapshot != null && !loadingSampleKeys.contains(key)) {
            scheduleIdlePoolRelease()
            runCatching { poolSnapshot.play(existingSampleId, 1f, 1f, 1, 0, 1f) }
            return
        }

        val wavFile = File(File(ctx.cacheDir, "sp_sfx").apply { mkdirs() }, "$key.wav")
        if (!wavFile.exists() || wavFile.length() <= 44L) {
            writeWavFile(wavFile, buildPcm())
        }

        synchronized(poolLock) {
            val pool = ensureSoundPoolLocked()
            val cachedId = loadedSampleIds[key]
            if (cachedId != null && !loadingSampleKeys.contains(key)) {
                scheduleIdlePoolRelease()
                runCatching { pool.play(cachedId, 1f, 1f, 1, 0, 1f) }
                return
            }
            if (loadingSampleKeys.add(key)) {
                val sampleId = pool.load(wavFile.absolutePath, 1)
                pendingSampleId = sampleId
                loadedSampleIds[key] = sampleId
                loadingSampleKeys.remove(key)
            }
        }
        scheduleIdlePoolRelease()
    }

    private fun writeWavFile(file: File, pcm: ShortArray) {
        val dataBytes = pcm.size * 2
        val header = ByteBuffer.allocate(44).order(ByteOrder.LITTLE_ENDIAN).apply {
            put("RIFF".toByteArray(Charsets.US_ASCII))
            putInt(36 + dataBytes)
            put("WAVE".toByteArray(Charsets.US_ASCII))
            put("fmt ".toByteArray(Charsets.US_ASCII))
            putInt(16) // PCM chunk size
            putShort(1) // PCM format
            putShort(1) // Mono
            putInt(SAMPLE_RATE)
            putInt(SAMPLE_RATE * 2) // Byte rate
            putShort(2) // Block align
            putShort(16) // Bits per sample
            put("data".toByteArray(Charsets.US_ASCII))
            putInt(dataBytes)
        }.array()

        val sampleBytes = ByteArray(dataBytes)
        for (i in pcm.indices) {
            val v = pcm[i].toInt()
            sampleBytes[i * 2] = (v and 0xFF).toByte()
            sampleBytes[i * 2 + 1] = ((v ushr 8) and 0xFF).toByte()
        }

        runCatching {
            FileOutputStream(file).use { out ->
                out.write(header)
                out.write(sampleBytes)
            }
        }
    }

    fun previewAlarm(sound: AlarmSoundId) {
        stopAlarm()
        activeAlarmJob = scope.launch {
            val (pcm, durMs) = buildAlarmBuffer(sound)
            playPcmOneShot(pcm, isAlarm = true, autoReleaseAfterMs = durMs + 160L)
        }
    }

    fun startAlarmLoop(sound: AlarmSoundId) {
        stopAlarm()
        activeAlarmJob = scope.launch {
            try {
                val (pcm, durationMs) = buildAlarmBuffer(sound)
                val startedAt = System.currentTimeMillis()
                // Play up to 16 seconds automatically, or until user dismisses
                while (isActive && System.currentTimeMillis() - startedAt < 16_000L) {
                    playPcmOneShot(pcm, isAlarm = true, autoReleaseAfterMs = durationMs + 120L)
                    delay((durationMs + 280L).coerceAtLeast(700L))
                }
            } finally {
                releaseAlarmTrackOnly()
            }
        }
    }

    fun stopAlarm() {
        activeAlarmJob?.cancel()
        activeAlarmJob = null
        releaseAlarmTrackOnly()
    }

    /**
     * Releases all cached audio HAL sessions when the app goes to background (ON_STOP) so idle drain drops to 0%.
     */
    fun releaseTransientAudio() {
        stopAlarm()
        sfxReleaseJob?.cancel()
        sfxReleaseJob = null
        releaseSfxTrackOnly()
        releaseSoundPoolOnly()
    }

    private fun releaseSoundPoolOnly() {
        idleReleaseJob?.cancel()
        idleReleaseJob = null
        synchronized(poolLock) {
            pendingSampleId = -1
            loadedSampleKeysSafeClear()
            runCatching { soundPool?.release() }
            soundPool = null
        }
    }

    private fun loadedSampleKeysSafeClear() {
        loadedSampleIds.clear()
        loadingSampleKeys.clear()
    }

    private fun releaseSfxTrackOnly() {
        runCatching {
            activeSfxTrack?.let { tr ->
                if (tr.playState == AudioTrack.PLAYSTATE_PLAYING) tr.stop()
                tr.release()
            }
        }
        activeSfxTrack = null
    }

    private fun releaseAlarmTrackOnly() {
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

    private fun playPcmOneShot(pcm: ShortArray, isAlarm: Boolean, autoReleaseAfterMs: Long) {
        val byteCount = pcm.size * 2
        val usage = if (isAlarm) AudioAttributes.USAGE_ALARM else AudioAttributes.USAGE_ASSISTANCE_SONIFICATION
        runCatching {
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(usage)
                        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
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
                releaseAlarmTrackOnly()
                activeAlarmTrack = track
            } else {
                sfxReleaseJob?.cancel()
                releaseSfxTrackOnly()
                activeSfxTrack = track
            }

            track.write(pcm, 0, pcm.size)
            track.play()

            if (!isAlarm) {
                sfxReleaseJob = scope.launch {
                    delay(autoReleaseAfterMs)
                    if (activeSfxTrack === track) {
                        releaseSfxTrackOnly()
                    }
                }
            } else if (autoReleaseAfterMs > 0L) {
                scope.launch {
                    delay(autoReleaseAfterMs)
                    if (activeAlarmTrack === track) {
                        releaseAlarmTrackOnly()
                    }
                }
            }
        }
    }
}
