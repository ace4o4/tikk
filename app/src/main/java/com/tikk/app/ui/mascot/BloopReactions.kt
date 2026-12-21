package com.tikk.app.ui.mascot

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.AnimationVector1D
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

/**
 * Executes one-shot Bloop reactions by driving shared pose Animatables.
 */
object BloopReactions {

    suspend fun runHappyPop(
        scaleX: Animatable<Float, AnimationVector1D>,
        scaleY: Animatable<Float, AnimationVector1D>,
        offsetY: Animatable<Float, AnimationVector1D>,
        eyeShape: Animatable<Float, AnimationVector1D>,
        particles: BloopParticleSystem,
        reduceMotion: Boolean
    ) {
        if (reduceMotion) return
        particles.spawnHeart()
        // Anticipation squash (100ms)
        coroutineScope {
            launch { scaleY.animateTo(0.88f, tween(100, easing = FastOutSlowInEasing)) }
            launch { scaleX.animateTo(1.10f, tween(100, easing = FastOutSlowInEasing)) }
        }
        // Pop up
        coroutineScope {
            launch { scaleY.animateTo(1.12f, tween(130, easing = FastOutSlowInEasing)) }
            launch { scaleX.animateTo(0.92f, tween(130, easing = FastOutSlowInEasing)) }
            launch { offsetY.animateTo(-0.08f, tween(130, easing = FastOutSlowInEasing)) }
            launch { eyeShape.animateTo(1f, tween(100)) }
        }
        // Land squash
        coroutineScope {
            launch { scaleY.animateTo(0.92f, tween(110, easing = FastOutSlowInEasing)) }
            launch { scaleX.animateTo(1.06f, tween(110, easing = FastOutSlowInEasing)) }
            launch { offsetY.animateTo(0f, tween(110, easing = FastOutSlowInEasing)) }
        }
        // Settle with bouncy spring
        val settleSpec = spring<Float>(dampingRatio = 0.45f, stiffness = 300f)
        coroutineScope {
            launch { scaleY.animateTo(1f, settleSpec) }
            launch { scaleX.animateTo(1f, settleSpec) }
        }
    }

    suspend fun runCelebrate(
        scaleX: Animatable<Float, AnimationVector1D>,
        scaleY: Animatable<Float, AnimationVector1D>,
        offsetY: Animatable<Float, AnimationVector1D>,
        rotation: Animatable<Float, AnimationVector1D>,
        rightArm: Animatable<Float, AnimationVector1D>,
        particles: BloopParticleSystem,
        reduceMotion: Boolean
    ) {
        if (reduceMotion) return
        particles.spawnConfettiBurst(28)
        repeat(5) { particles.spawnSparkle() }

        // Squash
        coroutineScope {
            launch { scaleY.animateTo(0.85f, tween(110)) }
            launch { scaleX.animateTo(1.12f, tween(110)) }
        }
        // Big jump + 360 spin
        coroutineScope {
            launch { scaleY.animateTo(1.10f, tween(180)) }
            launch { scaleX.animateTo(0.92f, tween(180)) }
            launch { offsetY.animateTo(-0.25f, tween(240, easing = FastOutSlowInEasing)) }
            launch { rotation.animateTo(360f, tween(460, easing = FastOutSlowInEasing)) }
        }
        rotation.snapTo(0f)
        // Land squash
        coroutineScope {
            launch { offsetY.animateTo(0f, tween(140, easing = FastOutSlowInEasing)) }
            launch { scaleY.animateTo(0.90f, tween(120)) }
            launch { scaleX.animateTo(1.08f, tween(120)) }
        }
        coroutineScope {
            launch { scaleY.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 280f)) }
            launch { scaleX.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 280f)) }
        }
        // Wave at user
        runWave(rightArm, reduceMotion = false)
    }

    suspend fun runTouchWobble(
        scaleX: Animatable<Float, AnimationVector1D>,
        scaleY: Animatable<Float, AnimationVector1D>,
        eyeShape: Animatable<Float, AnimationVector1D>,
        reduceMotion: Boolean
    ) {
        if (reduceMotion) return
        eyeShape.animateTo(1f, tween(80))
        scaleX.snapTo(1.14f)
        scaleY.snapTo(0.86f)
        val wobbleSpec = spring<Float>(dampingRatio = 0.30f, stiffness = 360f)
        coroutineScope {
            launch { scaleX.animateTo(1f, wobbleSpec) }
            launch { scaleY.animateTo(1f, wobbleSpec) }
        }
        delay(120)
    }

    suspend fun runWave(
        rightArm: Animatable<Float, AnimationVector1D>,
        reduceMotion: Boolean
    ) {
        if (reduceMotion) return
        repeat(3) {
            rightArm.animateTo(-95f, tween(180, easing = FastOutSlowInEasing))
            rightArm.animateTo(-45f, tween(180, easing = FastOutSlowInEasing))
        }
    }
}

