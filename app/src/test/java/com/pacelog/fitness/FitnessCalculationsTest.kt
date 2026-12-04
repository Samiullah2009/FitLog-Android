package com.pacelog.fitness

import com.pacelog.fitness.data.BiologicalSex
import com.pacelog.fitness.data.GymExerciseEntry
import com.pacelog.fitness.data.GymExerciseType
import com.pacelog.fitness.data.GymMeasurementType
import com.pacelog.fitness.data.OutdoorActivityEntry
import com.pacelog.fitness.data.OutdoorActivityType
import com.pacelog.fitness.data.WalkingInterval
import com.pacelog.fitness.data.WorkoutEntity
import com.pacelog.fitness.data.migrateLegacyWorkout
import com.pacelog.fitness.domain.BmiCalculator
import com.pacelog.fitness.domain.FitnessCalculations
import org.junit.Assert.assertEquals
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
    fun twoSessionSequencedWorkout_calculatesOutdoorAndGymIndependently() {
        val w = WorkoutEntity(
            id = "2",
            dayNumber = 1,
            date = "2026-12-02",
            outdoorActivities = listOf(
                OutdoorActivityEntry("o1", OutdoorActivityType.CYCLING, distanceKm = 3.0),
                OutdoorActivityEntry("o2", OutdoorActivityType.WALKING, distanceMeters = 1000.0, durationMinutes = 12.0),
                OutdoorActivityEntry("o3", OutdoorActivityType.JOGGING, distanceMeters = 200.0, durationMinutes = 2.0),
                OutdoorActivityEntry("o4", OutdoorActivityType.WALKING, distanceMeters = 500.0, durationMinutes = 6.0),
                OutdoorActivityEntry("o5", OutdoorActivityType.RUNNING, distanceMeters = 400.0, durationMinutes = 3.0),
                OutdoorActivityEntry("o6", OutdoorActivityType.CYCLING, distanceKm = 2.0)
            ),
            gymExercises = listOf(
                GymExerciseEntry("g1", GymExerciseType.PLANK, "Plank", GymMeasurementType.DURATION_SECONDS, listOf(45, 45))
            ),
            createdAt = "2026-12-02T08:00:00Z",
            updatedAt = "2026-12-02T08:00:00Z"
        )
        val t = FitnessCalculations.computeDayTotals(w)
        assertEquals(5.0, t.cyclingKm, 0.01)
        assertEquals(1500.0, t.walkingDistanceM, 0.01)
        assertEquals(200.0, t.joggingDistanceM, 0.01)
        assertEquals(400.0, t.runningDistanceM, 0.01)
        assertEquals(90, t.plankSeconds)
    }
}
