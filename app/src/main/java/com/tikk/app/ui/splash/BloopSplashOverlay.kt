package com.tikk.app.ui.splash

import android.os.Build
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.tikk.app.ui.mascot.Bloop
import com.tikk.app.ui.mascot.BloopColors
import com.tikk.app.ui.mascot.BloopMood
import com.tikk.app.ui.mascot.BloopReaction
import com.tikk.app.ui.mascot.BloopShader
import com.tikk.app.ui.mascot.rememberBloopController
import com.tikk.app.ui.theme.LocalTikkColors
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Tracks cold-start splash per process so warm/hot starts skip the intro immediately.
 */
object ColdStartTracker {
    var hasPlayedIntro: Boolean = false
}

@Composable
fun BloopSplashOverlay(
    reduceMotion: Boolean,
    onFinished: () -> Unit
) {
    val colors = LocalTikkColors.current
    var visible by remember { mutableStateOf(true) }
    val controller = rememberBloopController(BloopMood.Waking)

    // Pre-warm AGSL shader before starting animation
    remember {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            runCatching { BloopShader.createRuntimeShader() }
        }
        true
    }

    val dropY = remember { Animatable(if (reduceMotion) 0f else -220f) }
    val bloopScale = remember { Animatable(1f) }
    val flyY = remember { Animatable(0f) }
    val splashRing = remember { Animatable(0f) }
    var typedCount by remember { mutableIntStateOf(if (reduceMotion) 4 else 0) }
    var showCaret by remember { mutableStateOf(!reduceMotion) }
    val word = "Tikk"

    LaunchedEffect(Unit) {
        // Wait for first frame before starting animation to avoid cold-start jank
        withFrameNanos { }

        if (reduceMotion) {
            typedCount = word.length
            showCaret = false
            delay(300L)
        } else {
            // Liquid drop falls -> splashes -> morphs into Bloop (<= 340ms)
            dropY.animateTo(0f, tween(280, easing = FastOutSlowInEasing))
            launch {
                splashRing.animateTo(1f, tween(240))
                splashRing.snapTo(0f)
            }
            controller.react(BloopReaction.TouchWobble)

            // Type "Tikk" letter by letter (~90ms per letter)
            for (i in 1..word.length) {
                typedCount = i
                delay(90L)
            }
            delay(180L)
            showCaret = false

            // Transition to Home/Onboarding
            launch { bloopScale.animateTo(0.45f, spring(dampingRatio = 0.8f, stiffness = 280f)) }
            launch { flyY.animateTo(-240f, spring(dampingRatio = 0.8f, stiffness = 280f)) }
            delay(240L)
        }
        ColdStartTracker.hasPlayedIntro = true
        visible = false
        delay(160L)
        onFinished()
    }

    AnimatedVisibility(
        visible = visible,
        exit = fadeOut(tween(160))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {
                    ColdStartTracker.hasPlayedIntro = true
                    visible = false
                    onFinished()
                },
            contentAlignment = Alignment.Center
        ) {
            if (splashRing.value > 0.01f) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    drawCircle(
                        color = BloopColors.bodyMid.copy(alpha = (1f - splashRing.value) * 0.4f),
                        radius = splashRing.value * 90.dp.toPx(),
                        center = Offset(size.width * 0.5f, size.height * 0.5f),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 3.dp.toPx())
                    )
                }
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .offset { IntOffset(0, (dropY.value + flyY.value).dp.roundToPx()) }
                    .scale(bloopScale.value)
            ) {
                Bloop(
                    controller = controller,
                    size = 128.dp,
                    showSpeech = false,
                    reduceMotionOverride = reduceMotion
                )
                Spacer(modifier = Modifier.height(14.dp))
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    word.forEachIndexed { index, ch ->
                        val shown = index < typedCount
                        val charAlpha = remember { Animatable(if (reduceMotion) 1f else 0f) }
                        val charOffsetY = remember { Animatable(if (reduceMotion) 0f else 4f) }
                        LaunchedEffect(shown) {
                            if (shown && !reduceMotion) {
                                launch { charAlpha.animateTo(1f, tween(140)) }
                                charOffsetY.animateTo(0f, spring(dampingRatio = 0.72f, stiffness = 360f))
                            }
                        }
                        Text(
                            text = ch.toString(),
                            style = MaterialTheme.typography.displayMedium,
                            color = colors.textPrimary,
                            modifier = Modifier
                                .alpha(charAlpha.value)
                                .offset { IntOffset(0, charOffsetY.value.dp.roundToPx()) }
                        )
                    }
                    if (showCaret) {
                        Spacer(modifier = Modifier.width(3.dp))
                        Box(
                            modifier = Modifier
                                .width(3.dp)
                                .height(34.dp)
                                .background(colors.accent)
                        )
                    }
                }
            }
        }
    }
}
