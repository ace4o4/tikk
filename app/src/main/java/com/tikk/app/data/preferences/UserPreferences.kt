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
import com.tikk.app.ui.theme.AppThemePalette
import com.tikk.app.ui.theme.ThemeMode
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import java.time.LocalDate
import java.time.ZoneId

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "tikk_prefs")

enum class RefreshRateMode(val label: String) {
    AUTO("Auto"),
    SMOOTH("Smooth"),
    BATTERY_SAVER("Battery saver")
}

enum class EffectsQuality(val label: String) {
    AUTO("Auto"),
    HIGH("High"),
    LOW("Low")
}

enum class WinterSnowIntensity(val label: String, val flakeCount: Int, val secondsToFull: Float = 18f) {
    LIGHT("Slow", 45, 30f),
    NORMAL("Normal", 60, 18f),
    HEAVY("Fast", 70, 10f)
}

enum class BloopStyle(val label: String) {
    CLASSIC("Classic"),
    CROWN("Crown")
}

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
    val ongoingProgressEnabled: Boolean = false,
    val endOfDayAlertEnabled: Boolean = true,
    val endOfDayHour: Int = 21,
    val endOfDayMinute: Int = 0
)

data class BackupSettings(
    val autoBackupEnabled: Boolean = true,
    val backupFolderUri: String? = null,
    val passwordProtected: Boolean = false,
    val restoreGapProtection: Boolean = true,
    val lastBackupAt: Long = 0L,
    val lastBackupTaskCount: Int = 0,
    val lastBackupStreak: Int = 0,
    val lastBackupSizeBytes: Long = 0L,
    val lastBackupError: String? = null,
    val lastSeenVersionCode: Int = 0
)

data class AppSettings(
    val userName: String = "",
    val timeZoneId: String = ZoneId.systemDefault().id,
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val themePalette: AppThemePalette = AppThemePalette.DEFAULT,
    val carryOverUnfinishedTasks: Boolean = false,
    val winterSnowIntensity: WinterSnowIntensity = WinterSnowIntensity.NORMAL,
    val winterSnowOnCards: Boolean = true,
    val winterTiltEffects: Boolean = true,
    val dismissedWinterSuggestion: Boolean = false,
    val weekStartsSunday: Boolean = false,
    val streakOnly100Percent: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val confettiEnabled: Boolean = true,
    val soundsEnabled: Boolean = false,
    val reduceMotion: Boolean = false,
    val hasCompletedOnboarding: Boolean = false,
    val celebratedKeys: Set<String> = emptySet(),
    val celebratedWeeks: Set<String> = emptySet(),
    val autoCheckUpdates: Boolean = false,
    val lastUpdatedVersion: String? = null,
    val refreshRateMode: RefreshRateMode = RefreshRateMode.AUTO,
    val effectsQuality: EffectsQuality = EffectsQuality.AUTO,
    val nlpMorningHour: Int = 9,
    val nlpAfternoonHour: Int = 14,
    val nlpEveningHour: Int = 18,
    val nlpNightHour: Int = 21,
    val unlockedSecrets: Set<String> = emptySet(),
    val bloopStyle: BloopStyle = BloopStyle.CLASSIC,
    val birthdayMonthDay: String? = null,
    val coolFlameDate: String? = null,
    val pixelBloopEnabled: Boolean = false,
    val notifications: NotificationSettings = NotificationSettings(),
    val resume: ResumeSnapshot = ResumeSnapshot(),
    val backup: BackupSettings = BackupSettings()
)

class UserPreferences(private val context: Context) {

    private object Keys {
        val USER_NAME = stringPreferencesKey("user_name")
        val TIME_ZONE = stringPreferencesKey("time_zone")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val THEME_PALETTE = stringPreferencesKey("theme_palette")
        val CARRY_OVER_UNFINISHED = booleanPreferencesKey("carry_over_unfinished")
        val WINTER_SNOW_INTENSITY = stringPreferencesKey("winter_snow_intensity")
        val WINTER_SNOW_ON_CARDS = booleanPreferencesKey("winter_snow_on_cards")
        val WINTER_TILT_EFFECTS = booleanPreferencesKey("winter_tilt_effects")
        val DISMISSED_WINTER_SUGGESTION = booleanPreferencesKey("dismissed_winter_suggestion")
        val WEEK_STARTS_SUNDAY = booleanPreferencesKey("week_starts_sunday")
        val STREAK_100_ONLY = booleanPreferencesKey("streak_100_only")
        val HAPTICS_ENABLED = booleanPreferencesKey("haptics_enabled")
        val CONFETTI_ENABLED = booleanPreferencesKey("confetti_enabled")
        val SOUNDS_ENABLED = booleanPreferencesKey("sounds_enabled")
        val REDUCE_MOTION = booleanPreferencesKey("reduce_motion")
        val ONBOARDING_DONE = booleanPreferencesKey("onboarding_done")
        val CELEBRATED_KEYS = stringSetPreferencesKey("celebrated_keys")
        val CELEBRATED_WEEKS = stringSetPreferencesKey("celebrated_weeks")
        val AUTO_CHECK_UPDATES = booleanPreferencesKey("auto_check_updates")
        val LAST_UPDATED_VERSION = stringPreferencesKey("last_updated_version")
        val REFRESH_RATE_MODE = stringPreferencesKey("refresh_rate_mode")
        val EFFECTS_QUALITY = stringPreferencesKey("effects_quality")
        val NLP_MORNING_HOUR = intPreferencesKey("nlp_morning_hour")
        val NLP_AFTERNOON_HOUR = intPreferencesKey("nlp_afternoon_hour")
        val NLP_EVENING_HOUR = intPreferencesKey("nlp_evening_hour")
        val NLP_NIGHT_HOUR = intPreferencesKey("nlp_night_hour")
        val UNLOCKED_SECRETS = stringSetPreferencesKey("unlocked_secrets")
        val BLOOP_STYLE = stringPreferencesKey("bloop_style")
        val BIRTHDAY_MM_DD = stringPreferencesKey("birthday_mm_dd")
        val COOL_FLAME_DATE = stringPreferencesKey("cool_flame_date")
        val PIXEL_BLOOP = booleanPreferencesKey("pixel_bloop")

        val NOTIF_REMINDERS = booleanPreferencesKey("notif_reminders")
        val NOTIF_EVENING = booleanPreferencesKey("notif_evening")
        val NOTIF_STREAK = booleanPreferencesKey("notif_streak")
        val NOTIF_MORNING = booleanPreferencesKey("notif_morning")
        val NOTIF_MISSED = booleanPreferencesKey("notif_missed")
        val NOTIF_PLANS = booleanPreferencesKey("notif_plans")
        val NOTIF_ONGOING = booleanPreferencesKey("notif_ongoing")
        val NOTIF_EOD_ENABLED = booleanPreferencesKey("notif_eod_enabled")
        val NOTIF_EOD_HOUR = intPreferencesKey("notif_eod_hour")
        val NOTIF_EOD_MINUTE = intPreferencesKey("notif_eod_minute")

        val RESUME_ROUTE = stringPreferencesKey("resume_route")
        val RESUME_WEEK = longPreferencesKey("resume_week")
        val RESUME_EXPANDED = longPreferencesKey("resume_expanded")
        val RESUME_SCROLL_INDEX = intPreferencesKey("resume_scroll_idx")
        val RESUME_SCROLL_OFFSET = intPreferencesKey("resume_scroll_off")
        val RESUME_DRAFT = stringPreferencesKey("resume_draft")
        val RESUME_SHEET_OPEN = booleanPreferencesKey("resume_sheet_open")
        val RESUME_LAST_ACTIVE = longPreferencesKey("resume_last_active")

        val BACKUP_AUTO = booleanPreferencesKey("backup_auto")
        val BACKUP_FOLDER_URI = stringPreferencesKey("backup_folder_uri")
        val BACKUP_PASSWORD_PROT = booleanPreferencesKey("backup_pwd_prot")
        val BACKUP_GAP_PROTECT = booleanPreferencesKey("backup_gap_protect")
        val BACKUP_LAST_AT = longPreferencesKey("backup_last_at")
        val BACKUP_LAST_TASKS = intPreferencesKey("backup_last_tasks")
        val BACKUP_LAST_STREAK = intPreferencesKey("backup_last_streak")
        val BACKUP_LAST_SIZE = longPreferencesKey("backup_last_size")
        val BACKUP_LAST_ERR = stringPreferencesKey("backup_last_err")
        val LAST_VERSION_CODE = intPreferencesKey("last_version_code")
    }

    val settings: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        val themeStr = prefs[Keys.THEME_MODE] ?: ThemeMode.LIGHT.name
        val themeMode = runCatching { ThemeMode.valueOf(themeStr) }.getOrDefault(ThemeMode.LIGHT)
        AppSettings(
            userName = prefs[Keys.USER_NAME] ?: "",
            timeZoneId = prefs[Keys.TIME_ZONE] ?: ZoneId.systemDefault().id,
            themeMode = themeMode,
            themePalette = runCatching {
                AppThemePalette.valueOf(prefs[Keys.THEME_PALETTE] ?: AppThemePalette.DEFAULT.name)
            }.getOrDefault(AppThemePalette.DEFAULT),
            carryOverUnfinishedTasks = prefs[Keys.CARRY_OVER_UNFINISHED] ?: false,
            winterSnowIntensity = runCatching {
                WinterSnowIntensity.valueOf(prefs[Keys.WINTER_SNOW_INTENSITY] ?: WinterSnowIntensity.NORMAL.name)
            }.getOrDefault(WinterSnowIntensity.NORMAL),
            winterSnowOnCards = prefs[Keys.WINTER_SNOW_ON_CARDS] ?: true,
            winterTiltEffects = prefs[Keys.WINTER_TILT_EFFECTS] ?: true,
            dismissedWinterSuggestion = prefs[Keys.DISMISSED_WINTER_SUGGESTION] ?: false,
            weekStartsSunday = prefs[Keys.WEEK_STARTS_SUNDAY] ?: false,
            streakOnly100Percent = prefs[Keys.STREAK_100_ONLY] ?: false,
            hapticsEnabled = prefs[Keys.HAPTICS_ENABLED] ?: true,
            confettiEnabled = prefs[Keys.CONFETTI_ENABLED] ?: true,
            soundsEnabled = prefs[Keys.SOUNDS_ENABLED] ?: false,
            reduceMotion = prefs[Keys.REDUCE_MOTION] ?: false,
            hasCompletedOnboarding = prefs[Keys.ONBOARDING_DONE] ?: false,
            celebratedKeys = prefs[Keys.CELEBRATED_KEYS] ?: emptySet(),
            celebratedWeeks = prefs[Keys.CELEBRATED_WEEKS] ?: emptySet(),
            autoCheckUpdates = prefs[Keys.AUTO_CHECK_UPDATES] ?: false,
            lastUpdatedVersion = prefs[Keys.LAST_UPDATED_VERSION],
            refreshRateMode = runCatching {
                RefreshRateMode.valueOf(prefs[Keys.REFRESH_RATE_MODE] ?: RefreshRateMode.AUTO.name)
            }.getOrDefault(RefreshRateMode.AUTO),
            effectsQuality = runCatching {
                EffectsQuality.valueOf(prefs[Keys.EFFECTS_QUALITY] ?: EffectsQuality.AUTO.name)
            }.getOrDefault(EffectsQuality.AUTO),
            nlpMorningHour = prefs[Keys.NLP_MORNING_HOUR] ?: 9,
            nlpAfternoonHour = prefs[Keys.NLP_AFTERNOON_HOUR] ?: 14,
            nlpEveningHour = prefs[Keys.NLP_EVENING_HOUR] ?: 18,
            nlpNightHour = prefs[Keys.NLP_NIGHT_HOUR] ?: 21,
            unlockedSecrets = prefs[Keys.UNLOCKED_SECRETS] ?: emptySet(),
            bloopStyle = runCatching {
                BloopStyle.valueOf(prefs[Keys.BLOOP_STYLE] ?: BloopStyle.CLASSIC.name)
            }.getOrDefault(BloopStyle.CLASSIC),
            birthdayMonthDay = prefs[Keys.BIRTHDAY_MM_DD],
            coolFlameDate = prefs[Keys.COOL_FLAME_DATE],
            pixelBloopEnabled = prefs[Keys.PIXEL_BLOOP] ?: false,
            notifications = NotificationSettings(
                remindersEnabled = prefs[Keys.NOTIF_REMINDERS] ?: true,
                eveningNudgeEnabled = prefs[Keys.NOTIF_EVENING] ?: true,
                streakAtRiskEnabled = prefs[Keys.NOTIF_STREAK] ?: true,
                morningPlanEnabled = prefs[Keys.NOTIF_MORNING] ?: false,
                missedTasksEnabled = prefs[Keys.NOTIF_MISSED] ?: true,
                planDeadlinesEnabled = prefs[Keys.NOTIF_PLANS] ?: true,
                ongoingProgressEnabled = prefs[Keys.NOTIF_ONGOING] ?: false,
                endOfDayAlertEnabled = prefs[Keys.NOTIF_EOD_ENABLED] ?: true,
                endOfDayHour = prefs[Keys.NOTIF_EOD_HOUR] ?: 21,
                endOfDayMinute = prefs[Keys.NOTIF_EOD_MINUTE] ?: 0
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
            ),
            backup = BackupSettings(
                autoBackupEnabled = prefs[Keys.BACKUP_AUTO] ?: true,
                backupFolderUri = prefs[Keys.BACKUP_FOLDER_URI],
                passwordProtected = prefs[Keys.BACKUP_PASSWORD_PROT] ?: false,
                restoreGapProtection = prefs[Keys.BACKUP_GAP_PROTECT] ?: true,
                lastBackupAt = prefs[Keys.BACKUP_LAST_AT] ?: 0L,
                lastBackupTaskCount = prefs[Keys.BACKUP_LAST_TASKS] ?: 0,
                lastBackupStreak = prefs[Keys.BACKUP_LAST_STREAK] ?: 0,
                lastBackupSizeBytes = prefs[Keys.BACKUP_LAST_SIZE] ?: 0L,
                lastBackupError = prefs[Keys.BACKUP_LAST_ERR],
                lastSeenVersionCode = prefs[Keys.LAST_VERSION_CODE] ?: 0
            )
        )
    }

    suspend fun setUserName(name: String) {
        context.dataStore.edit { it[Keys.USER_NAME] = name.trim() }
    }

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setThemePalette(palette: AppThemePalette) {
        context.dataStore.edit { it[Keys.THEME_PALETTE] = palette.name }
    }

    suspend fun setCarryOverUnfinishedTasks(enabled: Boolean) {
        context.dataStore.edit { it[Keys.CARRY_OVER_UNFINISHED] = enabled }
    }

    suspend fun setWinterSnowIntensity(intensity: WinterSnowIntensity) {
        context.dataStore.edit { it[Keys.WINTER_SNOW_INTENSITY] = intensity.name }
    }

    suspend fun setWinterSnowOnCards(enabled: Boolean) {
        context.dataStore.edit { it[Keys.WINTER_SNOW_ON_CARDS] = enabled }
    }

    suspend fun setWinterTiltEffects(enabled: Boolean) {
        context.dataStore.edit { it[Keys.WINTER_TILT_EFFECTS] = enabled }
    }

    suspend fun dismissWinterSuggestion() {
        context.dataStore.edit { it[Keys.DISMISSED_WINTER_SUGGESTION] = true }
    }

    suspend fun setWeekStartsSunday(startsSunday: Boolean) {
        context.dataStore.edit { it[Keys.WEEK_STARTS_SUNDAY] = startsSunday }
    }

    suspend fun setEndOfDayAlertEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIF_EOD_ENABLED] = enabled }
    }

    suspend fun setEndOfDayTime(hour: Int, minute: Int) {
        context.dataStore.edit {
            it[Keys.NOTIF_EOD_HOUR] = hour.coerceIn(0, 23)
            it[Keys.NOTIF_EOD_MINUTE] = minute.coerceIn(0, 59)
        }
    }

    suspend fun setAutoCheckUpdates(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_CHECK_UPDATES] = enabled }
    }

    suspend fun setLastUpdatedVersion(version: String?) {
        context.dataStore.edit {
            if (version == null) it.remove(Keys.LAST_UPDATED_VERSION)
            else it[Keys.LAST_UPDATED_VERSION] = version
        }
    }

    suspend fun setRefreshRateMode(mode: RefreshRateMode) {
        context.dataStore.edit { it[Keys.REFRESH_RATE_MODE] = mode.name }
    }

    suspend fun setEffectsQuality(quality: EffectsQuality) {
        context.dataStore.edit { it[Keys.EFFECTS_QUALITY] = quality.name }
    }

    suspend fun setNlpTimeDefaults(morning: Int, afternoon: Int, evening: Int, night: Int) {
        context.dataStore.edit {
            it[Keys.NLP_MORNING_HOUR] = morning.coerceIn(4, 11)
            it[Keys.NLP_AFTERNOON_HOUR] = afternoon.coerceIn(12, 16)
            it[Keys.NLP_EVENING_HOUR] = evening.coerceIn(17, 20)
            it[Keys.NLP_NIGHT_HOUR] = night.coerceIn(20, 23)
        }
    }

    suspend fun setBloopStyle(style: BloopStyle) {
        context.dataStore.edit { it[Keys.BLOOP_STYLE] = style.name }
    }

    suspend fun setBirthdayMonthDay(mmDd: String?) {
        context.dataStore.edit {
            if (mmDd == null) it.remove(Keys.BIRTHDAY_MM_DD) else it[Keys.BIRTHDAY_MM_DD] = mmDd
        }
    }

    suspend fun setCoolFlameDate(dateStr: String) {
        context.dataStore.edit { it[Keys.COOL_FLAME_DATE] = dateStr }
    }

    suspend fun setPixelBloopEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.PIXEL_BLOOP] = enabled }
    }

    suspend fun unlockSecret(secretId: String): Boolean {
        var newlyUnlocked = false
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.UNLOCKED_SECRETS] ?: emptySet()
            if (secretId !in current) {
                newlyUnlocked = true
                prefs[Keys.UNLOCKED_SECRETS] = current + secretId
            }
        }
        return newlyUnlocked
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

    suspend fun setAutoBackupEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.BACKUP_AUTO] = enabled }
    }

    suspend fun setBackupFolderUri(uri: String?) {
        context.dataStore.edit {
            if (uri == null) it.remove(Keys.BACKUP_FOLDER_URI)
            else it[Keys.BACKUP_FOLDER_URI] = uri
        }
    }

    suspend fun setPasswordProtected(enabled: Boolean) {
        context.dataStore.edit { it[Keys.BACKUP_PASSWORD_PROT] = enabled }
    }

    suspend fun setRestoreGapProtection(enabled: Boolean) {
        context.dataStore.edit { it[Keys.BACKUP_GAP_PROTECT] = enabled }
    }

    suspend fun recordBackupSuccess(atMillis: Long, taskCount: Int, streak: Int, sizeBytes: Long) {
        context.dataStore.edit {
            it[Keys.BACKUP_LAST_AT] = atMillis
            it[Keys.BACKUP_LAST_TASKS] = taskCount
            it[Keys.BACKUP_LAST_STREAK] = streak
            it[Keys.BACKUP_LAST_SIZE] = sizeBytes
            it.remove(Keys.BACKUP_LAST_ERR)
        }
    }

    suspend fun recordBackupError(error: String) {
        context.dataStore.edit { it[Keys.BACKUP_LAST_ERR] = error }
    }

    suspend fun setLastSeenVersionCode(code: Int) {
        context.dataStore.edit { it[Keys.LAST_VERSION_CODE] = code }
    }

    suspend fun applyRestoredSettings(
        userName: String,
        timeZoneId: String,
        themeMode: ThemeMode,
        streakOnly100: Boolean,
        hapticsEnabled: Boolean,
        confettiEnabled: Boolean,
        soundsEnabled: Boolean,
        reduceMotion: Boolean,
        weekStartsSunday: Boolean = false,
        celebratedKeys: Set<String> = emptySet(),
        celebratedWeeks: Set<String> = emptySet(),
        unlockedSecrets: Set<String> = emptySet(),
        bloopStyle: BloopStyle = BloopStyle.CLASSIC
    ) {
        context.dataStore.edit {
            it[Keys.USER_NAME] = userName
            it[Keys.TIME_ZONE] = timeZoneId
            it[Keys.THEME_MODE] = themeMode.name
            it[Keys.WEEK_STARTS_SUNDAY] = weekStartsSunday
            it[Keys.STREAK_100_ONLY] = streakOnly100
            it[Keys.HAPTICS_ENABLED] = hapticsEnabled
            it[Keys.CONFETTI_ENABLED] = confettiEnabled
            it[Keys.SOUNDS_ENABLED] = soundsEnabled
            it[Keys.REDUCE_MOTION] = reduceMotion
            if (celebratedKeys.isNotEmpty()) it[Keys.CELEBRATED_KEYS] = celebratedKeys
            if (celebratedWeeks.isNotEmpty()) it[Keys.CELEBRATED_WEEKS] = celebratedWeeks
            if (unlockedSecrets.isNotEmpty()) it[Keys.UNLOCKED_SECRETS] = unlockedSecrets
            it[Keys.BLOOP_STYLE] = bloopStyle.name
            it[Keys.ONBOARDING_DONE] = true
        }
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

    suspend fun markDayCelebrated(date: LocalDate = LocalDate.now()) {
        val key = "day:$date"
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.CELEBRATED_KEYS] ?: emptySet()
            prefs[Keys.CELEBRATED_KEYS] = current + key
        }
    }

    suspend fun markWeekCelebrated(weekKey: String) {
        context.dataStore.edit { prefs ->
            val current = prefs[Keys.CELEBRATED_WEEKS] ?: emptySet()
            prefs[Keys.CELEBRATED_WEEKS] = current + weekKey
        }
    }
}
