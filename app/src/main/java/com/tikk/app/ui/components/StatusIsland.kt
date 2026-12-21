package com.tikk.app.ui.components

import android.os.Build
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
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
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tikk.app.domain.ProgressResult
import com.tikk.app.ui.mascot.Bloop
import com.tikk.app.ui.mascot.BloopMood
import com.tikk.app.ui.mascot.BloopReaction
import com.tikk.app.ui.mascot.rememberBloopController
import com.tikk.app.ui.theme.LocalTikkColors
import dev.chrisbanes.haze.HazeDefaults
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeChild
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
    val is100Percent: Boolean,
    val previousFraction: Float = 0f,
    val previousPct: Int = 0
)

/**
 * Dynamic-Island style Status Island (UPDATE v6):
 * - Tinted frosted glass (blur 22dp, #EEF3FF->#E4E8FF light / #1B2140->#141833 dark, diagonal sheen)
 * - 72dp tall, ~88% width, 20dp corners when expanded
 * - 2.5–3s calm lifecycle:
 *   0-450ms Emerge droplet -> 450-900ms Expand -> 900-1200ms Content in ->
 *   1200-2200ms Water fill from previous % to live % -> 2200-2600ms Hold -> 2600-3000ms Collapse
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
    if (!enabled || todayProgress.totalCount == 0) return
    val colors = LocalTikkColors.current
    var activeEvent by remember { mutableStateOf<StatusIslandEvent?>(null) }
    var lastEventTimestamp by remember { mutableLongStateOf(0L) }

    val dropY = remember { Animatable(-36f) }
    val spread = remember { Animatable(0f) }
    val contentAlpha = remember { Animatable(0f) }
    val wobbleAmp = remember { Animatable(0f) }
    val waterFillTarget = remember { mutableFloatStateOf(todayProgress.fraction.coerceIn(0f, 1f)) }
    val pctTarget = remember { mutableIntStateOf(todayProgress.percentage) }

    val miniBloopController = rememberBloopController(BloopMood.Waking)
    val blobPath = remember { Path() }

    // Keep live progress synced if DB updates while island is open
    LaunchedEffect(todayProgress.fraction, todayProgress.percentage) {
        if (activeEvent != null && contentAlpha.value > 0.5f) {
            waterFillTarget.floatValue = todayProgress.fraction.coerceIn(0f, 1f)
            pctTarget.intValue = todayProgress.percentage
        }
    }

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
            // Start water bar at previous % so user watches it fill to new %
            waterFillTarget.floatValue = ev.previousFraction.coerceIn(0f, 1f)
            pctTarget.intValue = ev.previousPct

            if (reduceMotion) {
                dropY.snapTo(0f)
                spread.snapTo(1f)
                contentAlpha.snapTo(1f)
                waterFillTarget.floatValue = todayProgress.fraction.coerceIn(0f, 1f)
                pctTarget.intValue = todayProgress.percentage
            } else {
                // 1. Emerge (0-450ms): tiny glass droplet swells and drops down
                dropY.snapTo(-32f)
                spread.snapTo(0f)
                contentAlpha.snapTo(0f)
                dropY.animateTo(0f, spring(dampingRatio = 0.65f, stiffness = 220f))

                // 2. Expand (450-900ms): spreads sideways with soft jelly overshoot
                launch {
                    wobbleAmp.snapTo(1f)
                    wobbleAmp.animateTo(0f, spring(dampingRatio = 0.52f, stiffness = 220f))
                }
                spread.animateTo(1f, spring(dampingRatio = 0.60f, stiffness = 260f))

                // 3. Content in (900-1200ms)
                contentAlpha.animateTo(1f, tween(280))

                // 4. Water fill (1200-2200ms): fill from previous % to new %
                waterFillTarget.floatValue = todayProgress.fraction.coerceIn(0f, 1f)
                pctTarget.intValue = todayProgress.percentage
            }
        } else {
            // Rapid tick while open: refill smoothly without restarting droplet
            waterFillTarget.floatValue = todayProgress.fraction.coerceIn(0f, 1f)
            pctTarget.intValue = todayProgress.percentage
        }

        // 5. Hold (~1400ms from latest tick: covers 1200-2600ms)
        while (true) {
            val elapsed = System.currentTimeMillis() - lastEventTimestamp
            val remaining = (if (wasAlreadyOpen) 1500L else 2450L) - elapsed
            if (remaining <= 0L) break
            delay(remaining)
        }

        // 6. Collapse (2600-3000ms)
        if (!reduceMotion) {
            contentAlpha.animateTo(0f, tween(160))
            launch {
                wobbleAmp.snapTo(0.6f)
                wobbleAmp.animateTo(0f, spring(dampingRatio = 0.55f, stiffness = 300f))
            }
            spread.animateTo(0f, spring(dampingRatio = 0.72f, stiffness = 320f))
            dropY.animateTo(-36f, spring(dampingRatio = 0.85f, stiffness = 360f))
        } else {
            contentAlpha.animateTo(0f, tween(150))
        }
        activeEvent = null
    }

    val ev = activeEvent ?: return

    val animatedPct by animateIntAsState(
        targetValue = pctTarget.intValue,
        animationSpec = tween(durationMillis = if (reduceMotion) 0 else 750),
        label = "islandPct"
    )

    val s = spread.value.coerceIn(0f, 1f)
    val targetH = 72.dp
    val currentH = 14.dp + (targetH - 14.dp) * s
    val currentWidthFraction = 0.045f + (0.88f - 0.045f) * s
    val corner = 20.dp
    val shape = RoundedCornerShape(corner)

    val fillGradient = if (colors.isDark) {
        Brush.verticalGradient(
            listOf(Color(0xD91B2140), Color(0xD9141833))
        )
    } else {
        Brush.verticalGradient(
            listOf(Color(0xE0EEF3FF), Color(0xE0E4E8FF))
        )
    }
    val borderBrush = if (colors.isDark) {
        Brush.linearGradient(
            listOf(Color.White.copy(alpha = 0.16f), Color.White.copy(alpha = 0.04f))
        )
    } else {
        Brush.linearGradient(
            listOf(Color.White.copy(alpha = 0.80f), colors.accent.copy(alpha = 0.15f))
        )
    }
    val sheenBrush = Brush.linearGradient(
        colors = listOf(Color.White.copy(alpha = if (colors.isDark) 0.09f else 0.35f), Color.Transparent),
        start = Offset(0f, 0f),
        end = Offset(260f, 140f)
    )

    Box(
        modifier = modifier
            .fillMaxWidth()
            .offset { IntOffset(0, dropY.value.dp.roundToPx()) },
        contentAlignment = Alignment.TopCenter
    ) {
        val baseModifier = Modifier
            .fillMaxWidth(currentWidthFraction)
            .height(currentH)
            .drawBehind {
                // Soft accent-tinted shadow (#5B7CFF at 14%, y 10dp)
                drawRoundRect(
                    color = colors.accent.copy(alpha = if (colors.isDark) 0.20f else 0.14f),
                    topLeft = Offset(0f, 10.dp.toPx()),
                    size = size,
                    cornerRadius = androidx.compose.ui.geometry.CornerRadius(corner.toPx(), corner.toPx())
                )
            }
            .clip(shape)
            .let { mod ->
                if (hazeState != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    mod.hazeChild(
                        state = hazeState,
                        style = HazeDefaults.style(
                            backgroundColor = Color.Transparent,
                            blurRadius = 22.dp,
                            noiseFactor = 0.015f
                        )
                    )
                } else {
                    mod
                }
            }
            .background(fillGradient)
            .background(sheenBrush)
            .border(width = 1.dp, brush = borderBrush, shape = shape)

        Box(
            modifier = baseModifier,
            contentAlignment = Alignment.Center
        ) {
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
                        val w = wobbleAmp.value * 3.5.dp.toPx() * sin(a * 3f + s * 6f)
                        val px = cx + cos(a) * (rx + w)
                        val py = cy + sin(a) * (ry + w)
                        if (i == 0) blobPath.moveTo(px, py) else blobPath.lineTo(px, py)
                    }
                    blobPath.close()
                    drawPath(blobPath, color = Color.White.copy(alpha = 0.22f * wobbleAmp.value), style = Stroke(1.2.dp.toPx()))
                }
            }

            if (s > 0.58f) {
                val blurDp = ((1f - contentAlpha.value) * 6f).coerceAtLeast(0f).dp
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .alpha(contentAlpha.value)
                        .let { if (!reduceMotion && blurDp > 0.2.dp) it.blur(blurDp) else it }
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Bloop(
                        controller = miniBloopController,
                        size = 36.dp,
                        showSpeech = false,
                        reduceMotionOverride = reduceMotion
                    )
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = when {
                                    ev.is100Percent -> "All done for today!"
                                    ev.isDone -> "Done: ${ev.title}"
                                    else -> "Reopened: ${ev.title}"
                                },
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = 15.sp,
                                    fontWeight = FontWeight.Medium
                                ),
                                color = colors.textPrimary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f)
                            )
                            if (ev.isFirstOfDay && ev.isDone) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(3.dp),
                                    modifier = Modifier.padding(start = 6.dp)
                                ) {
                                    FlameIcon(size = 13.dp, animateFlicker = !reduceMotion)
                                    AnimatedContent(
                                        targetState = streakCount,
                                        transitionSpec = {
                                            (slideInVertically { -it / 2 } + fadeIn()) togetherWith
                                                (slideOutVertically { it / 2 } + fadeOut())
                                        },
                                        label = "islandStreakRoll"
                                    ) { cnt ->
                                        Text(
                                            text = "$cnt",
                                            style = MaterialTheme.typography.labelMedium.copy(fontSize = 12.sp),
                                            color = colors.accent
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            WaterProgressBar(
                                progress = waterFillTarget.floatValue,
                                height = 8.dp,
                                accentColor = if (ev.isDone) colors.accent else colors.textSecondary,
                                reduceMotion = reduceMotion,
                                modifier = Modifier.weight(1f)
                            )
                            Text(
                                text = "Today · $animatedPct%",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontSize = 13.sp,
                                    fontFeatureSettings = "tnum"
                                ),
                                color = colors.textSecondary
                            )
                        }
                    }
                }
            }
        }
    }
}
