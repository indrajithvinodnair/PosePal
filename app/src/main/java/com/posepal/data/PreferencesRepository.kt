package com.posepal.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

// Single DataStore instance per app process
private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "posepal_prefs")

/**
 * Repository for all user preferences stored on-device.
 *
 * PRIVACY NOTE: The Claude API key is stored here using Android DataStore.
 * It lives only on this device — it is never synced, backed up, or logged.
 * (android:allowBackup="false" in the manifest excludes it from device backups.)
 */
class PreferencesRepository(private val context: Context) {

    companion object {
        private val KEY_ONBOARDING_DONE    = booleanPreferencesKey("onboarding_done")
        private val KEY_API_KEY            = stringPreferencesKey("claude_api_key")
        private val KEY_CAMERA_ROLL_OPT_IN = booleanPreferencesKey("camera_roll_opt_in")
    }

    // ── Reads ────────────────────────────────────────────────────────────────

    /** True once the user has completed (or skipped) the onboarding flow. */
    val isOnboardingDone: Flow<Boolean> = context.dataStore.data
        .map { it[KEY_ONBOARDING_DONE] ?: false }

    /**
     * The user's Claude API key. Empty string means demo mode is active.
     * Only sent to the Anthropic API — never logged or transmitted elsewhere.
     */
    val apiKey: Flow<String> = context.dataStore.data
        .map { it[KEY_API_KEY] ?: "" }

    /** True if the user has opted in to saving photos to their camera roll. */
    val isCameraRollOptIn: Flow<Boolean> = context.dataStore.data
        .map { it[KEY_CAMERA_ROLL_OPT_IN] ?: false }

    // ── Writes ───────────────────────────────────────────────────────────────

    suspend fun setOnboardingDone(done: Boolean) {
        context.dataStore.edit { it[KEY_ONBOARDING_DONE] = done }
    }

    suspend fun setApiKey(key: String) {
        context.dataStore.edit { it[KEY_API_KEY] = key.trim() }
    }

    suspend fun setCameraRollOptIn(optIn: Boolean) {
        context.dataStore.edit { it[KEY_CAMERA_ROLL_OPT_IN] = optIn }
    }
}
