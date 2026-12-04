package com.pacelog.fitness.ui

import android.app.Application
import android.content.Context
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

class PaceLogViewModel(application: Application) : AndroidViewModel(application) {
    private val prefs = application.getSharedPreferences("fitlog_prefs", Context.MODE_PRIVATE)
    private val db = PaceLogDatabase.getInstance(application)
    private val profileDao = db.profileDao()
    private val workoutDao = db.workoutDao()

    private val _profileState = MutableStateFlow<ProfileUiState>(
        loadCachedProfile()?.let { ProfileUiState.Ready(it) } ?: ProfileUiState.Loading
    )
    val profileState: StateFlow<ProfileUiState> = _profileState.asStateFlow()

    // Pre-computed on Dispatchers.Default so scrolling never calculates totals on the UI thread
    val workouts: StateFlow<List<WorkoutEntity>> = workoutDao.observeAllWorkouts()
        .map { list -> list.map { migrateLegacyWorkout(it) } }
        .flowOn(Dispatchers.Default)
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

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
        .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

    val weeklySummary: StateFlow<ReportSummary> = workouts
        .map { list ->
            val (s, e) = FitnessCalculations.resolvePeriod(ReportPeriod.WEEKLY, "", "", LocalDate.now())
            FitnessCalculations.computeReport(list, s, e)
        }
        .flowOn(Dispatchers.Default)
        .stateIn(
            viewModelScope,
            SharingStarted.Eagerly,
            FitnessCalculations.computeReport(
                emptyList(),
                LocalDate.now().minusDays(6).toString(),
                LocalDate.now().toString()
            )
        )

    private val _completedPlanDays = MutableStateFlow<Set<Int>>(loadCompletedPlanDays())
    val completedPlanDays: StateFlow<Set<Int>> = _completedPlanDays.asStateFlow()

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

    private fun loadCompletedPlanDays(): Set<Int> {
        val raw = prefs.getStringSet(KEY_SCHEDULE_DONE, emptySet()) ?: emptySet()
        return raw.mapNotNull { it.toIntOrNull() }.toSet()
    }

    fun togglePlanDay(day: Int) {
        val next = _completedPlanDays.value.toMutableSet()
        if (!next.add(day)) next.remove(day)
        _completedPlanDays.value = next
        prefs.edit().putStringSet(KEY_SCHEDULE_DONE, next.map { it.toString() }.toSet()).apply()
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
    }
}
