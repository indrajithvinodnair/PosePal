package com.posepal.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

// Single DataStore instance per app process
private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "posepal_prefs")

/**
 * Repository for all user preferences stored on-device.
 *
 * Preferences are local-only: nothing is synced, backed up, or transmitted off
 * the device (android:allowBackup="false" in the manifest disables device backups).
 */
class PreferencesRepository(private val context: Context) {

    companion object {
        private val KEY_ONBOARDING_DONE    = booleanPreferencesKey("onboarding_done")
        private val KEY_CAMERA_ROLL_OPT_IN = booleanPreferencesKey("camera_roll_opt_in")
    }

    // ── Reads ────────────────────────────────────────────────────────────────

    /** True once the user has completed (or skipped) the onboarding flow. */
    val isOnboardingDone: Flow<Boolean> = context.dataStore.data
        .map { it[KEY_ONBOARDING_DONE] ?: false }

    /** True if the user has opted in to saving photos to their camera roll. */
    val isCameraRollOptIn: Flow<Boolean> = context.dataStore.data
        .map { it[KEY_CAMERA_ROLL_OPT_IN] ?: false }

    // ── Writes ───────────────────────────────────────────────────────────────

    suspend fun setOnboardingDone(done: Boolean) {
        context.dataStore.edit { it[KEY_ONBOARDING_DONE] = done }
    }

    suspend fun setCameraRollOptIn(optIn: Boolean) {
        context.dataStore.edit { it[KEY_CAMERA_ROLL_OPT_IN] = optIn }
    }
}
