package com.pacelog.fitness.domain

import androidx.compose.runtime.Immutable
import com.pacelog.fitness.data.ActivityLevel
import com.pacelog.fitness.data.BiologicalSex
import java.util.Locale
import kotlin.math.pow
import kotlin.math.roundToInt

@Immutable
data class SplitRow(
    val label: String,
    val meters: Int,
    val timeSeconds: Double
)

@Immutable
data class RacePredictionRow(
    val label: String,
    val distanceKm: Double,
    val predictedSeconds: Double
)

@Immutable
data class PaceAnalysisResult(
    val distanceMeters: Double,
    val durationSeconds: Double,
    val speedKmh: Double,
    val paceSecPerKm: Double,
    val paceSecPerMile: Double,
    val lap400mSec: Double,
    val cutoff1600mSec: Double,
    val deltaFrom759Sec: Double,
    val passes1600mCutoff: Boolean,
    val splits: List<SplitRow>,
    val predictions: List<RacePredictionRow>
)

enum class CalorieGoalMode(val label: String, val deltaKcal: Int) {
    FAT_LOSS("Fat Loss (-450)", -450),
    LEAN_CUT("Lean Cut (-250)", -250),
    MAINTENANCE("Maintain", 0),
    LEAN_GAIN("Lean Gain (+250)", 250)
}

@Immutable
data class MacroPlanResult(
    val bmrKcal: Int,
    val tdeeKcal: Int,
    val targetKcal: Int,
    val deltaKcal: Int,
    val proteinGrams: Int,
    val carbsGrams: Int,
    val fatGrams: Int,
    val proteinPct: Int,
    val carbsPct: Int,
    val fatPct: Int,
    val hydrationLiters: Double
)

@Immutable
data class HeartRateZone(
    val zone: Int,
    val name: String,
    val intensityLabel: String,
    val minBpm: Int,
    val maxBpm: Int,
    val benefit: String
)

@Immutable
data class HeartRateAnalysis(
    val maxHrBpm: Int,
    val restingHrBpm: Int,
    val hrrBpm: Int,
    val zones: List<HeartRateZone>
)

@Immutable
data class StrengthLoadRow(
    val pct: Int,
    val approxReps: String,
    val weightKg: Double
)

@Immutable
data class Strength1RmResult(
    val estimated1RmKg: Double,
    val loads: List<StrengthLoadRow>
)

@Immutable
data class PasswordStrengthInfo(
    val score: Int, // 0 empty, 1 weak, 2 fair, 3 strong
    val label: String,
    val fraction: Float
)

object FitnessTools {

    fun formatMmSs(totalSeconds: Double, withTenths: Boolean = false): String {
        if (!totalSeconds.isFinite() || totalSeconds <= 0.0) {
            return if (withTenths) "0:00.0" else "0:00"
        }
        if (withTenths) {
            val tenthsTotal = (totalSeconds * 10.0).roundToInt()
            val tenths = tenthsTotal % 10
            val secsTotal = tenthsTotal / 10
            val h = secsTotal / 3600
            val m = (secsTotal % 3600) / 60
            val s = secsTotal % 60
            return if (h > 0) {
                String.format(Locale.US, "%d:%02d:%02d", h, m, s)
            } else {
                String.format(Locale.US, "%d:%02d.%d", m, s, tenths)
            }
        }
        val rounded = totalSeconds.roundToInt()
        val h = rounded / 3600
        val m = (rounded % 3600) / 60
        val s = rounded % 60
        return if (h > 0) {
            String.format(Locale.US, "%d:%02d:%02d", h, m, s)
        } else {
            String.format(Locale.US, "%d:%02d", m, s)
        }
    }

    fun analyzePace(distanceMeters: Double, durationSeconds: Double): PaceAnalysisResult {
        val safeDistM = distanceMeters.coerceIn(100.0, 100_000.0)
        val safeDurSec = durationSeconds.coerceIn(10.0, 36_000.0)
        val distKm = safeDistM / 1000.0
        val paceSecPerKm = safeDurSec / distKm
        val speedKmh = (distKm / safeDurSec) * 3600.0
        val paceSecPerMile = paceSecPerKm * 1.609344
        val lap400mSec = paceSecPerKm * 0.4
        val cutoff1600mSec = paceSecPerKm * 1.6
        val deltaFrom759Sec = cutoff1600mSec - 479.0

        val splits = listOf(
            SplitRow("100 m", 100, paceSecPerKm * 0.1),
            SplitRow("200 m", 200, paceSecPerKm * 0.2),
            SplitRow("400 m (1 Lap)", 400, lap400mSec),
            SplitRow("800 m (2 Laps)", 800, paceSecPerKm * 0.8),
            SplitRow("1,200 m (3 Laps)", 1200, paceSecPerKm * 1.2),
            SplitRow("1,600 m (4 Laps)", 1600, cutoff1600mSec)
        )

        val raceDistances = listOf(
            "1.0 km" to 1.0,
            "1.6 km Test" to 1.6,
            "3.0 km" to 3.0,
            "5.0 km" to 5.0,
            "10.0 km" to 10.0
        )

        val predictions = raceDistances.map { (lbl, dKm) ->
            RacePredictionRow(
                label = lbl,
                distanceKm = dKm,
                predictedSeconds = safeDurSec * (dKm / distKm).pow(1.06)
            )
        }

        return PaceAnalysisResult(
            distanceMeters = safeDistM,
            durationSeconds = safeDurSec,
            speedKmh = speedKmh,
            paceSecPerKm = paceSecPerKm,
            paceSecPerMile = paceSecPerMile,
            lap400mSec = lap400mSec,
            cutoff1600mSec = cutoff1600mSec,
            deltaFrom759Sec = deltaFrom759Sec,
            passes1600mCutoff = cutoff1600mSec <= 479.5,
            splits = splits,
            predictions = predictions
        )
    }

    fun calculateMacroPlan(
        ageYears: Int,
        sex: BiologicalSex,
        weightKg: Double,
        heightCm: Double,
        activityLevel: ActivityLevel,
        goalMode: CalorieGoalMode
    ): MacroPlanResult {
        val age = ageYears.coerceIn(10, 95)
        val w = weightKg.coerceIn(25.0, 300.0)
        val h = heightCm.coerceIn(80.0, 250.0)
        val sexOffset = if (sex == BiologicalSex.FEMALE) -161.0 else 5.0
        val bmrKcal = (10.0 * w + 6.25 * h - 5.0 * age + sexOffset).roundToInt()
        val tdeeKcal = (bmrKcal * activityLevel.multiplier).roundToInt()
        val deltaKcal = goalMode.deltaKcal
        val targetKcal = (tdeeKcal + deltaKcal).coerceAtLeast(1200)

        val (pPct, cPct, fPct) = when (goalMode) {
            CalorieGoalMode.FAT_LOSS -> Triple(32, 40, 28)
            CalorieGoalMode.LEAN_CUT -> Triple(30, 43, 27)
            CalorieGoalMode.MAINTENANCE -> Triple(25, 48, 27)
            CalorieGoalMode.LEAN_GAIN -> Triple(28, 49, 23)
        }

        val proteinGrams = ((targetKcal * (pPct / 100.0)) / 4.0).roundToInt()
        val carbsGrams = ((targetKcal * (cPct / 100.0)) / 4.0).roundToInt()
        val fatGrams = ((targetKcal * (fPct / 100.0)) / 9.0).roundToInt()
        val extraHydration = when (activityLevel) {
            ActivityLevel.ATHLETE -> 0.8
            ActivityLevel.ACTIVE -> 0.5
            else -> 0.25
        }
        val hydrationLiters = ((w * 0.033 + extraHydration) * 10.0).roundToInt() / 10.0

        return MacroPlanResult(
            bmrKcal = bmrKcal,
            tdeeKcal = tdeeKcal,
            targetKcal = targetKcal,
            deltaKcal = deltaKcal,
            proteinGrams = proteinGrams,
            carbsGrams = carbsGrams,
            fatGrams = fatGrams,
            proteinPct = pPct,
            carbsPct = cPct,
            fatPct = fPct,
            hydrationLiters = hydrationLiters
        )
    }

    fun calculateHeartRateZones(ageYears: Int, restingHrBpm: Int): HeartRateAnalysis {
        val age = ageYears.coerceIn(10, 95)
        val rhr = restingHrBpm.coerceIn(35, 120)
        val maxHr = (208.0 - 0.7 * age).roundToInt().coerceAtLeast(rhr + 40)
        val hrr = maxHr - rhr

        val specs = listOf(
            Triple(1, "Recovery", 0.50 to 0.60) to "Warm-up, blood flow, cooldown",
            Triple(2, "Aerobic Base", 0.60 to 0.70) to "Fat oxidation & endurance stamina",
            Triple(3, "Tempo", 0.70 to 0.80) to "Steady cardio capacity & rhythm",
            Triple(4, "Threshold", 0.80 to 0.90) to "1.6 km race pace & lactate clearance",
            Triple(5, "VO2 Max", 0.90 to 1.00) to "Peak speed intervals & maximal power"
        )

        val zones = specs.map { (meta, benefit) ->
            val (zNum, name, bounds) = meta
            val (lo, hi) = bounds
            HeartRateZone(
                zone = zNum,
                name = name,
                intensityLabel = "${(lo * 100).roundToInt()}–${(hi * 100).roundToInt()}%",
                minBpm = (rhr + hrr * lo).roundToInt(),
                maxBpm = (rhr + hrr * hi).roundToInt(),
                benefit = benefit
            )
        }

        return HeartRateAnalysis(
            maxHrBpm = maxHr,
            restingHrBpm = rhr,
            hrrBpm = hrr,
            zones = zones
        )
    }

    fun calculateStrength1Rm(weightKg: Double, reps: Int): Strength1RmResult {
        val w = weightKg.coerceIn(1.0, 500.0)
        val r = reps.coerceIn(1, 20)
        val raw1Rm = if (r == 1) w else w * (1.0 + r / 30.0)
        val est1Rm = (raw1Rm * 10.0).roundToInt() / 10.0

        val pctSpecs = listOf(
            100 to "1 rep",
            95 to "2 reps",
            90 to "4 reps",
            85 to "6 reps",
            80 to "8 reps",
            75 to "10 reps",
            70 to "12 reps",
            65 to "15 reps"
        )

        return Strength1RmResult(
            estimated1RmKg = est1Rm,
            loads = pctSpecs.map { (pct, repLabel) ->
                val roundedHalf = ((est1Rm * (pct / 100.0)) * 2.0).roundToInt() / 2.0
                StrengthLoadRow(pct = pct, approxReps = repLabel, weightKg = roundedHalf)
            }
        )
    }

    fun evaluatePasswordStrength(password: String): PasswordStrengthInfo {
        if (password.isEmpty()) return PasswordStrengthInfo(0, "Enter password", 0f)
        if (password.length < 4) return PasswordStrengthInfo(1, "Too short (min 4 chars)", 0.25f)
        var points = 1
        if (password.length >= 8) points += 1
        if (password.any { it.isDigit() } && password.any { it.isLetter() }) points += 1
        if (password.any { !it.isLetterOrDigit() } || (password.any { it.isLowerCase() } && password.any { it.isUpperCase() })) {
            points += 1
        }
        return when {
            points <= 1 -> PasswordStrengthInfo(1, "Weak · add numbers or length", 0.38f)
            points == 2 -> PasswordStrengthInfo(2, "Fair · solid local lock", 0.68f)
            else -> PasswordStrengthInfo(3, "Strong", 1.0f)
        }
    }
}
