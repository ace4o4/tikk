package com.tikk.app.ui.components

import android.graphics.PathMeasure
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.PathParser
import com.tikk.app.ui.mascot.Bloop
import com.tikk.app.ui.mascot.BloopMood
import com.tikk.app.ui.mascot.BloopReaction
import com.tikk.app.ui.mascot.rememberBloopController
import com.tikk.app.ui.theme.LocalTikkColors
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.delay

/**
 * Easter egg 2.2: "Hungry Bloop"
 * Triggered when the user adds a task titled "bloop" (case-insensitive).
 * Bloop gobbles the letters one by one, burps with a heart, and replaces it
 * with "Feed Bloop a real task".
 */
@Composable
fun HungryBloopOverlay(
    taskId: Long?,
    hazeState: HazeState?,
    reduceMotion: Boolean,
    onFinished: (Long) -> Unit
) {
    val colors = LocalTikkColors.current
    val controller = rememberBloopController(BloopMood.Cheering)
    var eatenCount by remember(taskId) { mutableIntStateOf(0) }
    var showBurp by remember(taskId) { mutableStateOf(false) }

    LaunchedEffect(taskId) {
        val id = taskId ?: return@LaunchedEffect
        eatenCount = 0
        showBurp = false
        if (!reduceMotion) {
            delay(200L)
            for (i in 1..5) {
                controller.react(BloopReaction.HappyPop)
                eatenCount = i
                delay(230L)
            }
            showBurp = true
            controller.particles.spawnHeart()
            controller.showSpeech("*burp!* Yum!", force = true)
            delay(900L)
        } else {
            eatenCount = 5
            showBurp = true
            delay(500L)
        }
        onFinished(id)
    }

    AnimatedVisibility(
        visible = taskId != null,
        enter = fadeIn(tween(180)),
        exit = fadeOut(tween(180))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.25f)),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .padding(28.dp)
                    .fillMaxWidth()
                    .liquidGlass(
                        hazeState = hazeState,
                        shape = RoundedCornerShape(28.dp),
                        cornerRadius = 28.dp,
                        stronger = true
                    )
                    .padding(22.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Bloop(
                        controller = controller,
                        size = 86.dp,
                        showSpeech = true,
                        reduceMotionOverride = reduceMotion
                    )
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        val word = "bloop"
                        val remaining = word.drop(eatenCount)
                        Text(
                            text = if (remaining.isNotEmpty()) remaining else if (showBurp) "Feed Bloop a real task" else "",
                            style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                            color = colors.textPrimary
                        )
                        Text(
                            text = if (!showBurp) "Nom nom nom…" else "All full!",
                            style = MaterialTheme.typography.bodyMedium,
                            color = colors.textSecondary
                        )
                    }
                }
            }
        }
    }
}

/**
 * Easter egg 2.3: "Made by Harish" (v8 fixed 5s locked sequence)
 * 0-0.4s: frosted dim + pen tip; 0.4-3.6s: pressure-variable stroke draw;
 * 3.6-3.9s: i-dot spring tap; 3.9-4.6s: caption + Bloop clap + shimmer;
 * 5.0s+: unlock BackHandler & tap to close.
 */
@Composable
fun HarishSignatureOverlay(
    visible: Boolean,
    hazeState: HazeState?,
    reduceMotion: Boolean,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val colors = LocalTikkColors.current
    val bloopController = rememberBloopController(BloopMood.Cheering)
    val trimProgress = remember { Animatable(0f) }
    val iDotScale = remember { Animatable(0f) }
    val captionAlpha = remember { Animatable(0f) }
    val shimmerProgress = remember { Animatable(0f) }
    var canClose by remember(visible) { mutableStateOf(false) }

    val (sigPath, iDotPath) = remember {
        runCatching {
            val svg = context.assets.open("signature_path.svg").bufferedReader().use { it.readText() }
            val sigD = Regex("""id="signature"[^>]*d="([^"]+)"""").find(svg)?.groupValues?.getOrNull(1)
            val dotD = Regex("""id="idot"[^>]*d="([^"]+)"""").find(svg)?.groupValues?.getOrNull(1)
            val p1 = if (sigD != null) PathParser.createPathFromPathData(sigD).asComposePath() else Path()
            val p2 = if (dotD != null) PathParser.createPathFromPathData(dotD).asComposePath() else Path()
            p1 to p2
        }.getOrElse { Path() to Path() }
    }

    if (visible) {
        BackHandler(enabled = true) {
            if (canClose) onDismiss()
        }
    }

    LaunchedEffect(visible) {
        if (visible) {
            canClose = false
            bloopController.setMood(BloopMood.Cheering)
            if (reduceMotion) {
                trimProgress.snapTo(1f)
                iDotScale.snapTo(1f)
                captionAlpha.snapTo(1f)
                canClose = true
            } else {
                trimProgress.snapTo(0f)
                iDotScale.snapTo(0f)
                captionAlpha.snapTo(0f)
                shimmerProgress.snapTo(0f)
                delay(400L)
                trimProgress.animateTo(1f, tween(durationMillis = 3200, easing = FastOutSlowInEasing))
                iDotScale.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = Spring.StiffnessMedium))
                bloopController.react(BloopReaction.Wave)
                captionAlpha.animateTo(1f, tween(durationMillis = 700))
                shimmerProgress.animateTo(1f, tween(durationMillis = 400))
                canClose = true
            }
        }
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(260)),
        exit = fadeOut(tween(200))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.48f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { if (canClose) onDismiss() }
                ),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .fillMaxWidth(0.84f)
                    .liquidGlass(
                        hazeState = hazeState,
                        shape = RoundedCornerShape(30.dp),
                        cornerRadius = 30.dp,
                        stronger = true
                    )
                    .padding(24.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Bloop(
                        controller = bloopController,
                        size = 104.dp,
                        showSpeech = false,
                        reduceMotionOverride = reduceMotion
                    )

                    val scaledSig = remember { Path() }
                    val scaledDot = remember { Path() }
                    val measure = remember { PathMeasure() }

                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(104.dp)
                    ) {
                        val sx = size.width / 320f
                        val sy = size.height / 96f
                        val scale = minOf(sx, sy)
                        val dx = (size.width - 320f * scale) * 0.5f
                        val dy = (size.height - 96f * scale) * 0.5f

                        val m = Matrix().apply {
                            translate(dx, dy)
                            scale(scale, scale)
                        }
                        scaledSig.reset()
                        scaledSig.addPath(sigPath)
                        scaledSig.transform(m)

                        scaledDot.reset()
                        scaledDot.addPath(iDotPath)
                        scaledDot.transform(m)

                        measure.setPath(scaledSig.asAndroidPath(), false)
                        val totalLen = measure.length
                        if (totalLen > 0f) {
                            val drawLen = totalLen * trimProgress.value
                            val steps = 110
                            val stepLen = totalLen / steps
                            val pos = FloatArray(2)
                            val prevPos = FloatArray(2)
                            measure.getPosTan(0f, prevPos, null)

                            var d = stepLen
                            while (d <= drawLen) {
                                measure.getPosTan(d, pos, null)
                                val deltaY = pos[1] - prevPos[1]
                                // Downstrokes are ~3x thicker than upstrokes for fountain-pen pressure look
                                val pressureWidth = if (deltaY >= 0f) 4.4.dp.toPx() else 1.5.dp.toPx()
                                val shimmerAlpha = if (shimmerProgress.value in 0.05f..0.95f) {
                                    val frac = d / totalLen
                                    if (kotlin.math.abs(frac - shimmerProgress.value) < 0.12f) 0.55f else 1f
                                } else 1f
                                drawLine(
                                    color = colors.textPrimary.copy(alpha = shimmerAlpha),
                                    start = Offset(prevPos[0], prevPos[1]),
                                    end = Offset(pos[0], pos[1]),
                                    strokeWidth = pressureWidth,
                                    cap = StrokeCap.Round
                                )
                                prevPos[0] = pos[0]
                                prevPos[1] = pos[1]
                                d += stepLen
                            }

                            // Pen tip dot while drawing
                            if (trimProgress.value in 0.01f..0.99f) {
                                measure.getPosTan(drawLen, pos, null)
                                drawCircle(
                                    color = colors.accent,
                                    radius = 3.5.dp.toPx(),
                                    center = Offset(pos[0], pos[1])
                                )
                            }
                        }

                        if (iDotScale.value > 0.05f) {
                            drawPath(
                                path = scaledDot,
                                color = colors.textPrimary,
                                style = Stroke(
                                    width = (3.4f * iDotScale.value).dp.toPx(),
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )
                        }
                    }

                    Text(
                        text = "Made with care by Cyber Soulz",
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp),
                        color = colors.textSecondary.copy(alpha = captionAlpha.value)
                    )
                    Text(
                        text = "ace4o4 (Harish) · rao sam (Satyam Yadav)",
                        style = MaterialTheme.typography.labelMedium,
                        color = colors.textSecondary.copy(alpha = captionAlpha.value * 0.85f)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = if (canClose) "Tap anywhere to close" else "",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary.copy(alpha = 0.7f),
                        modifier = Modifier.graphicsLayer { alpha = if (canClose) 1f else 0f }
                    )
                }
            }
        }
    }
}

/**
 * Easter egg: "DVD Bloop" — triggered by shaking the phone 3x on Home.
 * Bloop bounces around the screen edges for 10 seconds with corner confetti bursts.
 */
@Composable
fun DvdBloopOverlay(
    visible: Boolean,
    reduceMotion: Boolean,
    onFinished: () -> Unit
) {
    if (!visible) return
    val controller = rememberBloopController(BloopMood.Cheering)
    var xFrac by remember(visible) { androidx.compose.runtime.mutableFloatStateOf(0.25f) }
    var yFrac by remember(visible) { androidx.compose.runtime.mutableFloatStateOf(0.30f) }
    var cornerHits by remember(visible) { mutableIntStateOf(0) }

    LaunchedEffect(visible) {
        if (reduceMotion) {
            delay(2500L)
            onFinished()
            return@LaunchedEffect
        }
        var vx = 0.28f
        var vy = 0.22f
        val startMs = System.currentTimeMillis()
        var lastNanos = 0L
        while (System.currentTimeMillis() - startMs < 10_000L) {
            androidx.compose.runtime.withFrameNanos { nanos ->
                val dt = if (lastNanos == 0L) 0.016f else ((nanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.05f)
                lastNanos = nanos
                xFrac += vx * dt
                yFrac += vy * dt
                var hitX = false
                var hitY = false
                if (xFrac < 0.05f) { xFrac = 0.05f; vx = kotlin.math.abs(vx); hitX = true }
                if (xFrac > 0.78f) { xFrac = 0.78f; vx = -kotlin.math.abs(vx); hitX = true }
                if (yFrac < 0.08f) { yFrac = 0.08f; vy = kotlin.math.abs(vy); hitY = true }
                if (yFrac > 0.78f) { yFrac = 0.78f; vy = -kotlin.math.abs(vy); hitY = true }
                if (hitX && hitY) {
                    cornerHits++
                    controller.react(BloopReaction.Celebrate)
                }
            }
        }
        onFinished()
    }

    androidx.compose.foundation.layout.BoxWithConstraints(
        modifier = Modifier.fillMaxSize()
    ) {
        val px = maxWidth * xFrac
        val py = maxHeight * yFrac
        Bloop(
            controller = controller,
            size = 76.dp,
            showSpeech = false,
            reduceMotionOverride = reduceMotion,
            modifier = Modifier.padding(start = px, top = py)
        )
        if (cornerHits > 0 && !reduceMotion) {
            ConfettiOverlay(
                trigger = true,
                onFinished = {}
            )
        }
    }
}

