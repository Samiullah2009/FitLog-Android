package com.pacelog.fitness.domain

import androidx.compose.runtime.Immutable
import com.pacelog.fitness.data.ActivityLevel
import com.pacelog.fitness.data.BiologicalSex
import java.util.Locale
import kotlin.math.exp
import kotlin.math.log10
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

    @Immutable
    data class Vo2MaxResult(
        val vo2Max: Double,
        val category: String,
        val fitnessAgeYears: Int,
        val easyPaceSecKm: Int,
        val tempoPaceSecKm: Int,
        val intervalPaceSecKm: Int,
        val predicted1600mSec: Int
    )

    fun estimateVo2Max(
        distanceMeters: Double,
        durationSeconds: Double,
        ageYears: Int,
        sex: BiologicalSex
    ): Vo2MaxResult {
        val distM = distanceMeters.coerceIn(400.0, 25_000.0)
        val durMin = (durationSeconds / 60.0).coerceIn(1.5, 180.0)
        val age = ageYears.coerceIn(12, 90)

        val v = distM / durMin
        val vo2Cost = -4.6 + 0.182258 * v + 0.000104 * v * v
        val pctVo2Max = 0.8 + 0.1894393 * exp(-0.012778 * durMin) + 0.2989558 * exp(-0.1932605 * durMin)
        val rawVo2 = (vo2Cost / pctVo2Max.coerceAtLeast(0.5)).coerceIn(20.0, 85.0)
        val vo2Max = (rawVo2 * 10.0).roundToInt() / 10.0

        val male = sex == BiologicalSex.MALE
        val category = when {
            vo2Max >= (if (male) 56.0 else 50.0) -> "Superior"
            vo2Max >= (if (male) 49.0 else 43.0) -> "Excellent"
            vo2Max >= (if (male) 42.0 else 36.0) -> "Good"
            vo2Max >= (if (male) 35.0 else 30.0) -> "Fair"
            else -> "Developing"
        }

        val baselineAvg = ((if (male) 48.0 else 41.0) - (age - 20) * 0.35).coerceAtLeast(28.0)
        val fitnessAge = (age - (vo2Max - baselineAvg) * 0.65).roundToInt().coerceIn(16, 80)

        val paceSecKmBase = (durMin * 60.0) / (distM / 1000.0)
        return Vo2MaxResult(
            vo2Max = vo2Max,
            category = category,
            fitnessAgeYears = fitnessAge,
            easyPaceSecKm = (paceSecKmBase * 1.24).roundToInt(),
            tempoPaceSecKm = (paceSecKmBase * 1.07).roundToInt(),
            intervalPaceSecKm = (paceSecKmBase * 0.94).roundToInt(),
            predicted1600mSec = ((durMin * 60.0) * (1600.0 / distM).pow(1.06)).roundToInt()
        )
    }

    @Immutable
    data class HiitPlanSummary(
        val totalSeconds: Int,
        val workSecondsTotal: Int,
        val restSecondsTotal: Int,
        val estimatedKcalMin: Int,
        val estimatedKcalMax: Int
    )

    fun computeHiitPlan(
        warmupSec: Int,
        workSec: Int,
        restSec: Int,
        rounds: Int,
        cooldownSec: Int,
        weightKg: Double
    ): HiitPlanSummary {
        val warmup = warmupSec.coerceIn(0, 1800)
        val work = workSec.coerceIn(5, 600)
        val rest = restSec.coerceIn(0, 600)
        val r = rounds.coerceIn(1, 50)
        val cooldown = cooldownSec.coerceIn(0, 1800)
        val w = weightKg.coerceIn(30.0, 250.0)

        val workTotal = work * r
        val restTotal = rest * (r - 1).coerceAtLeast(0)
        val total = warmup + workTotal + restTotal + cooldown

        val kcalMin = (((warmup + cooldown) / 3600.0) * 3.5 * w +
            (workTotal / 3600.0) * 8.2 * w +
            (restTotal / 3600.0) * 2.5 * w).roundToInt().coerceAtLeast(1)
        val kcalMax = (((warmup + cooldown) / 3600.0) * 4.5 * w +
            (workTotal / 3600.0) * 11.2 * w +
            (restTotal / 3600.0) * 3.5 * w).roundToInt().coerceAtLeast(kcalMin.coerceAtLeast(2))

        return HiitPlanSummary(
            totalSeconds = total,
            workSecondsTotal = workTotal,
            restSecondsTotal = restTotal,
            estimatedKcalMin = kcalMin,
            estimatedKcalMax = kcalMax
        )
    }

    enum class ClimateMode(val label: String) {
        COOL("Cool (<15°C)"),
        MODERATE("Moderate"),
        HOT("Hot / Humid")
    }

    @Immutable
    data class BodyAndHydrationResult(
        val navyBodyFatPct: Double?,
        val leanMassKg: Double?,
        val fatMassKg: Double?,
        val idealWeightMinKg: Double,
        val idealWeightMaxKg: Double,
        val sweatLossLiters: Double,
        val recommendedIntakeLiters: Double,
        val sodiumMg: Int
    )

    fun computeBodyAndHydration(
        weightKg: Double,
        heightCm: Double,
        sex: BiologicalSex,
        waistCm: Double,
        neckCm: Double,
        hipCm: Double,
        sessionMinutes: Int,
        climate: ClimateMode
    ): BodyAndHydrationResult {
        val w = weightKg.coerceIn(25.0, 300.0)
        val h = heightCm.coerceIn(100.0, 240.0)
        val mins = sessionMinutes.coerceIn(10, 360)

        var bf: Double? = null
        if (waistCm > 40.0 && neckCm > 20.0) {
            if (sex == BiologicalSex.MALE && waistCm > neckCm) {
                val raw = 495.0 / (1.0324 - 0.19077 * log10(waistCm - neckCm) + 0.15456 * log10(h)) - 450.0
                if (raw.isFinite() && raw in 2.0..65.0) bf = (raw * 10.0).roundToInt() / 10.0
            } else if (sex == BiologicalSex.FEMALE && hipCm > 40.0 && waistCm + hipCm > neckCm) {
                val raw = 495.0 / (1.29579 - 0.35004 * log10(waistCm + hipCm - neckCm) + 0.221 * log10(h)) - 450.0
                if (raw.isFinite() && raw in 5.0..65.0) bf = (raw * 10.0).roundToInt() / 10.0
            }
        }

        val fatMass = bf?.let { ((w * it / 100.0) * 10.0).roundToInt() / 10.0 }
        val leanMass = fatMass?.let { ((w - it) * 10.0).roundToInt() / 10.0 }

        val hM = h / 100.0
        val idealMin = (18.5 * hM * hM * 10.0).roundToInt() / 10.0
        val idealMax = (24.9 * hM * hM * 10.0).roundToInt() / 10.0

        val climateRate = when (climate) {
            ClimateMode.HOT -> 1.15
            ClimateMode.MODERATE -> 0.85
            ClimateMode.COOL -> 0.60
        }
        val weightScale = w / 70.0
        val sweatLoss = ((mins / 60.0) * climateRate * weightScale * 100.0).roundToInt() / 100.0
        val intake = (sweatLoss * 1.15 * 100.0).roundToInt() / 100.0
        val sodium = (sweatLoss * (if (climate == ClimateMode.HOT) 920.0 else 680.0)).roundToInt()

        return BodyAndHydrationResult(
            navyBodyFatPct = bf,
            leanMassKg = leanMass,
            fatMassKg = fatMass,
            idealWeightMinKg = idealMin,
            idealWeightMaxKg = idealMax,
            sweatLossLiters = sweatLoss,
            recommendedIntakeLiters = intake,
            sodiumMg = sodium
        )
    }

    @Immutable
    data class TrainingReadinessResult(
        val acuteLoad7d: Int,
        val chronicWeeklyLoad28d: Int,
        val acwrRatio: Double,
        val acwrZone: String,
        val readinessScore: Int,
        val recoveryLabel: String,
        val recommendation: String
    )

    fun computeTrainingReadiness(
        workouts: List<com.pacelog.fitness.data.WorkoutEntity>,
        weightKg: Double,
        restingHrBpm: Int,
        baselineHrBpm: Int,
        sleepHours: Double,
        sorenessLevel: Int,
        today: java.time.LocalDate = java.time.LocalDate.now()
    ): TrainingReadinessResult {
        val start7 = today.minusDays(6).toString()
        val start28 = today.minusDays(27).toString()
        val endStr = today.toString()

        var acute7 = 0
        var load28 = 0
        for (w in workouts) {
            if (w.date < start28 || w.date > endStr) continue
            val t = FitnessCalculations.computeDayTotals(w, weightKg)
            val dayLoad = (t.totalOutdoorDistanceKm * 12.0 + t.totalPushups * 0.45 + t.totalGymSets * 3.5).roundToInt()
            load28 += dayLoad
            if (w.date >= start7) acute7 += dayLoad
        }

        val chronicWeekly = (load28 / 4.0).roundToInt().coerceAtLeast(10)
        val rawRatio = if (load28 > 0) acute7.toDouble() / chronicWeekly.toDouble() else 1.0
        val acwrRatio = ((rawRatio.coerceIn(0.2, 2.5)) * 100.0).roundToInt() / 100.0

        val acwrZone = when {
            acwrRatio < 0.75 -> "Under-trained"
            acwrRatio <= 1.30 -> "Optimal Sweet Spot"
            acwrRatio <= 1.55 -> "High Build"
            else -> "Overreaching"
        }

        val hrDiff = (restingHrBpm - baselineHrBpm).coerceAtLeast(0)
        val sleepBonus = ((sleepHours - 7.0) * 6.0).coerceIn(-18.0, 12.0)
        val sorenessPenalty = ((sorenessLevel - 1) * 7.0).coerceAtLeast(0.0)
        val acwrPenalty = when {
            acwrRatio > 1.50 -> 20.0
            acwrRatio > 1.30 -> 8.0
            acwrRatio < 0.65 -> 6.0
            else -> 0.0
        }

        val readinessScore = (86.0 + sleepBonus - sorenessPenalty - hrDiff * 1.8 - acwrPenalty)
            .roundToInt()
            .coerceIn(18, 100)

        val recoveryLabel = when {
            readinessScore >= 80 -> "Prime · Green Light"
            readinessScore >= 60 -> "Moderate · Controlled"
            else -> "Fatigued · Prioritize Rest"
        }

        val recommendation = when {
            readinessScore >= 80 -> "Clears target 1.6 km pace repeats or HIIT work with full recovery margin."
            readinessScore >= 60 -> "Hold aerobic base pace (3:2 breathing) and skip max-effort sprints today."
            else -> "Schedule active recovery walk, calf mobility, extra hydration, and 8+ hours sleep."
        }

        return TrainingReadinessResult(
            acuteLoad7d = acute7,
            chronicWeeklyLoad28d = chronicWeekly,
            acwrRatio = acwrRatio,
            acwrZone = acwrZone,
            readinessScore = readinessScore,
            recoveryLabel = recoveryLabel,
            recommendation = recommendation
        )
    }

    @Immutable
    data class CadenceAnalysisResult(
        val spm: Int,
        val strideLengthCm: Int,
        val speedKmh: Double,
        val paceSecPerKm: Double,
        val lap400mSec: Double,
        val time1600mSec: Double,
        val passes1600mCutoff: Boolean,
        val stepIntervalMs: Long,
        val breath32CycleSec: Double,
        val breath21CycleSec: Double
    )

    fun computeCadenceAnalysis(spm: Int, strideLengthCm: Int): CadenceAnalysisResult {
        val safeSpm = spm.coerceIn(120, 220)
        val safeStride = strideLengthCm.coerceIn(50, 190)
        val speedMPerMin = safeSpm * (safeStride / 100.0)
        val speedKmh = ((speedMPerMin * 60.0 / 1000.0) * 100.0).roundToInt() / 100.0
        val paceSecPerKm = 60_000.0 / speedMPerMin.coerceAtLeast(1.0)
        val lap400 = paceSecPerKm * 0.4
        val time1600 = paceSecPerKm * 1.6
        val intervalMs = (60_000.0 / safeSpm).roundToInt().toLong()
        val breath32 = ((5.0 * 60.0 / safeSpm) * 10.0).roundToInt() / 10.0
        val breath21 = ((3.0 * 60.0 / safeSpm) * 10.0).roundToInt() / 10.0

        return CadenceAnalysisResult(
            spm = safeSpm,
            strideLengthCm = safeStride,
            speedKmh = speedKmh,
            paceSecPerKm = paceSecPerKm,
            lap400mSec = lap400,
            time1600mSec = time1600,
            passes1600mCutoff = time1600 <= 479.5,
            stepIntervalMs = intervalMs,
            breath32CycleSec = breath32,
            breath21CycleSec = breath21
        )
    }
}

