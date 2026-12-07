package com.pacelog.fitness.domain

import androidx.compose.runtime.Immutable
import com.pacelog.fitness.data.BiologicalSex
import com.pacelog.fitness.data.DistanceUnit
import com.pacelog.fitness.data.DurationUnit
import com.pacelog.fitness.data.GymExerciseEntry
import com.pacelog.fitness.data.GymExerciseType
import com.pacelog.fitness.data.GymMeasurementType
import com.pacelog.fitness.data.OutdoorActivityEntry
import com.pacelog.fitness.data.OutdoorActivityType
import com.pacelog.fitness.data.UserProfileEntity
import com.pacelog.fitness.data.WorkoutEntity
import com.pacelog.fitness.data.migrateLegacyWorkout
import java.time.LocalDate
import java.time.temporal.ChronoUnit
import java.util.Locale
import kotlin.math.log10
import kotlin.math.roundToInt

@Immutable
data class CalorieRange(
    val minKcal: Int,
    val maxKcal: Int
) {
    fun format(): String = "$minKcal–$maxKcal kcal"
}

@Immutable
data class ProfileBiometricsSummary(
    val ageYears: Int,
    val bmrKcal: Int,
    val tdeeKcal: Int,
    val dailyWaterLiters: Double,
    val waistToHeightRatio: Double?,
    val bodyFatPercent: Double?,
    val targetWeightDeltaKg: Double?
)

@Immutable
data class DayTotals(
    val outdoorEntriesCount: Int,
    val cyclingKm: Double,
    val cyclingTimeMin: Double,
    val walkingDistanceM: Double,
    val walkingTimeMin: Double,
    val walkingPaceMinPerKm: Double?,
    val joggingDistanceM: Double,
    val joggingTimeMin: Double,
    val joggingPaceMinPerKm: Double?,
    val runningDistanceM: Double,
    val runningTimeMin: Double,
    val runningPaceMinPerKm: Double?,
    val runningSpeedKmh: Double?,
    val totalOutdoorDistanceKm: Double,
    val totalOutdoorTimeMin: Double,
    val gymEntriesCount: Int,
    val totalGymSets: Int,
    val inclinedReps: Int,
    val kneeReps: Int,
    val totalPushups: Int,
    val plankSets: Int,
    val plankSeconds: Int,
    val normalHangSets: Int,
    val normalHangSeconds: Int,
    val wideHangSets: Int,
    val wideHangSeconds: Int,
    val totalGymReps: Int,
    val totalGymHoldSeconds: Int,
    val outdoorCalories: CalorieRange = CalorieRange(0, 0),
    val gymCalories: CalorieRange = CalorieRange(0, 0),
    val totalCalories: CalorieRange = CalorieRange(0, 0)
)

enum class ReportPeriod(val label: String) {
    LAST_3("Last 3d"),
    LAST_5("Last 5d"),
    LAST_10("Last 10d"),
    LAST_15("Last 15d"),
    LAST_20("Last 20d"),
    LAST_30("Last 30d"),
    WEEKLY("Weekly"),
    MONTHLY("Monthly"),
    CUSTOM("Custom")
}

@Immutable
data class ReportSummary(
    val startDate: String,
    val endDate: String,
    val calendarDays: Int,
    val recordedDays: Int,
    val totalCyclingKm: Double,
    val avgCyclingKmPerRecordedDay: Double,
    val totalWalkingDistanceM: Double,
    val avgWalkingDistanceMPerRecordedDay: Double,
    val totalWalkingTimeMin: Double,
    val avgWalkingTimeMinPerRecordedDay: Double,
    val totalJoggingDistanceM: Double,
    val avgJoggingDistanceMPerRecordedDay: Double,
    val totalJoggingTimeMin: Double,
    val avgJoggingTimeMinPerRecordedDay: Double,
    val totalRunningDistanceM: Double,
    val avgRunningDistanceMPerRecordedDay: Double,
    val totalRunningTimeMin: Double,
    val avgRunningTimeMinPerRecordedDay: Double,
    val totalOutdoorDistanceKm: Double,
    val totalOutdoorTimeMin: Double,
    val totalInclinedPushups: Int,
    val avgInclinedPushupsPerRecordedDay: Double,
    val totalKneePushups: Int,
    val avgKneePushupsPerRecordedDay: Double,
    val totalPlankSets: Int,
    val totalPlankSeconds: Int,
    val totalNormalHangSets: Int,
    val totalNormalHangSeconds: Int,
    val totalWideHangSets: Int,
    val totalWideHangSeconds: Int,
    val totalGymSets: Int,
    val totalCaloriesMin: Int = 0,
    val totalCaloriesMax: Int = 0,
    val avgCaloriesMinPerRecordedDay: Int = 0,
    val avgCaloriesMaxPerRecordedDay: Int = 0,
    val bestCaloriesDayMax: Int = 0,
    val bestCyclingKm: Double,
    val bestWalkingDistanceM: Double,
    val bestRunningDistanceM: Double,
    val highestPushupsInDay: Int,
    val bestPlankSecondsInDay: Int,
    val filteredWorkouts: List<WorkoutEntity>
)

object FitnessCalculations {

    /**
     * Compendium of Physical Activities MET calorie equation:
     * kcal = MET * 3.5 * weightKg / 200.0 * durationMin
     * Returns physiological [min, max] kcal range per individual outdoor entry.
     */
    fun estimateOutdoorEntryCalories(entry: OutdoorActivityEntry, weightKg: Double): CalorieRange {
        val w = weightKg.coerceIn(25.0, 250.0)
        val distKm = entry.totalDistanceKm().coerceAtLeast(0.0)
        val durMin = entry.totalDurationMinutes().coerceAtLeast(0.0)

        return when (entry.type) {
            OutdoorActivityType.CYCLING -> {
                if (distKm <= 0.0) return CalorieRange(0, 0)
                // Distance-based cycling range (recreational ~14 km/h MET 4.8 to vigorous ~21 km/h MET 8.5)
                val minK = (distKm * w * 0.34).roundToInt().coerceAtLeast(1)
                val maxK = (distKm * w * 0.50).roundToInt().coerceAtLeast(minK)
                CalorieRange(minK, maxK)
            }
            OutdoorActivityType.WALKING -> {
                if (distKm <= 0.0 && durMin <= 0.0) return CalorieRange(0, 0)
                if (durMin > 0.0 && distKm > 0.0) {
                    val speedKmh = distKm / (durMin / 60.0)
                    val (metMin, metMax) = when {
                        speedKmh < 3.2 -> 2.3 to 2.8
                        speedKmh < 4.5 -> 3.0 to 3.6
                        speedKmh < 5.6 -> 3.8 to 4.4
                        speedKmh < 6.8 -> 4.8 to 5.6
                        else -> 6.0 to 7.0
                    }
                    val minK = (metMin * 3.5 * w / 200.0 * durMin).roundToInt().coerceAtLeast(1)
                    val maxK = (metMax * 3.5 * w / 200.0 * durMin).roundToInt().coerceAtLeast(minK)
                    CalorieRange(minK, maxK)
                } else if (durMin > 0.0) {
                    val minK = (3.0 * 3.5 * w / 200.0 * durMin).roundToInt().coerceAtLeast(1)
                    val maxK = (4.3 * 3.5 * w / 200.0 * durMin).roundToInt().coerceAtLeast(minK)
                    CalorieRange(minK, maxK)
                } else {
                    val minK = (distKm * w * 0.48).roundToInt().coerceAtLeast(1)
                    val maxK = (distKm * w * 0.65).roundToInt().coerceAtLeast(minK)
                    CalorieRange(minK, maxK)
                }
            }
            OutdoorActivityType.JOGGING -> {
                if (distKm <= 0.0 && durMin <= 0.0) return CalorieRange(0, 0)
                if (durMin > 0.0 && distKm > 0.0) {
                    val speedKmh = distKm / (durMin / 60.0)
                    val (metMin, metMax) = when {
                        speedKmh < 7.0 -> 6.0 to 7.0
                        speedKmh < 8.5 -> 7.5 to 8.8
                        else -> 8.8 to 9.8
                    }
                    val minK = (metMin * 3.5 * w / 200.0 * durMin).roundToInt().coerceAtLeast(1)
                    val maxK = (metMax * 3.5 * w / 200.0 * durMin).roundToInt().coerceAtLeast(minK)
                    CalorieRange(minK, maxK)
                } else if (durMin > 0.0) {
                    val minK = (6.8 * 3.5 * w / 200.0 * durMin).roundToInt().coerceAtLeast(1)
                    val maxK = (8.3 * 3.5 * w / 200.0 * durMin).roundToInt().coerceAtLeast(minK)
                    CalorieRange(minK, maxK)
                } else {
                    val minK = (distKm * w * 0.85).roundToInt().coerceAtLeast(1)
                    val maxK = (distKm * w * 1.02).roundToInt().coerceAtLeast(minK)
                    CalorieRange(minK, maxK)
                }
            }
            OutdoorActivityType.RUNNING -> {
                if (distKm <= 0.0 && durMin <= 0.0) return CalorieRange(0, 0)
                if (durMin > 0.0 && distKm > 0.0) {
                    val speedKmh = distKm / (durMin / 60.0)
                    val (metMin, metMax) = when {
                        speedKmh < 9.0 -> 8.3 to 9.3
                        speedKmh < 10.8 -> 9.8 to 10.8
                        speedKmh < 12.2 -> 11.0 to 12.0
                        speedKmh < 13.8 -> 11.8 to 13.0
                        speedKmh < 16.0 -> 13.3 to 14.8
                        else -> 15.5 to 17.5
                    }
                    val minK = (metMin * 3.5 * w / 200.0 * durMin).roundToInt().coerceAtLeast(1)
                    val maxK = (metMax * 3.5 * w / 200.0 * durMin).roundToInt().coerceAtLeast(minK)
                    CalorieRange(minK, maxK)
                } else if (durMin > 0.0) {
                    val minK = (9.5 * 3.5 * w / 200.0 * durMin).roundToInt().coerceAtLeast(1)
                    val maxK = (11.5 * 3.5 * w / 200.0 * durMin).roundToInt().coerceAtLeast(minK)
                    CalorieRange(minK, maxK)
                } else {
                    val minK = (distKm * w * 0.95).roundToInt().coerceAtLeast(1)
                    val maxK = (distKm * w * 1.12).roundToInt().coerceAtLeast(minK)
                    CalorieRange(minK, maxK)
                }
            }
        }
    }

    fun estimateGymEntryCalories(entry: GymExerciseEntry, weightKg: Double): CalorieRange {
        val w = weightKg.coerceIn(25.0, 250.0)
        val total = entry.sets.sum().coerceAtLeast(0)
        if (total <= 0) return CalorieRange(0, 0)
        val scale = w / 70.0
        return when (entry.type) {
            GymExerciseType.INCLINED_PUSHUPS -> {
                val minK = (total * 0.22 * scale).roundToInt().coerceAtLeast(1)
                val maxK = (total * 0.36 * scale).roundToInt().coerceAtLeast(minK)
                CalorieRange(minK, maxK)
            }
            GymExerciseType.KNEE_PUSHUPS -> {
                val minK = (total * 0.18 * scale).roundToInt().coerceAtLeast(1)
                val maxK = (total * 0.30 * scale).roundToInt().coerceAtLeast(minK)
                CalorieRange(minK, maxK)
            }
            GymExerciseType.PLANK -> {
                val mins = total / 60.0
                val minK = (3.5 * 3.5 * w / 200.0 * mins).roundToInt().coerceAtLeast(1)
                val maxK = (4.8 * 3.5 * w / 200.0 * mins).roundToInt().coerceAtLeast(minK)
                CalorieRange(minK, maxK)
            }
            GymExerciseType.DEAD_HANG_NORMAL, GymExerciseType.DEAD_HANG_WIDE -> {
                val mins = total / 60.0
                val minK = (3.8 * 3.5 * w / 200.0 * mins).roundToInt().coerceAtLeast(1)
                val maxK = (5.2 * 3.5 * w / 200.0 * mins).roundToInt().coerceAtLeast(minK)
                CalorieRange(minK, maxK)
            }
            GymExerciseType.CUSTOM -> {
                if (entry.measurementType == GymMeasurementType.DURATION_SECONDS) {
                    val mins = total / 60.0
                    val minK = (4.0 * 3.5 * w / 200.0 * mins).roundToInt().coerceAtLeast(1)
                    val maxK = (6.0 * 3.5 * w / 200.0 * mins).roundToInt().coerceAtLeast(minK)
                    CalorieRange(minK, maxK)
                } else {
                    val minK = (total * 0.25 * scale).roundToInt().coerceAtLeast(1)
                    val maxK = (total * 0.45 * scale).roundToInt().coerceAtLeast(minK)
                    CalorieRange(minK, maxK)
                }
            }
        }
    }

    fun computeProfileBiometrics(
        profile: UserProfileEntity,
        referenceDate: LocalDate = LocalDate.now()
    ): ProfileBiometricsSummary {
        val dob = runCatching { LocalDate.parse(profile.dateOfBirth) }.getOrElse { referenceDate.minusYears(25) }
        val ageYears = ChronoUnit.YEARS.between(dob, referenceDate).toInt().coerceAtLeast(0)
        // Mifflin-St Jeor equation
        val sexOffset = when (profile.sex) {
            BiologicalSex.MALE -> 5.0
            BiologicalSex.FEMALE -> -161.0
            null -> -78.0
        }
        val bmr = (10.0 * profile.weightKg + 6.25 * profile.heightCm - 5.0 * ageYears + sexOffset)
            .roundToInt()
            .coerceAtLeast(800)
        val tdee = (bmr * profile.activityLevel.multiplier).roundToInt()
        val waterL = ((profile.weightKg * 0.035) * 10.0).roundToInt() / 10.0
        val whtr = profile.waistCm?.takeIf { it > 0 && profile.heightCm > 0 }?.let { it / profile.heightCm }

        // US Navy body fat formula (metric)
        val bodyFat = runCatching {
            val waist = profile.waistCm ?: return@runCatching null
            val neck = profile.neckCm ?: return@runCatching null
            if (waist <= neck || profile.heightCm <= 0) return@runCatching null
            if (profile.sex == BiologicalSex.FEMALE) {
                val hip = profile.hipCm ?: return@runCatching null
                val denom = 1.29579 - 0.35004 * log10(waist + hip - neck) + 0.22100 * log10(profile.heightCm)
                (495.0 / denom - 450.0).coerceIn(5.0, 60.0)
            } else {
                val denom = 1.0324 - 0.19077 * log10(waist - neck) + 0.15456 * log10(profile.heightCm)
                (495.0 / denom - 450.0).coerceIn(3.0, 55.0)
            }
        }.getOrNull()

        val delta = profile.targetWeightKg?.let { it - profile.weightKg }

        return ProfileBiometricsSummary(
            ageYears = ageYears,
            bmrKcal = bmr,
            tdeeKcal = tdee,
            dailyWaterLiters = waterL,
            waistToHeightRatio = whtr,
            bodyFatPercent = bodyFat,
            targetWeightDeltaKg = delta
        )
    }

    fun computeTotalDailyExpenditureRange(
        profile: UserProfileEntity,
        activeWorkoutCalories: CalorieRange
    ): CalorieRange {
        val bio = computeProfileBiometrics(profile)
        // Baseline daily living (BMR + sedentary-to-light NEAT) + accurate active workout burn
        val baseMin = (bio.bmrKcal * 1.15).roundToInt()
        val baseMax = (bio.bmrKcal * 1.32).roundToInt()
        return CalorieRange(
            minKcal = baseMin + activeWorkoutCalories.minKcal,
            maxKcal = baseMax + activeWorkoutCalories.maxKcal
        )
    }

    fun computeDayTotals(raw: WorkoutEntity, weightKg: Double = 70.0): DayTotals {
        val w = migrateLegacyWorkout(raw)
        var cycKm = 0.0
        var walkM = 0.0
        var walkMin = 0.0
        var jogM = 0.0
        var jogMin = 0.0
        var runM = 0.0
        var runMin = 0.0
        var outMinKcal = 0
        var outMaxKcal = 0

        for (act in w.outdoorActivities) {
            val dKm = act.totalDistanceKm()
            val dM = act.totalDistanceMeters()
            val tMin = act.totalDurationMinutes()
            when (act.type) {
                OutdoorActivityType.CYCLING -> cycKm += dKm
                OutdoorActivityType.WALKING -> {
                    walkM += dM
                    walkMin += tMin
                }
                OutdoorActivityType.JOGGING -> {
                    jogM += dM
                    jogMin += tMin
                }
                OutdoorActivityType.RUNNING -> {
                    runM += dM
                    runMin += tMin
                }
            }
            val cal = estimateOutdoorEntryCalories(act, weightKg)
            outMinKcal += cal.minKcal
            outMaxKcal += cal.maxKcal
        }

        val walkKm = walkM / 1000.0
        val jogKm = jogM / 1000.0
        val runKm = runM / 1000.0

        var incReps = 0
        var kneeReps = 0
        var plankSets = 0
        var plankSec = 0
        var normSets = 0
        var normSec = 0
        var wideSets = 0
        var wideSec = 0
        var customReps = 0
        var customSec = 0
        var totalSets = 0
        var gymMinKcal = 0
        var gymMaxKcal = 0

        for (ex in w.gymExercises) {
            val sumVal = ex.sets.sum()
            totalSets += ex.sets.size
            when (ex.type) {
                GymExerciseType.INCLINED_PUSHUPS -> incReps += sumVal
                GymExerciseType.KNEE_PUSHUPS -> kneeReps += sumVal
                GymExerciseType.PLANK -> {
                    plankSets += ex.sets.size
                    plankSec += sumVal
                }
                GymExerciseType.DEAD_HANG_NORMAL -> {
                    normSets += ex.sets.size
                    normSec += sumVal
                }
                GymExerciseType.DEAD_HANG_WIDE -> {
                    wideSets += ex.sets.size
                    wideSec += sumVal
                }
                GymExerciseType.CUSTOM -> {
                    if (ex.measurementType == GymMeasurementType.REPS) customReps += sumVal
                    else customSec += sumVal
                }
            }
            val cal = estimateGymEntryCalories(ex, weightKg)
            gymMinKcal += cal.minKcal
            gymMaxKcal += cal.maxKcal
        }

        return DayTotals(
            outdoorEntriesCount = w.outdoorActivities.size,
            cyclingKm = cycKm,
            cyclingTimeMin = 0.0,
            walkingDistanceM = walkM,
            walkingTimeMin = walkMin,
            walkingPaceMinPerKm = if (walkKm > 0 && walkMin > 0) walkMin / walkKm else null,
            joggingDistanceM = jogM,
            joggingTimeMin = jogMin,
            joggingPaceMinPerKm = if (jogKm > 0 && jogMin > 0) jogMin / jogKm else null,
            runningDistanceM = runM,
            runningTimeMin = runMin,
            runningPaceMinPerKm = if (runKm > 0 && runMin > 0) runMin / runKm else null,
            runningSpeedKmh = if (runKm > 0 && runMin > 0) runKm / (runMin / 60.0) else null,
            totalOutdoorDistanceKm = cycKm + walkKm + jogKm + runKm,
            totalOutdoorTimeMin = walkMin + jogMin + runMin,
            gymEntriesCount = w.gymExercises.size,
            totalGymSets = totalSets,
            inclinedReps = incReps,
            kneeReps = kneeReps,
            totalPushups = incReps + kneeReps,
            plankSets = plankSets,
            plankSeconds = plankSec,
            normalHangSets = normSets,
            normalHangSeconds = normSec,
            wideHangSets = wideSets,
            wideHangSeconds = wideSec,
            totalGymReps = incReps + kneeReps + customReps,
            totalGymHoldSeconds = plankSec + normSec + wideSec + customSec,
            outdoorCalories = CalorieRange(outMinKcal, outMaxKcal),
            gymCalories = CalorieRange(gymMinKcal, gymMaxKcal),
            totalCalories = CalorieRange(outMinKcal + gymMinKcal, outMaxKcal + gymMaxKcal)
        )
    }

    fun formatCompactNumber(value: Double, maxDecimals: Int = 2): String {
        if (!value.isFinite() || value == 0.0) return "0"
        val formatted = String.format(Locale.US, "%.${maxDecimals}f", value)
        return formatted.trimEnd('0').trimEnd('.')
    }

    fun formatEntryLine(idx: Int, a: OutdoorActivityEntry): String {
        val label = a.type.name.lowercase().replaceFirstChar { it.uppercase() }
        val distUnit = a.resolvedDistanceUnit()
        val distVal = a.displayDistanceValue()
        val distStr = if (distUnit == DistanceUnit.KM) {
            "${formatCompactNumber(distVal, 3)} km"
        } else {
            "${formatCompactNumber(distVal, 2)} m"
        }
        if (a.type == OutdoorActivityType.CYCLING) {
            return "${idx + 1}. $label — $distStr"
        }
        val durUnit = a.resolvedDurationUnit()
        val durVal = a.displayDurationValue()
        val durStr = if (durUnit == DurationUnit.SEC) {
            "${formatCompactNumber(durVal, 1)} sec"
        } else {
            "${formatCompactNumber(durVal, 2)} min"
        }
        return "${idx + 1}. $label — $distStr · $durStr"
    }

    fun formatPace(minPerKm: Double?): String {
        if (minPerKm == null || !minPerKm.isFinite() || minPerKm <= 0) return "—"
        val totalSec = kotlin.math.round(minPerKm * 60).toInt()
        return "%d:%02d /km".format(Locale.US, totalSec / 60, totalSec % 60)
    }

    fun formatDurationSeconds(seconds: Int): String {
        if (seconds <= 0) return "0s"
        val m = seconds / 60
        val s = seconds % 60
        return when {
            m == 0 -> "${s}s"
            s == 0 -> "${m}m"
            else -> "${m}m ${s}s"
        }
    }

    fun resolvePeriod(
        period: ReportPeriod,
        customStart: String,
        customEnd: String,
        today: LocalDate = LocalDate.now()
    ): Pair<String, String> {
        val endStr = today.toString()
        return when (period) {
            ReportPeriod.LAST_3 -> today.minusDays(2).toString() to endStr
            ReportPeriod.LAST_5 -> today.minusDays(4).toString() to endStr
            ReportPeriod.LAST_10 -> today.minusDays(9).toString() to endStr
            ReportPeriod.LAST_15 -> today.minusDays(14).toString() to endStr
            ReportPeriod.LAST_20 -> today.minusDays(19).toString() to endStr
            ReportPeriod.LAST_30 -> today.minusDays(29).toString() to endStr
            ReportPeriod.WEEKLY -> today.minusDays(6).toString() to endStr
            ReportPeriod.MONTHLY -> today.withDayOfMonth(1).toString() to endStr
            ReportPeriod.CUSTOM -> {
                val validStart = runCatching { LocalDate.parse(customStart) }.getOrNull()
                val validEnd = runCatching { LocalDate.parse(customEnd) }.getOrNull()
                if (validStart != null && validEnd != null) {
                    if (!validStart.isAfter(validEnd)) customStart to customEnd else customEnd to customStart
                } else {
                    today.minusDays(13).toString() to endStr
                }
            }
        }
    }

    fun computeReport(
        allWorkouts: List<WorkoutEntity>,
        startDate: String,
        endDate: String,
        weightKg: Double = 70.0
    ): ReportSummary {
        val start = LocalDate.parse(startDate)
        val end = LocalDate.parse(endDate)
        val calendarDays = (ChronoUnit.DAYS.between(start, end).toInt() + 1).coerceAtLeast(1)
        val filtered = allWorkouts.map { migrateLegacyWorkout(it) }
            .filter { it.date in startDate..endDate }
            .sortedBy { it.date }
        val recorded = filtered.size
        val div = if (recorded > 0) recorded.toDouble() else 1.0

        val totals = filtered.map { computeDayTotals(it, weightKg) }
        val sumCyc = totals.sumOf { it.cyclingKm }
        val sumWalkM = totals.sumOf { it.walkingDistanceM }
        val sumWalkMin = totals.sumOf { it.walkingTimeMin }
        val sumJogM = totals.sumOf { it.joggingDistanceM }
        val sumJogMin = totals.sumOf { it.joggingTimeMin }
        val sumRunM = totals.sumOf { it.runningDistanceM }
        val sumRunMin = totals.sumOf { it.runningTimeMin }
        val sumInc = totals.sumOf { it.inclinedReps }
        val sumKnee = totals.sumOf { it.kneeReps }
        val sumCalMin = totals.sumOf { it.totalCalories.minKcal }
        val sumCalMax = totals.sumOf { it.totalCalories.maxKcal }

        return ReportSummary(
            startDate = startDate,
            endDate = endDate,
            calendarDays = calendarDays,
            recordedDays = recorded,
            totalCyclingKm = sumCyc,
            avgCyclingKmPerRecordedDay = if (recorded > 0) sumCyc / div else 0.0,
            totalWalkingDistanceM = sumWalkM,
            avgWalkingDistanceMPerRecordedDay = if (recorded > 0) sumWalkM / div else 0.0,
            totalWalkingTimeMin = sumWalkMin,
            avgWalkingTimeMinPerRecordedDay = if (recorded > 0) sumWalkMin / div else 0.0,
            totalJoggingDistanceM = sumJogM,
            avgJoggingDistanceMPerRecordedDay = if (recorded > 0) sumJogM / div else 0.0,
            totalJoggingTimeMin = sumJogMin,
            avgJoggingTimeMinPerRecordedDay = if (recorded > 0) sumJogMin / div else 0.0,
            totalRunningDistanceM = sumRunM,
            avgRunningDistanceMPerRecordedDay = if (recorded > 0) sumRunM / div else 0.0,
            totalRunningTimeMin = sumRunMin,
            avgRunningTimeMinPerRecordedDay = if (recorded > 0) sumRunMin / div else 0.0,
            totalOutdoorDistanceKm = totals.sumOf { it.totalOutdoorDistanceKm },
            totalOutdoorTimeMin = totals.sumOf { it.totalOutdoorTimeMin },
            totalInclinedPushups = sumInc,
            avgInclinedPushupsPerRecordedDay = if (recorded > 0) sumInc / div else 0.0,
            totalKneePushups = sumKnee,
            avgKneePushupsPerRecordedDay = if (recorded > 0) sumKnee / div else 0.0,
            totalPlankSets = totals.sumOf { it.plankSets },
            totalPlankSeconds = totals.sumOf { it.plankSeconds },
            totalNormalHangSets = totals.sumOf { it.normalHangSets },
            totalNormalHangSeconds = totals.sumOf { it.normalHangSeconds },
            totalWideHangSets = totals.sumOf { it.wideHangSets },
            totalWideHangSeconds = totals.sumOf { it.wideHangSeconds },
            totalGymSets = totals.sumOf { it.totalGymSets },
            totalCaloriesMin = sumCalMin,
            totalCaloriesMax = sumCalMax,
            avgCaloriesMinPerRecordedDay = if (recorded > 0) (sumCalMin / div).roundToInt() else 0,
            avgCaloriesMaxPerRecordedDay = if (recorded > 0) (sumCalMax / div).roundToInt() else 0,
            bestCaloriesDayMax = totals.maxOfOrNull { it.totalCalories.maxKcal } ?: 0,
            bestCyclingKm = totals.maxOfOrNull { it.cyclingKm } ?: 0.0,
            bestWalkingDistanceM = totals.maxOfOrNull { it.walkingDistanceM } ?: 0.0,
            bestRunningDistanceM = totals.maxOfOrNull { it.runningDistanceM } ?: 0.0,
            highestPushupsInDay = totals.maxOfOrNull { it.totalPushups } ?: 0,
            bestPlankSecondsInDay = totals.maxOfOrNull { it.plankSeconds } ?: 0,
            filteredWorkouts = filtered
        )
    }

    @Immutable
    data class PersonalRecordBadge(
        val label: String,
        val dayNumber: Int,
        val date: String,
        val numericValue: Double
    )

    @Immutable
    data class PersonalRecordsSummary(
        val totalWorkouts: Int,
        val currentStreakDays: Int,
        val longestStreakDays: Int,
        val bestBurnDay: PersonalRecordBadge?,
        val longestRunDay: PersonalRecordBadge?,
        val fastestRunPace: PersonalRecordBadge?,
        val bestCyclingDay: PersonalRecordBadge?,
        val maxPushupsDay: PersonalRecordBadge?,
        val longestPlankDay: PersonalRecordBadge?,
        val longestDeadHangDay: PersonalRecordBadge?
    )

    @Immutable
    data class HeatmapDayCell(
        val date: String,
        val dayOfMonth: String,
        val shortWeekday: String,
        val workout: WorkoutEntity?,
        val burnMaxKcal: Int,
        val outdoorKm: Double,
        val intensity: Int
    )

    fun computePersonalRecords(
        allWorkouts: List<WorkoutEntity>,
        weightKg: Double = 70.0,
        today: LocalDate = LocalDate.now()
    ): PersonalRecordsSummary {
        val sorted = allWorkouts.map { migrateLegacyWorkout(it) }.sortedBy { it.date }
        var bestBurn: PersonalRecordBadge? = null
        var longestRun: PersonalRecordBadge? = null
        var fastestPace: PersonalRecordBadge? = null
        var bestCycle: PersonalRecordBadge? = null
        var maxPushups: PersonalRecordBadge? = null
        var longestPlank: PersonalRecordBadge? = null
        var longestHang: PersonalRecordBadge? = null

        val activeDates = HashSet<LocalDate>()

        for (w in sorted) {
            val t = computeDayTotals(w, weightKg)
            if (t.outdoorEntriesCount > 0 || t.gymEntriesCount > 0) {
                runCatching { LocalDate.parse(w.date) }.getOrNull()?.let { activeDates.add(it) }
            }
            val calMax = t.totalCalories.maxKcal
            if (calMax > 0 && (bestBurn == null || calMax > bestBurn.numericValue)) {
                bestBurn = PersonalRecordBadge("${t.totalCalories.minKcal}–$calMax kcal", w.dayNumber, w.date, calMax.toDouble())
            }
            if (t.runningDistanceM > 0.0 && (longestRun == null || t.runningDistanceM > longestRun.numericValue)) {
                longestRun = PersonalRecordBadge("${"%.2f".format(Locale.US, t.runningDistanceM / 1000.0)} km", w.dayNumber, w.date, t.runningDistanceM)
            }
            val rPace = t.runningPaceMinPerKm
            if (rPace != null && t.runningDistanceM >= 400.0 && (fastestPace == null || rPace < fastestPace.numericValue)) {
                fastestPace = PersonalRecordBadge(formatPace(rPace), w.dayNumber, w.date, rPace)
            }
            if (t.cyclingKm > 0.0 && (bestCycle == null || t.cyclingKm > bestCycle.numericValue)) {
                bestCycle = PersonalRecordBadge("${"%.2f".format(Locale.US, t.cyclingKm)} km", w.dayNumber, w.date, t.cyclingKm)
            }
            if (t.totalPushups > 0 && (maxPushups == null || t.totalPushups > maxPushups.numericValue)) {
                maxPushups = PersonalRecordBadge("${t.totalPushups} reps", w.dayNumber, w.date, t.totalPushups.toDouble())
            }
            if (t.plankSeconds > 0 && (longestPlank == null || t.plankSeconds > longestPlank.numericValue)) {
                longestPlank = PersonalRecordBadge(formatDurationSeconds(t.plankSeconds), w.dayNumber, w.date, t.plankSeconds.toDouble())
            }
            val hangMax = maxOf(t.normalHangSeconds, t.wideHangSeconds)
            if (hangMax > 0 && (longestHang == null || hangMax > longestHang.numericValue)) {
                longestHang = PersonalRecordBadge(formatDurationSeconds(hangMax), w.dayNumber, w.date, hangMax.toDouble())
            }
        }

        var currentStreak = 0
        var cursor = if (activeDates.contains(today)) today else today.minusDays(1)
        var guard = 0
        while (activeDates.contains(cursor) && guard < 3650) {
            currentStreak++
            cursor = cursor.minusDays(1)
            guard++
        }

        var longestStreak = currentStreak
        var run = 0
        var prev: LocalDate? = null
        for (d in activeDates.sorted()) {
            run = if (prev != null && prev.plusDays(1) == d) run + 1 else 1
            if (run > longestStreak) longestStreak = run
            prev = d
        }

        return PersonalRecordsSummary(
            totalWorkouts = sorted.size,
            currentStreakDays = currentStreak,
            longestStreakDays = longestStreak,
            bestBurnDay = bestBurn,
            longestRunDay = longestRun,
            fastestRunPace = fastestPace,
            bestCyclingDay = bestCycle,
            maxPushupsDay = maxPushups,
            longestPlankDay = longestPlank,
            longestDeadHangDay = longestHang
        )
    }

    fun computeConsistencyHeatmap(
        allWorkouts: List<WorkoutEntity>,
        weightKg: Double = 70.0,
        daysCount: Int = 28,
        today: LocalDate = LocalDate.now()
    ): List<HeatmapDayCell> {
        val byDate = allWorkouts.associateBy { it.date }
        val result = ArrayList<HeatmapDayCell>(daysCount)
        for (i in (daysCount - 1) downTo 0) {
            val d = today.minusDays(i.toLong())
            val key = d.toString()
            val w = byDate[key]
            val weekday = d.dayOfWeek.name.take(1)
            val dom = "%02d".format(Locale.US, d.dayOfMonth)
            if (w == null) {
                result.add(HeatmapDayCell(key, dom, weekday, null, 0, 0.0, 0))
            } else {
                val t = computeDayTotals(w, weightKg)
                val burn = t.totalCalories.maxKcal
                val active = t.outdoorEntriesCount > 0 || t.gymEntriesCount > 0
                val intensity = when {
                    !active -> 0
                    burn >= 450 -> 4
                    burn >= 280 -> 3
                    burn >= 140 -> 2
                    else -> 1
                }
                result.add(HeatmapDayCell(key, dom, weekday, w, burn, t.totalOutdoorDistanceKm, intensity))
            }
        }
        return result
    }
}

