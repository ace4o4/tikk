package com.tikk.app.ui.splash

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import com.tikk.app.ui.mascot.Bloop
import com.tikk.app.ui.mascot.BloopMood
import com.tikk.app.ui.mascot.BloopReaction
import com.tikk.app.ui.mascot.rememberBloopController
import kotlinx.coroutines.delay

@Composable
fun BloopSplashOverlay(
    reduceMotion: Boolean,
    onFinished: () -> Unit
) {
    var visible by remember { mutableStateOf(true) }
    val controller = rememberBloopController(BloopMood.Waking)
    val dropOffset = remember { Animatable(if (reduceMotion) 0f else -140f) }

    LaunchedEffect(Unit) {
        if (!reduceMotion) {
            dropOffset.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMediumLow
                )
            )
            controller.react(BloopReaction.TouchWobble)
            delay(650L)
        } else {
            delay(350L)
        }
        visible = false
        delay(220L)
        onFinished()
    }

    AnimatedVisibility(
        visible = visible,
        exit = fadeOut(tween(220))
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(MaterialTheme.colorScheme.background),
            contentAlignment = Alignment.Center
        ) {
            Bloop(
                controller = controller,
                size = 120.dp,
                showSpeech = false,
                reduceMotionOverride = reduceMotion,
                modifier = Modifier.offset {
                    IntOffset(0, dropOffset.value.dp.roundToPx())
                }
            )
        }
    }
}

