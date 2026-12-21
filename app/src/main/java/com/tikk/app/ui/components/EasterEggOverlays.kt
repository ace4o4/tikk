package com.tikk.app.ui.components

import android.graphics.PathMeasure
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Matrix
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asAndroidPath
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.Stroke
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
 * Easter egg 2.3: "Made by Harish"
 * Tapping version 7 times dims to glass, draws signature.svg in one continuous 1.6s stroke,
 * fades in "Made with care by Harish", and Bloop waves/claps.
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
    val captionAlpha = remember { Animatable(0f) }

    val rawComposePath = remember {
        runCatching {
            val svg = context.assets.open("signature.svg").bufferedReader().use { it.readText() }
            val d = Regex("""d="([^"]+)"""").find(svg)?.groupValues?.getOrNull(1)
            if (d != null) PathParser.createPathFromPathData(d).asComposePath() else Path()
        }.getOrElse { Path() }
    }

    LaunchedEffect(visible) {
        if (visible) {
            bloopController.setMood(BloopMood.Cheering)
            bloopController.react(BloopReaction.Wave)
            if (reduceMotion) {
                trimProgress.snapTo(1f)
                captionAlpha.snapTo(1f)
            } else {
                trimProgress.snapTo(0f)
                captionAlpha.snapTo(0f)
                trimProgress.animateTo(1f, tween(durationMillis = 1600, easing = FastOutSlowInEasing))
                captionAlpha.animateTo(1f, tween(durationMillis = 450))
            }
        }
    }

    AnimatedVisibility(
        visible = visible,
        enter = fadeIn(tween(240)),
        exit = fadeOut(tween(200))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.45f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                ),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .padding(24.dp)
                    .fillMaxWidth()
                    .liquidGlass(
                        hazeState = hazeState,
                        shape = RoundedCornerShape(30.dp),
                        cornerRadius = 30.dp,
                        stronger = true
                    )
                    .padding(26.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Bloop(
                        controller = bloopController,
                        size = 110.dp,
                        showSpeech = false,
                        reduceMotionOverride = reduceMotion
                    )

                    val scaledPath = remember { Path() }
                    val segmentPath = remember { android.graphics.Path() }
                    val measure = remember { PathMeasure() }

                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(92.dp)
                    ) {
                        val sx = size.width / 320f
                        val sy = size.height / 90f
                        val scale = minOf(sx, sy)
                        val dx = (size.width - 320f * scale) * 0.5f
                        val dy = (size.height - 90f * scale) * 0.5f

                        scaledPath.reset()
                        scaledPath.addPath(rawComposePath)
                        val m = Matrix()
                        m.translate(dx, dy)
                        m.scale(scale, scale)
                        scaledPath.transform(m)

                        measure.setPath(scaledPath.asAndroidPath(), false)
                        segmentPath.reset()
                        val totalLen = measure.length
                        if (totalLen > 0f) {
                            measure.getSegment(0f, totalLen * trimProgress.value, segmentPath, true)
                            drawPath(
                                path = segmentPath.asComposePath(),
                                color = colors.textPrimary,
                                style = Stroke(
                                    width = 3.2.dp.toPx(),
                                    cap = StrokeCap.Round,
                                    join = StrokeJoin.Round
                                )
                            )
                        }
                    }

                    Text(
                        text = "Made with care by Harish",
                        style = MaterialTheme.typography.titleMedium.copy(fontSize = 16.sp),
                        color = colors.textSecondary.copy(alpha = captionAlpha.value)
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Tap anywhere to close",
                        style = MaterialTheme.typography.labelSmall,
                        color = colors.textSecondary.copy(alpha = 0.65f * captionAlpha.value)
                    )
                }
            }
        }
    }
}

