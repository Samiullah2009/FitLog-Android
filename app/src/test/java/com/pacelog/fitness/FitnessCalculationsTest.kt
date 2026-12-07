package com.pacelog.fitness

import com.pacelog.fitness.data.ActivityLevel
import com.pacelog.fitness.data.BiologicalSex
import com.pacelog.fitness.data.DistanceUnit
import com.pacelog.fitness.data.DurationUnit
import com.pacelog.fitness.data.GymExerciseEntry
import com.pacelog.fitness.data.GymExerciseType
import com.pacelog.fitness.data.GymMeasurementType
import com.pacelog.fitness.data.OutdoorActivityEntry
import com.pacelog.fitness.data.OutdoorActivityType
import com.pacelog.fitness.data.UserProfileEntity
import com.pacelog.fitness.data.WalkingInterval
import com.pacelog.fitness.data.WorkoutEntity
import com.pacelog.fitness.data.migrateLegacyWorkout
import com.pacelog.fitness.domain.AccountSecurity
import com.pacelog.fitness.domain.BmiCalculator
import com.pacelog.fitness.domain.BmiStandard
import com.pacelog.fitness.domain.CalorieGoalMode
import com.pacelog.fitness.domain.FitnessCalculations
import com.pacelog.fitness.domain.FitnessTools
import com.pacelog.fitness.domain.ScheduleData
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate

class FitnessCalculationsTest {
    @Test
    fun adultBmiCalculation_isAccurate() {
        val result = BmiCalculator.calculate(
            dateOfBirth = "1995-05-10",
            weightKg = 70.0,
            heightCm = 175.0,
            sex = null,
            referenceDate = LocalDate.of(2026, 12, 4)
        )
        assertEquals(22.86, result.bmi, 0.05)
        assertEquals("Healthy weight", result.category)
        assertEquals(false, result.isUnder18)
    }

    @Test
    fun youthBmiForAge_usesPercentiles() {
        val result = BmiCalculator.calculate(
            dateOfBirth = "2014-01-01",
            weightKg = 45.0,
            heightCm = 155.0,
            sex = BiologicalSex.MALE,
            referenceDate = LocalDate.of(2026, 12, 4)
        )
        assertTrue(result.isUnder18)
        assertTrue(result.percentile != null && result.percentile > 0.0)
    }

    @Test
    fun internationalBmi_whoGlobalAndAsianCutoffsWork() {
        val global = BmiCalculator.calculateInternational(26, 73.0, 175.0, BiologicalSex.MALE, BmiStandard.WHO_GLOBAL)
        val asian = BmiCalculator.calculateInternational(26, 73.0, 175.0, BiologicalSex.MALE, BmiStandard.WHO_ASIAN)
        assertEquals(23.84, global.bmi, 0.05)
        assertEquals("Normal Range (Healthy)", global.category)
        assertEquals("Overweight (At Risk)", asian.category)
        assertTrue(global.healthyWeightMaxKg > asian.healthyWeightMaxKg)
        assertEquals(70.0, BmiCalculator.lbsToKg(154.32358), 0.1)
        assertEquals(177.8, BmiCalculator.feetInchesToCm(5.0, 10.0), 0.1)
    }

    @Test
    fun accountSecurity_hashesAndVerifiesPasswordsWithSalt() {
        val hash1 = AccountSecurity.hashPassword("StrideSecret99")
        val hash2 = AccountSecurity.hashPassword("StrideSecret99")
        assertTrue(hash1 != hash2) // Unique per-hash random salt
        assertTrue(AccountSecurity.verifyPassword("StrideSecret99", hash1))
        assertFalse(AccountSecurity.verifyPassword("WrongPassword", hash1))
    }

    @Test
    fun caloriesAndBiometrics_computeAccurately() {
        val workout = WorkoutEntity(
            id = "cal-test",
            dayNumber = 1,
            date = "2026-12-06",
            outdoorActivities = listOf(
                OutdoorActivityEntry("o1", OutdoorActivityType.RUNNING, distanceMeters = 1600.0, distanceUnit = DistanceUnit.M, durationMinutes = 7.8, durationUnit = DurationUnit.MIN)
            ),
            gymExercises = listOf(
                GymExerciseEntry("g1", GymExerciseType.INCLINED_PUSHUPS, "Inclined Push-ups", GymMeasurementType.REPS, listOf(15, 15))
            ),
            createdAt = "2026-12-06T08:00:00Z",
            updatedAt = "2026-12-06T08:00:00Z"
        )
        val totals = FitnessCalculations.computeDayTotals(workout, weightKg = 70.0)
        assertTrue(totals.outdoorCalories.minKcal > 80)
        assertTrue(totals.outdoorCalories.maxKcal >= totals.outdoorCalories.minKcal)
        assertTrue(totals.gymCalories.minKcal > 0)
        assertEquals(totals.outdoorCalories.minKcal + totals.gymCalories.minKcal, totals.totalCalories.minKcal)

        val profile = UserProfileEntity(
            dateOfBirth = "1996-01-01",
            weightKg = 70.0,
            heightCm = 175.0,
            sex = BiologicalSex.MALE,
            activityLevel = ActivityLevel.MODERATE,
            waistCm = 80.0,
            neckCm = 38.0,
            updatedAt = "2026-12-06T08:00:00Z"
        )
        val bio = FitnessCalculations.computeProfileBiometrics(profile, LocalDate.of(2026, 12, 6))
        assertTrue(bio.bmrKcal in 1550..1750)
        assertTrue(bio.tdeeKcal > bio.bmrKcal)
        assertTrue(bio.bodyFatPercent != null && bio.bodyFatPercent in 10.0..20.0)
    }

    @Test
    fun legacyWorkoutMigration_preservesAllOutdoorAndGymData() {
        val legacy = WorkoutEntity(
            id = "1",
            dayNumber = 1,
            date = "2026-12-01",
            cyclingKm = 5.0,
            walkingIntervals = listOf(
                WalkingInterval("a", 500.0, 6.0),
                WalkingInterval("b", 300.0, 4.0)
            ),
            inclinedPushupSets = listOf(10, 8, 7),
            deadHangNormalSets = listOf(30, 25),
            createdAt = "2026-12-01T08:00:00Z",
            updatedAt = "2026-12-01T08:00:00Z"
        )
        val migrated = migrateLegacyWorkout(legacy)
        val totals = FitnessCalculations.computeDayTotals(migrated)
        assertEquals(5.0, totals.cyclingKm, 0.01)
        assertEquals(800.0, totals.walkingDistanceM, 0.01)
        assertEquals(25, totals.inclinedReps)
        assertEquals(55, totals.normalHangSeconds)
    }

    @Test
    fun twoSessionSequencedWorkout_calculatesUnitsAndZeroPointDecimalsCorrectly() {
        val w = WorkoutEntity(
            id = "2",
            dayNumber = 1,
            date = "2026-12-02",
            outdoorActivities = listOf(
                OutdoorActivityEntry("o1", OutdoorActivityType.CYCLING, distanceKm = 0.75, distanceUnit = DistanceUnit.KM),
                OutdoorActivityEntry("o2", OutdoorActivityType.CYCLING, distanceMeters = 500.0, distanceUnit = DistanceUnit.M),
                OutdoorActivityEntry("o3", OutdoorActivityType.WALKING, distanceKm = 0.5, distanceUnit = DistanceUnit.KM, durationMinutes = 6.5, durationUnit = DurationUnit.MIN),
                OutdoorActivityEntry("o4", OutdoorActivityType.JOGGING, distanceMeters = 200.0, distanceUnit = DistanceUnit.M, durationSeconds = 90.0, durationUnit = DurationUnit.SEC),
                OutdoorActivityEntry("o5", OutdoorActivityType.RUNNING, distanceKm = 0.4, distanceUnit = DistanceUnit.KM, durationMinutes = 1.9, durationUnit = DurationUnit.MIN)
            ),
            gymExercises = listOf(
                GymExerciseEntry("g1", GymExerciseType.PLANK, "Plank", GymMeasurementType.DURATION_SECONDS, listOf(45, 45))
            ),
            createdAt = "2026-12-02T08:00:00Z",
            updatedAt = "2026-12-02T08:00:00Z"
        )
        val t = FitnessCalculations.computeDayTotals(w)
        assertEquals(1.25, t.cyclingKm, 0.001)
        assertEquals(0.0, t.cyclingTimeMin, 0.001)
        assertEquals(500.0, t.walkingDistanceM, 0.01)
        assertEquals(6.5, t.walkingTimeMin, 0.01)
        assertEquals(200.0, t.joggingDistanceM, 0.01)
        assertEquals(1.5, t.joggingTimeMin, 0.01)
        assertEquals(400.0, t.runningDistanceM, 0.01)
        assertEquals(90, t.plankSeconds)
    }

    @Test
    fun schedulePlan_containsAllDays3To25() {
        assertEquals(23, ScheduleData.days.size)
        assertEquals(3, ScheduleData.days.first().day)
        assertEquals(25, ScheduleData.days.last().day)
        assertTrue(ScheduleData.days.last().isTestDay)
    }

    @Test
    fun schedule2Plan_containsAllDays1To24() {
        assertEquals(24, ScheduleData.days2.size)
        assertEquals(1, ScheduleData.days2.first().day)
        assertEquals(24, ScheduleData.days2.last().day)
        assertTrue(ScheduleData.days2.last().isTestDay)
        assertEquals(5, ScheduleData.plan2BreathingRules.size)
    }

    @Test
    fun fitnessTools_paceMacrosHrAnd1RmComputeAccurately() {
        val pace = FitnessTools.analyzePace(1600.0, 470.0) // 7:50 for 1.6 km
        assertTrue(pace.passes1600mCutoff)
        assertEquals(117.5, pace.lap400mSec, 0.2)
        assertTrue(pace.speedKmh > 12.0)
        assertEquals(6, pace.splits.size)

        val macro = FitnessTools.calculateMacroPlan(25, BiologicalSex.MALE, 70.0, 175.0, ActivityLevel.MODERATE, CalorieGoalMode.LEAN_CUT)
        assertTrue(macro.bmrKcal in 1600..1750)
        assertEquals(macro.tdeeKcal - 250, macro.targetKcal)
        assertTrue(macro.proteinGrams > 100)

        val hr = FitnessTools.calculateHeartRateZones(25, 60)
        assertEquals(5, hr.zones.size)
        assertTrue(hr.maxHrBpm >= 185)
        assertTrue(hr.zones.last().maxBpm == hr.maxHrBpm)

        val rm = FitnessTools.calculateStrength1Rm(80.0, 5)
        assertEquals(93.3, rm.estimated1RmKg, 0.1)
        assertEquals(8, rm.loads.size)

        assertEquals(3, FitnessTools.evaluatePasswordStrength("Stride99!").score)
        assertEquals(1, FitnessTools.evaluatePasswordStrength("123").score)

        val vo2 = FitnessTools.estimateVo2Max(1600.0, 470.0, 25, BiologicalSex.MALE)
        assertTrue(vo2.vo2Max in 33.0..55.0)
        assertTrue(vo2.easyPaceSecKm > vo2.intervalPaceSecKm)

        val hiit = FitnessTools.computeHiitPlan(180, 30, 15, 8, 120, 70.0)
        assertEquals(180 + 30 * 8 + 15 * 7 + 120, hiit.totalSeconds)
        assertTrue(hiit.estimatedKcalMax >= hiit.estimatedKcalMin)

        val body = FitnessTools.computeBodyAndHydration(70.0, 175.0, BiologicalSex.MALE, 80.0, 38.0, 0.0, 60, FitnessTools.ClimateMode.HOT)
        assertTrue(body.navyBodyFatPct != null && body.navyBodyFatPct in 10.0..20.0)
        assertTrue(body.recommendedIntakeLiters > body.sweatLossLiters)

        val cadence = FitnessTools.computeCadenceAnalysis(180, 118)
        assertTrue(cadence.speedKmh > 12.0)
        assertTrue(cadence.passes1600mCutoff)
        assertTrue(cadence.breath32CycleSec > cadence.breath21CycleSec)
    }

    @Test
    fun personalRecordsHeatmapAndReadiness_computeCorrectly() {
        val refToday = LocalDate.of(2026, 12, 7)
        val workouts = listOf(
            WorkoutEntity(
                id = "w1",
                dayNumber = 1,
                date = refToday.minusDays(1).toString(),
                outdoorActivities = listOf(
                    OutdoorActivityEntry("o1", OutdoorActivityType.RUNNING, distanceMeters = 1600.0, distanceUnit = DistanceUnit.M, durationMinutes = 7.5, durationUnit = DurationUnit.MIN)
                ),
                gymExercises = listOf(
                    GymExerciseEntry("g1", GymExerciseType.INCLINED_PUSHUPS, "Inclined Push-ups", GymMeasurementType.REPS, listOf(20, 20)),
                    GymExerciseEntry("g2", GymExerciseType.PLANK, "Plank", GymMeasurementType.DURATION_SECONDS, listOf(60))
                ),
                createdAt = "2026-12-06T08:00:00Z",
                updatedAt = "2026-12-06T08:00:00Z"
            ),
            WorkoutEntity(
                id = "w2",
                dayNumber = 2,
                date = refToday.toString(),
                outdoorActivities = listOf(
                    OutdoorActivityEntry("o2", OutdoorActivityType.CYCLING, distanceKm = 5.0, distanceUnit = DistanceUnit.KM)
                ),
                gymExercises = emptyList(),
                createdAt = "2026-12-07T08:00:00Z",
                updatedAt = "2026-12-07T08:00:00Z"
            )
        )
        val prs = FitnessCalculations.computePersonalRecords(workouts, weightKg = 70.0, today = refToday)
        assertEquals(2, prs.currentStreakDays)
        assertEquals(2, prs.longestStreakDays)
        assertEquals("1.60 km", prs.longestRunDay?.label)
        assertEquals("40 reps", prs.maxPushupsDay?.label)
        assertEquals("5.00 km", prs.bestCyclingDay?.label)

        val heatmap = FitnessCalculations.computeConsistencyHeatmap(workouts, weightKg = 70.0, daysCount = 28, today = refToday)
        assertEquals(28, heatmap.size)
        assertTrue(heatmap.last().intensity >= 1)

        val readiness = FitnessTools.computeTrainingReadiness(
            workouts = workouts,
            weightKg = 70.0,
            restingHrBpm = 60,
            baselineHrBpm = 60,
            sleepHours = 8.0,
            sorenessLevel = 1,
            today = refToday
        )
        assertTrue(readiness.readinessScore in 60..100)
        assertTrue(readiness.acuteLoad7d > 0)
    }
}

