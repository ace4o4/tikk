package com.tikk.app.ui.quickadd

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.tikk.app.TikkApplication
import com.tikk.app.data.db.TikkDatabase
import com.tikk.app.data.preferences.AppSettings
import com.tikk.app.domain.NlpTaskParser
import com.tikk.app.domain.NlpTimeDefaults
import com.tikk.app.ui.components.InputWithConfirm
import com.tikk.app.ui.components.liquidGlass
import com.tikk.app.ui.theme.LocalTikkColors
import com.tikk.app.ui.theme.TikkTheme
import com.tikk.app.util.ReminderScheduler
import com.tikk.app.widget.TikkWidgetUpdater
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

/**
 * Floating translucent glass quick-add sheet launched from Quick Settings Tile or App Shortcuts.
 */
class QuickAddActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val app = application as TikkApplication

        setContent {
            val settings by app.container.userPreferences.settings.collectAsStateWithLifecycle(
                initialValue = AppSettings()
            )
            val lists by app.container.repository.observeLists().collectAsStateWithLifecycle(initialValue = emptyList())
            val scope = rememberCoroutineScope()
            val focusRequester = remember { FocusRequester() }

            var text by remember { mutableStateOf("") }
            var ignoredIds by remember { mutableStateOf(emptySet<String>()) }
            val timeDefaults = remember(settings) {
                NlpTimeDefaults(
                    morningHour = settings.nlpMorningHour,
                    afternoonHour = settings.nlpAfternoonHour,
                    eveningHour = settings.nlpEveningHour,
                    nightHour = settings.nlpNightHour
                )
            }
            val parsed = remember(text, timeDefaults, ignoredIds) {
                NlpTaskParser.parse(text, timeDefaults = timeDefaults, ignoredTokenIds = ignoredIds)
            }

            LaunchedEffect(Unit) {
                focusRequester.requestFocus()
            }

            TikkTheme(themeMode = settings.themeMode) {
                val colors = LocalTikkColors.current
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(Color.Black.copy(alpha = 0.25f))
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = { finish() }
                        )
                        .imePadding()
                        .padding(horizontal = 20.dp, vertical = 28.dp),
                    contentAlignment = Alignment.BottomCenter
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .liquidGlass(hazeState = null, cornerRadius = 28.dp)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                onClick = {}
                            )
                            .padding(20.dp)
                    ) {
                        Text(
                            text = "Quick add",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.textSecondary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        InputWithConfirm(
                            value = text,
                            onValueChange = { text = it },
                            placeholder = "e.g. Gym tomorrow 6pm #health !high",
                            textStyle = MaterialTheme.typography.titleLarge.copy(fontSize = 20.sp),
                            focusRequester = focusRequester,
                            onConfirm = {
                                val title = parsed.cleanTitle.ifBlank { text.trim() }
                                if (title.isNotEmpty()) {
                                    val targetDate = parsed.dueDate ?: LocalDate.now()
                                    val reminderAt = parsed.dueTime?.let { t ->
                                        LocalDateTime.of(targetDate, t)
                                            .atZone(ZoneId.systemDefault())
                                            .toInstant()
                                            .toEpochMilli()
                                    }
                                    val listId = parsed.tag?.let { tag ->
                                        lists.firstOrNull { it.name.equals(tag, ignoreCase = true) }?.id
                                    } ?: TikkDatabase.TODAY_LIST_ID
                                    scope.launch {
                                        val id = app.container.repository.addTask(
                                            listId = listId,
                                            title = title,
                                            dueDate = targetDate,
                                            reminderAt = reminderAt,
                                            priority = parsed.priority ?: 0
                                        )
                                        if (reminderAt != null) {
                                            ReminderScheduler.schedule(this@QuickAddActivity, id, title, reminderAt)
                                        }
                                        TikkWidgetUpdater.requestUpdate(this@QuickAddActivity)
                                        finish()
                                    }
                                }
                            }
                        )
                        if (parsed.tokens.isNotEmpty()) {
                            Spacer(modifier = Modifier.height(10.dp))
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                parsed.tokens.forEach { token ->
                                    FilterChip(
                                        selected = true,
                                        onClick = { ignoredIds = ignoredIds + token.id },
                                        label = { Text("${token.displayLabel} ×") }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

