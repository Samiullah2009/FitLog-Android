package com.pacelog.fitness.domain

import com.pacelog.fitness.data.GymExerciseType
import com.pacelog.fitness.data.GymMeasurementType
import com.pacelog.fitness.data.OutdoorActivityType
import com.pacelog.fitness.data.WorkoutEntity
import com.pacelog.fitness.data.migrateLegacyWorkout
import java.time.LocalDate
import java.time.temporal.ChronoUnit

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
    val totalGymHoldSeconds: Int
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
    val bestCyclingKm: Double,
    val bestWalkingDistanceM: Double,
    val bestRunningDistanceM: Double,
    val highestPushupsInDay: Int,
    val bestPlankSecondsInDay: Int,
    val filteredWorkouts: List<WorkoutEntity>
)

object FitnessCalculations {
    fun computeDayTotals(raw: WorkoutEntity): DayTotals {
        val w = migrateLegacyWorkout(raw)
        var cycKm = 0.0
        var cycMin = 0.0
        var walkM = 0.0
        var walkMin = 0.0
        var jogM = 0.0
        var jogMin = 0.0
        var runM = 0.0
        var runMin = 0.0

        for (act in w.outdoorActivities) {
            when (act.type) {
                OutdoorActivityType.CYCLING -> {
                    cycKm += act.distanceKm ?: 0.0
                    cycMin += act.durationMinutes ?: 0.0
                }
                OutdoorActivityType.WALKING -> {
                    walkM += act.distanceMeters ?: 0.0
                    walkMin += act.durationMinutes ?: 0.0
                }
                OutdoorActivityType.JOGGING -> {
                    jogM += act.distanceMeters ?: 0.0
                    jogMin += act.durationMinutes ?: 0.0
                }
                OutdoorActivityType.RUNNING -> {
                    runM += act.distanceMeters ?: 0.0
                    runMin += act.durationMinutes ?: 0.0
                }
            }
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
        }

        return DayTotals(
            outdoorEntriesCount = w.outdoorActivities.size,
            cyclingKm = cycKm,
            cyclingTimeMin = cycMin,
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
            totalOutdoorTimeMin = cycMin + walkMin + jogMin + runMin,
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
            totalGymHoldSeconds = plankSec + normSec + wideSec + customSec
        )
    }

    fun formatPace(minPerKm: Double?): String {
        if (minPerKm == null || !minPerKm.isFinite() || minPerKm <= 0) return "—"
        val totalSec = kotlin.math.round(minPerKm * 60).toInt()
        return "%d:%02d /km".format(totalSec / 60, totalSec % 60)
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
            ReportPeriod.CUSTOM -> if (customStart <= customEnd) customStart to customEnd else customEnd to customStart
        }
    }

    fun computeReport(
        allWorkouts: List<WorkoutEntity>,
        startDate: String,
        endDate: String
    ): ReportSummary {
        val start = LocalDate.parse(startDate)
        val end = LocalDate.parse(endDate)
        val calendarDays = (ChronoUnit.DAYS.between(start, end).toInt() + 1).coerceAtLeast(1)
        val filtered = allWorkouts.map { migrateLegacyWorkout(it) }
            .filter { it.date in startDate..endDate }
            .sortedBy { it.date }
        val recorded = filtered.size
        val div = if (recorded > 0) recorded.toDouble() else 1.0

        val totals = filtered.map { computeDayTotals(it) }
        val sumCyc = totals.sumOf { it.cyclingKm }
        val sumWalkM = totals.sumOf { it.walkingDistanceM }
        val sumWalkMin = totals.sumOf { it.walkingTimeMin }
        val sumJogM = totals.sumOf { it.joggingDistanceM }
        val sumJogMin = totals.sumOf { it.joggingTimeMin }
        val sumRunM = totals.sumOf { it.runningDistanceM }
        val sumRunMin = totals.sumOf { it.runningTimeMin }
        val sumInc = totals.sumOf { it.inclinedReps }
        val sumKnee = totals.sumOf { it.kneeReps }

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
            bestCyclingKm = totals.maxOfOrNull { it.cyclingKm } ?: 0.0,
            bestWalkingDistanceM = totals.maxOfOrNull { it.walkingDistanceM } ?: 0.0,
            bestRunningDistanceM = totals.maxOfOrNull { it.runningDistanceM } ?: 0.0,
            highestPushupsInDay = totals.maxOfOrNull { it.totalPushups } ?: 0,
            bestPlankSecondsInDay = totals.maxOfOrNull { it.plankSeconds } ?: 0,
            filteredWorkouts = filtered
        )
    }
}
