package com.pacelog.fitness.ui

import android.app.Application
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
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.time.Instant

class PaceLogViewModel(application: Application) : AndroidViewModel(application) {
    private val db = PaceLogDatabase.getInstance(application)
    private val profileDao = db.profileDao()
    private val workoutDao = db.workoutDao()

    val profile: StateFlow<UserProfileEntity?> = profileDao.observeProfile()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), null)

    val workouts: StateFlow<List<WorkoutEntity>> = workoutDao.observeAllWorkouts()
        .map { list -> list.map { migrateLegacyWorkout(it) } }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())

    fun saveProfile(dob: String, weightKg: Double, heightCm: Double, sex: BiologicalSex?) {
        viewModelScope.launch {
            val current = profileDao.getProfile()
            profileDao.upsertProfile(
                UserProfileEntity(
                    id = 1,
                    dateOfBirth = dob,
                    weightKg = weightKg,
                    heightCm = heightCm,
                    sex = sex,
                    themeMode = current?.themeMode ?: ThemeMode.SYSTEM,
                    updatedAt = Instant.now().toString()
                )
            )
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        viewModelScope.launch {
            val current = profileDao.getProfile() ?: return@launch
            profileDao.upsertProfile(current.copy(themeMode = mode, updatedAt = Instant.now().toString()))
        }
    }

    fun saveWorkout(workout: WorkoutEntity, onError: (String) -> Unit, onSaved: (WorkoutEntity) -> Unit) {
        viewModelScope.launch {
            val existingAtDate = workoutDao.findByDate(workout.date)
            if (existingAtDate != null && existingAtDate.id != workout.id) {
                onError("A workout already exists for ${workout.date}. Edit that record instead.")
                return@launch
            }
            workoutDao.saveAndReindex(workout)
            val saved = workoutDao.findByDate(workout.date)?.let { migrateLegacyWorkout(it) } ?: workout
            onSaved(saved)
        }
    }

    fun deleteWorkout(id: String) {
        viewModelScope.launch {
            workoutDao.deleteAndReindex(id)
        }
    }

    fun restoreBackup(payload: BackupPayload) {
        viewModelScope.launch {
            payload.profile?.let { profileDao.upsertProfile(it.copy(id = 1)) }
            workoutDao.replaceAllAndReindex(payload.workouts)
        }
    }

    fun exportJson(): String = BackupExport.exportJson(profile.value, workouts.value)
    fun exportCsv(): String = BackupExport.exportCsv(workouts.value)
}
