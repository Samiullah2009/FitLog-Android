package com.pacelog.fitness.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.stridePulseDataStore: DataStore<Preferences> by preferencesDataStore(
    name = "stridepulse_preferences"
)

/**
 * Lightweight Jetpack DataStore wrapper for cross-session sync & UI metadata.
 */
class PreferencesDataStore(private val context: Context) {
    val lastCloudSyncAt: Flow<String?> = context.stridePulseDataStore.data.map { prefs ->
        prefs[KEY_LAST_CLOUD_SYNC_AT]
    }

    val lastCloudUserEmail: Flow<String?> = context.stridePulseDataStore.data.map { prefs ->
        prefs[KEY_LAST_CLOUD_EMAIL]
    }

    val prefsUpdatedAt: Flow<String?> = context.stridePulseDataStore.data.map { prefs ->
        prefs[KEY_PREFS_UPDATED_AT]
    }

    suspend fun saveLastCloudSyncAt(iso: String) {
        context.stridePulseDataStore.edit { prefs ->
            prefs[KEY_LAST_CLOUD_SYNC_AT] = iso
        }
    }

    suspend fun saveLastCloudEmail(email: String?) {
        context.stridePulseDataStore.edit { prefs ->
            if (email.isNullOrBlank()) prefs.remove(KEY_LAST_CLOUD_EMAIL)
            else prefs[KEY_LAST_CLOUD_EMAIL] = email
        }
    }

    suspend fun markPrefsUpdated(iso: String) {
        context.stridePulseDataStore.edit { prefs ->
            prefs[KEY_PREFS_UPDATED_AT] = iso
        }
    }

    companion object {
        private val KEY_LAST_CLOUD_SYNC_AT = stringPreferencesKey("last_cloud_sync_at")
        private val KEY_LAST_CLOUD_EMAIL = stringPreferencesKey("last_cloud_email")
        private val KEY_PREFS_UPDATED_AT = stringPreferencesKey("prefs_updated_at")
    }
}
