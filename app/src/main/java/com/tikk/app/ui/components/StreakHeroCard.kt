package com.tikk.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.tikk.app.domain.ProgressResult
import com.tikk.app.ui.mascot.Bloop
import com.tikk.app.ui.mascot.BloopController
import com.tikk.app.ui.theme.FlameEnd
import com.tikk.app.ui.theme.FlameStart
import com.tikk.app.ui.theme.LocalTikkColors
import dev.chrisbanes.haze.HazeState
import java.time.LocalDate

enum class WeekCircleState {
    COMPLETED, TODAY_PENDING, TODAY_DONE, MISSED, FUTURE
}

data class WeekDayBubble(
    val date: LocalDate,
    val letter: String,
    val state: WeekCircleState
)

@Composable
fun StreakHeroCard(
    streakCount: Int,
    bestStreak: Int,
    streakOnly100Percent: Boolean,
    weekBubbles: List<WeekDayBubble>,
    todayProgress: ProgressResult,
    bloopController: BloopController,
    speechText: String,
    reduceMotion: Boolean,
    hazeState: HazeState?,
    scrollCollapseFraction: Float,
    onOrbClick: () -> Unit,
    onBloopTap: () -> Unit,
    isCoolFlame: Boolean = false,
    onCoolFlameTrigger: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val colors = LocalTikkColors.current
    val snowState = LocalSnowState.current
    var showStreakInfo by remember { mutableStateOf(false) }

    val cardScale = if (reduceMotion) 1f else 1f - 0.04f * scrollCollapseFraction.coerceIn(0f, 1f)

    Box(
        modifier = modifier
            .fillMaxWidth()
            .snowSurface(snowState, "home/streak", 28.dp)
            .graphicsLayer {
                scaleX = cardScale
                scaleY = cardScale
            }
            .liquidGlass(
                hazeState = hazeState,
                shape = RoundedCornerShape(28.dp),
                cornerRadius = 28.dp,
                stronger = scrollCollapseFraction > 0.25f
            )
            .padding(20.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            // Row 1: Flame (44dp + glow) + 72sp odometer streak number + "day streak" + info icon
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                FlameIcon(
                    size = 44.dp,
                    animateFlicker = !reduceMotion && streakCount > 0,
                    isCoolFlame = isCoolFlame,
                    showGlow = streakCount > 0,
                    modifier = Modifier
                        .pointerInput(Unit) {
                            awaitPointerEventScope {
                                while (true) {
                                    val down = awaitPointerEvent().changes.firstOrNull { it.pressed } ?: continue
                                    val startMs = System.currentTimeMillis()
                                    var held = true
                                    while (held) {
                                        val ev = awaitPointerEvent()
                                        if (ev.changes.none { it.pressed }) {
                                            held = false
                                        } else if (System.currentTimeMillis() - startMs >= 3000L) {
                                            onCoolFlameTrigger()
                                            held = false
                                        }
                                    }
                                }
                            }
                        }
                )

                AnimatedContent(
                    targetState = streakCount,
                    transitionSpec = {
                        (slideInVertically { -it / 2 } + fadeIn()) togetherWith
                            (slideOutVertically { it / 2 } + fadeOut())
                    },
                    label = "streakOdometer"
                ) { count ->
                    Text(
                        text = count.toString(),
                        style = MaterialTheme.typography.displayLarge,
                        color = colors.textPrimary
                    )
                }

                Column(modifier = Modifier.padding(bottom = 10.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = if (streakCount == 1) "day streak" else "days streak",
                            style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                            color = colors.textSecondary
                        )
                        IconButton(
                            onClick = { showStreakInfo = true },
                            modifier = Modifier.size(26.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Info,
                                contentDescription = "Streak rules",
                                tint = colors.textSecondary,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Row 2: Bloop (64dp) + white speech bubble
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Bloop(
                    controller = bloopController,
                    size = 64.dp,
                    showSpeech = false,
                    reduceMotionOverride = reduceMotion,
                    progressPercentage = todayProgress.percentage,
                    onTap = onBloopTap
                )

                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = colors.surfaceFlat,
                    modifier = Modifier.weight(1f)
                ) {
                    Text(
                        text = bloopController.speechText ?: speechText,
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textPrimary,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Row 3: 7-day week circles (left) + Today's 72dp liquid orb (right)
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    weekBubbles.forEach { day ->
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Text(
                                text = day.letter,
                                style = MaterialTheme.typography.labelSmall,
                                color = if (day.state == WeekCircleState.TODAY_PENDING || day.state == WeekCircleState.TODAY_DONE) {
                                    colors.accent
                                } else {
                                    colors.textSecondary
                                }
                            )
                            WeekCircle(day.state)
                        }
                    }
                }

                Spacer(modifier = Modifier.width(8.dp))

                CompactLiquidOrb(
                    progress = todayProgress,
                    reduceMotion = reduceMotion,
                    onClick = onOrbClick,
                    orbSize = 72.dp
                )
            }
        }
    }

    if (showStreakInfo) {
        AlertDialog(
            onDismissRequest = { showStreakInfo = false },
            title = { Text("Streak Rules") },
            text = {
                val ruleText = if (streakOnly100Percent) {
                    "Currently set to: Only count 100% days. Complete every task scheduled for a day to keep your streak alive."
                } else {
                    "Currently set to: Complete at least 1 task per day to keep your streak alive. You can switch to 100%-only days in Settings."
                }
                Text("$ruleText\n\nBest streak: $bestStreak days")
            },
            confirmButton = {
                TextButton(onClick = { showStreakInfo = false }) {
                    Text("Got it")
                }
            }
        )
    }
}

@Composable
private fun WeekCircle(state: WeekCircleState) {
    val colors = LocalTikkColors.current
    Box(
        modifier = Modifier.size(28.dp),
        contentAlignment = Alignment.Center
    ) {
        when (state) {
            WeekCircleState.COMPLETED, WeekCircleState.TODAY_DONE -> {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(Brush.verticalGradient(listOf(FlameStart, FlameEnd))),
                    contentAlignment = Alignment.Center
                ) {
                    FlameIcon(size = 18.dp, animateFlicker = false, solidTint = Color.White)
                }
            }
            WeekCircleState.TODAY_PENDING -> {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .border(2.dp, colors.accent, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(8.dp)
                            .clip(CircleShape)
                            .background(colors.accent)
                    )
                }
            }
            WeekCircleState.MISSED -> {
                Box(
                    modifier = Modifier
                        .size(28.dp)
                        .clip(CircleShape)
                        .background(colors.divider.copy(alpha = 0.45f)),
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(6.dp)
                            .clip(CircleShape)
                            .background(colors.textSecondary.copy(alpha = 0.45f))
                    )
                }
            }
            WeekCircleState.FUTURE -> {
                Canvas(modifier = Modifier.size(28.dp)) {
                    drawCircle(
                        color = colors.divider,
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5.dp.toPx())
                    )
                }
            }
        }
    }
}

