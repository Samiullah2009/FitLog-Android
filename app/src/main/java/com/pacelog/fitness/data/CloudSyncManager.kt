package com.pacelog.fitness.data

import android.content.Context
import android.os.Build
import androidx.credentials.CredentialManager
import androidx.credentials.CustomCredential
import androidx.credentials.GetCredentialRequest
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.credentials.exceptions.GetCredentialException
import com.google.android.libraries.identity.googleid.GetGoogleIdOption
import com.google.android.libraries.identity.googleid.GoogleIdTokenCredential
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.GoogleAuthProvider
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.WriteBatch
import com.pacelog.fitness.StridePulseApp
import com.pacelog.fitness.domain.AlarmSoundId
import com.pacelog.fitness.domain.ClockThemeStyle
import com.pacelog.fitness.domain.SyncScheduleEntry
import com.pacelog.fitness.domain.TickSoundId
import com.pacelog.fitness.ui.ClockSettingsState
import kotlinx.coroutines.tasks.await
import java.time.Instant

data class CloudSyncSnapshot(
    val accounts: List<AccountEntity>,
    val profiles: List<UserProfileEntity>,
    val workouts: List<WorkoutEntity>,
    val schedules: List<SyncScheduleEntry>,
    val themeMode: ThemeMode,
    val darkPalette: DarkPaletteStyle,
    val clockSettings: ClockSettingsState
)

data class CloudSyncResult(
    val merged: CloudSyncSnapshot,
    val pushed: Int,
    val pulled: Int,
    val syncedAt: String
)

/**
 * Bidirectional Firebase Auth + Firestore Cloud Sync manager.
 * Uses the exact same Firestore database ID & /users/{uid}/sync_* schema as the StridePulse Web app
 * so Device A and Device B signed in with the same Gmail stay seamlessly synchronized.
 */
object CloudSyncManager {
    private const val BATCH_CHUNK_SIZE = 320

    private val auth: FirebaseAuth?
        get() = runCatching { FirebaseAuth.getInstance() }.getOrNull()

    private val firestore: FirebaseFirestore?
        get() = runCatching {
            val app = FirebaseApp.getInstance()
            FirebaseFirestore.getInstance(app, StridePulseApp.FIRESTORE_DATABASE_ID)
        }.getOrNull()

    val currentUser: FirebaseUser?
        get() = auth?.currentUser

    val currentUserEmail: String?
        get() = auth?.currentUser?.email

    suspend fun signInWithGoogle(activityContext: Context): Result<FirebaseUser> {
        val fbAuth = auth ?: return Result.failure(
            IllegalStateException("Firebase Auth is not initialized on this device.")
        )
        return try {
            val credentialManager = CredentialManager.create(activityContext)
            val googleIdOption = GetGoogleIdOption.Builder()
                .setFilterByAuthorizedAccounts(false)
                .setServerClientId(StridePulseApp.GOOGLE_WEB_CLIENT_ID)
                .setAutoSelectEnabled(false)
                .build()

            val request = GetCredentialRequest.Builder()
                .addCredentialOption(googleIdOption)
                .build()

            val result = credentialManager.getCredential(
                request = request,
                context = activityContext
            )

            val credential = result.credential
            if (credential is CustomCredential &&
                credential.type == GoogleIdTokenCredential.TYPE_GOOGLE_ID_TOKEN_CREDENTIAL
            ) {
                val googleCred = GoogleIdTokenCredential.createFrom(credential.data)
                val firebaseCred = GoogleAuthProvider.getCredential(googleCred.idToken, null)
                val authResult = fbAuth.signInWithCredential(firebaseCred).await()
                val user = authResult.user
                    ?: return Result.failure(IllegalStateException("Google sign-in returned no user."))
                if (!user.isEmailVerified) {
                    return Result.failure(
                        IllegalStateException("Use a verified Gmail account to enable cloud sync.")
                    )
                }
                Result.success(user)
            } else {
                Result.failure(IllegalStateException("Unsupported sign-in credential type."))
            }
        } catch (_: GetCredentialCancellationException) {
            Result.failure(IllegalStateException("Google sign-in cancelled."))
        } catch (e: GetCredentialException) {
            val msg = e.message.orEmpty()
            val friendly = if (msg.contains("DEVELOPER_ERROR", ignoreCase = true) ||
                msg.contains("10", ignoreCase = true) ||
                msg.contains("No credentials available", ignoreCase = true)
            ) {
                "Google Sign-In requires this APK's SHA-1 fingerprint to be registered in Firebase Console (high-purpose-4lhpf). You can use offline .json restore or Web Gmail sync in the meantime."
            } else {
                e.message ?: "Google sign-in failed."
            }
            Result.failure(IllegalStateException(friendly, e))
        } catch (e: Exception) {
            Result.failure(IllegalStateException(e.message ?: "Unable to connect to Gmail."))
        }
    }

    fun signOut() {
        runCatching { auth?.signOut() }
    }

    private fun sanitizeDocId(raw: String, prefix: String): String {
        val clean = raw.trim().replace(Regex("[^a-zA-Z0-9_-]"), "-").replace(Regex("-+"), "-").take(120)
        return clean.ifBlank { "$prefix-${System.currentTimeMillis()}" }
    }

    private fun parseTimeMs(iso: String?): Long {
        if (iso.isNullOrBlank()) return 0L
        return runCatching { Instant.parse(iso).toEpochMilli() }.getOrDefault(0L)
    }

    private fun isIsoDate(raw: String): Boolean =
        raw.matches(Regex("^\\d{4}-\\d{2}-\\d{2}$"))

    private fun goalToWeb(goal: FitnessGoal): String = when (goal) {
        FitnessGoal.ENDURANCE_RUN -> "endurance"
        FitnessGoal.FAT_LOSS -> "fat_loss"
        FitnessGoal.MUSCLE_STRENGTH -> "muscle_tone"
        FitnessGoal.GENERAL_FITNESS -> "general_health"
        FitnessGoal.ATHLETIC_PEAK -> "test_prep"
    }

    private fun webToGoal(raw: String?): FitnessGoal = when (raw?.lowercase()) {
        "endurance", "endurance_run" -> FitnessGoal.ENDURANCE_RUN
        "fat_loss" -> FitnessGoal.FAT_LOSS
        "muscle_tone", "muscle_strength" -> FitnessGoal.MUSCLE_STRENGTH
        "test_prep", "athletic_peak" -> FitnessGoal.ATHLETIC_PEAK
        else -> FitnessGoal.GENERAL_FITNESS
    }

    private fun webToActivity(raw: String?): ActivityLevel = when (raw?.lowercase()) {
        "sedentary" -> ActivityLevel.SEDENTARY
        "light" -> ActivityLevel.LIGHT
        "active" -> ActivityLevel.ACTIVE
        "athlete" -> ActivityLevel.ATHLETE
        else -> ActivityLevel.MODERATE
    }

    private fun webToTheme(raw: String?): ThemeMode = when (raw?.lowercase()) {
        "light" -> ThemeMode.LIGHT
        "system" -> ThemeMode.SYSTEM
        else -> ThemeMode.DARK
    }

    private fun webToPalette(raw: String?): DarkPaletteStyle = when (raw?.lowercase()) {
        "midnight_sapphire" -> DarkPaletteStyle.MIDNIGHT_SAPPHIRE
        "amoled_black" -> DarkPaletteStyle.AMOLED_BLACK
        "nordic_slate" -> DarkPaletteStyle.NORDIC_SLATE
        else -> DarkPaletteStyle.OBSIDIAN_EMERALD
    }

    private fun clockThemeToWeb(style: ClockThemeStyle): String = when (style) {
        ClockThemeStyle.ANALOG -> "analog"
        ClockThemeStyle.DIGITAL -> "digital"
        ClockThemeStyle.LIQUID_RING -> "liquid"
    }

    private fun webToClockTheme(raw: String?): ClockThemeStyle = when (raw?.lowercase()) {
        "digital" -> ClockThemeStyle.DIGITAL
        "liquid", "liquid_ring" -> ClockThemeStyle.LIQUID_RING
        else -> ClockThemeStyle.ANALOG
    }

    private fun outdoorToMap(entry: OutdoorActivityEntry): Map<String, Any> {
        val m = mutableMapOf<String, Any>(
            "id" to entry.id,
            "type" to entry.type.name.lowercase()
        )
        entry.distanceKm?.let { m["distanceKm"] = it }
        entry.distanceMeters?.let { m["distanceMeters"] = it }
        entry.durationMinutes?.let { m["durationMinutes"] = it }
        entry.distanceUnit?.let { m["distanceUnit"] = it.name.lowercase() }
        entry.durationUnit?.let { m["durationUnit"] = it.name.lowercase() }
        entry.durationSeconds?.let { m["durationSeconds"] = it }
        return m
    }

    private fun mapToOutdoor(raw: Map<*, *>): OutdoorActivityEntry {
        val tStr = (raw["type"] as? String)?.uppercase() ?: "RUNNING"
        val t = runCatching { OutdoorActivityType.valueOf(tStr) }.getOrDefault(OutdoorActivityType.RUNNING)
        val distU = (raw["distanceUnit"] as? String)?.uppercase()
            ?.let { runCatching { DistanceUnit.valueOf(it) }.getOrNull() }
        val durU = (raw["durationUnit"] as? String)?.uppercase()
            ?.let { runCatching { DurationUnit.valueOf(it) }.getOrNull() }
        return OutdoorActivityEntry(
            id = (raw["id"] as? String).orEmpty().ifBlank { "oa-${System.nanoTime()}" },
            type = t,
            distanceKm = (raw["distanceKm"] as? Number)?.toDouble(),
            distanceMeters = (raw["distanceMeters"] as? Number)?.toDouble(),
            durationMinutes = (raw["durationMinutes"] as? Number)?.toDouble(),
            distanceUnit = distU,
            durationUnit = durU,
            durationSeconds = (raw["durationSeconds"] as? Number)?.toDouble()
        )
    }

    private fun gymToMap(entry: GymExerciseEntry): Map<String, Any> {
        val m = mutableMapOf<String, Any>(
            "id" to entry.id,
            "type" to entry.type.name.lowercase(),
            "name" to entry.name.take(80),
            "measurementType" to entry.measurementType.name.lowercase(),
            "sets" to entry.sets.map { it.toLong() }
        )
        entry.notes?.takeIf { it.isNotBlank() }?.let { m["notes"] = it.take(300) }
        return m
    }

    private fun mapToGym(raw: Map<*, *>): GymExerciseEntry {
        val tStr = (raw["type"] as? String)?.uppercase() ?: "CUSTOM"
        val t = runCatching { GymExerciseType.valueOf(tStr) }.getOrDefault(GymExerciseType.CUSTOM)
        val mStr = (raw["measurementType"] as? String)?.uppercase() ?: "REPS"
        val mt = runCatching { GymMeasurementType.valueOf(mStr) }.getOrDefault(GymMeasurementType.REPS)
        val setsList = (raw["sets"] as? List<*>)
            ?.mapNotNull { (it as? Number)?.toInt()?.coerceAtLeast(0) }
            ?: emptyList()
        return GymExerciseEntry(
            id = (raw["id"] as? String).orEmpty().ifBlank { "ge-${System.nanoTime()}" },
            type = t,
            name = (raw["name"] as? String).orEmpty().ifBlank { "Exercise" },
            measurementType = mt,
            sets = setsList,
            notes = (raw["notes"] as? String)?.takeIf { it.isNotBlank() }
        )
    }

    private data class BatchOp(
        val isCreate: Boolean,
        val path: String,
        val id: String,
        val data: Map<String, Any>
    )

    private suspend fun commitOpsInChunks(db: FirebaseFirestore, ops: List<BatchOp>) {
        if (ops.isEmpty()) return
        for (chunk in ops.chunked(BATCH_CHUNK_SIZE)) {
            val batch: WriteBatch = db.batch()
            for (op in chunk) {
                val ref = db.collection(op.path).document(op.id)
                val payload = op.data.toMutableMap()
                payload["updatedAt"] = FieldValue.serverTimestamp()
                if (op.isCreate) {
                    payload["createdAt"] = FieldValue.serverTimestamp()
                    batch.set(ref, payload)
                } else {
                    batch.update(ref, payload)
                }
            }
            batch.commit().await()
        }
    }

    suspend fun syncAll(
        local: CloudSyncSnapshot,
        localPrefsUpdatedAt: String
    ): Result<CloudSyncResult> {
        val user = currentUser ?: return Result.failure(
            IllegalStateException("Sign in with Gmail first to sync across devices.")
        )
        val db = firestore ?: return Result.failure(
            IllegalStateException("Cloud database is unavailable.")
        )
        if (!user.isEmailVerified) {
            return Result.failure(
                IllegalStateException("Please verify your Gmail email before syncing.")
            )
        }

        val uid = user.uid
        val accountsPath = "users/$uid/sync_accounts"
        val profilesPath = "users/$uid/sync_profiles"
        val workoutsPath = "users/$uid/sync_workouts"
        val schedulesPath = "users/$uid/sync_schedules"
        val metaPath = "users/$uid/sync_meta"

        return runCatching {
            val cloudAccSnap = db.collection(accountsPath).whereEqualTo("ownerId", uid).limit(50).get().await()
            val cloudProfSnap = db.collection(profilesPath).whereEqualTo("ownerId", uid).limit(100).get().await()
            val cloudWorkSnap = db.collection(workoutsPath).whereEqualTo("ownerId", uid).limit(500).get().await()
            val cloudSchSnap = db.collection(schedulesPath).whereEqualTo("ownerId", uid).limit(100).get().await()
            val cloudMetaSnap = db.collection(metaPath).document("preferences").get().await()

            var pulled = 0
            val nowIso = Instant.now().toString()

            // 1. Merge Accounts
            val cloudAccounts = mutableMapOf<String, AccountEntity>()
            cloudAccSnap.documents.forEach { doc ->
                val d = doc.data ?: return@forEach
                val id = (d["id"] as? String).orEmpty().ifBlank { doc.id }
                val uName = (d["username"] as? String).orEmpty().ifBlank { "Personal" }.take(64)
                val ts = (d["clientUpdatedAt"] as? String).orEmpty().ifBlank { nowIso }
                cloudAccounts[id] = AccountEntity(
                    id = id,
                    username = uName,
                    displayName = uName,
                    passwordHash = (d["passwordHash"] as? String).orEmpty().take(256),
                    activeProfileId = "",
                    createdAt = ts,
                    lastLoginAt = ts
                )
            }

            val accIdMap = mutableMapOf<String, String>()
            val mergedAccounts = cloudAccounts.toMutableMap()
            local.accounts.forEach { la ->
                val safeId = sanitizeDocId(la.id, "acc")
                accIdMap[la.id] = safeId
                val existing = mergedAccounts[safeId]
                val norm = la.copy(
                    id = safeId,
                    username = la.username.trim().ifBlank { "Personal" }.take(64),
                    displayName = la.displayName.trim().ifBlank { la.username.trim().ifBlank { "Personal" } }.take(64),
                    lastLoginAt = la.lastLoginAt.ifBlank { nowIso }
                )
                if (existing == null || parseTimeMs(norm.lastLoginAt) >= parseTimeMs(existing.lastLoginAt)) {
                    mergedAccounts[safeId] = norm
                }
            }
            cloudAccounts.forEach { (id, ca) ->
                val lm = local.accounts.find { sanitizeDocId(it.id, "acc") == id }
                if (lm == null || parseTimeMs(ca.lastLoginAt) > parseTimeMs(lm.lastLoginAt)) pulled++
            }

            // 2. Merge Profiles
            val cloudProfiles = mutableMapOf<String, UserProfileEntity>()
            cloudProfSnap.documents.forEach { doc ->
                val d = doc.data ?: return@forEach
                val id = (d["id"] as? String).orEmpty().ifBlank { doc.id }
                val dobRaw = (d["dateOfBirth"] as? String).orEmpty()
                val ts = (d["clientUpdatedAt"] as? String).orEmpty().ifBlank { nowIso }
                val sexVal = when ((d["sex"] as? String)?.lowercase()) {
                    "male" -> BiologicalSex.MALE
                    "female" -> BiologicalSex.FEMALE
                    else -> null
                }
                cloudProfiles[id] = UserProfileEntity(
                    id = id,
                    accountId = (d["accountId"] as? String).orEmpty(),
                    profileName = (d["profileName"] as? String).orEmpty().ifBlank { "Athlete" }.take(80),
                    dateOfBirth = if (isIsoDate(dobRaw)) dobRaw else "1998-01-01",
                    weightKg = ((d["weightKg"] as? Number)?.toDouble() ?: 70.0).coerceIn(10.0, 400.0),
                    heightCm = ((d["heightCm"] as? Number)?.toDouble() ?: 172.0).coerceIn(50.0, 260.0),
                    sex = sexVal,
                    fitnessGoal = webToGoal(d["fitnessGoal"] as? String),
                    activityLevel = webToActivity(d["activityLevel"] as? String),
                    targetWeightKg = (d["targetWeightKg"] as? Number)?.toDouble(),
                    restingHrBpm = (d["restingHrBpm"] as? Number)?.toInt(),
                    waistCm = (d["waistCm"] as? Number)?.toDouble(),
                    neckCm = (d["neckCm"] as? Number)?.toDouble(),
                    hipCm = (d["hipCm"] as? Number)?.toDouble(),
                    bioNote = (d["bioNote"] as? String)?.takeIf { it.isNotBlank() },
                    themeMode = local.themeMode,
                    darkPalette = local.darkPalette,
                    updatedAt = ts
                )
            }

            val fallbackAccId = mergedAccounts.keys.firstOrNull() ?: UserProfileEntity.DEFAULT_ACCOUNT_ID
            val profIdMap = mutableMapOf<String, String>()
            val mergedProfiles = cloudProfiles.toMutableMap()
            local.profiles.forEach { lp ->
                val safeId = sanitizeDocId(lp.id, "prof")
                val safeAccId = accIdMap[lp.accountId] ?: sanitizeDocId(lp.accountId, "acc")
                profIdMap[lp.id] = safeId
                val norm = lp.copy(
                    id = safeId,
                    accountId = if (mergedAccounts.containsKey(safeAccId)) safeAccId else fallbackAccId,
                    profileName = lp.profileName.trim().ifBlank { "Athlete" }.take(80),
                    dateOfBirth = if (isIsoDate(lp.dateOfBirth)) lp.dateOfBirth else "1998-01-01",
                    weightKg = lp.weightKg.coerceIn(10.0, 400.0),
                    heightCm = lp.heightCm.coerceIn(50.0, 260.0),
                    updatedAt = lp.updatedAt.ifBlank { nowIso }
                )
                val existing = mergedProfiles[safeId]
                if (existing == null || parseTimeMs(norm.updatedAt) >= parseTimeMs(existing.updatedAt)) {
                    mergedProfiles[safeId] = norm
                }
            }
            cloudProfiles.forEach { (id, cp) ->
                val lm = local.profiles.find { sanitizeDocId(it.id, "prof") == id }
                if (lm == null || parseTimeMs(cp.updatedAt) > parseTimeMs(lm.updatedAt)) pulled++
            }
            mergedProfiles.entries.toList().forEach { (id, p) ->
                if (!mergedAccounts.containsKey(p.accountId)) {
                    mergedProfiles[id] = p.copy(accountId = fallbackAccId)
                }
            }

            // 3. Merge Workouts
            val cloudWorkouts = mutableMapOf<String, WorkoutEntity>()
            cloudWorkSnap.documents.forEach { doc ->
                val d = doc.data ?: return@forEach
                val id = (d["id"] as? String).orEmpty().ifBlank { doc.id }
                val dateStr = (d["date"] as? String).orEmpty()
                if (!isIsoDate(dateStr)) return@forEach
                val ts = (d["clientUpdatedAt"] as? String).orEmpty().ifBlank { nowIso }
                val outdoorList = (d["outdoorActivities"] as? List<*>)
                    ?.mapNotNull { (it as? Map<*, *>)?.let(::mapToOutdoor) }
                    ?: emptyList()
                val gymList = (d["gymExercises"] as? List<*>)
                    ?.mapNotNull { (it as? Map<*, *>)?.let(::mapToGym) }
                    ?: emptyList()
                cloudWorkouts[id] = WorkoutEntity(
                    id = id,
                    profileId = (d["profileId"] as? String).orEmpty(),
                    dayNumber = ((d["dayNumber"] as? Number)?.toInt() ?: 1).coerceAtLeast(1),
                    date = dateStr,
                    outdoorActivities = outdoorList,
                    gymExercises = gymList,
                    createdAt = ts,
                    updatedAt = ts
                )
            }

            val validProfIds = mergedProfiles.keys
            val fallbackProfId = validProfIds.firstOrNull() ?: UserProfileEntity.DEFAULT_PROFILE_ID
            val byProfDate = mutableMapOf<String, WorkoutEntity>()
            fun registerWorkout(w: WorkoutEntity, fromCloud: Boolean) {
                if (!isIsoDate(w.date)) return
                val pid = if (validProfIds.contains(w.profileId)) w.profileId else fallbackProfId
                val key = "$pid::${w.date}"
                val existing = byProfDate[key]
                if (existing == null || parseTimeMs(w.updatedAt) > parseTimeMs(existing.updatedAt)) {
                    byProfDate[key] = w.copy(profileId = pid)
                    if (fromCloud) pulled++
                }
            }
            cloudWorkouts.values.forEach { registerWorkout(it, true) }
            local.workouts.forEach { lw ->
                val m = migrateLegacyWorkout(lw)
                val safeId = sanitizeDocId(m.id, "w")
                val mappedPid = profIdMap[m.profileId] ?: sanitizeDocId(m.profileId, "prof")
                registerWorkout(
                    m.copy(
                        id = safeId,
                        profileId = if (validProfIds.contains(mappedPid)) mappedPid else fallbackProfId,
                        updatedAt = m.updatedAt.ifBlank { nowIso }
                    ),
                    false
                )
            }

            val mergedWorkouts = byProfDate.values
                .groupBy { it.profileId }
                .flatMap { (_, list) ->
                    list.sortedBy { it.date }.mapIndexed { idx, w -> w.copy(dayNumber = idx + 1) }
                }

            // 4. Merge Schedules
            val cloudSchedules = mutableMapOf<String, SyncScheduleEntry>()
            cloudSchSnap.documents.forEach { doc ->
                val d = doc.data ?: return@forEach
                val pid = (d["profileId"] as? String).orEmpty().ifBlank { doc.id }
                val p1 = (d["plan1Days"] as? List<*>)?.mapNotNull { (it as? Number)?.toInt() } ?: emptyList()
                val p2 = (d["plan2Days"] as? List<*>)?.mapNotNull { (it as? Number)?.toInt() } ?: emptyList()
                cloudSchedules[pid] = SyncScheduleEntry(pid, p1, p2)
            }

            val localSchMap = local.schedules.associateBy { profIdMap[it.profileId] ?: sanitizeDocId(it.profileId, "prof") }
            val mergedSchedules = validProfIds.map { pid ->
                val l = localSchMap[pid]
                val c = cloudSchedules[pid]
                val p1 = ((l?.plan1Days ?: emptyList()) + (c?.plan1Days ?: emptyList()))
                    .filter { it in 0..1000 }.distinct().sorted().take(366)
                val p2 = ((l?.plan2Days ?: emptyList()) + (c?.plan2Days ?: emptyList()))
                    .filter { it in 0..1000 }.distinct().sorted().take(366)
                if (p1.size > (l?.plan1Days?.size ?: 0) || p2.size > (l?.plan2Days?.size ?: 0)) pulled++
                SyncScheduleEntry(pid, p1, p2)
            }

            // 5. Merge Preferences
            var mergedTheme = local.themeMode
            var mergedPalette = local.darkPalette
            var mergedClock = local.clockSettings
            var prefsUpdatedAt = localPrefsUpdatedAt.ifBlank { nowIso }
            val metaExists = cloudMetaSnap.exists()
            if (metaExists) {
                val d = cloudMetaSnap.data
                val cUpd = (d?.get("clientUpdatedAt") as? String).orEmpty()
                if (parseTimeMs(cUpd) > parseTimeMs(localPrefsUpdatedAt)) {
                    mergedTheme = webToTheme(d?.get("theme") as? String)
                    mergedPalette = webToPalette(d?.get("darkPalette") as? String)
                    val tickStr = (d?.get("tickSound") as? String)?.uppercase()
                    val alarmStr = (d?.get("alarmSound") as? String)?.uppercase()
                    mergedClock = ClockSettingsState(
                        clockTheme = webToClockTheme(d?.get("clockTheme") as? String),
                        sfxEnabled = (d?.get("sfxEnabled") as? Boolean) ?: mergedClock.sfxEnabled,
                        countdownBeep = (d?.get("countdown321Beep") as? Boolean) ?: mergedClock.countdownBeep,
                        tickSound = tickStr?.let { runCatching { TickSoundId.valueOf(it) }.getOrNull() }
                            ?: mergedClock.tickSound,
                        alarmSound = alarmStr?.let { runCatching { AlarmSoundId.valueOf(it) }.getOrNull() }
                            ?: mergedClock.alarmSound
                    )
                    prefsUpdatedAt = cUpd
                    pulled++
                }
            }

            // 6. Push changed / missing docs in dependency order (accounts -> profiles -> workouts/schedules/meta)
            var pushed = 0
            val accountOps = mergedAccounts.values.mapNotNull { acc ->
                val c = cloudAccounts[acc.id]
                if (c != null && parseTimeMs(acc.lastLoginAt) <= parseTimeMs(c.lastLoginAt)) return@mapNotNull null
                val data = mutableMapOf<String, Any>(
                    "username" to acc.username.take(64),
                    "passwordHash" to acc.passwordHash.take(256),
                    "clientUpdatedAt" to acc.lastLoginAt.take(64)
                )
                if (c == null) {
                    data["ownerId"] = uid
                    data["id"] = acc.id
                }
                BatchOp(c == null, accountsPath, acc.id, data)
            }
            commitOpsInChunks(db, accountOps)
            pushed += accountOps.size

            val profileOps = mergedProfiles.values.mapNotNull { prof ->
                val c = cloudProfiles[prof.id]
                if (c != null && parseTimeMs(prof.updatedAt) <= parseTimeMs(c.updatedAt)) return@mapNotNull null
                val data = mutableMapOf<String, Any>(
                    "profileName" to prof.profileName.take(80),
                    "dateOfBirth" to prof.dateOfBirth,
                    "weightKg" to prof.weightKg.coerceIn(10.0, 400.0),
                    "heightCm" to prof.heightCm.coerceIn(50.0, 260.0),
                    "fitnessGoal" to goalToWeb(prof.fitnessGoal),
                    "activityLevel" to prof.activityLevel.name.lowercase(),
                    "clientUpdatedAt" to prof.updatedAt.take(64)
                )
                prof.sex?.let { data["sex"] = it.name.lowercase() }
                prof.targetWeightKg?.let { data["targetWeightKg"] = it.coerceIn(10.0, 400.0) }
                prof.restingHrBpm?.let { data["restingHrBpm"] = it.coerceIn(25, 220).toLong() }
                prof.waistCm?.let { data["waistCm"] = it.coerceIn(20.0, 250.0) }
                prof.neckCm?.let { data["neckCm"] = it.coerceIn(15.0, 100.0) }
                prof.hipCm?.let { data["hipCm"] = it.coerceIn(20.0, 250.0) }
                prof.bioNote?.takeIf { it.isNotBlank() }?.let { data["bioNote"] = it.trim().take(500) }
                if (c == null) {
                    data["ownerId"] = uid
                    data["id"] = prof.id
                    data["accountId"] = prof.accountId
                }
                BatchOp(c == null, profilesPath, prof.id, data)
            }
            commitOpsInChunks(db, profileOps)
            pushed += profileOps.size

            val depOps = mutableListOf<BatchOp>()
            mergedWorkouts.forEach { w ->
                val c = cloudWorkouts[w.id]
                if (c == null || parseTimeMs(w.updatedAt) > parseTimeMs(c.updatedAt) || c.dayNumber != w.dayNumber) {
                    val data = mutableMapOf<String, Any>(
                        "dayNumber" to w.dayNumber.toLong(),
                        "date" to w.date,
                        "outdoorActivities" to w.outdoorActivities.take(50).map(::outdoorToMap),
                        "gymExercises" to w.gymExercises.take(50).map(::gymToMap),
                        "clientUpdatedAt" to w.updatedAt.take(64)
                    )
                    if (c == null) {
                        data["ownerId"] = uid
                        data["id"] = w.id
                        data["profileId"] = w.profileId
                    }
                    depOps.add(BatchOp(c == null, workoutsPath, w.id, data))
                }
            }
            mergedSchedules.forEach { sch ->
                val c = cloudSchedules[sch.profileId]
                if (c == null || c.plan1Days != sch.plan1Days || c.plan2Days != sch.plan2Days) {
                    val data = mutableMapOf<String, Any>(
                        "plan1Days" to sch.plan1Days.map { it.toLong() },
                        "plan2Days" to sch.plan2Days.map { it.toLong() },
                        "clientUpdatedAt" to nowIso
                    )
                    if (c == null) {
                        data["ownerId"] = uid
                        data["profileId"] = sch.profileId
                    }
                    depOps.add(BatchOp(c == null, schedulesPath, sch.profileId, data))
                }
            }

            val deviceLabel = "Android ${Build.MODEL}".take(80)
            val metaData = mutableMapOf<String, Any>(
                "theme" to mergedTheme.name.lowercase(),
                "darkPalette" to mergedPalette.name.lowercase(),
                "clockTheme" to clockThemeToWeb(mergedClock.clockTheme),
                "sfxEnabled" to mergedClock.sfxEnabled,
                "tickSound" to mergedClock.tickSound.name.lowercase(),
                "alarmSound" to mergedClock.alarmSound.name.lowercase(),
                "countdown321Beep" to mergedClock.countdownBeep,
                "lastSyncDevice" to deviceLabel,
                "clientUpdatedAt" to prefsUpdatedAt.take(64)
            )
            if (!metaExists) metaData["ownerId"] = uid
            depOps.add(BatchOp(!metaExists, metaPath, "preferences", metaData))

            commitOpsInChunks(db, depOps)
            pushed += depOps.size

            val finalProfiles = mergedProfiles.values.map {
                it.copy(themeMode = mergedTheme, darkPalette = mergedPalette)
            }

            CloudSyncResult(
                merged = CloudSyncSnapshot(
                    accounts = mergedAccounts.values.toList(),
                    profiles = finalProfiles,
                    workouts = mergedWorkouts,
                    schedules = mergedSchedules,
                    themeMode = mergedTheme,
                    darkPalette = mergedPalette,
                    clockSettings = mergedClock
                ),
                pushed = pushed,
                pulled = pulled,
                syncedAt = nowIso
            )
        }
    }
}
