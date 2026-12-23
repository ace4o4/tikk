package com.tikk.app.data.preferences

import com.tikk.app.ui.theme.AppThemePalette
import com.tikk.app.ui.theme.ThemeMode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class ThemeSettings(
    val selectedTheme: AppThemePalette = AppThemePalette.DEFAULT,
    val darkMode: ThemeMode = ThemeMode.LIGHT,
    val snowIntensity: WinterSnowIntensity = WinterSnowIntensity.NORMAL,
    val snowOnCards: Boolean = true,
    val tiltEffects: Boolean = true
)

/**
 * Single source of truth for app theme & Winter snow preferences, backed by DataStore.
 */
class ThemeRepository(
    private val preferences: UserPreferences,
    private val scope: CoroutineScope
) {
    val settings: StateFlow<ThemeSettings> = preferences.settings
        .map { s ->
            ThemeSettings(
                selectedTheme = s.themePalette,
                darkMode = s.themeMode,
                snowIntensity = s.winterSnowIntensity,
                snowOnCards = s.winterSnowOnCards,
                tiltEffects = s.winterTiltEffects
            )
        }
        .stateIn(
            scope = scope,
            started = SharingStarted.Eagerly,
            initialValue = ThemeSettings()
        )

    fun setTheme(theme: AppThemePalette) {
        scope.launch { preferences.setThemePalette(theme) }
    }

    fun setDarkMode(mode: ThemeMode) {
        scope.launch { preferences.setThemeMode(mode) }
    }

    fun setSnowIntensity(intensity: WinterSnowIntensity) {
        scope.launch { preferences.setWinterSnowIntensity(intensity) }
    }

    fun setSnowOnCards(enabled: Boolean) {
        scope.launch { preferences.setWinterSnowOnCards(enabled) }
    }

    fun setTiltEffects(enabled: Boolean) {
        scope.launch { preferences.setWinterTiltEffects(enabled) }
    }
}

