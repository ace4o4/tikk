package com.tikk.app.ui.splash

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
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.tikk.app.ui.mascot.Bloop
import com.tikk.app.ui.mascot.BloopColors
import com.tikk.app.ui.mascot.BloopMood
import com.tikk.app.ui.mascot.BloopReaction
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

    val dropY = remember { Animatable(if (reduceMotion) 0f else -240f) }
    val bloopScale = remember { Animatable(1f) }
    val flyY = remember { Animatable(0f) }
    val titleAlpha = remember { Animatable(0f) }
    val splashRing = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        if (reduceMotion) {
            titleAlpha.snapTo(1f)
            delay(300L)
        } else {
            // 0-320ms: liquid drop falls to centre
            dropY.animateTo(0f, tween(320, easing = FastOutSlowInEasing))
            // Soft splash ring + gather into Bloop
            launch {
                splashRing.animateTo(1f, tween(280))
                splashRing.snapTo(0f)
            }
            controller.react(BloopReaction.TouchWobble)
            titleAlpha.animateTo(1f, tween(220))
            delay(360L)
            // Shrink and fly toward Status Island / streak card at top
            launch { bloopScale.animateTo(0.45f, spring(dampingRatio = 0.8f, stiffness = 260f)) }
            launch { flyY.animateTo(-260f, spring(dampingRatio = 0.8f, stiffness = 260f)) }
            delay(260L)
        }
        ColdStartTracker.hasPlayedIntro = true
        visible = false
        delay(180L)
        onFinished()
    }

    AnimatedVisibility(
        visible = visible,
        exit = fadeOut(tween(180))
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
            // Soft splash ring at centre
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
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = "TIKK",
                    style = MaterialTheme.typography.displaySmall,
                    color = colors.textPrimary,
                    modifier = Modifier.alpha(titleAlpha.value)
                )
            }
        }
    }
}
