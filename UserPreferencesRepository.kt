// app/src/main/java/com/habitflow/app/data/preferences/UserPreferencesRepository.kt
package com.habitflow.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import java.io.IOException
import javax.inject.Inject
import javax.inject.Singleton

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "habitflow_prefs")

@Singleton
class UserPreferencesRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private object Keys {
        val REMINDERS_ENABLED   = booleanPreferencesKey("reminders_enabled")
        val REMINDER_HOUR       = intPreferencesKey("reminder_hour")
        val REMINDER_MINUTE     = intPreferencesKey("reminder_minute")
        val DARK_MODE           = booleanPreferencesKey("dark_mode")
        val ONBOARDING_COMPLETE = booleanPreferencesKey("onboarding_complete")
        val PRODUCTIVITY_SCORE  = floatPreferencesKey("productivity_score")
    }

    private val dataStore = context.dataStore

    // ── Reminders ─────────────────────────────────────────────────────────────

    val remindersEnabled: Flow<Boolean> = dataStore.data
        .catchIO()
        .map { prefs -> prefs[Keys.REMINDERS_ENABLED] ?: true }

    val reminderHour: Flow<Int> = dataStore.data
        .catchIO()
        .map { prefs -> prefs[Keys.REMINDER_HOUR] ?: 8 }

    val reminderMinute: Flow<Int> = dataStore.data
        .catchIO()
        .map { prefs -> prefs[Keys.REMINDER_MINUTE] ?: 0 }

    suspend fun setRemindersEnabled(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[Keys.REMINDERS_ENABLED] = enabled }
    }

    suspend fun setReminderTime(hour: Int, minute: Int) {
        dataStore.edit { prefs ->
            prefs[Keys.REMINDER_HOUR]   = hour
            prefs[Keys.REMINDER_MINUTE] = minute
        }
    }

    // ── Appearance ────────────────────────────────────────────────────────────

    val darkModeEnabled: Flow<Boolean> = dataStore.data
        .catchIO()
        .map { prefs -> prefs[Keys.DARK_MODE] ?: false }

    suspend fun setDarkMode(enabled: Boolean) {
        dataStore.edit { prefs -> prefs[Keys.DARK_MODE] = enabled }
    }

    // ── Onboarding ────────────────────────────────────────────────────────────

    val onboardingComplete: Flow<Boolean> = dataStore.data
        .catchIO()
        .map { prefs -> prefs[Keys.ONBOARDING_COMPLETE] ?: false }

    suspend fun setOnboardingComplete() {
        dataStore.edit { prefs -> prefs[Keys.ONBOARDING_COMPLETE] = true }
    }

    // ── Productivity score cache ───────────────────────────────────────────────

    val cachedProductivityScore: Flow<Float> = dataStore.data
        .catchIO()
        .map { prefs -> prefs[Keys.PRODUCTIVITY_SCORE] ?: 0f }

    suspend fun updateProductivityScore(score: Float) {
        dataStore.edit { prefs -> prefs[Keys.PRODUCTIVITY_SCORE] = score }
    }

    // ── Helper ────────────────────────────────────────────────────────────────

    private fun Flow<Preferences>.catchIO(): Flow<Preferences> =
        catch { e -> if (e is IOException) emit(emptyPreferences()) else throw e }
}
