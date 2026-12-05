package com.pacelog.fitness.ui

import android.app.Application
import android.content.Context
import android.os.SystemClock
import androidx.compose.runtime.Immutable
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.pacelog.fitness.data.BiologicalSex
import com.pacelog.fitness.data.PaceLogDatabase
import com.pacelog.fitness.data.ThemeMode
import com.pacelog.fitness.data.UserProfileEntity
import com.pacelog.fitness.data.WorkoutEntity
import com.pacelog.fitness.data.migrateLegacyWorkout
import com.pacelog.fitness.domain.BackupExport
import com.pacelog.fitness.domain.BackupPayload
import com.pacelog.fitness.domain.DayTotals
import com.pacelog.fitness.domain.FitnessCalculations
import com.pacelog.fitness.domain.ReportPeriod
import com.pacelog.fitness.domain.ReportSummary
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.Instant
import java.time.LocalDate

sealed interface ProfileUiState {
    data object Loading : ProfileUiState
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

class PaceLogViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = application.getSharedPreferences("fitlog_prefs", Context.MODE_PRIVATE)
    private val db = PaceLogDatabase.getInstance(application)
    private val profileDao = db.profileDao()
    private val workoutDao = db.workoutDao()

    private val _profileState = MutableStateFlow<ProfileUiState>(
        loadCachedProfile()?.let { ProfileUiState.Ready(it) } ?: ProfileUiState.Loading
    )
    val profileState: StateFlow<ProfileUiState> = _profileState.asStateFlow()

    // WhileSubscribed(5000) stops background Flow recomputation when app is paused, saving battery & 1GB RAM
    val workouts: StateFlow<List<WorkoutEntity>> = workoutDao.observeAllWorkouts()
        .map { list -> list.map { migrateLegacyWorkout(it) } }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val workoutUiItems: StateFlow<List<WorkoutUiItem>> = workouts
        .map { list ->
            list.map { w ->
                val t = FitnessCalculations.computeDayTotals(w)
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

    val weeklySummary: StateFlow<ReportSummary> = workouts
        .map { list ->
            val (s, e) = FitnessCalculations.resolvePeriod(ReportPeriod.WEEKLY, "", "", LocalDate.now())
            FitnessCalculations.computeReport(list, s, e)
        }
        .flowOn(Dispatchers.Default)
        .stateIn(
            viewModelScope,
            SharingStarted.WhileSubscribed(5000L),
            FitnessCalculations.computeReport(
                emptyList(),
                LocalDate.now().minusDays(6).toString(),
                LocalDate.now().toString()
            )
        )

    private val _completedPlanDays = MutableStateFlow<Set<Int>>(loadCompletedPlanDays(KEY_SCHEDULE_DONE))
    val completedPlanDays: StateFlow<Set<Int>> = _completedPlanDays.asStateFlow()

    private val _completedPlan2Days = MutableStateFlow<Set<Int>>(loadCompletedPlanDays(KEY_SCHEDULE2_DONE))
    val completedPlan2Days: StateFlow<Set<Int>> = _completedPlan2Days.asStateFlow()

    // Zero-battery timestamp-based Stopwatch & Timer state
    private val _stopwatchState = MutableStateFlow(StopwatchState())
    val stopwatchState: StateFlow<StopwatchState> = _stopwatchState.asStateFlow()

    private val _timerState = MutableStateFlow(TimerState())
    val timerState: StateFlow<TimerState> = _timerState.asStateFlow()

    init {
        viewModelScope.launch {
            profileDao.observeProfile().collect { entity ->
                if (entity != null) {
                    cacheProfile(entity)
                    _profileState.value = ProfileUiState.Ready(entity)
                } else {
                    val cached = loadCachedProfile()
                    if (cached != null) {
                        withContext(Dispatchers.IO) { profileDao.upsertProfile(cached) }
                        _profileState.value = ProfileUiState.Ready(cached)
                    } else {
                        _profileState.value = ProfileUiState.NeedsOnboarding
                    }
                }
            }
        }
    }

    // --- Stopwatch controls (0% background CPU/battery) ---
    fun toggleStopwatch() {
        val cur = _stopwatchState.value
        val now = SystemClock.elapsedRealtime()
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
        _stopwatchState.value = StopwatchState()
    }

    // --- Countdown Timer controls ---
    fun selectTimerPreset(durationMs: Long) {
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
        _timerState.value = cur.copy(
            isRunning = false,
            remainingAtPauseMs = 0L,
            targetEndRealtimeMs = 0L,
            finishedAlert = true
        )
    }

    fun dismissTimerAlert() {
        val cur = _timerState.value
        _timerState.value = cur.copy(
            remainingAtPauseMs = cur.presetDurationMs,
            finishedAlert = false
        )
    }

    fun resetTimer() {
        val cur = _timerState.value
        _timerState.value = TimerState(
            isRunning = false,
            presetDurationMs = cur.presetDurationMs,
            remainingAtPauseMs = cur.presetDurationMs,
            targetEndRealtimeMs = 0L,
            finishedAlert = false
        )
    }

    private fun loadCachedProfile(): UserProfileEntity? {
        if (!prefs.getBoolean(KEY_ONBOARDING_DONE, false)) return null
        val dob = prefs.getString(KEY_DOB, null) ?: return null
        val w = prefs.getFloat(KEY_WEIGHT, -1f).toDouble()
        val h = prefs.getFloat(KEY_HEIGHT, -1f).toDouble()
        if (w <= 0 || h <= 0) return null
        val sexStr = prefs.getString(KEY_SEX, null)
        val themeStr = prefs.getString(KEY_THEME, ThemeMode.LIGHT.name) ?: ThemeMode.LIGHT.name
        return UserProfileEntity(
            id = 1,
            dateOfBirth = dob,
            weightKg = w,
            heightCm = h,
            sex = sexStr?.let { runCatching { BiologicalSex.valueOf(it) }.getOrNull() },
            themeMode = runCatching { ThemeMode.valueOf(themeStr) }.getOrDefault(ThemeMode.LIGHT),
            updatedAt = prefs.getString(KEY_UPDATED_AT, Instant.now().toString()) ?: Instant.now().toString()
        )
    }

    private fun cacheProfile(entity: UserProfileEntity) {
        prefs.edit()
            .putBoolean(KEY_ONBOARDING_DONE, true)
            .putString(KEY_DOB, entity.dateOfBirth)
            .putFloat(KEY_WEIGHT, entity.weightKg.toFloat())
            .putFloat(KEY_HEIGHT, entity.heightCm.toFloat())
            .putString(KEY_SEX, entity.sex?.name)
            .putString(KEY_THEME, entity.themeMode.name)
            .putString(KEY_UPDATED_AT, entity.updatedAt)
            .apply()
    }

    private fun loadCompletedPlanDays(key: String): Set<Int> {
        val raw = prefs.getStringSet(key, emptySet()) ?: emptySet()
        return raw.mapNotNull { it.toIntOrNull() }.toSet()
    }

    fun togglePlanDay(day: Int) {
        val next = _completedPlanDays.value.toMutableSet()
        if (!next.add(day)) next.remove(day)
        _completedPlanDays.value = next
        prefs.edit().putStringSet(KEY_SCHEDULE_DONE, next.map { it.toString() }.toSet()).apply()
    }

    fun togglePlan2Day(day: Int) {
        val next = _completedPlan2Days.value.toMutableSet()
        if (!next.add(day)) next.remove(day)
        _completedPlan2Days.value = next
        prefs.edit().putStringSet(KEY_SCHEDULE2_DONE, next.map { it.toString() }.toSet()).apply()
    }

    fun saveProfile(dob: String, weightKg: Double, heightCm: Double, sex: BiologicalSex?) {
        val current = (_profileState.value as? ProfileUiState.Ready)?.profile
        val entity = UserProfileEntity(
            id = 1,
            dateOfBirth = dob,
            weightKg = weightKg,
            heightCm = heightCm,
            sex = sex,
            themeMode = current?.themeMode ?: ThemeMode.LIGHT,
            updatedAt = Instant.now().toString()
        )
        cacheProfile(entity)
        _profileState.value = ProfileUiState.Ready(entity)
        viewModelScope.launch(Dispatchers.IO) {
            profileDao.upsertProfile(entity)
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        val current = (_profileState.value as? ProfileUiState.Ready)?.profile ?: return
        val updated = current.copy(themeMode = mode, updatedAt = Instant.now().toString())
        cacheProfile(updated)
        _profileState.value = ProfileUiState.Ready(updated)
        viewModelScope.launch(Dispatchers.IO) {
            profileDao.upsertProfile(updated)
        }
    }

    fun saveWorkout(workout: WorkoutEntity, onError: (String) -> Unit, onSaved: (WorkoutEntity) -> Unit) {
        viewModelScope.launch {
            val saved = withContext(Dispatchers.IO) {
                val existingAtDate = workoutDao.findByDate(workout.date)
                if (existingAtDate != null && existingAtDate.id != workout.id) {
                    return@withContext Result.failure<WorkoutEntity>(
                        IllegalStateException("A workout already exists for ${workout.date}. Edit that record instead.")
                    )
                }
                workoutDao.saveAndReindex(workout)
                val reloaded = workoutDao.findByDate(workout.date)?.let { migrateLegacyWorkout(it) } ?: workout
                Result.success(reloaded)
            }
            saved.onSuccess { onSaved(it) }.onFailure { onError(it.message ?: "Unable to save workout.") }
        }
    }

    fun deleteWorkout(id: String) {
        viewModelScope.launch(Dispatchers.IO) {
            workoutDao.deleteAndReindex(id)
        }
    }

    fun restoreBackup(payload: BackupPayload) {
        viewModelScope.launch(Dispatchers.IO) {
            payload.profile?.let {
                val clean = it.copy(id = 1)
                cacheProfile(clean)
                profileDao.upsertProfile(clean)
                _profileState.value = ProfileUiState.Ready(clean)
            }
            workoutDao.replaceAllAndReindex(payload.workouts)
        }
    }

    fun exportJson(): String {
        val prof = (_profileState.value as? ProfileUiState.Ready)?.profile
        return BackupExport.exportJson(prof, workouts.value)
    }

    fun exportCsv(): String = BackupExport.exportCsv(workouts.value)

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
    }
}
