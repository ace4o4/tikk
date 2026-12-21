package com.tikk.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.tikk.app.domain.ProgressResult
import com.tikk.app.ui.mascot.Bloop
import com.tikk.app.ui.mascot.BloopMood
import com.tikk.app.ui.mascot.BloopReaction
import com.tikk.app.ui.mascot.rememberBloopController
import com.tikk.app.ui.theme.LocalTikkColors
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.delay

data class StatusIslandEvent(
    val id: Long,
    val title: String,
    val isDone: Boolean,
    val isFirstOfDay: Boolean,
    val is100Percent: Boolean
)

@Composable
fun StatusIsland(
    streakCount: Int,
    todayProgress: ProgressResult,
    weekBubbles: List<WeekDayBubble>,
    latestEvent: StatusIslandEvent?,
    hazeState: HazeState?,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier
) {
    val colors = LocalTikkColors.current
    var userExpanded by remember { mutableStateOf(false) }
    var activeEvent by remember { mutableStateOf<StatusIslandEvent?>(null) }

    val miniBloopController = rememberBloopController(BloopMood.Waking)

    // Queue / update expanded event without stacking
    LaunchedEffect(latestEvent?.id) {
        val ev = latestEvent ?: return@LaunchedEffect
        activeEvent = ev
        if (ev.isDone) {
            if (ev.is100Percent) {
                miniBloopController.setMood(BloopMood.Celebrating)
                miniBloopController.react(BloopReaction.Celebrate)
            } else {
                miniBloopController.setMood(BloopMood.Cheering)
                miniBloopController.react(BloopReaction.HappyPop)
            }
        } else {
            miniBloopController.setMood(BloopMood.Waking)
        }
        delay(1600L)
        if (activeEvent?.id == ev.id) {
            activeEvent = null
        }
    }

    val isEventExpanded = activeEvent != null
    val targetWidthFraction = when {
        isEventExpanded || userExpanded -> 0.94f
        else -> 0.72f
    }
    val targetHeight = when {
        isEventExpanded -> 96.dp
        userExpanded -> 108.dp
        else -> 44.dp
    }
    val targetCorner = if (isEventExpanded || userExpanded) 28.dp else 22.dp

    val widthFraction by animateFloatAsState(
        targetValue = targetWidthFraction,
        animationSpec = spring(dampingRatio = 0.72f, stiffness = Spring.StiffnessMediumLow),
        label = "islandWidth"
    )
    val heightDp by animateDpAsState(
        targetValue = targetHeight,
        animationSpec = spring(dampingRatio = 0.68f, stiffness = Spring.StiffnessMediumLow),
        label = "islandHeight"
    )
    val cornerDp by animateDpAsState(
        targetValue = targetCorner,
        animationSpec = spring(dampingRatio = 0.75f, stiffness = Spring.StiffnessMediumLow),
        label = "islandCorner"
    )

    val animatedPct by animateIntAsState(
        targetValue = todayProgress.percentage,
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 450),
        label = "islandPct"
    )
    val animatedProgress by animateFloatAsState(
        targetValue = todayProgress.fraction.coerceIn(0f, 1f),
        animationSpec = spring(dampingRatio = 0.8f, stiffness = Spring.StiffnessLow),
        label = "islandBar"
    )

    // Liquid shimmer along progress bar
    val infinite = rememberInfiniteTransition(label = "islandShimmer")
    val shimmerX by infinite.animateFloat(
        initialValue = -0.3f,
        targetValue = 1.3f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "shimmerOffset"
    )

    val shape = RoundedCornerShape(cornerDp)
    val isUntickEvent = activeEvent?.isDone == false
    val bgColor = when {
        isUntickEvent -> colors.textSecondary.copy(alpha = 0.25f)
        !colors.isDark -> colors.pillBlack
        else -> Color.Transparent
    }
    val fgColor = if (!colors.isDark && !isUntickEvent) colors.pillText else colors.textPrimary

    Box(
        modifier = modifier
            .fillMaxWidth(widthFraction)
            .height(heightDp)
            .then(
                if (colors.isDark) {
                    Modifier.liquidGlass(hazeState = hazeState, shape = shape, cornerRadius = cornerDp, stronger = true)
                } else {
                    Modifier
                        .clip(shape)
                        .background(bgColor)
                }
            )
            .clickable {
                if (activeEvent == null) {
                    userExpanded = !userExpanded
                }
            }
            .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center
    ) {
        when {
            activeEvent != null -> {
                val ev = activeEvent!!
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Bloop(
                        controller = miniBloopController,
                        size = 48.dp,
                        showSpeech = false,
                        reduceMotionOverride = reduceMotion
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = when {
                                ev.is100Percent -> "All done for today!"
                                ev.isDone -> "Done: ${ev.title}"
                                else -> "Reopened: ${ev.title}"
                            },
                            style = MaterialTheme.typography.titleMedium,
                            color = fgColor,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            ShimmerProgressBar(
                                fraction = animatedProgress,
                                shimmerX = if (reduceMotion) -1f else shimmerX,
                                accentColor = if (ev.isDone) colors.accent else colors.textSecondary,
                                trackColor = fgColor.copy(alpha = 0.2f),
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "$animatedPct%",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = fgColor
                            )
                        }
                        if (ev.isFirstOfDay && ev.isDone) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                FlameIcon(size = 14.dp, animateFlicker = !reduceMotion)
                                Text(
                                    text = "$streakCount day streak!",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = fgColor.copy(alpha = 0.85f)
                                )
                            }
                        }
                    }
                }
            }
            userExpanded -> {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FlameIcon(size = 18.dp, animateFlicker = !reduceMotion && streakCount > 0)
                            Text(
                                text = "$streakCount streak",
                                style = MaterialTheme.typography.labelLarge,
                                color = fgColor
                            )
                        }
                        Text(
                            text = "${todayProgress.doneCount} of ${todayProgress.totalCount} done today",
                            style = MaterialTheme.typography.labelMedium,
                            color = fgColor.copy(alpha = 0.8f)
                        )
                    }
                    Spacer(modifier = Modifier.height(8.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        weekBubbles.forEach { day ->
                            val active = day.state == WeekCircleState.COMPLETED || day.state == WeekCircleState.TODAY_DONE
                            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                Text(
                                    text = day.letter,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = fgColor.copy(alpha = 0.7f)
                                )
                                Box(
                                    modifier = Modifier
                                        .size(10.dp)
                                        .clip(CircleShape)
                                        .background(
                                            when {
                                                active -> colors.accent
                                                day.state == WeekCircleState.TODAY_PENDING -> fgColor
                                                else -> fgColor.copy(alpha = 0.25f)
                                            }
                                        )
                                )
                            }
                        }
                    }
                }
            }
            else -> {
                // Resting 44dp capsule
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        FlameIcon(size = 18.dp, animateFlicker = !reduceMotion && streakCount > 0)
                        AnimatedContent(
                            targetState = streakCount,
                            transitionSpec = {
                                (slideInVertically { -it / 2 } + fadeIn()) togetherWith
                                    (slideOutVertically { it / 2 } + fadeOut())
                            },
                            label = "islandStreakOdometer"
                        ) { count ->
                            Text(
                                text = "$count",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = fgColor
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f).padding(start = 16.dp)
                    ) {
                        ShimmerProgressBar(
                            fraction = animatedProgress,
                            shimmerX = if (reduceMotion) -1f else shimmerX,
                            accentColor = colors.accent,
                            trackColor = fgColor.copy(alpha = 0.2f),
                            modifier = Modifier.weight(1f)
                        )
                        Text(
                            text = "$animatedPct%",
                            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                            color = fgColor
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ShimmerProgressBar(
    fraction: Float,
    shimmerX: Float,
    accentColor: Color,
    trackColor: Color,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier
            .height(6.dp)
            .clip(CircleShape)
            .background(trackColor)
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(fraction.coerceIn(0f, 1f))
                .fillMaxHeight()
                .clip(CircleShape)
                .background(
                    if (shimmerX >= 0f) {
                        Brush.linearGradient(
                            colors = listOf(accentColor, Color.White.copy(alpha = 0.65f), accentColor),
                            start = Offset(shimmerX * 220f - 60f, 0f),
                            end = Offset(shimmerX * 220f + 60f, 0f)
                        )
                    } else {
                        Brush.horizontalGradient(listOf(accentColor, accentColor))
                    }
                )
        )
    }
}

