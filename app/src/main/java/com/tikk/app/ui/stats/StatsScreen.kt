package com.tikk.app.ui.stats

import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import com.tikk.app.ui.components.CollapsedGlassTopBar
import com.tikk.app.ui.components.FlameIcon
import com.tikk.app.ui.components.LargeHeaderBlock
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
    onRangeChange: (StatsRange) -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = LocalTikkColors.current
    val listState = rememberLazyListState()
    val mood = if (uiState.currentStreak >= 3) BloopMood.Cheering else BloopMood.Waking
    val bloopController = rememberBloopController(mood)
    LaunchedEffect(mood) { bloopController.setMood(mood) }

    val collapseFraction by remember {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) 1f
            else (listState.firstVisibleItemScrollOffset / 180f).coerceIn(0f, 1f)
        }
    }
    val showCollapsedBar by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 120 }
    }

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 0.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item {
                Column {
                    LargeHeaderBlock(
                        titleUpper = "STATS",
                        subtitle = uiState.monthLabel,
                        collapseFraction = collapseFraction,
                        trailing = {
                            Row(
                                modifier = Modifier
                                    .height(36.dp)
                                    .liquidGlass(
                                        hazeState = hazeState,
                                        shape = CircleShape,
                                        cornerRadius = 18.dp
                                    )
                                    .padding(3.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                StatsRange.entries.forEach { range ->
                                    val selected = uiState.selectedRange == range
                                    Box(
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(
                                                if (selected) colors.accent.copy(alpha = 0.16f)
                                                else androidx.compose.ui.graphics.Color.Transparent
                                            )
                                            .clickable { onRangeChange(range) }
                                            .padding(horizontal = 10.dp, vertical = 5.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Text(
                                            text = range.label,
                                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                                            color = if (selected) colors.accent else colors.textSecondary
                                        )
                                    }
                                }
                            }
                        }
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                }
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

            // Best streak + Range / All-time completed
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
                        title = "Done (${uiState.selectedRange.label})",
                        value = "${uiState.rangeCompletedCount}",
                        modifier = Modifier.weight(1f)
                    )
                }
            }

            // 7-day rounded bar chart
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

            // Monthly calendar heat map showing time passing
            item {
                val today = java.time.LocalDate.now()
                val totalDaysInMonth = uiState.monthCells.size.coerceAtLeast(1)
                val daysLeft = (totalDaysInMonth - today.dayOfMonth).coerceAtLeast(0)
                val monthPassedFrac = today.dayOfMonth.toFloat() / totalDaysInMonth.toFloat()
                var revealTrigger by remember { mutableStateOf(false) }
                LaunchedEffect(uiState.monthCells.size) {
                    revealTrigger = true
                }

                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(20.dp),
                    color = colors.surfaceFlat
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(uiState.monthLabel, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                            Text(
                                text = "$daysLeft days left in ${uiState.monthLabel.substringBefore(" ")}",
                                style = MaterialTheme.typography.labelMedium,
                                color = colors.textSecondary
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(3.dp)
                                .clip(CircleShape)
                                .background(colors.divider)
                        ) {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth(monthPassedFrac)
                                    .fillMaxHeight()
                                    .clip(CircleShape)
                                    .background(colors.accent)
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))

                        val darkPastCircle = if (colors.isDark) Color(0xFF3A3A3C) else Color(0xFF1C1C1E)
                        uiState.monthCells.chunked(7).forEachIndexed { rowIdx, weekRow ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 4.dp),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                weekRow.forEachIndexed { colIdx, cell ->
                                    val idx = rowIdx * 7 + colIdx
                                    val isPast = cell.date.isBefore(today)
                                    var dotVisible by remember { mutableStateOf(reduceMotion) }
                                    LaunchedEffect(revealTrigger) {
                                        if (revealTrigger && !reduceMotion) {
                                            delay(idx * 15L)
                                            dotVisible = true
                                        }
                                    }
                                    val dotScale by animateFloatAsState(
                                        targetValue = if (dotVisible) 1f else 0.7f,
                                        animationSpec = tween(180),
                                        label = "calDot"
                                    )
                                    val dotAlpha by animateFloatAsState(
                                        targetValue = if (dotVisible) 1f else 0f,
                                        animationSpec = tween(180),
                                        label = "calDotAlpha"
                                    )

                                    Box(
                                        modifier = Modifier
                                            .size(34.dp)
                                            .scale(dotScale)
                                            .alpha(dotAlpha)
                                            .clip(CircleShape)
                                            .background(
                                                when {
                                                    cell.isToday -> colors.accent.copy(alpha = 0.16f)
                                                    isPast -> darkPastCircle
                                                    else -> colors.divider.copy(alpha = 0.35f)
                                                }
                                            )
                                            .then(
                                                when {
                                                    cell.isToday -> Modifier.border(2.dp, colors.accent, CircleShape)
                                                    isPast && cell.is100Percent -> Modifier.border(1.5.dp, colors.accent, CircleShape)
                                                    else -> Modifier
                                                }
                                            ),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        if (isPast && (cell.is100Percent || cell.hasCompletedAny)) {
                                            FlameIcon(size = 16.dp, animateFlicker = false)
                                        } else {
                                            Text(
                                                text = "${cell.date.dayOfMonth}",
                                                style = MaterialTheme.typography.labelMedium.copy(
                                                    fontWeight = if (cell.isToday) FontWeight.Bold else FontWeight.Normal
                                                ),
                                                color = when {
                                                    cell.isToday -> colors.accent
                                                    isPast -> Color.White.copy(alpha = 0.60f)
                                                    else -> colors.textSecondary
                                                }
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

        CollapsedGlassTopBar(
            titleUpper = "STATS",
            visible = showCollapsedBar,
            hazeState = hazeState,
            modifier = Modifier.align(Alignment.TopCenter)
        )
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
