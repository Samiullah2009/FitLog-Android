package com.pacelog.fitness.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.TypeConverter
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

@Serializable
enum class ThemeMode { LIGHT, DARK, SYSTEM }

@Serializable
enum class BiologicalSex { MALE, FEMALE }

@Serializable
enum class OutdoorActivityType { CYCLING, WALKING, JOGGING, RUNNING }

@Serializable
data class OutdoorActivityEntry(
    val id: String,
    val type: OutdoorActivityType,
    val distanceKm: Double? = null,
    val distanceMeters: Double? = null,
    val durationMinutes: Double? = null
)

@Serializable
enum class GymExerciseType {
    INCLINED_PUSHUPS,
    KNEE_PUSHUPS,
    PLANK,
    DEAD_HANG_NORMAL,
    DEAD_HANG_WIDE,
    CUSTOM
}

@Serializable
enum class GymMeasurementType { REPS, DURATION_SECONDS }

@Serializable
data class GymExerciseEntry(
    val id: String,
    val type: GymExerciseType,
    val name: String,
    val measurementType: GymMeasurementType,
    val sets: List<Int> = emptyList(),
    val notes: String? = null
)

@Serializable
data class WalkingInterval(
    val id: String,
    val distanceMeters: Double,
    val timeMinutes: Double
)

@Serializable
data class AdditionalExercise(
    val id: String,
    val name: String,
    val sets: List<Int>,
    val durationSeconds: Int? = null,
    val distanceMeters: Int? = null,
    val notes: String? = null
)

@Entity(tableName = "user_profile")
@Serializable
data class UserProfileEntity(
    @PrimaryKey val id: Int = 1,
    val dateOfBirth: String,
    val weightKg: Double,
    val heightCm: Double,
    val sex: BiologicalSex? = null,
    val themeMode: ThemeMode = ThemeMode.SYSTEM,
    val updatedAt: String
)

@Entity(
    tableName = "workouts",
    indices = [Index(value = ["date"], unique = true)]
)
@Serializable
data class WorkoutEntity(
    @PrimaryKey val id: String,
    val dayNumber: Int,
    val date: String, // YYYY-MM-DD
    // Legacy v1 fields preserved for zero-loss Room migration
    val cyclingKm: Double = 0.0,
    val walkingIntervals: List<WalkingInterval> = emptyList(),
    val runningDistanceM: Double = 0.0,
    val runningTimeMin: Double = 0.0,
    val inclinedPushupSets: List<Int> = emptyList(),
    val kneePushupSets: List<Int> = emptyList(),
    val deadHangNormalSets: List<Int> = emptyList(),
    val deadHangWideSets: List<Int> = emptyList(),
    val additionalExercises: List<AdditionalExercise> = emptyList(),
    // v2 Two-Session sequenced lists
    val outdoorActivities: List<OutdoorActivityEntry> = emptyList(),
    val gymExercises: List<GymExerciseEntry> = emptyList(),
    val createdAt: String,
    val updatedAt: String
)

class FitnessTypeConverters {
    private val json = Json { ignoreUnknownKeys = true }

    @TypeConverter
    fun fromOutdoorList(value: List<OutdoorActivityEntry>): String = json.encodeToString(value)

    @TypeConverter
    fun toOutdoorList(value: String): List<OutdoorActivityEntry> =
        if (value.isBlank()) emptyList() else json.decodeFromString(value)

    @TypeConverter
    fun fromGymList(value: List<GymExerciseEntry>): String = json.encodeToString(value)

    @TypeConverter
    fun toGymList(value: String): List<GymExerciseEntry> =
        if (value.isBlank()) emptyList() else json.decodeFromString(value)

    @TypeConverter
    fun fromWalkingList(value: List<WalkingInterval>): String = json.encodeToString(value)

    @TypeConverter
    fun toWalkingList(value: String): List<WalkingInterval> =
        if (value.isBlank()) emptyList() else json.decodeFromString(value)

    @TypeConverter
    fun fromIntList(value: List<Int>): String = json.encodeToString(value)

    @TypeConverter
    fun toIntList(value: String): List<Int> =
        if (value.isBlank()) emptyList() else json.decodeFromString(value)

    @TypeConverter
    fun fromAdditionalList(value: List<AdditionalExercise>): String = json.encodeToString(value)

    @TypeConverter
    fun toAdditionalList(value: String): List<AdditionalExercise> =
        if (value.isBlank()) emptyList() else json.decodeFromString(value)

    @TypeConverter
    fun fromSex(value: BiologicalSex?): String? = value?.name

    @TypeConverter
    fun toSex(value: String?): BiologicalSex? = value?.let { BiologicalSex.valueOf(it) }

    @TypeConverter
    fun fromTheme(value: ThemeMode): String = value.name

    @TypeConverter
    fun toTheme(value: String): ThemeMode = ThemeMode.valueOf(value)
}
