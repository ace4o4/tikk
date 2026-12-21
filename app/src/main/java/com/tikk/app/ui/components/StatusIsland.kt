package com.tikk.app.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.tikk.app.domain.ProgressResult
import com.tikk.app.ui.mascot.Bloop
import com.tikk.app.ui.mascot.BloopMood
import com.tikk.app.ui.mascot.BloopReaction
import com.tikk.app.ui.mascot.rememberBloopController
import com.tikk.app.ui.theme.LocalTikkColors
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

data class StatusIslandEvent(
    val id: Long,
    val title: String,
    val isDone: Boolean,
    val isFirstOfDay: Boolean,
    val is100Percent: Boolean
)

/**
 * Dynamic-Island style Status Island:
 * - HIDDEN by default.
 * - Appears ONLY when a task is ticked/unticked:
 *   1) 12dp liquid droplet drops from top-centre -> spreads into capsule with spring-mass blob wobble
 *   2) Shows mini Bloop (HappyPop) + "Done: <task>" + filling progress bar + odometer %
 *   3) Contracts back to centre droplet and pulls up into top-centre.
 * - Rapid ticks update content & extend hold time without replaying the drop animation.
 */
@Composable
fun StatusIsland(
    streakCount: Int,
    todayProgress: ProgressResult,
    latestEvent: StatusIslandEvent?,
    hazeState: HazeState?,
    reduceMotion: Boolean,
    enabled: Boolean = true,
    modifier: Modifier = Modifier
) {
    if (!enabled) return
    val colors = LocalTikkColors.current
    var activeEvent by remember { mutableStateOf<StatusIslandEvent?>(null) }
    var lastEventTimestamp by remember { mutableLongStateOf(0L) }

    val dropY = remember { Animatable(-48f) }
    val spread = remember { Animatable(0f) } // 0 = 12dp droplet, 1 = full capsule
    val contentAlpha = remember { Animatable(0f) }
    val wobbleAmp = remember { Animatable(0f) }

    val miniBloopController = rememberBloopController(BloopMood.Waking)
    val blobPath = remember { Path() }

    LaunchedEffect(latestEvent?.id) {
        val ev = latestEvent ?: return@LaunchedEffect
        val wasAlreadyOpen = activeEvent != null
        activeEvent = ev
        lastEventTimestamp = System.currentTimeMillis()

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

        if (!wasAlreadyOpen) {
            if (reduceMotion) {
                dropY.snapTo(0f)
                spread.snapTo(1f)
                contentAlpha.snapTo(1f)
            } else {
                // 0-350ms: droplet drops from top-centre -> spreads with jelly wobble
                dropY.snapTo(-40f)
                spread.snapTo(0f)
                contentAlpha.snapTo(0f)
                launch { dropY.animateTo(0f, spring(dampingRatio = 0.62f, stiffness = 420f)) }
                launch {
                    wobbleAmp.snapTo(1f)
                    wobbleAmp.animateTo(0f, spring(dampingRatio = 0.45f, stiffness = 280f))
                }
                spread.animateTo(1f, spring(dampingRatio = 0.55f, stiffness = 400f))
                contentAlpha.animateTo(1f, tween(180))
            }
        }

        // Hold for 1.6s from the latest rapid tick
        while (true) {
            val elapsed = System.currentTimeMillis() - lastEventTimestamp
            val remaining = 1600L - elapsed
            if (remaining <= 0L) break
            delay(remaining)
        }

        // Disappear: fade content -> contract to droplet -> pull up
        if (!reduceMotion) {
            contentAlpha.animateTo(0f, tween(140))
            launch {
                wobbleAmp.snapTo(0.7f)
                wobbleAmp.animateTo(0f, spring(dampingRatio = 0.5f, stiffness = 340f))
            }
            spread.animateTo(0f, spring(dampingRatio = 0.68f, stiffness = 420f))
            dropY.animateTo(-48f, spring(dampingRatio = 0.8f, stiffness = 420f))
        }
        activeEvent = null
    }

    val ev = activeEvent ?: return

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

    val s = spread.value.coerceIn(0f, 1f)
    val targetH = if (ev.is100Percent) 108.dp else 94.dp
    val currentH = 12.dp + (targetH - 12.dp) * s
    val currentWidthFraction = 0.04f + (if (ev.is100Percent) 0.92f else 0.88f) * s

    Box(
        modifier = modifier
            .fillMaxWidth()
            .offset { IntOffset(0, dropY.value.dp.roundToPx()) },
        contentAlignment = Alignment.TopCenter
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth(currentWidthFraction)
                .height(currentH)
                .liquidGlass(
                    hazeState = hazeState,
                    shape = RoundedCornerShape(28.dp),
                    cornerRadius = 28.dp,
                    stronger = true
                ),
            contentAlignment = Alignment.Center
        ) {
            // Spring-mass 10-point blob wobble rim
            if (wobbleAmp.value > 0.01f) {
                Canvas(modifier = Modifier.matchParentSize()) {
                    val pts = 10
                    val cx = size.width * 0.5f
                    val cy = size.height * 0.5f
                    val rx = size.width * 0.49f
                    val ry = size.height * 0.49f
                    blobPath.reset()
                    for (i in 0 until pts) {
                        val a = (i.toFloat() / pts) * 2f * PI.toFloat()
                        val w = wobbleAmp.value * 4.dp.toPx() * sin(a * 3f + s * 6f)
                        val px = cx + cos(a) * (rx + w)
                        val py = cy + sin(a) * (ry + w)
                        if (i == 0) blobPath.moveTo(px, py) else blobPath.lineTo(px, py)
                    }
                    blobPath.close()
                    drawPath(blobPath, color = Color.White.copy(alpha = 0.25f * wobbleAmp.value), style = Stroke(1.5.dp.toPx()))
                }
            }

            if (s > 0.55f) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(contentAlpha.value)
                        .padding(horizontal = 16.dp, vertical = 10.dp),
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
                            color = colors.textPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(6.dp)
                                    .clip(CircleShape)
                                    .background(colors.divider)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(animatedProgress)
                                        .fillMaxHeight()
                                        .clip(CircleShape)
                                        .background(
                                            if (ev.isDone) Brush.horizontalGradient(listOf(colors.accent, colors.accent.copy(alpha = 0.75f)))
                                            else Brush.horizontalGradient(listOf(colors.textSecondary, colors.textSecondary))
                                        )
                                )
                            }
                            Text(
                                text = "$animatedPct%",
                                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Bold),
                                color = colors.textPrimary
                            )
                        }
                        if (ev.isFirstOfDay && ev.isDone) {
                            Spacer(modifier = Modifier.height(4.dp))
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(5.dp)
                            ) {
                                FlameIcon(size = 14.dp, animateFlicker = !reduceMotion)
                                AnimatedContent(
                                    targetState = streakCount,
                                    transitionSpec = {
                                        (slideInVertically { -it / 2 } + fadeIn()) togetherWith
                                            (slideOutVertically { it / 2 } + fadeOut())
                                    },
                                    label = "islandStreakRoll"
                                ) { cnt ->
                                    Text(
                                        text = "$cnt day streak!",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = colors.accent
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
