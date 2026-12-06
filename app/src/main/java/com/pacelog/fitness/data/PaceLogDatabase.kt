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
import java.time.Instant
import java.util.UUID

@Dao
interface AccountDao {
    @Query("SELECT * FROM accounts ORDER BY createdAt ASC")
    fun observeAllAccounts(): Flow<List<AccountEntity>>

    @Query("SELECT * FROM accounts ORDER BY createdAt ASC")
    suspend fun getAllAccounts(): List<AccountEntity>

    @Query("SELECT * FROM accounts WHERE id = :id LIMIT 1")
    suspend fun getById(id: String): AccountEntity?

    @Query("SELECT * FROM accounts WHERE LOWER(username) = LOWER(:username) LIMIT 1")
    suspend fun findByUsername(username: String): AccountEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAccount(account: AccountEntity)

    @Query("UPDATE accounts SET activeProfileId = :profileId WHERE id = :accountId")
    suspend fun updateActiveProfile(accountId: String, profileId: String)

    @Query("UPDATE accounts SET passwordHash = :passwordHash WHERE id = :accountId")
    suspend fun updatePasswordHash(accountId: String, passwordHash: String)

    @Query("UPDATE accounts SET lastLoginAt = :lastLoginAt WHERE id = :accountId")
    suspend fun updateLastLogin(accountId: String, lastLoginAt: String)

    @Query("DELETE FROM accounts WHERE id = :accountId")
    suspend fun deleteAccount(accountId: String)
}

@Dao
interface ProfileDao {
    @Query("SELECT * FROM user_profiles WHERE accountId = :accountId ORDER BY updatedAt DESC")
    fun observeProfilesForAccount(accountId: String): Flow<List<UserProfileEntity>>

    @Query("SELECT * FROM user_profiles WHERE id = :profileId LIMIT 1")
    fun observeProfileById(profileId: String): Flow<UserProfileEntity?>

    @Query("SELECT * FROM user_profiles WHERE id = :profileId LIMIT 1")
    suspend fun getProfileById(profileId: String): UserProfileEntity?

    @Query("SELECT * FROM user_profiles WHERE accountId = :accountId ORDER BY updatedAt DESC")
    suspend fun getProfilesForAccount(accountId: String): List<UserProfileEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertProfile(profile: UserProfileEntity)

    @Query("DELETE FROM user_profiles WHERE id = :profileId")
    suspend fun deleteProfile(profileId: String)
}

@Dao
interface WorkoutDao {
    @Query("SELECT * FROM workouts WHERE profileId = :profileId ORDER BY date ASC")
    fun observeWorkoutsForProfile(profileId: String): Flow<List<WorkoutEntity>>

    @Query("SELECT * FROM workouts WHERE profileId = :profileId ORDER BY date ASC")
    suspend fun getAllWorkoutsForProfileAsc(profileId: String): List<WorkoutEntity>

    @Query("SELECT * FROM workouts WHERE profileId = :profileId AND date = :date LIMIT 1")
    suspend fun findByProfileAndDate(profileId: String, date: String): WorkoutEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(workouts: List<WorkoutEntity>)

    @Query("DELETE FROM workouts WHERE id = :id")
    suspend fun deleteById(id: String)

    @Query("DELETE FROM workouts WHERE profileId = :profileId")
    suspend fun deleteAllForProfile(profileId: String)

    @Transaction
    suspend fun replaceAllForProfileAndReindex(profileId: String, workouts: List<WorkoutEntity>) {
        deleteAllForProfile(profileId)
        val reindexed = workouts.map { migrateLegacyWorkout(it).copy(profileId = profileId) }
            .sortedBy { it.date }
            .mapIndexed { idx, w -> w.copy(dayNumber = idx + 1) }
        upsertAll(reindexed)
    }

    @Transaction
    suspend fun saveAndReindex(workout: WorkoutEntity) {
        val current = getAllWorkoutsForProfileAsc(workout.profileId).filter { it.id != workout.id } + workout
        val reindexed = current.map { migrateLegacyWorkout(it).copy(profileId = workout.profileId) }
            .sortedBy { it.date }
            .mapIndexed { idx, w -> w.copy(dayNumber = idx + 1) }
        upsertAll(reindexed)
    }

    @Transaction
    suspend fun deleteAndReindex(profileId: String, id: String) {
        deleteById(id)
        val remaining = getAllWorkoutsForProfileAsc(profileId).mapIndexed { idx, w ->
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
    entities = [AccountEntity::class, UserProfileEntity::class, WorkoutEntity::class],
    version = 3,
    exportSchema = false
)
@TypeConverters(FitnessTypeConverters::class)
abstract class PaceLogDatabase : RoomDatabase() {
    abstract fun accountDao(): AccountDao
    abstract fun profileDao(): ProfileDao
    abstract fun workoutDao(): WorkoutDao

    companion object {
        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE workouts ADD COLUMN outdoorActivities TEXT NOT NULL DEFAULT '[]'")
                db.execSQL("ALTER TABLE workouts ADD COLUMN gymExercises TEXT NOT NULL DEFAULT '[]'")
            }
        }

        val MIGRATION_2_3 = object : Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                val now = Instant.now().toString()

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS accounts (
                        id TEXT NOT NULL PRIMARY KEY,
                        username TEXT NOT NULL,
                        displayName TEXT NOT NULL,
                        passwordHash TEXT NOT NULL,
                        activeProfileId TEXT NOT NULL,
                        createdAt TEXT NOT NULL,
                        lastLoginAt TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_accounts_username ON accounts(username)")

                db.execSQL(
                    """
                    CREATE TABLE IF NOT EXISTS user_profiles (
                        id TEXT NOT NULL PRIMARY KEY,
                        accountId TEXT NOT NULL,
                        profileName TEXT NOT NULL,
                        dateOfBirth TEXT NOT NULL,
                        weightKg REAL NOT NULL,
                        heightCm REAL NOT NULL,
                        sex TEXT,
                        targetWeightKg REAL,
                        fitnessGoal TEXT NOT NULL,
                        activityLevel TEXT NOT NULL,
                        restingHrBpm INTEGER,
                        waistCm REAL,
                        neckCm REAL,
                        hipCm REAL,
                        bioNote TEXT,
                        themeMode TEXT NOT NULL,
                        darkPalette TEXT NOT NULL,
                        updatedAt TEXT NOT NULL
                    )
                    """.trimIndent()
                )
                db.execSQL("CREATE INDEX IF NOT EXISTS index_user_profiles_accountId ON user_profiles(accountId)")

                // Preserve any existing v2 user profile seamlessly
                val cursor = db.query("SELECT dateOfBirth, weightKg, heightCm, sex, themeMode, updatedAt FROM user_profile LIMIT 1")
                if (cursor.moveToFirst()) {
                    val dob = cursor.getString(0) ?: "1998-01-01"
                    val weight = cursor.getDouble(1)
                    val height = cursor.getDouble(2)
                    val sex = if (cursor.isNull(3)) null else cursor.getString(3)
                    val theme = cursor.getString(4) ?: "DARK"
                    val updated = cursor.getString(5) ?: now

                    db.execSQL(
                        "INSERT OR IGNORE INTO accounts (id, username, displayName, passwordHash, activeProfileId, createdAt, lastLoginAt) VALUES (?, ?, ?, ?, ?, ?, ?)",
                        arrayOf(UserProfileEntity.DEFAULT_ACCOUNT_ID, "athlete", "Primary Account", "", UserProfileEntity.DEFAULT_PROFILE_ID, now, now)
                    )
                    db.execSQL(
                        """
                        INSERT OR IGNORE INTO user_profiles (
                            id, accountId, profileName, dateOfBirth, weightKg, heightCm, sex,
                            targetWeightKg, fitnessGoal, activityLevel, restingHrBpm, waistCm, neckCm, hipCm, bioNote,
                            themeMode, darkPalette, updatedAt
                        ) VALUES (?, ?, ?, ?, ?, ?, ?, NULL, ?, ?, NULL, NULL, NULL, NULL, NULL, ?, ?, ?)
                        """.trimIndent(),
                        arrayOf(
                            UserProfileEntity.DEFAULT_PROFILE_ID,
                            UserProfileEntity.DEFAULT_ACCOUNT_ID,
                            "Primary Profile",
                            dob,
                            weight,
                            height,
                            sex,
                            FitnessGoal.ENDURANCE_RUN.name,
                            ActivityLevel.MODERATE.name,
                            theme,
                            DarkPaletteStyle.OBSIDIAN_EMERALD.name,
                            updated
                        )
                    )
                }
                cursor.close()
                db.execSQL("DROP TABLE IF EXISTS user_profile")

                // Scope workouts by profileId while preserving all existing records
                db.execSQL("ALTER TABLE workouts ADD COLUMN profileId TEXT NOT NULL DEFAULT '${UserProfileEntity.DEFAULT_PROFILE_ID}'")
                db.execSQL("DROP INDEX IF EXISTS index_workouts_date")
                db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS index_workouts_profileId_date ON workouts(profileId, date)")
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
                    .addMigrations(MIGRATION_1_2, MIGRATION_2_3)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
