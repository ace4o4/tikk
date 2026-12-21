package com.tikk.app.ui.stats

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.unit.dp
import com.tikk.app.ui.components.FlameIcon
import com.tikk.app.ui.components.liquidGlass
import com.tikk.app.ui.mascot.Bloop
import com.tikk.app.ui.mascot.BloopMood
import com.tikk.app.ui.mascot.rememberBloopController
import com.tikk.app.ui.theme.LocalTikkColors
import dev.chrisbanes.haze.HazeState
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun StatsScreen(
    uiState: StatsUiState,
    hazeState: HazeState?,
    reduceMotion: Boolean = false,
    modifier: Modifier = Modifier
) {
    val colors = LocalTikkColors.current
    val mood = if (uiState.currentStreak >= 3) BloopMood.Cheering else BloopMood.Waking
    val bloopController = rememberBloopController(mood)
    LaunchedEffect(mood) { bloopController.setMood(mood) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 16.dp, bottom = 120.dp),
        verticalArrangement = Arrangement.spacedBy(20.dp)
    ) {
        item {
            Text(
                text = "Stats",
                style = MaterialTheme.typography.headlineMedium,
                color = colors.textPrimary
            )
        }

        // Bigger Streak Hero
        item {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(hazeState = hazeState, shape = RoundedCornerShape(28.dp), cornerRadius = 28.dp)
                    .padding(20.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            FlameIcon(size = 34.dp, animateFlicker = !reduceMotion && uiState.currentStreak > 0)
                            Text(
                                text = "${uiState.currentStreak}",
                                style = MaterialTheme.typography.displayLarge,
                                color = colors.textPrimary
                            )
                        }
                        Text(
                            text = "day streak",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary
                        )
                    }

                    Bloop(
                        controller = bloopController,
                        size = 110.dp,
                        showSpeech = false,
                        reduceMotionOverride = reduceMotion
                    )
                }
            }
        }

        // Best streak + All-time completed
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                StatTile(
                    title = "Best streak",
                    value = "${uiState.bestStreak} d",
                    modifier = Modifier.weight(1f)
                )
                StatTile(
                    title = "All-time done",
                    value = "${uiState.totalCompletedAllTime}",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // 7-day rounded bar chart (accent; today highlighted)
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = colors.surfaceFlat
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text("Last 7 Days", style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Spacer(modifier = Modifier.height(16.dp))

                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(130.dp)
                    ) {
                        val count = uiState.last7Days.size.coerceAtLeast(1)
                        val slotWidth = size.width / count
                        val barWidth = (slotWidth * 0.44f).coerceAtMost(24.dp.toPx())
                        val corner = CornerRadius(10.dp.toPx(), 10.dp.toPx())

                        uiState.last7Days.forEachIndexed { index, day ->
                            val x = index * slotWidth + (slotWidth - barWidth) / 2f
                            drawRoundRect(
                                color = colors.divider.copy(alpha = 0.5f),
                                topLeft = Offset(x, 0f),
                                size = Size(barWidth, size.height),
                                cornerRadius = corner
                            )
                            val barHeight = (day.percentage / 100f) * size.height
                            if (barHeight > 0f) {
                                drawRoundRect(
                                    color = if (day.isToday) colors.accent else colors.accent.copy(alpha = 0.55f),
                                    topLeft = Offset(x, size.height - barHeight),
                                    size = Size(barWidth, barHeight),
                                    cornerRadius = corner
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceAround
                    ) {
                        uiState.last7Days.forEach { day ->
                            Text(
                                text = day.date.dayOfWeek.getDisplayName(TextStyle.NARROW, Locale.getDefault()),
                                style = MaterialTheme.typography.labelMedium,
                                color = if (day.isToday) colors.accent else colors.textSecondary
                            )
                        }
                    }
                }
            }
        }

        // Monthly calendar heat map with tiny flames on 100% days
        item {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(20.dp),
                color = colors.surfaceFlat
            ) {
                Column(modifier = Modifier.padding(18.dp)) {
                    Text(uiState.monthLabel, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                    Spacer(modifier = Modifier.height(12.dp))
                    uiState.monthCells.chunked(7).forEach { weekRow ->
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            weekRow.forEach { cell ->
                                Box(
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                cell.is100Percent -> colors.accent.copy(alpha = 0.14f)
                                                cell.hasCompletedAny -> colors.accent.copy(alpha = 0.08f)
                                                else -> colors.divider.copy(alpha = 0.35f)
                                            }
                                        )
                                        .then(
                                            if (cell.isToday) Modifier.border(1.5.dp, colors.accent, CircleShape)
                                            else Modifier
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (cell.is100Percent) {
                                        FlameIcon(size = 16.dp, animateFlicker = false)
                                    } else {
                                        Text(
                                            text = "${cell.date.dayOfMonth}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = if (cell.isToday) colors.accent else colors.textSecondary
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
}

@Composable
private fun StatTile(
    title: String,
    value: String,
    modifier: Modifier = Modifier
) {
    val colors = LocalTikkColors.current
    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(20.dp),
        color = colors.surfaceFlat
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Text(title, style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
            Spacer(modifier = Modifier.height(4.dp))
            Text(value, style = MaterialTheme.typography.headlineMedium, color = colors.textPrimary)
        }
    }
}
