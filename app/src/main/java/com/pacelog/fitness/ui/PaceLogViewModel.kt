package com.pacelog.fitness.ui

import android.app.Application
import android.content.Context
import android.os.SystemClock
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.pacelog.fitness.data.AccountEntity
import com.pacelog.fitness.data.ActivityLevel
import com.pacelog.fitness.data.BiologicalSex
import com.pacelog.fitness.data.CloudSyncManager
import com.pacelog.fitness.data.CloudSyncSnapshot
import com.pacelog.fitness.data.DarkPaletteStyle
import com.pacelog.fitness.data.FitnessGoal
import com.pacelog.fitness.data.PaceLogDatabase
import com.pacelog.fitness.data.PreferencesDataStore
import com.pacelog.fitness.data.ThemeMode
import com.pacelog.fitness.data.UserProfileEntity
import com.pacelog.fitness.data.WorkoutEntity
import com.pacelog.fitness.data.migrateLegacyWorkout
import com.pacelog.fitness.domain.AccountSecurity
import com.pacelog.fitness.domain.AlarmSoundId
import com.pacelog.fitness.domain.BackupExport
import com.pacelog.fitness.domain.BackupPayload
import com.pacelog.fitness.domain.ClockThemeStyle
import com.pacelog.fitness.domain.DayTotals
import com.pacelog.fitness.domain.FitnessCalculations
import com.pacelog.fitness.domain.ReportPeriod
import com.pacelog.fitness.domain.ReportSummary
import com.pacelog.fitness.domain.SfxKind
import com.pacelog.fitness.domain.SoundEffectsEngine
import com.pacelog.fitness.domain.SyncBundlePayload
import com.pacelog.fitness.domain.SyncScheduleEntry
import com.pacelog.fitness.domain.TickSoundId
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate
import java.util.UUID

sealed interface ProfileUiState {
    data object Loading : ProfileUiState
    data object NeedsAuth : ProfileUiState
    data object NeedsOnboarding : ProfileUiState
    data class Ready(val profile: UserProfileEntity) : ProfileUiState
}

@Immutable
data class WorkoutUiItem(
    val workout: WorkoutEntity,
    val totals: DayTotals,
    val outdoorSummaryLine: String,
    val gymSummaryLine: String
)

@Immutable
data class StopwatchLap(
    val lapNumber: Int,
    val lapDurationMs: Long,
    val totalElapsedMs: Long
)

@Immutable
data class StopwatchState(
    val isRunning: Boolean = false,
    val baseElapsedMs: Long = 0L,
    val startedAtRealtimeMs: Long = 0L,
    val laps: List<StopwatchLap> = emptyList()
) {
    fun currentElapsedMs(nowRealtimeMs: Long = SystemClock.elapsedRealtime()): Long {
        return if (isRunning) (baseElapsedMs + (nowRealtimeMs - startedAtRealtimeMs)).coerceAtLeast(0L)
        else baseElapsedMs
    }
}

@Immutable
data class TimerState(
    val isRunning: Boolean = false,
    val presetDurationMs: Long = 90_000L,
    val remainingAtPauseMs: Long = 90_000L,
    val targetEndRealtimeMs: Long = 0L,
    val finishedAlert: Boolean = false
) {
    fun currentRemainingMs(nowRealtimeMs: Long = SystemClock.elapsedRealtime()): Long {
        return if (isRunning) (targetEndRealtimeMs - nowRealtimeMs).coerceAtLeast(0L)
        else remainingAtPauseMs
    }
}

@Immutable
data class ClockSettingsState(
    val clockTheme: ClockThemeStyle = ClockThemeStyle.ANALOG,
    val sfxEnabled: Boolean = true,
    val countdownBeep: Boolean = true,
    val tickSound: TickSoundId = TickSoundId.MECHANICAL_WATCH,
    val alarmSound: AlarmSoundId = AlarmSoundId.CRYSTAL_CHIME
)

@OptIn(ExperimentalCoroutinesApi::class)
class PaceLogViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = application.getSharedPreferences("fitlog_prefs", Context.MODE_PRIVATE)
    private val dataStore = PreferencesDataStore(application)
    private val db = PaceLogDatabase.getInstance(application)
    private val accountDao = db.accountDao()
    private val profileDao = db.profileDao()
    private val workoutDao = db.workoutDao()

    private val _profileState = MutableStateFlow<ProfileUiState>(ProfileUiState.Loading)
    val profileState: StateFlow<ProfileUiState> = _profileState.asStateFlow()

    val accounts: StateFlow<List<AccountEntity>> = accountDao.observeAllAccounts()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _activeAccountId = MutableStateFlow<String?>(null)
    val activeAccount: StateFlow<AccountEntity?> = combine(accounts, _activeAccountId) { list, id ->
        if (id == null) null else list.find { it.id == id }
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    val accountProfiles: StateFlow<List<UserProfileEntity>> = _activeAccountId
        .flatMapLatest { accId ->
            if (accId == null) flowOf(emptyList())
            else profileDao.observeProfilesForAccount(accId)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _activeProfileId = MutableStateFlow<String?>(null)

    private val activeWeightKgFlow = _profileState.map {
        (it as? ProfileUiState.Ready)?.profile?.weightKg ?: 70.0
    }

    // WhileSubscribed(5000) stops background Flow recomputation when app is paused, saving battery & 1GB RAM
    val workouts: StateFlow<List<WorkoutEntity>> = _activeProfileId
        .flatMapLatest { pid ->
            if (pid == null) flowOf(emptyList())
            else workoutDao.observeWorkoutsForProfile(pid).map { list -> list.map { migrateLegacyWorkout(it) } }
        }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val workoutUiItems: StateFlow<List<WorkoutUiItem>> = combine(workouts, activeWeightKgFlow) { list, weightKg ->
        list.map { w ->
            val t = FitnessCalculations.computeDayTotals(w, weightKg)
            WorkoutUiItem(
                workout = w,
                totals = t,
                outdoorSummaryLine = "${FitnessCalculations.formatCompactNumber(t.totalOutdoorDistanceKm, 2)} km outdoor",
                gymSummaryLine = "${t.totalGymSets} sets · ${t.totalGymReps} reps"
            )
        }
    }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val weeklySummary: StateFlow<ReportSummary> = combine(workouts, activeWeightKgFlow) { list, weightKg ->
        val (s, e) = FitnessCalculations.resolvePeriod(ReportPeriod.WEEKLY, "", "", LocalDate.now())
        FitnessCalculations.computeReport(list, s, e, weightKg)
    }
        .flowOn(Dispatchers.Default)
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000L),
            FitnessCalculations.computeReport(
                emptyList(),
                LocalDate.now().minusDays(6).toString(),
                LocalDate.now().toString(),
                70.0
            )
        )

    private val _completedPlanDays = MutableStateFlow<Set<Int>>(emptySet())
    val completedPlanDays: StateFlow<Set<Int>> = _completedPlanDays.asStateFlow()

    private val _completedPlan2Days = MutableStateFlow<Set<Int>>(emptySet())
    val completedPlan2Days: StateFlow<Set<Int>> = _completedPlan2Days.asStateFlow()

    // Zero-battery timestamp-based Stopwatch & Timer state
    private val _stopwatchState = MutableStateFlow(StopwatchState())
    val stopwatchState: StateFlow<StopwatchState> = _stopwatchState.asStateFlow()

    private val _timerState = MutableStateFlow(TimerState())
    val timerState: StateFlow<TimerState> = _timerState.asStateFlow()

    private val _clockSettings = MutableStateFlow(loadClockSettings())
    val clockSettings: StateFlow<ClockSettingsState> = _clockSettings.asStateFlow()

    private val _lastSyncAt = MutableStateFlow(prefs.getString(KEY_LAST_SYNC_AT, null))
    val lastSyncAt: StateFlow<String?> = _lastSyncAt.asStateFlow()

    private val _cloudUserEmail = MutableStateFlow(
        CloudSyncManager.currentUserEmail ?: prefs.getString(KEY_CLOUD_EMAIL, null)
    )
    val cloudUserEmail: StateFlow<String?> = _cloudUserEmail.asStateFlow()

    private val _isCloudSyncing = MutableStateFlow(false)
    val isCloudSyncing: StateFlow<Boolean> = _isCloudSyncing.asStateFlow()

    private val _cloudSyncMessage = MutableStateFlow<String?>(null)
    val cloudSyncMessage: StateFlow<String?> = _cloudSyncMessage.asStateFlow()

    private var autoSyncJob: Job? = null
    private var lastAutoSyncEpochMs: Long = 0L

    init {
        viewModelScope.launch(Dispatchers.IO) {
            migrateLegacySchedulePrefs()
            bootstrapSession()
        }
    }

    private fun loadClockSettings(): ClockSettingsState {
        val themeName = prefs.getString(KEY_CLOCK_THEME, ClockThemeStyle.ANALOG.name)
        val tickName = prefs.getString(KEY_TICK_SOUND, TickSoundId.MECHANICAL_WATCH.name)
        val alarmName = prefs.getString(KEY_ALARM_SOUND, AlarmSoundId.CRYSTAL_CHIME.name)
        val sfx = prefs.getBoolean(KEY_CLOCK_SFX, true)
        val beep = prefs.getBoolean(KEY_CLOCK_BEEP, true)
        return ClockSettingsState(
            clockTheme = themeName?.let { runCatching { ClockThemeStyle.valueOf(it) }.getOrNull() }
                ?: ClockThemeStyle.ANALOG,
            sfxEnabled = sfx,
            countdownBeep = beep,
            tickSound = tickName?.let { runCatching { TickSoundId.valueOf(it) }.getOrNull() }
                ?: TickSoundId.MECHANICAL_WATCH,
            alarmSound = alarmName?.let { runCatching { AlarmSoundId.valueOf(it) }.getOrNull() }
                ?: AlarmSoundId.CRYSTAL_CHIME
        )
    }

    private fun markPrefsUpdatedAndScheduleSync() {
        val nowIso = Instant.now().toString()
        prefs.edit().putString(KEY_PREFS_UPDATED_AT, nowIso).apply()
        viewModelScope.launch { runCatching { dataStore.markPrefsUpdated(nowIso) } }
        scheduleAutoCloudSync()
    }

    fun setClockTheme(style: ClockThemeStyle) {
        _clockSettings.value = _clockSettings.value.copy(clockTheme = style)
        prefs.edit().putString(KEY_CLOCK_THEME, style.name).apply()
        markPrefsUpdatedAndScheduleSync()
    }

    fun setSfxEnabled(enabled: Boolean) {
        _clockSettings.value = _clockSettings.value.copy(sfxEnabled = enabled)
        prefs.edit().putBoolean(KEY_CLOCK_SFX, enabled).apply()
        markPrefsUpdatedAndScheduleSync()
    }

    fun setCountdownBeep(enabled: Boolean) {
        _clockSettings.value = _clockSettings.value.copy(countdownBeep = enabled)
        prefs.edit().putBoolean(KEY_CLOCK_BEEP, enabled).apply()
        markPrefsUpdatedAndScheduleSync()
    }

    fun setTickSound(sound: TickSoundId, preview: Boolean = false) {
        _clockSettings.value = _clockSettings.value.copy(tickSound = sound)
        prefs.edit().putString(KEY_TICK_SOUND, sound.name).apply()
        if (preview && sound != TickSoundId.OFF) {
            SoundEffectsEngine.playTick(sound, isAltBeat = false, enabled = true)
        }
        markPrefsUpdatedAndScheduleSync()
    }

    fun setAlarmSound(sound: AlarmSoundId, preview: Boolean = false) {
        _clockSettings.value = _clockSettings.value.copy(alarmSound = sound)
        prefs.edit().putString(KEY_ALARM_SOUND, sound.name).apply()
        if (preview) {
            SoundEffectsEngine.previewAlarm(sound)
        }
        markPrefsUpdatedAndScheduleSync()
    }

    fun stopAlarmAudio() {
        SoundEffectsEngine.stopAlarm()
    }

    private fun migrateLegacySchedulePrefs() {
        if (prefs.getBoolean(KEY_SCHED_MIGRATED, false)) return
        val old1 = prefs.getStringSet(KEY_SCHEDULE_DONE, null)
        val old2 = prefs.getStringSet(KEY_SCHEDULE2_DONE, null)
        val editor = prefs.edit().putBoolean(KEY_SCHED_MIGRATED, true)
        if (!old1.isNullOrEmpty() && !prefs.contains(scheduleKey(1, UserProfileEntity.DEFAULT_PROFILE_ID))) {
            editor.putStringSet(scheduleKey(1, UserProfileEntity.DEFAULT_PROFILE_ID), old1)
        }
        if (!old2.isNullOrEmpty() && !prefs.contains(scheduleKey(2, UserProfileEntity.DEFAULT_PROFILE_ID))) {
            editor.putStringSet(scheduleKey(2, UserProfileEntity.DEFAULT_PROFILE_ID), old2)
        }
        editor.apply()
    }

    private suspend fun bootstrapSession() {
        var allAccounts = accountDao.getAllAccounts()

        // Edge case: legacy shared-prefs profile exists when accounts table is empty
        if (allAccounts.isEmpty()) {
            val legacy = loadLegacyPrefsProfile()
            if (legacy != null) {
                val now = Instant.now().toString()
                val acc = AccountEntity(
                    id = UserProfileEntity.DEFAULT_ACCOUNT_ID,
                    username = "athlete",
                    displayName = "Primary Account",
                    passwordHash = "",
                    activeProfileId = legacy.id,
                    createdAt = now,
                    lastLoginAt = now
                )
                accountDao.upsertAccount(acc)
                profileDao.upsertProfile(legacy)
                allAccounts = listOf(acc)
            }
        }

        if (allAccounts.isEmpty()) {
            _profileState.value = ProfileUiState.NeedsAuth
            return
        }

        val savedAccId = prefs.getString(KEY_ACTIVE_ACCOUNT_ID, null)
        val unlocked = prefs.getBoolean(KEY_SESSION_UNLOCKED, true)
        val candidate = savedAccId?.let { id -> allAccounts.find { it.id == id } }
            ?: if (allAccounts.size == 1 && allAccounts.first().passwordHash.isBlank() && unlocked) allAccounts.first() else null

        if (candidate == null || (!unlocked && candidate.passwordHash.isNotBlank())) {
            _profileState.value = ProfileUiState.NeedsAuth
            return
        }

        activateAccountInternal(candidate)
    }

    private suspend fun activateAccountInternal(account: AccountEntity) {
        _activeAccountId.value = account.id
        prefs.edit()
            .putString(KEY_ACTIVE_ACCOUNT_ID, account.id)
            .putBoolean(KEY_SESSION_UNLOCKED, true)
            .apply()

        val profiles = profileDao.getProfilesForAccount(account.id)
        if (profiles.isEmpty()) {
            _activeProfileId.value = null
            _completedPlanDays.value = emptySet()
            _completedPlan2Days.value = emptySet()
            _profileState.value = ProfileUiState.NeedsOnboarding
            return
        }

        val active = profiles.find { it.id == account.activeProfileId } ?: profiles.first()
        if (active.id != account.activeProfileId) {
            accountDao.updateActiveProfile(account.id, active.id)
        }
        _activeProfileId.value = active.id
        _completedPlanDays.value = loadCompletedPlanDays(scheduleKey(1, active.id))
        _completedPlan2Days.value = loadCompletedPlanDays(scheduleKey(2, active.id))
        _profileState.value = ProfileUiState.Ready(active)
    }

    // --- Account & Auth Actions ---
    fun registerAccount(
        username: String,
        displayName: String,
        password: String,
        onError: (String) -> Unit
    ) {
        val uErr = AccountSecurity.validateUsername(username)
        if (uErr != null) {
            onError(uErr)
            return
        }
        val pErr = AccountSecurity.validatePassword(password)
        if (pErr != null) {
            onError(pErr)
            return
        }
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                val cleanUser = username.trim()
                if (accountDao.findByUsername(cleanUser) != null) {
                    return@withContext Result.failure<AccountEntity>(
                        IllegalStateException("Username '$cleanUser' already exists on this device.")
                    )
                }
                val now = Instant.now().toString()
                val acc = AccountEntity(
                    id = UUID.randomUUID().toString(),
                    username = cleanUser,
                    displayName = displayName.trim().ifBlank { cleanUser },
                    passwordHash = AccountSecurity.hashPassword(password),
                    activeProfileId = "",
                    createdAt = now,
                    lastLoginAt = now
                )
                accountDao.upsertAccount(acc)
                Result.success(acc)
            }
            result.onSuccess { acc ->
                withContext(Dispatchers.IO) { activateAccountInternal(acc) }
            }.onFailure { err ->
                onError(err.message ?: "Unable to create account.")
            }
        }
    }

    fun loginAccount(username: String, password: String, onError: (String) -> Unit) {
        if (username.isBlank()) {
            onError("Enter your username.")
            return
        }
        viewModelScope.launch {
            val found = withContext(Dispatchers.IO) {
                val acc = accountDao.findByUsername(username.trim())
                if (acc == null) {
                    Result.failure<AccountEntity>(IllegalStateException("Account not found."))
                } else if (!AccountSecurity.verifyPassword(password, acc.passwordHash)) {
                    Result.failure(IllegalArgumentException("Incorrect password."))
                } else {
                    accountDao.updateLastLogin(acc.id, Instant.now().toString())
                    Result.success(acc)
                }
            }
            found.onSuccess { acc ->
                withContext(Dispatchers.IO) { activateAccountInternal(acc) }
            }.onFailure { err ->
                onError(err.message ?: "Sign-in failed.")
            }
        }
    }

    fun lockOrSwitchAccount() {
        prefs.edit().putBoolean(KEY_SESSION_UNLOCKED, false).apply()
        _activeAccountId.value = null
        _activeProfileId.value = null
        _profileState.value = ProfileUiState.NeedsAuth
    }

    fun setAccountPassword(newPassword: String, onError: (String) -> Unit, onSuccess: () -> Unit) {
        val accId = _activeAccountId.value ?: return
        val err = AccountSecurity.validatePassword(newPassword)
        if (err != null) {
            onError(err)
            return
        }
        viewModelScope.launch(Dispatchers.IO) {
            val hash = AccountSecurity.hashPassword(newPassword)
            accountDao.updatePasswordHash(accId, hash)
            withContext(Dispatchers.Main) { onSuccess() }
        }
    }

    // --- Profile Actions ---
    fun completeOnboardingProfile(
        profileName: String,
        dob: String,
        weightKg: Double,
        heightCm: Double,
        sex: BiologicalSex?,
        fitnessGoal: FitnessGoal,
        activityLevel: ActivityLevel
    ) {
        val accId = _activeAccountId.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val profileId = UUID.randomUUID().toString()
            val entity = UserProfileEntity(
                id = profileId,
                accountId = accId,
                profileName = profileName.trim().ifBlank { "Primary Profile" },
                dateOfBirth = dob,
                weightKg = weightKg,
                heightCm = heightCm,
                sex = sex,
                fitnessGoal = fitnessGoal,
                activityLevel = activityLevel,
                themeMode = ThemeMode.LIGHT,
                darkPalette = DarkPaletteStyle.OBSIDIAN_EMERALD,
                updatedAt = Instant.now().toString()
            )
            profileDao.upsertProfile(entity)
            accountDao.updateActiveProfile(accId, profileId)
            _activeProfileId.value = profileId
            _completedPlanDays.value = emptySet()
            _completedPlan2Days.value = emptySet()
            _profileState.value = ProfileUiState.Ready(entity)
        }
    }

    fun createAdditionalProfile(
        profileName: String,
        dob: String,
        weightKg: Double,
        heightCm: Double,
        sex: BiologicalSex?,
        fitnessGoal: FitnessGoal,
        activityLevel: ActivityLevel,
        onCreated: () -> Unit = {}
    ) {
        val accId = _activeAccountId.value ?: return
        val current = (_profileState.value as? ProfileUiState.Ready)?.profile
        viewModelScope.launch(Dispatchers.IO) {
            val profileId = UUID.randomUUID().toString()
            val entity = UserProfileEntity(
                id = profileId,
                accountId = accId,
                profileName = profileName.trim().ifBlank { "Athlete Profile" },
                dateOfBirth = dob,
                weightKg = weightKg,
                heightCm = heightCm,
                sex = sex,
                fitnessGoal = fitnessGoal,
                activityLevel = activityLevel,
                themeMode = current?.themeMode ?: ThemeMode.LIGHT,
                darkPalette = current?.darkPalette ?: DarkPaletteStyle.OBSIDIAN_EMERALD,
                updatedAt = Instant.now().toString()
            )
            profileDao.upsertProfile(entity)
            accountDao.updateActiveProfile(accId, profileId)
            _activeProfileId.value = profileId
            _completedPlanDays.value = loadCompletedPlanDays(scheduleKey(1, profileId))
            _completedPlan2Days.value = loadCompletedPlanDays(scheduleKey(2, profileId))
            _profileState.value = ProfileUiState.Ready(entity)
            withContext(Dispatchers.Main) { onCreated() }
        }
    }

    fun switchProfile(profileId: String) {
        val accId = _activeAccountId.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            val target = profileDao.getProfileById(profileId) ?: return@launch
            accountDao.updateActiveProfile(accId, target.id)
            _activeProfileId.value = target.id
            _completedPlanDays.value = loadCompletedPlanDays(scheduleKey(1, target.id))
            _completedPlan2Days.value = loadCompletedPlanDays(scheduleKey(2, target.id))
            _profileState.value = ProfileUiState.Ready(target)
        }
    }

    fun deleteProfile(profileId: String, onError: (String) -> Unit) {
        val accId = _activeAccountId.value ?: return
        viewModelScope.launch {
            val res = withContext(Dispatchers.IO) {
                val all = profileDao.getProfilesForAccount(accId)
                if (all.size <= 1) {
                    return@withContext Result.failure<UserProfileEntity>(
                        IllegalStateException("Cannot delete the only remaining profile in this account.")
                    )
                }
                workoutDao.deleteAllForProfile(profileId)
                profileDao.deleteProfile(profileId)
                val next = all.first { it.id != profileId }
                accountDao.updateActiveProfile(accId, next.id)
                Result.success(next)
            }
            res.onSuccess { next ->
                _activeProfileId.value = next.id
                _completedPlanDays.value = loadCompletedPlanDays(scheduleKey(1, next.id))
                _completedPlan2Days.value = loadCompletedPlanDays(scheduleKey(2, next.id))
                _profileState.value = ProfileUiState.Ready(next)
            }.onFailure { err ->
                onError(err.message ?: "Unable to delete profile.")
            }
        }
    }

    fun saveDetailedProfile(updated: UserProfileEntity) {
        val clean = updated.copy(updatedAt = Instant.now().toString())
        _profileState.value = ProfileUiState.Ready(clean)
        viewModelScope.launch(Dispatchers.IO) {
            profileDao.upsertProfile(clean)
        }
        markPrefsUpdatedAndScheduleSync()
    }

    fun setThemeMode(mode: ThemeMode) {
        val current = (_profileState.value as? ProfileUiState.Ready)?.profile ?: return
        saveDetailedProfile(current.copy(themeMode = mode))
    }

    fun setDarkPalette(palette: DarkPaletteStyle) {
        val current = (_profileState.value as? ProfileUiState.Ready)?.profile ?: return
        saveDetailedProfile(current.copy(darkPalette = palette))
    }

    // --- Stopwatch controls (0% background CPU/battery) ---
    fun toggleStopwatch() {
        val cur = _stopwatchState.value
        val now = SystemClock.elapsedRealtime()
        SoundEffectsEngine.playSfx(
            if (cur.isRunning) SfxKind.PAUSE else SfxKind.START,
            _clockSettings.value.sfxEnabled
        )
        _stopwatchState.value = if (cur.isRunning) {
            cur.copy(
                isRunning = false,
                baseElapsedMs = cur.currentElapsedMs(now),
                startedAtRealtimeMs = 0L
            )
        } else {
            cur.copy(
                isRunning = true,
                startedAtRealtimeMs = now
            )
        }
    }

    fun lapStopwatch() {
        val cur = _stopwatchState.value
        val now = SystemClock.elapsedRealtime()
        val total = cur.currentElapsedMs(now)
        if (total <= 0L) return
        SoundEffectsEngine.playSfx(SfxKind.LAP, _clockSettings.value.sfxEnabled)
        val prevTotal = cur.laps.firstOrNull()?.totalElapsedMs ?: 0L
        val split = (total - prevTotal).coerceAtLeast(0L)
        val newLap = StopwatchLap(
            lapNumber = cur.laps.size + 1,
            lapDurationMs = split,
            totalElapsedMs = total
        )
        _stopwatchState.value = cur.copy(laps = listOf(newLap) + cur.laps)
    }

    fun resetStopwatch() {
        SoundEffectsEngine.playSfx(SfxKind.RESET, _clockSettings.value.sfxEnabled)
        _stopwatchState.value = StopwatchState()
    }

    // --- Countdown Timer controls ---
    fun selectTimerPreset(durationMs: Long) {
        SoundEffectsEngine.stopAlarm()
        val clamped = durationMs.coerceIn(1_000L, 3_600_000L * 6)
        _timerState.value = TimerState(
            isRunning = false,
            presetDurationMs = clamped,
            remainingAtPauseMs = clamped,
            targetEndRealtimeMs = 0L,
            finishedAlert = false
        )
    }

    fun adjustTimerSeconds(deltaSeconds: Int) {
        val cur = _timerState.value
        if (cur.isRunning) return
        val next = (cur.remainingAtPauseMs + deltaSeconds * 1000L).coerceIn(5_000L, 3_600_000L * 6)
        _timerState.value = cur.copy(
            presetDurationMs = next,
            remainingAtPauseMs = next,
            finishedAlert = false
        )
    }

    fun toggleTimer() {
        val cur = _timerState.value
        val now = SystemClock.elapsedRealtime()
        SoundEffectsEngine.stopAlarm()
        SoundEffectsEngine.playSfx(
            if (cur.isRunning) SfxKind.PAUSE else SfxKind.START,
            _clockSettings.value.sfxEnabled
        )
        if (cur.isRunning) {
            val rem = cur.currentRemainingMs(now)
            _timerState.value = cur.copy(
                isRunning = false,
                remainingAtPauseMs = rem,
                targetEndRealtimeMs = 0L
            )
        } else {
            val base = if (cur.remainingAtPauseMs <= 0L) cur.presetDurationMs else cur.remainingAtPauseMs
            _timerState.value = cur.copy(
                isRunning = true,
                remainingAtPauseMs = base,
                targetEndRealtimeMs = now + base,
                finishedAlert = false
            )
        }
    }

    fun markTimerFinished() {
        val cur = _timerState.value
        if (!cur.isRunning) return
        SoundEffectsEngine.startAlarmLoop(_clockSettings.value.alarmSound)
        _timerState.value = cur.copy(
            isRunning = false,
            remainingAtPauseMs = 0L,
            targetEndRealtimeMs = 0L,
            finishedAlert = true
        )
    }

    fun dismissTimerAlert() {
        SoundEffectsEngine.stopAlarm()
        val cur = _timerState.value
        _timerState.value = cur.copy(
            remainingAtPauseMs = cur.presetDurationMs,
            finishedAlert = false
        )
    }

    fun resetTimer() {
        SoundEffectsEngine.stopAlarm()
        SoundEffectsEngine.playSfx(SfxKind.RESET, _clockSettings.value.sfxEnabled)
        val cur = _timerState.value
        _timerState.value = TimerState(
            isRunning = false,
            presetDurationMs = cur.presetDurationMs,
            remainingAtPauseMs = cur.presetDurationMs,
            targetEndRealtimeMs = 0L,
            finishedAlert = false
        )
    }

    override fun onCleared() {
        super.onCleared()
        SoundEffectsEngine.stopAlarm()
    }

    private fun loadLegacyPrefsProfile(): UserProfileEntity? {
        if (!prefs.getBoolean(KEY_ONBOARDING_DONE, false)) return null
        val dob = prefs.getString(KEY_DOB, null) ?: return null
        val w = prefs.getFloat(KEY_WEIGHT, -1f).toDouble()
        val h = prefs.getFloat(KEY_HEIGHT, -1f).toDouble()
        if (w <= 0 || h <= 0) return null
        val sexStr = prefs.getString(KEY_SEX, null)
        val themeStr = prefs.getString(KEY_THEME, ThemeMode.LIGHT.name) ?: ThemeMode.LIGHT.name
        return UserProfileEntity(
            id = UserProfileEntity.DEFAULT_PROFILE_ID,
            accountId = UserProfileEntity.DEFAULT_ACCOUNT_ID,
            profileName = "Primary Profile",
            dateOfBirth = dob,
            weightKg = w,
            heightCm = h,
            sex = sexStr?.let { runCatching { BiologicalSex.valueOf(it) }.getOrNull() },
            themeMode = runCatching { ThemeMode.valueOf(themeStr) }.getOrDefault(ThemeMode.LIGHT),
            updatedAt = prefs.getString(KEY_UPDATED_AT, Instant.now().toString()) ?: Instant.now().toString()
        )
    }

    private fun scheduleKey(planNum: Int, profileId: String): String =
        if (planNum == 1) "schedule_done_$profileId" else "schedule2_done_$profileId"

    private fun loadCompletedPlanDays(key: String): Set<Int> {
        val raw = prefs.getStringSet(key, emptySet()) ?: emptySet()
        return raw.mapNotNull { it.toIntOrNull() }.toSet()
    }

    fun togglePlanDay(day: Int) {
        val pid = _activeProfileId.value ?: return
        val next = _completedPlanDays.value.toMutableSet()
        if (!next.add(day)) next.remove(day)
        _completedPlanDays.value = next
        prefs.edit().putStringSet(scheduleKey(1, pid), next.map { it.toString() }.toSet()).apply()
        scheduleAutoCloudSync()
    }

    fun togglePlan2Day(day: Int) {
        val pid = _activeProfileId.value ?: return
        val next = _completedPlan2Days.value.toMutableSet()
        if (!next.add(day)) next.remove(day)
        _completedPlan2Days.value = next
        prefs.edit().putStringSet(scheduleKey(2, pid), next.map { it.toString() }.toSet()).apply()
        scheduleAutoCloudSync()
    }

    fun saveWorkout(workout: WorkoutEntity, onError: (String) -> Unit, onSaved: (WorkoutEntity) -> Unit) {
        val pid = _activeProfileId.value ?: run {
            onError("No active profile selected.")
            return
        }
        val scoped = workout.copy(profileId = pid)
        viewModelScope.launch {
            val saved = withContext(Dispatchers.IO) {
                val existingAtDate = workoutDao.findByProfileAndDate(pid, scoped.date)
                if (existingAtDate != null && existingAtDate.id != scoped.id) {
                    return@withContext Result.failure<WorkoutEntity>(
                        IllegalStateException("A workout already exists for ${scoped.date}. Edit that record instead.")
                    )
                }
                workoutDao.saveAndReindex(scoped)
                val reloaded = workoutDao.findByProfileAndDate(pid, scoped.date)?.let { migrateLegacyWorkout(it) } ?: scoped
                Result.success(reloaded)
            }
            saved.onSuccess {
                scheduleAutoCloudSync()
                onSaved(it)
            }.onFailure { onError(it.message ?: "Unable to save workout.") }
        }
    }

    fun deleteWorkout(id: String) {
        val pid = _activeProfileId.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            workoutDao.deleteAndReindex(pid, id)
            scheduleAutoCloudSync()
        }
    }

    fun restoreBackup(payload: BackupPayload) {
        val pid = _activeProfileId.value ?: return
        val accId = _activeAccountId.value ?: return
        viewModelScope.launch(Dispatchers.IO) {
            payload.profile?.let {
                val clean = it.copy(id = pid, accountId = accId)
                profileDao.upsertProfile(clean)
                _profileState.value = ProfileUiState.Ready(clean)
            }
            workoutDao.replaceAllForProfileAndReindex(pid, payload.workouts)
        }
    }

    fun exportJson(): String {
        val prof = (_profileState.value as? ProfileUiState.Ready)?.profile
        return BackupExport.exportJson(prof, workouts.value)
    }

    fun exportCsv(): String {
        val wKg = (_profileState.value as? ProfileUiState.Ready)?.profile?.weightKg ?: 70.0
        return BackupExport.exportCsv(workouts.value, wKg)
    }

    fun prepareSyncBundleFile(context: Context, onReady: (Result<File>) -> Unit) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                runCatching {
                    val allAccounts = accountDao.getAllAccounts()
                    val allProfiles = allAccounts.flatMap { profileDao.getProfilesForAccount(it.id) }
                    val allWorkouts = allProfiles.flatMap { workoutDao.getAllWorkoutsForProfileAsc(it.id) }
                        .map { migrateLegacyWorkout(it) }
                    val allSchedules = allProfiles.map { prof ->
                        SyncScheduleEntry(
                            profileId = prof.id,
                            plan1Days = loadCompletedPlanDays(scheduleKey(1, prof.id)).sorted(),
                            plan2Days = loadCompletedPlanDays(scheduleKey(2, prof.id)).sorted()
                        )
                    }
                    val cs = _clockSettings.value
                    val nowIso = Instant.now().toString()
                    val bundle = SyncBundlePayload(
                        exportedAt = nowIso,
                        accounts = allAccounts,
                        profiles = allProfiles,
                        workouts = allWorkouts,
                        schedules = allSchedules,
                        clockTheme = cs.clockTheme.name,
                        tickSound = cs.tickSound.name,
                        alarmSound = cs.alarmSound.name,
                        sfxEnabled = cs.sfxEnabled,
                        countdownBeep = cs.countdownBeep
                    )
                    val encoded = BackupExport.exportSyncBundle(bundle)
                    val dir = File(context.cacheDir, "sync").apply { mkdirs() }
                    val outFile = File(dir, "stridepulse-sync.json")
                    outFile.writeText(encoded)
                    prefs.edit().putString(KEY_LAST_SYNC_AT, nowIso).apply()
                    _lastSyncAt.value = nowIso
                    outFile
                }
            }
            onReady(result)
        }
    }

    fun mergeIncomingSyncBundle(rawJson: String, onDone: (Result<String>) -> Unit) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                BackupExport.importSyncBundleOrBackup(rawJson).map { bundle ->
                    val existingAccs = accountDao.getAllAccounts().associateBy { it.id }
                    bundle.accounts.forEach { incomingAcc ->
                        val cur = existingAccs[incomingAcc.id]
                        if (cur == null || incomingAcc.lastLoginAt >= cur.lastLoginAt) {
                            accountDao.upsertAccount(incomingAcc)
                        }
                    }

                    val fallbackAccId = _activeAccountId.value
                        ?: bundle.accounts.firstOrNull()?.id
                        ?: UserProfileEntity.DEFAULT_ACCOUNT_ID

                    var mergedProfilesCount = 0
                    bundle.profiles.forEach { incomingProf ->
                        val cur = profileDao.getProfileById(incomingProf.id)
                        if (cur == null || incomingProf.updatedAt >= cur.updatedAt) {
                            val clean = incomingProf.copy(
                                accountId = if (incomingProf.accountId.isBlank()) fallbackAccId else incomingProf.accountId
                            )
                            profileDao.upsertProfile(clean)
                            mergedProfilesCount++
                        }
                    }

                    val fallbackProfId = _activeProfileId.value
                        ?: bundle.profiles.firstOrNull()?.id
                        ?: UserProfileEntity.DEFAULT_PROFILE_ID

                    val incomingByProfile = bundle.workouts.groupBy {
                        if (it.profileId.isBlank()) fallbackProfId else it.profileId
                    }
                    var mergedWorkoutsCount = 0
                    incomingByProfile.forEach { (pid, list) ->
                        val existingMap = workoutDao.getAllWorkoutsForProfileAsc(pid)
                            .map { migrateLegacyWorkout(it) }
                            .associateBy { it.date }
                            .toMutableMap()
                        list.forEach { incomingW ->
                            val cleanW = migrateLegacyWorkout(incomingW).copy(profileId = pid)
                            val cur = existingMap[cleanW.date]
                            if (cur == null || cleanW.updatedAt >= cur.updatedAt) {
                                existingMap[cleanW.date] = cleanW
                                mergedWorkoutsCount++
                            }
                        }
                        val reindexed = existingMap.values
                            .sortedBy { it.date }
                            .mapIndexed { idx, w -> w.copy(dayNumber = idx + 1) }
                        workoutDao.upsertAll(reindexed)
                    }

                    bundle.schedules.forEach { sch ->
                        val merged1 = loadCompletedPlanDays(scheduleKey(1, sch.profileId)) + sch.plan1Days
                        val merged2 = loadCompletedPlanDays(scheduleKey(2, sch.profileId)) + sch.plan2Days
                        prefs.edit()
                            .putStringSet(scheduleKey(1, sch.profileId), merged1.map { it.toString() }.toSet())
                            .putStringSet(scheduleKey(2, sch.profileId), merged2.map { it.toString() }.toSet())
                            .apply()
                        if (sch.profileId == _activeProfileId.value) {
                            _completedPlanDays.value = merged1
                            _completedPlan2Days.value = merged2
                        }
                    }

                    val activePid = _activeProfileId.value
                    if (activePid != null) {
                        profileDao.getProfileById(activePid)?.let { refreshed ->
                            _profileState.value = ProfileUiState.Ready(refreshed)
                        }
                    }

                    val nowIso = Instant.now().toString()
                    prefs.edit().putString(KEY_LAST_SYNC_AT, nowIso).apply()
                    _lastSyncAt.value = nowIso

                    "Merged $mergedWorkoutsCount workout(s) & $mergedProfilesCount profile(s)."
                }
            }
            onDone(result)
        }
    }

    fun clearCloudSyncMessage() {
        _cloudSyncMessage.value = null
    }

    fun scheduleAutoCloudSync() {
        if (CloudSyncManager.currentUser == null) return
        autoSyncJob?.cancel()
        autoSyncJob = viewModelScope.launch {
            delay(1800L)
            syncWithCloudNow(quiet = true, unlockAfterPull = false)
        }
    }

    fun onAppForeground() {
        val user = CloudSyncManager.currentUser ?: return
        _cloudUserEmail.value = user.email
        val nowMs = System.currentTimeMillis()
        if (nowMs - lastAutoSyncEpochMs > 20_000L) {
            lastAutoSyncEpochMs = nowMs
            syncWithCloudNow(quiet = true, unlockAfterPull = false)
        }
    }

    fun signInWithGmailAndSync(
        activityContext: Context,
        unlockAfterPull: Boolean = true,
        onError: (String) -> Unit = {}
    ) {
        if (_isCloudSyncing.value) return
        viewModelScope.launch {
            _isCloudSyncing.value = true
            _cloudSyncMessage.value = null
            val signInRes = CloudSyncManager.signInWithGoogle(activityContext)
            signInRes.onSuccess { user ->
                _cloudUserEmail.value = user.email
                prefs.edit().putString(KEY_CLOUD_EMAIL, user.email).apply()
                runCatching { dataStore.saveLastCloudEmail(user.email) }
                _isCloudSyncing.value = false
                syncWithCloudNow(quiet = false, unlockAfterPull = unlockAfterPull)
            }.onFailure { err ->
                _isCloudSyncing.value = false
                val msg = err.message ?: "Google sign-in failed."
                _cloudSyncMessage.value = msg
                onError(msg)
            }
        }
    }

    fun signOutCloud() {
        CloudSyncManager.signOut()
        _cloudUserEmail.value = null
        prefs.edit().remove(KEY_CLOUD_EMAIL).apply()
        viewModelScope.launch { runCatching { dataStore.saveLastCloudEmail(null) } }
        _cloudSyncMessage.value = "Cloud sync disconnected. Local data stays on this device."
    }

    fun syncWithCloudNow(quiet: Boolean = false, unlockAfterPull: Boolean = false) {
        val fbUser = CloudSyncManager.currentUser
        if (fbUser == null) {
            if (!quiet) _cloudSyncMessage.value = "Sign in with Gmail first to sync across devices."
            return
        }
        if (_isCloudSyncing.value) return
        viewModelScope.launch {
            _isCloudSyncing.value = true
            if (!quiet) _cloudSyncMessage.value = null
            val outcome = withContext(Dispatchers.IO) {
                val allAccounts = accountDao.getAllAccounts()
                val allProfiles = allAccounts.flatMap { profileDao.getProfilesForAccount(it.id) }
                val allWorkouts = allProfiles.flatMap { workoutDao.getAllWorkoutsForProfileAsc(it.id) }
                    .map { migrateLegacyWorkout(it) }
                val allSchedules = allProfiles.map { prof ->
                    SyncScheduleEntry(
                        profileId = prof.id,
                        plan1Days = loadCompletedPlanDays(scheduleKey(1, prof.id)).sorted(),
                        plan2Days = loadCompletedPlanDays(scheduleKey(2, prof.id)).sorted()
                    )
                }
                val currentProf = (_profileState.value as? ProfileUiState.Ready)?.profile
                val snapshot = CloudSyncSnapshot(
                    accounts = allAccounts,
                    profiles = allProfiles,
                    workouts = allWorkouts,
                    schedules = allSchedules,
                    themeMode = currentProf?.themeMode ?: ThemeMode.LIGHT,
                    darkPalette = currentProf?.darkPalette ?: DarkPaletteStyle.OBSIDIAN_EMERALD,
                    clockSettings = _clockSettings.value
                )
                val prefsUpdated = prefs.getString(KEY_PREFS_UPDATED_AT, "").orEmpty()
                val syncRes = CloudSyncManager.syncAll(snapshot, prefsUpdated)
                syncRes.onSuccess { res ->
                    val merged = res.merged
                    merged.accounts.forEach { accountDao.upsertAccount(it) }
                    merged.profiles.forEach { profileDao.upsertProfile(it) }
                    merged.workouts.groupBy { it.profileId }.forEach { (pid, list) ->
                        workoutDao.upsertAll(list)
                    }
                    merged.schedules.forEach { sch ->
                        prefs.edit()
                            .putStringSet(scheduleKey(1, sch.profileId), sch.plan1Days.map { it.toString() }.toSet())
                            .putStringSet(scheduleKey(2, sch.profileId), sch.plan2Days.map { it.toString() }.toSet())
                            .apply()
                    }
                    val cs = merged.clockSettings
                    _clockSettings.value = cs
                    prefs.edit()
                        .putString(KEY_CLOCK_THEME, cs.clockTheme.name)
                        .putString(KEY_TICK_SOUND, cs.tickSound.name)
                        .putString(KEY_ALARM_SOUND, cs.alarmSound.name)
                        .putBoolean(KEY_CLOCK_SFX, cs.sfxEnabled)
                        .putBoolean(KEY_CLOCK_BEEP, cs.countdownBeep)
                        .putString(KEY_LAST_SYNC_AT, res.syncedAt)
                        .apply()
                    runCatching { dataStore.saveLastCloudSyncAt(res.syncedAt) }
                    _lastSyncAt.value = res.syncedAt
                    lastAutoSyncEpochMs = System.currentTimeMillis()

                    if (unlockAfterPull && merged.accounts.isEmpty()) {
                        val now = Instant.now().toString()
                        val display = (fbUser.displayName ?: fbUser.email?.substringBefore('@') ?: "Athlete").take(24)
                        val freshAcc = AccountEntity(
                            id = "gmail-${fbUser.uid.take(16)}",
                            username = display.lowercase().replace(Regex("[^a-z0-9._-]"), "_").ifBlank { "athlete" },
                            displayName = display,
                            passwordHash = "",
                            activeProfileId = "",
                            createdAt = now,
                            lastLoginAt = now
                        )
                        accountDao.upsertAccount(freshAcc)
                        activateAccountInternal(freshAcc)
                    } else if (unlockAfterPull || _activeAccountId.value == null) {
                        val targetAcc = merged.accounts.firstOrNull { it.id == _activeAccountId.value }
                            ?: merged.accounts.firstOrNull()
                        if (targetAcc != null) activateAccountInternal(targetAcc)
                    } else {
                        _activeProfileId.value?.let { pid ->
                            profileDao.getProfileById(pid)?.let { refreshed ->
                                _profileState.value = ProfileUiState.Ready(refreshed)
                            }
                            _completedPlanDays.value = loadCompletedPlanDays(scheduleKey(1, pid))
                            _completedPlan2Days.value = loadCompletedPlanDays(scheduleKey(2, pid))
                        }
                    }
                }
                syncRes
            }
            _isCloudSyncing.value = false
            outcome.onSuccess { res ->
                if (!quiet || res.pulled > 0) {
                    _cloudSyncMessage.value =
                        "Synced · ${res.merged.workouts.size} workout(s), ${res.merged.profiles.size} profile(s)"
                }
            }.onFailure { err ->
                if (!quiet) {
                    _cloudSyncMessage.value = err.message ?: "Cloud sync failed."
                }
            }
        }
    }

    /**
     * Universal offline .json restore for both first-launch screen and Settings.
     * Supports v4.00+, v5.x, and v6.00 JSON exports from both Web and Android.
     */
    fun restoreFromAnyJson(rawJson: String, onDone: (Result<String>) -> Unit) {
        viewModelScope.launch {
            val result = withContext(Dispatchers.IO) {
                BackupExport.importSyncBundleOrBackup(rawJson).map { bundle ->
                    val nowIso = Instant.now().toString()
                    val accountsToSave = if (bundle.accounts.isNotEmpty()) bundle.accounts else listOf(
                        AccountEntity(
                            id = UserProfileEntity.DEFAULT_ACCOUNT_ID,
                            username = "personal",
                            displayName = "Personal",
                            passwordHash = "",
                            activeProfileId = bundle.profiles.firstOrNull()?.id.orEmpty(),
                            createdAt = nowIso,
                            lastLoginAt = nowIso
                        )
                    )
                    accountsToSave.forEach { accountDao.upsertAccount(it) }

                    val primaryAcc = accountsToSave.first()
                    val profilesToSave = bundle.profiles.map { prof ->
                        val validAcc = accountsToSave.any { it.id == prof.accountId }
                        prof.copy(accountId = if (validAcc) prof.accountId else primaryAcc.id)
                    }
                    profilesToSave.forEach { profileDao.upsertProfile(it) }

                    val fallbackProfId = profilesToSave.firstOrNull()?.id ?: UserProfileEntity.DEFAULT_PROFILE_ID
                    bundle.workouts.groupBy { it.profileId.ifBlank { fallbackProfId } }.forEach { (pid, list) ->
                        val reindexed = list.distinctBy { it.date }
                            .sortedBy { it.date }
                            .mapIndexed { idx, w -> w.copy(profileId = pid, dayNumber = idx + 1) }
                        workoutDao.upsertAll(reindexed)
                    }

                    bundle.schedules.forEach { sch ->
                        val merged1 = loadCompletedPlanDays(scheduleKey(1, sch.profileId)) + sch.plan1Days
                        val merged2 = loadCompletedPlanDays(scheduleKey(2, sch.profileId)) + sch.plan2Days
                        prefs.edit()
                            .putStringSet(scheduleKey(1, sch.profileId), merged1.map { it.toString() }.toSet())
                            .putStringSet(scheduleKey(2, sch.profileId), merged2.map { it.toString() }.toSet())
                            .apply()
                    }

                    activateAccountInternal(primaryAcc)
                    "Restored v${bundle.schemaVersion}.00 backup · ${bundle.workouts.size} workout(s)"
                }
            }
            onDone(result)
        }
    }

    companion object {
        private const val KEY_ONBOARDING_DONE = "onboarding_done"
        private const val KEY_DOB = "profile_dob"
        private const val KEY_WEIGHT = "profile_weight"
        private const val KEY_HEIGHT = "profile_height"
        private const val KEY_SEX = "profile_sex"
        private const val KEY_THEME = "profile_theme"
        private const val KEY_UPDATED_AT = "profile_updated_at"
        private const val KEY_SCHEDULE_DONE = "schedule_done_days"
        private const val KEY_SCHEDULE2_DONE = "schedule2_done_days"
        private const val KEY_SCHED_MIGRATED = "schedule_migrated_v4"
        private const val KEY_ACTIVE_ACCOUNT_ID = "active_account_id"
        private const val KEY_SESSION_UNLOCKED = "session_unlocked"
        private const val KEY_CLOCK_THEME = "clock_theme_v5"
        private const val KEY_CLOCK_SFX = "clock_sfx_enabled_v5"
        private const val KEY_CLOCK_BEEP = "clock_countdown_beep_v5"
        private const val KEY_TICK_SOUND = "clock_tick_sound_v5"
        private const val KEY_ALARM_SOUND = "clock_alarm_sound_v5"
        private const val KEY_LAST_SYNC_AT = "last_wireless_sync_at"
        private const val KEY_CLOUD_EMAIL = "cloud_user_email_v6"
        private const val KEY_PREFS_UPDATED_AT = "prefs_updated_at_v6"
    }
}
