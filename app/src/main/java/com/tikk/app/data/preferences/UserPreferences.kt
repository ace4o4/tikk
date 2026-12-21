package com.tikk.app.data.preferences

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.tikk.app.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "tikk_prefs")

data class ResumeSnapshot(
    val route: String = "home",
    val weekStartEpochDay: Long? = null,
    val expandedDateEpochDay: Long? = null,
    val scrollIndex: Int = 0,
    val scrollOffset: Int = 0,
    val draftTitle: String = "",
    val isAddSheetOpen: Boolean = false,
    val lastActiveMillis: Long = 0L
)

data class NotificationSettings(
    val remindersEnabled: Boolean = true,
    val eveningNudgeEnabled: Boolean = true,
    val streakAtRiskEnabled: Boolean = true,
    val morningPlanEnabled: Boolean = false,
    val missedTasksEnabled: Boolean = true,
    val planDeadlinesEnabled: Boolean = true,
    val ongoingProgressEnabled: Boolean = false
)

data class AppSettings(
    val userName: String = "",
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val streakOnly100Percent: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val confettiEnabled: Boolean = true,
    val soundsEnabled: Boolean = false,
    val reduceMotion: Boolean = false,
    val hasCompletedOnboarding: Boolean = false,
    val celebratedKeys: Set<String> = emptySet(),
    val notifications: NotificationSettings = NotificationSettings(),
    val resume: ResumeSnapshot = ResumeSnapshot()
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

        // Notification toggles
        val NOTIF_REMINDERS = booleanPreferencesKey("notif_reminders")
        val NOTIF_EVENING = booleanPreferencesKey("notif_evening")
        val NOTIF_STREAK = booleanPreferencesKey("notif_streak")
        val NOTIF_MORNING = booleanPreferencesKey("notif_morning")
        val NOTIF_MISSED = booleanPreferencesKey("notif_missed")
        val NOTIF_PLANS = booleanPreferencesKey("notif_plans")
        val NOTIF_ONGOING = booleanPreferencesKey("notif_ongoing")

        // Resume snapshot
        val RESUME_ROUTE = stringPreferencesKey("resume_route")
        val RESUME_WEEK = longPreferencesKey("resume_week")
        val RESUME_EXPANDED = longPreferencesKey("resume_expanded")
        val RESUME_SCROLL_INDEX = intPreferencesKey("resume_scroll_idx")
        val RESUME_SCROLL_OFFSET = intPreferencesKey("resume_scroll_off")
        val RESUME_DRAFT = stringPreferencesKey("resume_draft")
        val RESUME_SHEET_OPEN = booleanPreferencesKey("resume_sheet_open")
        val RESUME_LAST_ACTIVE = longPreferencesKey("resume_last_active")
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
            celebratedKeys = prefs[Keys.CELEBRATED_KEYS] ?: emptySet(),
            notifications = NotificationSettings(
                remindersEnabled = prefs[Keys.NOTIF_REMINDERS] ?: true,
                eveningNudgeEnabled = prefs[Keys.NOTIF_EVENING] ?: true,
                streakAtRiskEnabled = prefs[Keys.NOTIF_STREAK] ?: true,
                morningPlanEnabled = prefs[Keys.NOTIF_MORNING] ?: false,
                missedTasksEnabled = prefs[Keys.NOTIF_MISSED] ?: true,
                planDeadlinesEnabled = prefs[Keys.NOTIF_PLANS] ?: true,
                ongoingProgressEnabled = prefs[Keys.NOTIF_ONGOING] ?: false
            ),
            resume = ResumeSnapshot(
                route = prefs[Keys.RESUME_ROUTE] ?: "home",
                weekStartEpochDay = prefs[Keys.RESUME_WEEK],
                expandedDateEpochDay = prefs[Keys.RESUME_EXPANDED],
                scrollIndex = prefs[Keys.RESUME_SCROLL_INDEX] ?: 0,
                scrollOffset = prefs[Keys.RESUME_SCROLL_OFFSET] ?: 0,
                draftTitle = prefs[Keys.RESUME_DRAFT] ?: "",
                isAddSheetOpen = prefs[Keys.RESUME_SHEET_OPEN] ?: false,
                lastActiveMillis = prefs[Keys.RESUME_LAST_ACTIVE] ?: 0L
            )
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

    suspend fun setOngoingProgressEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIF_ONGOING] = enabled }
    }

    suspend fun setEveningNudgeEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIF_EVENING] = enabled }
    }

    suspend fun setStreakAtRiskEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIF_STREAK] = enabled }
    }

    suspend fun setMorningPlanEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIF_MORNING] = enabled }
    }

    suspend fun setMissedTasksEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIF_MISSED] = enabled }
    }

    suspend fun setPlanDeadlinesEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIF_PLANS] = enabled }
    }

    suspend fun saveResumeSnapshot(snapshot: ResumeSnapshot) {
        context.dataStore.edit { prefs ->
            prefs[Keys.RESUME_ROUTE] = snapshot.route
            if (snapshot.weekStartEpochDay != null) prefs[Keys.RESUME_WEEK] = snapshot.weekStartEpochDay
            if (snapshot.expandedDateEpochDay != null) prefs[Keys.RESUME_EXPANDED] = snapshot.expandedDateEpochDay
            else prefs.remove(Keys.RESUME_EXPANDED)
            prefs[Keys.RESUME_SCROLL_INDEX] = snapshot.scrollIndex
            prefs[Keys.RESUME_SCROLL_OFFSET] = snapshot.scrollOffset
            prefs[Keys.RESUME_DRAFT] = snapshot.draftTitle
            prefs[Keys.RESUME_SHEET_OPEN] = snapshot.isAddSheetOpen
            prefs[Keys.RESUME_LAST_ACTIVE] = System.currentTimeMillis()
        }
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
