package com.tikk.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.tikk.app.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "tikk_prefs")

data class AppSettings(
    val userName: String = "",
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val streakOnly100Percent: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val confettiEnabled: Boolean = true,
    val soundsEnabled: Boolean = false,
    val reduceMotion: Boolean = false,
    val hasCompletedOnboarding: Boolean = false,
    val celebratedKeys: Set<String> = emptySet()
)

class UserPreferences(private val context: Context) {

    private object Keys {
        val USER_NAME = stringPreferencesKey("user_name")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val STREAK_100_ONLY = booleanPreferencesKey("streak_100_only")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val CONFETTI_ENABLED = booleanPreferencesKey("confetti_enabled")
        val SOUNDS_ENABLED = booleanPreferencesKey("sounds_enabled")
        val REDUCE_MOTION = booleanPreferencesKey("reduce_motion")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val CELEBRATED_KEYS = stringSetPreferencesKey("celebrated_keys")
    }

    val settings: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        val themeStr = prefs[Keys.THEME_MODE] ?: ThemeMode.LIGHT.name
        val themeMode = runCatching { ThemeMode.valueOf(themeStr) }.getOrDefault(ThemeMode.LIGHT)
        AppSettings(
            userName = prefs[Keys.USER_NAME] ?: "",
            themeMode = themeMode,
            streakOnly100Percent = prefs[Keys.STREAK_100_ONLY] ?: false,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            confettiEnabled = prefs[Keys.CONFETTI_ENABLED] ?: true,
            soundsEnabled = prefs[Keys.SOUNDS_ENABLED] ?: false,
            reduceMotion = prefs[Keys.REDUCE_MOTION] ?: false,
            hasCompletedOnboarding = prefs[Keys.ONBOARDING_DONE] ?: false,
            celebratedKeys = prefs[Keys.CELEBRATED_KEYS] ?: emptySet()
        )
    }

    suspend fun setUserName(name: String) {
        context.dataStore.edit { it[Keys.USER_NAME] = name.trim() }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setStreakOnly100Percent(only100: Boolean) {
        context.dataStore.edit { it[Keys.STREAK_100_ONLY] = only100 }
    }

    suspend fun setHapticsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.HAPTICS_ENABLED] = enabled }
    }

    suspend fun setConfettiEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.CONFETTI_ENABLED] = enabled }
    }

    suspend fun setSoundsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.SOUNDS_ENABLED] = enabled }
    }

    suspend fun setReduceMotion(enabled: Boolean) {
        context.dataStore.edit { it[Keys.REDUCE_MOTION] = enabled }
    }

    suspend fun setOnboardingCompleted(done: Boolean) {
        context.dataStore.edit { it[Keys.ONBOARDING_DONE] = done }
    }

    suspend fun markCelebrated(listId: Long, date: LocalDate = LocalDate.now()) {
        val key = "$listId:$date"
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.CELEBRATED_KEYS] ?: emptySet()
            val todaySuffix = ":$date"
            val pruned = current.filter { it.endsWith(todaySuffix) }.toSet() + key
            prefs[Keys.CELEBRATED_KEYS] = pruned
        }
    }
}
