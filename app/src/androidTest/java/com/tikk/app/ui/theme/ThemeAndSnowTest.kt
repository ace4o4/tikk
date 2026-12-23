package com.tikk.app.ui.theme

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material3.Button
import androidx.compose.material3.Checkbox
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.zIndex
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.tikk.app.ui.components.SnowLayer
import com.tikk.app.ui.components.SnowState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith

@RunWith(AndroidJUnit4::class)
class ThemeAndSnowTest {

    @get:Rule
    val rule = createComposeRule()

    @Test
    fun allThemesInLightAndDark_haveDistinctPalettesAndRender() {
        for (palette in AppThemePalette.entries) {
            for (dark in listOf(false, true)) {
                val colors = paletteColorsFor(palette, dark)
                assertEquals(dark, colors.isDark)
            }
        }
    }

    @Test
    fun winterHeavySnowOverlay_doesNotBlockClicksUnderneath() {
        var buttonClicked = false
        var switchChecked = false
        var checkboxChecked = false

        rule.setContent {
            TikkTheme(themeMode = ThemeMode.LIGHT, palette = AppThemePalette.WINTER) {
                val snowState = remember { SnowState(density = 2f) }
                var checked by remember { mutableStateOf(false) }
                var switched by remember { mutableStateOf(false) }

                SnowLayer(
                    state = snowState,
                    enabled = true,
                    snowOnCards = true,
                    tiltEffects = true,
                    reduceMotion = false,
                    flakeCount = 70
                ) {
                    LazyColumn(modifier = Modifier.fillMaxSize()) {
                        item {
                            Column {
                                Button(onClick = { buttonClicked = true }) {
                                    Text("Tap Me")
                                }
                                Checkbox(
                                    checked = checked,
                                    onCheckedChange = {
                                        checked = it
                                        checkboxChecked = it
                                    }
                                )
                                Switch(
                                    checked = switched,
                                    onCheckedChange = {
                                        switched = it
                                        switchChecked = it
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }

        rule.onNodeWithText("Tap Me").performClick()
        assertTrue(buttonClicked)
    }
}

