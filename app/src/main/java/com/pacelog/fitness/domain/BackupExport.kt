package com.pacelog.fitness.domain

import com.pacelog.fitness.data.AccountEntity
import com.pacelog.fitness.data.UserProfileEntity
import com.pacelog.fitness.data.WorkoutEntity
import com.pacelog.fitness.data.migrateLegacyWorkout
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.Instant

@Serializable
data class BackupPayload(
    val schemaVersion: Int = 4,
    val exportedAt: String = Instant.now().toString(),
    val app: String = "StridePulse",
    val profile: UserProfileEntity? = null,
    val workouts: List<WorkoutEntity> = emptyList()
)

@Serializable
data class SyncScheduleEntry(
    val profileId: String,
    val plan1Days: List<Int> = emptyList(),
    val plan2Days: List<Int> = emptyList()
)

@Serializable
data class SyncBundlePayload(
    val schemaVersion: Int = 5,
    val bundleType: String = "stridepulse_sync_bundle",
    val exportedAt: String = Instant.now().toString(),
    val app: String = "StridePulse",
    val accounts: List<AccountEntity> = emptyList(),
    val profiles: List<UserProfileEntity> = emptyList(),
    val workouts: List<WorkoutEntity> = emptyList(),
    val schedules: List<SyncScheduleEntry> = emptyList(),
    val clockTheme: String = "ANALOG",
    val tickSound: String = "MECHANICAL_WATCH",
    val alarmSound: String = "CRYSTAL_CHIME",
    val sfxEnabled: Boolean = true,
    val countdownBeep: Boolean = true
)

object BackupExport {
    private val json = Json {
        prettyPrint = false
        ignoreUnknownKeys = true
    }

    private val prettyJson = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
    }

    fun exportJson(profile: UserProfileEntity?, workouts: List<WorkoutEntity>): String {
        val sorted = workouts.map { migrateLegacyWorkout(it) }
            .sortedBy { it.date }
            .mapIndexed { idx, w -> w.copy(dayNumber = idx + 1) }
        return prettyJson.encodeToString(BackupPayload(profile = profile, workouts = sorted))
    }

    fun importJson(raw: String): Result<BackupPayload> = runCatching {
        val payload = json.decodeFromString<BackupPayload>(raw)
        val reindexed = payload.workouts
            .map { migrateLegacyWorkout(it) }
            .distinctBy { it.date }
            .sortedBy { it.date }
            .mapIndexed { idx, w -> w.copy(dayNumber = idx + 1) }
        payload.copy(workouts = reindexed)
    }

    fun exportSyncBundle(bundle: SyncBundlePayload): String {
        return json.encodeToString(bundle)
    }

    fun importSyncBundleOrBackup(raw: String): Result<SyncBundlePayload> = runCatching {
        if (raw.contains("stridepulse_sync_bundle")) {
            val parsed = json.decodeFromString<SyncBundlePayload>(raw)
            parsed.copy(workouts = parsed.workouts.map { migrateLegacyWorkout(it) })
        } else {
            val legacy = json.decodeFromString<BackupPayload>(raw)
            val profList = legacy.profile?.let { listOf(it) } ?: emptyList()
            SyncBundlePayload(
                schemaVersion = legacy.schemaVersion,
                bundleType = "stridepulse_sync_bundle",
                exportedAt = legacy.exportedAt,
                profiles = profList,
                workouts = legacy.workouts.map { migrateLegacyWorkout(it) }
            )
        }
    }

    fun exportCsv(workouts: List<WorkoutEntity>, weightKg: Double = 70.0): String {
        val sorted = workouts.map { migrateLegacyWorkout(it) }
            .sortedBy { it.date }
            .mapIndexed { idx, w -> w.copy(dayNumber = idx + 1) }
        val sb = StringBuilder()
        sb.appendLine("Day,Date,OutdoorEntries,Cycling(km),Walking(m),Walking(min),Jogging(m),Jogging(min),Running(m),Running(min),GymSets,InclinedPushups,KneePushups,Plank(s),NormalHang(s),WideHang(s),CaloriesMin(kcal),CaloriesMax(kcal)")
        for (w in sorted) {
            val t = FitnessCalculations.computeDayTotals(w, weightKg)
            sb.appendLine(
                "${w.dayNumber},${w.date},${t.outdoorEntriesCount},%.2f,%.0f,%.1f,%.0f,%.1f,%.0f,%.1f,${t.totalGymSets},${t.inclinedReps},${t.kneeReps},${t.plankSeconds},${t.normalHangSeconds},${t.wideHangSeconds},${t.totalCalories.minKcal},${t.totalCalories.maxKcal}"
                    .format(t.cyclingKm, t.walkingDistanceM, t.walkingTimeMin, t.joggingDistanceM, t.joggingTimeMin, t.runningDistanceM, t.runningTimeMin)
            )
        }
        return sb.toString()
    }
}
