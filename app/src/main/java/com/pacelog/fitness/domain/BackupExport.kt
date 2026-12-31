package com.pacelog.fitness.domain

import com.pacelog.fitness.data.AccountEntity
import com.pacelog.fitness.data.ActivityLevel
import com.pacelog.fitness.data.BiologicalSex
import com.pacelog.fitness.data.DarkPaletteStyle
import com.pacelog.fitness.data.DistanceUnit
import com.pacelog.fitness.data.DurationUnit
import com.pacelog.fitness.data.FitnessGoal
import com.pacelog.fitness.data.GymExerciseEntry
import com.pacelog.fitness.data.GymExerciseType
import com.pacelog.fitness.data.GymMeasurementType
import com.pacelog.fitness.data.OutdoorActivityEntry
import com.pacelog.fitness.data.OutdoorActivityType
import com.pacelog.fitness.data.ThemeMode
import com.pacelog.fitness.data.UserProfileEntity
import com.pacelog.fitness.data.WorkoutEntity
import com.pacelog.fitness.data.migrateLegacyWorkout
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonArray
import kotlinx.serialization.json.JsonElement
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.booleanOrNull
import kotlinx.serialization.json.doubleOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonObject
import java.time.Instant
import java.util.UUID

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
    val schemaVersion: Int = 6,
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

    private fun JsonElement?.asStr(): String? = (this as? JsonPrimitive)?.takeIf { it.isString }?.content
    private fun JsonElement?.asDbl(): Double? = (this as? JsonPrimitive)?.doubleOrNull
    private fun JsonElement?.asIntVal(): Int? = (this as? JsonPrimitive)?.intOrNull
    private fun JsonElement?.asBool(): Boolean? = (this as? JsonPrimitive)?.booleanOrNull

    private fun parseGoal(raw: String?): FitnessGoal = when (raw?.lowercase()) {
        "endurance", "endurance_run" -> FitnessGoal.ENDURANCE_RUN
        "fat_loss" -> FitnessGoal.FAT_LOSS
        "muscle_tone", "muscle_strength" -> FitnessGoal.MUSCLE_STRENGTH
        "test_prep", "athletic_peak" -> FitnessGoal.ATHLETIC_PEAK
        else -> FitnessGoal.GENERAL_FITNESS
    }

    private fun parseActivity(raw: String?): ActivityLevel = when (raw?.lowercase()) {
        "sedentary" -> ActivityLevel.SEDENTARY
        "light" -> ActivityLevel.LIGHT
        "active" -> ActivityLevel.ACTIVE
        "athlete" -> ActivityLevel.ATHLETE
        else -> ActivityLevel.MODERATE
    }

    private fun parseSex(raw: String?): BiologicalSex? = when (raw?.lowercase()) {
        "male" -> BiologicalSex.MALE
        "female" -> BiologicalSex.FEMALE
        else -> null
    }

    private fun parseTheme(raw: String?): ThemeMode = when (raw?.lowercase()) {
        "light" -> ThemeMode.LIGHT
        "system" -> ThemeMode.SYSTEM
        else -> ThemeMode.DARK
    }

    private fun parseDarkPalette(raw: String?): DarkPaletteStyle = when (raw?.lowercase()) {
        "midnight_sapphire" -> DarkPaletteStyle.MIDNIGHT_SAPPHIRE
        "amoled_black" -> DarkPaletteStyle.AMOLED_BLACK
        "nordic_slate" -> DarkPaletteStyle.NORDIC_SLATE
        else -> DarkPaletteStyle.OBSIDIAN_EMERALD
    }

    private fun parseOutdoor(obj: JsonObject): OutdoorActivityEntry {
        val tStr = obj["type"].asStr()?.uppercase() ?: "RUNNING"
        val type = runCatching { OutdoorActivityType.valueOf(tStr) }.getOrDefault(OutdoorActivityType.RUNNING)
        val distU = obj["distanceUnit"].asStr()?.uppercase()
            ?.let { runCatching { DistanceUnit.valueOf(it) }.getOrNull() }
        val durU = obj["durationUnit"].asStr()?.uppercase()
            ?.let { runCatching { DurationUnit.valueOf(it) }.getOrNull() }
        return OutdoorActivityEntry(
            id = obj["id"].asStr().orEmpty().ifBlank { UUID.randomUUID().toString() },
            type = type,
            distanceKm = obj["distanceKm"].asDbl(),
            distanceMeters = obj["distanceMeters"].asDbl(),
            durationMinutes = obj["durationMinutes"].asDbl(),
            distanceUnit = distU,
            durationUnit = durU,
            durationSeconds = obj["durationSeconds"].asDbl()
        )
    }

    private fun parseGym(obj: JsonObject): GymExerciseEntry {
        val tStr = obj["type"].asStr()?.uppercase() ?: "CUSTOM"
        val type = runCatching { GymExerciseType.valueOf(tStr) }.getOrDefault(GymExerciseType.CUSTOM)
        val mStr = obj["measurementType"].asStr()?.uppercase() ?: "REPS"
        val mt = runCatching { GymMeasurementType.valueOf(mStr) }.getOrDefault(GymMeasurementType.REPS)
        val sets = (obj["sets"] as? JsonArray)
            ?.mapNotNull { it.asIntVal()?.coerceAtLeast(0) }
            ?: emptyList()
        return GymExerciseEntry(
            id = obj["id"].asStr().orEmpty().ifBlank { UUID.randomUUID().toString() },
            type = type,
            name = obj["name"].asStr().orEmpty().ifBlank { "Exercise" },
            measurementType = mt,
            sets = sets,
            notes = obj["notes"].asStr()?.takeIf { it.isNotBlank() }
        )
    }

    private fun parseAccount(obj: JsonObject, nowIso: String): AccountEntity {
        val username = obj["username"].asStr()
            ?: obj["displayName"].asStr()
            ?: "personal"
        val display = obj["displayName"].asStr() ?: username
        val created = obj["createdAt"].asStr() ?: nowIso
        val lastLogin = obj["lastLoginAt"].asStr() ?: obj["updatedAt"].asStr() ?: created
        return AccountEntity(
            id = obj["id"].asStr().orEmpty().ifBlank { UserProfileEntity.DEFAULT_ACCOUNT_ID },
            username = username.trim().ifBlank { "personal" },
            displayName = display.trim().ifBlank { username.trim().ifBlank { "Personal" } },
            passwordHash = obj["passwordHash"].asStr().orEmpty(),
            activeProfileId = obj["activeProfileId"].asStr().orEmpty(),
            createdAt = created,
            lastLoginAt = lastLogin
        )
    }

    private fun parseProfile(
        obj: JsonObject,
        fallbackAccId: String,
        fallbackTheme: ThemeMode,
        fallbackPalette: DarkPaletteStyle,
        nowIso: String
    ): UserProfileEntity? {
        val weight = obj["weightKg"].asDbl() ?: return null
        val height = obj["heightCm"].asDbl() ?: return null
        if (weight <= 0 || height <= 0) return null
        val dobRaw = obj["dateOfBirth"].asStr().orEmpty()
        val dob = if (dobRaw.matches(Regex("^\\d{4}-\\d{2}-\\d{2}$"))) dobRaw else "1998-01-01"
        return UserProfileEntity(
            id = obj["id"].asStr().orEmpty().ifBlank { UserProfileEntity.DEFAULT_PROFILE_ID },
            accountId = obj["accountId"].asStr().orEmpty().ifBlank { fallbackAccId },
            profileName = obj["profileName"].asStr().orEmpty().ifBlank { "Athlete" },
            dateOfBirth = dob,
            weightKg = weight.coerceIn(10.0, 400.0),
            heightCm = height.coerceIn(50.0, 260.0),
            sex = parseSex(obj["sex"].asStr()),
            targetWeightKg = obj["targetWeightKg"].asDbl(),
            fitnessGoal = parseGoal(obj["fitnessGoal"].asStr()),
            activityLevel = parseActivity(obj["activityLevel"].asStr()),
            restingHrBpm = obj["restingHrBpm"].asIntVal(),
            waistCm = obj["waistCm"].asDbl(),
            neckCm = obj["neckCm"].asDbl(),
            hipCm = obj["hipCm"].asDbl(),
            bioNote = obj["bioNote"].asStr()?.takeIf { it.isNotBlank() },
            themeMode = obj["themeMode"].asStr()?.let(::parseTheme) ?: fallbackTheme,
            darkPalette = obj["darkPalette"].asStr()?.let(::parseDarkPalette) ?: fallbackPalette,
            updatedAt = obj["updatedAt"].asStr() ?: nowIso
        )
    }

    private fun parseWorkout(obj: JsonObject, fallbackProfId: String, nowIso: String): WorkoutEntity? {
        val dateStr = obj["date"].asStr()?.trim() ?: return null
        if (!dateStr.matches(Regex("^\\d{4}-\\d{2}-\\d{2}$"))) return null
        val outdoor = (obj["outdoorActivities"] as? JsonArray)
            ?.mapNotNull { (it as? JsonObject)?.let(::parseOutdoor) }
            ?: emptyList()
        val gym = (obj["gymExercises"] as? JsonArray)
            ?.mapNotNull { (it as? JsonObject)?.let(::parseGym) }
            ?: emptyList()
        val raw = WorkoutEntity(
            id = obj["id"].asStr().orEmpty().ifBlank { UUID.randomUUID().toString() },
            profileId = obj["profileId"].asStr().orEmpty().ifBlank { fallbackProfId },
            dayNumber = (obj["dayNumber"].asIntVal() ?: 1).coerceAtLeast(1),
            date = dateStr,
            cyclingKm = obj["cyclingKm"].asDbl() ?: 0.0,
            runningDistanceM = obj["runningDistanceM"].asDbl() ?: 0.0,
            runningTimeMin = obj["runningTimeMin"].asDbl() ?: 0.0,
            inclinedPushupSets = (obj["inclinedPushupSets"] as? JsonArray)?.mapNotNull { it.asIntVal() } ?: emptyList(),
            kneePushupSets = (obj["kneePushupSets"] as? JsonArray)?.mapNotNull { it.asIntVal() } ?: emptyList(),
            deadHangNormalSets = (obj["deadHangNormalSets"] as? JsonArray)?.mapNotNull { it.asIntVal() } ?: emptyList(),
            deadHangWideSets = (obj["deadHangWideSets"] as? JsonArray)?.mapNotNull { it.asIntVal() } ?: emptyList(),
            outdoorActivities = outdoor,
            gymExercises = gym,
            createdAt = obj["createdAt"].asStr() ?: nowIso,
            updatedAt = obj["updatedAt"].asStr() ?: nowIso
        )
        return migrateLegacyWorkout(raw)
    }

    fun exportJson(profile: UserProfileEntity?, workouts: List<WorkoutEntity>): String {
        val sorted = workouts.map { migrateLegacyWorkout(it) }
            .sortedBy { it.date }
            .mapIndexed { idx, w -> w.copy(dayNumber = idx + 1) }
        return prettyJson.encodeToString(BackupPayload(schemaVersion = 6, profile = profile, workouts = sorted))
    }

    fun importJson(raw: String): Result<BackupPayload> =
        importSyncBundleOrBackup(raw).map { bundle ->
            val firstProf = bundle.profiles.firstOrNull()
            val reindexed = bundle.workouts
                .map { migrateLegacyWorkout(it) }
                .distinctBy { it.date }
                .sortedBy { it.date }
                .mapIndexed { idx, w -> w.copy(dayNumber = idx + 1) }
            BackupPayload(
                schemaVersion = bundle.schemaVersion,
                exportedAt = bundle.exportedAt,
                app = bundle.app,
                profile = firstProf,
                workouts = reindexed
            )
        }

    fun exportSyncBundle(bundle: SyncBundlePayload): String {
        return prettyJson.encodeToString(bundle)
    }

    /**
     * Universal JSON parser supporting v1–v3 legacy, v4.00+ single-profile, v5.x, and v6.00
     * multi-profile backups from BOTH Web (lowercase enums) and Android (uppercase enums).
     */
    fun importSyncBundleOrBackup(raw: String): Result<SyncBundlePayload> = runCatching {
        val root = json.parseToJsonElement(raw).jsonObject
        val nowIso = Instant.now().toString()
        val schemaVersion = root["schemaVersion"].asIntVal() ?: 4
        val exportedAt = root["exportedAt"].asStr() ?: nowIso
        val theme = parseTheme(root["theme"].asStr())
        val darkPalette = parseDarkPalette(root["darkPalette"].asStr())

        val accounts = (root["accounts"] as? JsonArray)
            ?.mapNotNull { (it as? JsonObject)?.let { o -> parseAccount(o, nowIso) } }
            ?.toMutableList()
            ?: mutableListOf()

        val defaultAccId = accounts.firstOrNull()?.id ?: UserProfileEntity.DEFAULT_ACCOUNT_ID

        val profiles = mutableListOf<UserProfileEntity>()
        val profilesArr = root["profiles"] as? JsonArray
        if (profilesArr != null) {
            profilesArr.forEach { el ->
                (el as? JsonObject)?.let { o ->
                    parseProfile(o, defaultAccId, theme, darkPalette, nowIso)?.let { profiles.add(it) }
                }
            }
        } else {
            (root["profile"] as? JsonObject)?.let { o ->
                parseProfile(o, defaultAccId, theme, darkPalette, nowIso)?.let { profiles.add(it) }
            }
        }

        if (profiles.isNotEmpty() && accounts.isEmpty()) {
            accounts.add(
                AccountEntity(
                    id = profiles.first().accountId.ifBlank { UserProfileEntity.DEFAULT_ACCOUNT_ID },
                    username = "personal",
                    displayName = "Personal",
                    passwordHash = "",
                    activeProfileId = profiles.first().id,
                    createdAt = nowIso,
                    lastLoginAt = nowIso
                )
            )
        }

        val fallbackProfId = profiles.firstOrNull()?.id ?: UserProfileEntity.DEFAULT_PROFILE_ID
        val workoutsArr = root["workouts"] as? JsonArray
            ?: throw IllegalArgumentException("Backup JSON is missing a workouts list.")

        val workouts = workoutsArr
            .mapNotNull { (it as? JsonObject)?.let { o -> parseWorkout(o, fallbackProfId, nowIso) } }
            .groupBy { it.profileId }
            .flatMap { (_, list) ->
                list.distinctBy { it.date }
                    .sortedBy { it.date }
                    .mapIndexed { idx, w -> w.copy(dayNumber = idx + 1) }
            }

        val schedules = (root["schedules"] as? JsonArray)
            ?.mapNotNull { el ->
                val o = el as? JsonObject ?: return@mapNotNull null
                val pid = o["profileId"].asStr().orEmpty().ifBlank { fallbackProfId }
                val p1 = (o["plan1Days"] as? JsonArray)?.mapNotNull { it.asIntVal() } ?: emptyList()
                val p2 = (o["plan2Days"] as? JsonArray)?.mapNotNull { it.asIntVal() } ?: emptyList()
                SyncScheduleEntry(pid, p1, p2)
            }
            ?: emptyList()

        val rawClock = (root["clockTheme"].asStr() ?: "ANALOG").uppercase().let {
            if (it == "LIQUID") "LIQUID_RING" else it
        }

        SyncBundlePayload(
            schemaVersion = schemaVersion,
            bundleType = "stridepulse_sync_bundle",
            exportedAt = exportedAt,
            app = "StridePulse",
            accounts = accounts,
            profiles = profiles,
            workouts = workouts,
            schedules = schedules,
            clockTheme = rawClock,
            tickSound = (root["tickSound"].asStr() ?: "MECHANICAL_WATCH").uppercase(),
            alarmSound = (root["alarmSound"].asStr() ?: "CRYSTAL_CHIME").uppercase(),
            sfxEnabled = root["sfxEnabled"].asBool() ?: true,
            countdownBeep = root["countdownBeep"].asBool() ?: root["countdown321Beep"].asBool() ?: true
        )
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
