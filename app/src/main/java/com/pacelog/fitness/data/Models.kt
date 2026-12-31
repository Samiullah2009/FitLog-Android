package com.pacelog.fitness.data

import androidx.compose.runtime.Immutable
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
enum class DarkPaletteStyle(
    val displayName: String,
    val subtitle: String
) {
    OBSIDIAN_EMERALD("Obsidian Emerald", "Deep slate + electric mint"),
    MIDNIGHT_SAPPHIRE("Midnight Sapphire", "Ocean navy + luminous cyan"),
    AMOLED_BLACK("AMOLED True Black", "Zero-pixel black · max battery"),
    NORDIC_SLATE("Nordic Charcoal", "Warm charcoal + coral & mint")
}

@Serializable
enum class BiologicalSex { MALE, FEMALE }

@Serializable
enum class FitnessGoal(val label: String) {
    ENDURANCE_RUN("1.6 km Endurance"),
    FAT_LOSS("Fat Loss & Conditioning"),
    MUSCLE_STRENGTH("Strength & Muscle"),
    GENERAL_FITNESS("General Wellness"),
    ATHLETIC_PEAK("Athletic Performance")
}

@Serializable
enum class ActivityLevel(val label: String, val multiplier: Double) {
    SEDENTARY("Sedentary (Desk / Minimal)", 1.2),
    LIGHT("Lightly Active (1–2 d/wk)", 1.375),
    MODERATE("Moderately Active (3–5 d/wk)", 1.55),
    ACTIVE("Very Active (6–7 d/wk)", 1.725),
    ATHLETE("Athlete / Twice Daily", 1.9)
}

@Serializable
enum class OutdoorActivityType { CYCLING, WALKING, JOGGING, RUNNING }

@Serializable
enum class DistanceUnit { M, KM }

@Serializable
enum class DurationUnit { MIN, SEC }

@Immutable
@Serializable
data class OutdoorActivityEntry(
    val id: String,
    val type: OutdoorActivityType,
    val distanceKm: Double? = null,
    val distanceMeters: Double? = null,
    val durationMinutes: Double? = null,
    val distanceUnit: DistanceUnit? = null,
    val durationUnit: DurationUnit? = null,
    val durationSeconds: Double? = null
) {
    fun resolvedDistanceUnit(): DistanceUnit =
        distanceUnit ?: if (type == OutdoorActivityType.CYCLING) DistanceUnit.KM else DistanceUnit.M

    fun resolvedDurationUnit(): DurationUnit = durationUnit ?: DurationUnit.MIN

    fun totalDistanceKm(): Double {
        return when (distanceUnit) {
            DistanceUnit.KM -> distanceKm ?: ((distanceMeters ?: 0.0) / 1000.0)
            DistanceUnit.M -> (distanceMeters ?: ((distanceKm ?: 0.0) * 1000.0)) / 1000.0
            null -> if (type == OutdoorActivityType.CYCLING) {
                distanceKm ?: ((distanceMeters ?: 0.0) / 1000.0)
            } else {
                (distanceMeters ?: ((distanceKm ?: 0.0) * 1000.0)) / 1000.0
            }
        }
    }

    fun totalDistanceMeters(): Double = totalDistanceKm() * 1000.0

    fun totalDurationMinutes(): Double {
        if (type == OutdoorActivityType.CYCLING) return 0.0
        return when (durationUnit) {
            DurationUnit.SEC -> (durationSeconds ?: ((durationMinutes ?: 0.0) * 60.0)) / 60.0
            DurationUnit.MIN, null -> durationMinutes ?: ((durationSeconds ?: 0.0) / 60.0)
        }
    }

    fun displayDistanceValue(): Double {
        return if (resolvedDistanceUnit() == DistanceUnit.KM) {
            distanceKm ?: (totalDistanceMeters() / 1000.0)
        } else {
            distanceMeters ?: (totalDistanceKm() * 1000.0)
        }
    }

    fun displayDurationValue(): Double {
        return if (resolvedDurationUnit() == DurationUnit.SEC) {
            durationSeconds ?: ((durationMinutes ?: 0.0) * 60.0)
        } else {
            durationMinutes ?: ((durationSeconds ?: 0.0) / 60.0)
        }
    }
}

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

@Immutable
@Serializable
data class GymExerciseEntry(
    val id: String,
    val type: GymExerciseType,
    val name: String,
    val measurementType: GymMeasurementType,
    val sets: List<Int> = emptyList(),
    val notes: String? = null
)

@Immutable
@Serializable
data class WalkingInterval(
    val id: String,
    val distanceMeters: Double,
    val timeMinutes: Double
)

@Immutable
@Serializable
data class AdditionalExercise(
    val id: String,
    val name: String,
    val sets: List<Int>,
    val durationSeconds: Int? = null,
    val distanceMeters: Int? = null,
    val notes: String? = null
)

@Immutable
@Entity(
    tableName = "accounts",
    indices = [Index(name = "index_accounts_username", value = ["username"], unique = true)]
)
@Serializable
data class AccountEntity(
    @PrimaryKey val id: String,
    val username: String,
    val displayName: String,
    val passwordHash: String, // PBKDF2 salted hash; empty only for auto-migrated legacy local account until user sets one
    val activeProfileId: String,
    val createdAt: String,
    val lastLoginAt: String
)

@Immutable
@Entity(
    tableName = "user_profiles",
    indices = [Index(name = "index_user_profiles_accountId", value = ["accountId"])]
)
@Serializable
data class UserProfileEntity(
    @PrimaryKey val id: String = DEFAULT_PROFILE_ID,
    val accountId: String = DEFAULT_ACCOUNT_ID,
    val profileName: String = "My Profile",
    val dateOfBirth: String,
    val weightKg: Double,
    val heightCm: Double,
    val sex: BiologicalSex? = null,
    val targetWeightKg: Double? = null,
    val fitnessGoal: FitnessGoal = FitnessGoal.ENDURANCE_RUN,
    val activityLevel: ActivityLevel = ActivityLevel.MODERATE,
    val restingHrBpm: Int? = null,
    val waistCm: Double? = null,
    val neckCm: Double? = null,
    val hipCm: Double? = null,
    val bioNote: String? = null,
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val darkPalette: DarkPaletteStyle = DarkPaletteStyle.OBSIDIAN_EMERALD,
    val updatedAt: String
) {
    companion object {
        const val DEFAULT_ACCOUNT_ID = "default-account"
        const val DEFAULT_PROFILE_ID = "default-profile"
    }
}

@Immutable
@Entity(
    tableName = "workouts",
    indices = [Index(name = "index_workouts_profileId_date", value = ["profileId", "date"], unique = true)]
)
@Serializable
data class WorkoutEntity(
    @PrimaryKey val id: String,
    val profileId: String = UserProfileEntity.DEFAULT_PROFILE_ID,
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
    fun toSex(value: String?): BiologicalSex? = value?.let { runCatching { BiologicalSex.valueOf(it) }.getOrNull() }

    @TypeConverter
    fun fromTheme(value: ThemeMode): String = value.name

    @TypeConverter
    fun toTheme(value: String): ThemeMode = runCatching { ThemeMode.valueOf(value) }.getOrDefault(ThemeMode.LIGHT)

    @TypeConverter
    fun fromDarkPalette(value: DarkPaletteStyle): String = value.name

    @TypeConverter
    fun toDarkPalette(value: String): DarkPaletteStyle =
        runCatching { DarkPaletteStyle.valueOf(value) }.getOrDefault(DarkPaletteStyle.OBSIDIAN_EMERALD)

    @TypeConverter
    fun fromFitnessGoal(value: FitnessGoal): String = value.name

    @TypeConverter
    fun toFitnessGoal(value: String): FitnessGoal =
        runCatching { FitnessGoal.valueOf(value) }.getOrDefault(FitnessGoal.ENDURANCE_RUN)

    @TypeConverter
    fun fromActivityLevel(value: ActivityLevel): String = value.name

    @TypeConverter
    fun toActivityLevel(value: String): ActivityLevel =
        runCatching { ActivityLevel.valueOf(value) }.getOrDefault(ActivityLevel.MODERATE)
}
