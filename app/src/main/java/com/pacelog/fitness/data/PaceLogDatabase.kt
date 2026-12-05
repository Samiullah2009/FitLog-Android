package com.pacelog.fitness.data

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.Transaction
import androidx.room.TypeConverters
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import kotlinx.coroutines.flow.Flow
import java.util.UUID

@Dao
interface ProfileDao {
    @Query("SELECT * FROM user_profile WHERE id = 1")
    fun observeProfile(): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profile WHERE id = 1")
    suspend fun getProfile(): UserProfileEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: UserProfileEntity)
}

@Dao
interface WorkoutDao {
    @Query("SELECT * FROM workouts ORDER BY date ASC")
    fun observeAllWorkouts(): Flow<List<WorkoutEntity>>

    @Query("SELECT * FROM workouts ORDER BY date ASC")
    suspend fun getAllWorkoutsAsc(): List<WorkoutEntity>

    @Query("SELECT * FROM workouts WHERE date = :date LIMIT 1")
    suspend fun findByDate(date: String): WorkoutEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(workouts: List<WorkoutEntity>)

    @Query("DELETE FROM workouts WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM workouts")
    suspend fun deleteAll()

    @Transaction
    suspend fun replaceAllAndReindex(workouts: List<WorkoutEntity>) {
        deleteAll()
        val reindexed = workouts.map { migrateLegacyWorkout(it) }
            .sortedBy { it.date }
            .mapIndexed { idx, w -> w.copy(dayNumber = idx + 1) }
        upsertAll(reindexed)
    }

    @Transaction
    suspend fun saveAndReindex(workout: WorkoutEntity) {
        val current = getAllWorkoutsAsc().filter { it.id != workout.id } + workout
        val reindexed = current.map { migrateLegacyWorkout(it) }
            .sortedBy { it.date }
            .mapIndexed { idx, w -> w.copy(dayNumber = idx + 1) }
        upsertAll(reindexed)
    }

    @Transaction
    suspend fun deleteAndReindex(id: String) {
        deleteById(id)
        val remaining = getAllWorkoutsAsc().mapIndexed { idx, w ->
            w.copy(dayNumber = idx + 1)
        }
        upsertAll(remaining)
    }
}

fun migrateLegacyWorkout(w: WorkoutEntity): WorkoutEntity {
    if (w.outdoorActivities.isNotEmpty() || w.gymExercises.isNotEmpty()) {
        return w
    }
    val migratedOutdoor = mutableListOf<OutdoorActivityEntry>()
    if (w.cyclingKm > 0) {
        migratedOutdoor.add(
            OutdoorActivityEntry(UUID.randomUUID().toString(), OutdoorActivityType.CYCLING, distanceKm = w.cyclingKm)
        )
    }
    w.walkingIntervals.forEach { iv ->
        if (iv.distanceMeters > 0 || iv.timeMinutes > 0) {
            migratedOutdoor.add(
                OutdoorActivityEntry(
                    id = iv.id.ifBlank { UUID.randomUUID().toString() },
                    type = OutdoorActivityType.WALKING,
                    distanceMeters = iv.distanceMeters,
                    durationMinutes = iv.timeMinutes
                )
            )
        }
    }
    if (w.runningDistanceM > 0 || w.runningTimeMin > 0) {
        migratedOutdoor.add(
            OutdoorActivityEntry(
                id = UUID.randomUUID().toString(),
                type = OutdoorActivityType.RUNNING,
                distanceMeters = w.runningDistanceM,
                durationMinutes = w.runningTimeMin
            )
        )
    }

    val migratedGym = mutableListOf<GymExerciseEntry>()
    if (w.inclinedPushupSets.isNotEmpty()) {
        migratedGym.add(
            GymExerciseEntry(
                id = UUID.randomUUID().toString(),
                type = GymExerciseType.INCLINED_PUSHUPS,
                name = "Inclined Push-ups",
                measurementType = GymMeasurementType.REPS,
                sets = w.inclinedPushupSets
            )
        )
    }
    if (w.kneePushupSets.isNotEmpty()) {
        migratedGym.add(
            GymExerciseEntry(
                id = UUID.randomUUID().toString(),
                type = GymExerciseType.KNEE_PUSHUPS,
                name = "Knee Push-ups",
                measurementType = GymMeasurementType.REPS,
                sets = w.kneePushupSets
            )
        )
    }
    if (w.deadHangNormalSets.isNotEmpty()) {
        migratedGym.add(
            GymExerciseEntry(
                id = UUID.randomUUID().toString(),
                type = GymExerciseType.DEAD_HANG_NORMAL,
                name = "Dead Hang — Normal Grip",
                measurementType = GymMeasurementType.DURATION_SECONDS,
                sets = w.deadHangNormalSets
            )
        )
    }
    if (w.deadHangWideSets.isNotEmpty()) {
        migratedGym.add(
            GymExerciseEntry(
                id = UUID.randomUUID().toString(),
                type = GymExerciseType.DEAD_HANG_WIDE,
                name = "Dead Hang — Wide Grip",
                measurementType = GymMeasurementType.DURATION_SECONDS,
                sets = w.deadHangWideSets
            )
        )
    }
    w.additionalExercises.forEach { ex ->
        migratedGym.add(
            GymExerciseEntry(
                id = ex.id.ifBlank { UUID.randomUUID().toString() },
                type = GymExerciseType.CUSTOM,
                name = ex.name.ifBlank { "Custom Exercise" },
                measurementType = if (ex.sets.isEmpty() && (ex.durationSeconds ?: 0) > 0) {
                    GymMeasurementType.DURATION_SECONDS
                } else {
                    GymMeasurementType.REPS
                },
                sets = if (ex.sets.isEmpty() && (ex.durationSeconds ?: 0) > 0) {
                    listOf(ex.durationSeconds!!)
                } else {
                    ex.sets
                },
                notes = ex.notes
            )
        )
    }

    return w.copy(outdoorActivities = migratedOutdoor, gymExercises = migratedGym)
}

@Database(
    entities = [UserProfileEntity::class, WorkoutEntity::class],
    version = 2,
    exportSchema = false
)
@TypeConverters(FitnessTypeConverters::class)
abstract class PaceLogDatabase : RoomDatabase() {
    abstract fun profileDao(): ProfileDao
    abstract fun workoutDao(): WorkoutDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE workouts ADD COLUMN outdoorActivities TEXT NOT NULL DEFAULT '[]'")
                db.execSQL("ALTER TABLE workouts ADD COLUMN gymExercises TEXT NOT NULL DEFAULT '[]'")
            }
        }

        @Volatile
        private var INSTANCE: PaceLogDatabase? = null

        fun getInstance(context: Context): PaceLogDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    PaceLogDatabase::class.java,
                    "pacelog_fitness.db"
                )
                    .setJournalMode(JournalMode.TRUNCATE)
                    .addMigrations(MIGRATION_1_2)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
