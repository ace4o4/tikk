package com.tikk.app.ui.mascot

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.geometry.Offset
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

@Stable
class BloopController(
    initialMood: BloopMood = BloopMood.Waking,
    private val scope: CoroutineScope
) {
    var currentMood by mutableStateOf(initialMood)
        private set

    var speechText by mutableStateOf<String?>(null)
        private set

    var isHugging by mutableStateOf(false)
        private set

    var isDizzy by mutableStateOf(false)
        private set

    var reduceMotion by mutableStateOf(false)
    var isActiveOnScreen by mutableStateOf(true)

    var wobblePhase by mutableFloatStateOf(0f)
        private set

    val particles = BloopParticleSystem()

    // Base morph Animatables
    private val base = BloopMoods.basePoseFor(initialMood)
    private val animScaleX = Animatable(base.bodyScaleX)
    private val animScaleY = Animatable(base.bodyScaleY)
    private val animTilt = Animatable(base.bodyTilt)
    private val animOffsetY = Animatable(base.bodyOffsetY)
    private val animRotation = Animatable(0f)
    private val animLeftArm = Animatable(base.leftArmAngle)
    private val animRightArm = Animatable(base.rightArmAngle)
    private val animLeftFoot = Animatable(base.leftFootAngle)
    private val animRightFoot = Animatable(base.rightFootAngle)
    private val animEyeOpen = Animatable(base.eyeOpen)
    private val animEyeShape = Animatable(base.eyeShape)
    private val animEyeLookX = Animatable(base.eyeLookX)
    private val animEyeLookY = Animatable(base.eyeLookY)
    private val animSmileCurve = Animatable(base.smileCurve)
    private val animSmileWidth = Animatable(base.smileWidth)
    private val animBlushAlpha = Animatable(base.blushAlpha)
    private val animGlow = Animatable(base.glow)
    private val animColourTint = Animatable(base.colourTint)

    // Reaction overlay Animatables
    private val reactScaleX = Animatable(1f)
    private val reactScaleY = Animatable(1f)
    private val reactOffsetY = Animatable(0f)
    private val reactRotation = Animatable(0f)
    private val reactRightArm = Animatable(0f)
    private val reactEyeShape = Animatable(0f)

    // Idle layer offsets
    private var breathScaleOffset by mutableFloatStateOf(0f)
    private var loopOffsetY by mutableFloatStateOf(0f)
    private var loopTilt by mutableFloatStateOf(0f)
    private var loopLeftArm by mutableFloatStateOf(0f)
    private var loopRightArm by mutableFloatStateOf(0f)
    private var loopLeftFoot by mutableFloatStateOf(0f)
    private var loopRightFoot by mutableFloatStateOf(0f)
    private val blinkOpen = Animatable(1f)

    private var lookTarget: Offset? = null
    private var reactionJob: Job? = null
    private var speechJob: Job? = null
    private var lastSpeechShownAtMs = 0L
    private var lastIdleActionIndex = -1
    private var isReactionRunning = false

    init {
        startIdleLoops()
    }

    fun currentPose(): BloopPose {
        val effectiveScaleX = animScaleX.value * reactScaleX.value * (1f - breathScaleOffset * 0.6f)
        val effectiveScaleY = animScaleY.value * reactScaleY.value * (1f + breathScaleOffset)
        val effectiveEyeOpen = (animEyeOpen.value * blinkOpen.value).coerceIn(0f, 1f)
        val effectiveEyeShape = maxOf(animEyeShape.value, reactEyeShape.value).coerceIn(0f, 1f)
        val effectiveRightArm = if (isReactionRunning && reactRightArm.value != 0f) {
            reactRightArm.value
        } else {
            animRightArm.value + loopRightArm
        }

        return BloopPose(
            bodyScaleX = effectiveScaleX,
            bodyScaleY = effectiveScaleY,
            bodyTilt = animTilt.value + loopTilt,
            bodyOffsetY = animOffsetY.value + reactOffsetY.value + loopOffsetY,
            bodyRotation = animRotation.value + reactRotation.value,
            leftArmAngle = animLeftArm.value + loopLeftArm,
            rightArmAngle = effectiveRightArm,
            leftFootAngle = animLeftFoot.value + loopLeftFoot,
            rightFootAngle = animRightFoot.value + loopRightFoot,
            eyeOpen = effectiveEyeOpen,
            eyeShape = effectiveEyeShape,
            eyeLookX = animEyeLookX.value,
            eyeLookY = animEyeLookY.value,
            smileCurve = animSmileCurve.value,
            smileWidth = animSmileWidth.value,
            blushAlpha = animBlushAlpha.value,
            glow = animGlow.value,
            colourTint = animColourTint.value,
            isDizzy = isDizzy
        )
    }

    fun setMood(mood: BloopMood) {
        if (currentMood == mood) return
        currentMood = mood
        val target = BloopMoods.basePoseFor(mood)
        val spec = spring<Float>(dampingRatio = 0.72f, stiffness = 220f)
        scope.launch {
            launch { animScaleX.animateTo(target.bodyScaleX, spec) }
            launch { animScaleY.animateTo(target.bodyScaleY, spec) }
            launch { animTilt.animateTo(target.bodyTilt, spec) }
            launch { animOffsetY.animateTo(target.bodyOffsetY, spec) }
            launch { animLeftArm.animateTo(target.leftArmAngle, spec) }
            launch { animRightArm.animateTo(target.rightArmAngle, spec) }
            launch { animLeftFoot.animateTo(target.leftFootAngle, spec) }
            launch { animRightFoot.animateTo(target.rightFootAngle, spec) }
            launch { animEyeOpen.animateTo(target.eyeOpen, spec) }
            launch { animEyeShape.animateTo(target.eyeShape, spec) }
            launch { animSmileCurve.animateTo(target.smileCurve, spec) }
            launch { animSmileWidth.animateTo(target.smileWidth, spec) }
            launch { animBlushAlpha.animateTo(target.blushAlpha, spec) }
            launch { animGlow.animateTo(target.glow, spec) }
            launch { animColourTint.animateTo(target.colourTint, spec) }
        }
        if (mood == BloopMood.Celebrating && !reduceMotion) {
            react(BloopReaction.Celebrate)
        }
    }

    fun setLookTarget(normalizedOffset: Offset?) {
        lookTarget = normalizedOffset
        scope.launch {
            val tx = (normalizedOffset?.x ?: 0f).coerceIn(-1f, 1f)
            val ty = (normalizedOffset?.y ?: 0f).coerceIn(-1f, 1f)
            val spec = spring<Float>(dampingRatio = 0.8f, stiffness = 260f)
            launch { animEyeLookX.animateTo(tx, spec) }
            launch { animEyeLookY.animateTo(ty, spec) }
        }
    }

    fun showSpeech(text: String, force: Boolean = false) {
        val now = System.currentTimeMillis()
        if (!force && now - lastSpeechShownAtMs < 30_000L) return
        lastSpeechShownAtMs = now
        speechJob?.cancel()
        speechText = text
        speechJob = scope.launch {
            delay(2500L)
            speechText = null
        }
    }

    fun react(reaction: BloopReaction) {
        if (reaction == BloopReaction.Hug) {
            startHug()
            return
        }
        reactionJob?.cancel()
        isReactionRunning = true
        reactionJob = scope.launch {
            try {
                when (reaction) {
                    BloopReaction.HappyPop -> BloopReactions.runHappyPop(
                        reactScaleX, reactScaleY, reactOffsetY, reactEyeShape, particles, reduceMotion
                    )
                    BloopReaction.Celebrate -> BloopReactions.runCelebrate(
                        reactScaleX, reactScaleY, reactOffsetY, reactRotation, reactRightArm, particles, reduceMotion
                    )
                    BloopReaction.TouchWobble -> BloopReactions.runTouchWobble(
                        reactScaleX, reactScaleY, reactEyeShape, reduceMotion
                    )
                    BloopReaction.Wave -> {
                        reactRightArm.snapTo(animRightArm.value)
                        BloopReactions.runWave(reactRightArm, reduceMotion)
                    }
                    BloopReaction.Dizzy -> {
                        isDizzy = true
                        if (!reduceMotion) {
                            // Circle wobble
                            repeat(3) {
                                reactRotation.animateTo(-14f, tween(110))
                                reactRotation.animateTo(14f, tween(110))
                            }
                            // Flop over sideways (clay squash)
                            launch { reactScaleX.animateTo(1.16f, spring(dampingRatio = 0.5f, stiffness = 260f)) }
                            launch { reactScaleY.animateTo(0.84f, spring(dampingRatio = 0.5f, stiffness = 260f)) }
                            reactRotation.animateTo(84f, spring(dampingRatio = 0.55f, stiffness = 220f))
                            delay(1000L)
                            // Pop back up
                            launch { reactScaleX.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 300f)) }
                            launch { reactScaleY.animateTo(1f, spring(dampingRatio = 0.45f, stiffness = 300f)) }
                            reactRotation.animateTo(0f, spring(dampingRatio = 0.5f, stiffness = 260f))
                        } else {
                            delay(600L)
                        }
                        isDizzy = false
                        showSpeech("Okay okay, I'm awake!", force = true)
                    }
                    BloopReaction.Hug -> Unit
                }
            } finally {
                reactScaleX.animateTo(1f, spring(stiffness = Spring.StiffnessMediumLow))
                reactScaleY.animateTo(1f, spring(stiffness = Spring.StiffnessMediumLow))
                reactOffsetY.animateTo(0f, spring(stiffness = Spring.StiffnessMediumLow))
                reactEyeShape.animateTo(0f, tween(180))
                reactRightArm.snapTo(0f)
                isReactionRunning = false
            }
        }
    }

    fun startHug() {
        isHugging = true
        particles.spawnHeart()
        val spec = spring<Float>(dampingRatio = 0.65f, stiffness = 260f)
        scope.launch {
            launch { animLeftArm.animateTo(-125f, spec) }
            launch { animRightArm.animateTo(125f, spec) }
            launch { animEyeOpen.animateTo(0f, tween(120)) }
            launch { animBlushAlpha.animateTo(0.85f, tween(200)) }
        }
    }

    fun releaseHug() {
        if (!isHugging) return
        isHugging = false
        val target = BloopMoods.basePoseFor(currentMood)
        val spec = spring<Float>(dampingRatio = 0.55f, stiffness = 240f)
        scope.launch {
            launch { animLeftArm.animateTo(target.leftArmAngle, spec) }
            launch { animRightArm.animateTo(target.rightArmAngle, spec) }
            launch { animEyeOpen.animateTo(target.eyeOpen, spec) }
            launch { animBlushAlpha.animateTo(target.blushAlpha, spec) }
        }
    }

    private fun startIdleLoops() {
        // 1. Continuous vsync frame loop: breathing + mood loop + blob wobble + particles
        scope.launch {
            var elapsed = 0f
            var lastTimeNs = 0L
            var particleTimer = 0f
            while (isActive) {
                val frameNs = withFrameNanos { it }
                val dt = if (lastTimeNs == 0L) 0.016f else ((frameNs - lastTimeNs) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastTimeNs = frameNs

                if (!isActiveOnScreen) continue

                elapsed += dt
                if (reduceMotion) {
                    breathScaleOffset = 0f
                    loopOffsetY = 0f
                    loopTilt = 0f
                    loopLeftArm = 0f
                    loopRightArm = 0f
                    loopLeftFoot = 0f
                    loopRightFoot = 0f
                    particles.clear()
                    continue
                }

                wobblePhase = elapsed
                particles.update(dt)

                // Breathing: 3.2s (4.5s in Night)
                val breathPeriod = if (currentMood == BloopMood.Night) 4.5f else 3.2f
                breathScaleOffset = 0.015f * (1f - cos(2f * PI.toFloat() * elapsed / breathPeriod))

                // Mood-specific continuous loops
                when (currentMood) {
                    BloopMood.Empty -> {
                        loopTilt = 2.5f * sin(elapsed * 1.4f)
                        loopOffsetY = 0f
                        loopLeftArm = 0f
                        loopRightArm = 6f * sin(elapsed * 1.8f)
                        loopLeftFoot = 0f
                        loopRightFoot = 0f
                    }
                    BloopMood.Sleepy -> {
                        loopOffsetY = 0f
                        loopTilt = 0f
                        loopLeftArm = 0f
                        loopRightArm = 0f
                        loopLeftFoot = 0f
                        loopRightFoot = 0f
                        particleTimer += dt
                        if (particleTimer >= 1.8f) {
                            particleTimer = 0f
                            particles.spawnZzz()
                        }
                    }
                    BloopMood.Waking -> {
                        loopOffsetY = 0.02f * sin(2f * PI.toFloat() * elapsed / 2.4f)
                        loopTilt = 0f
                        loopLeftArm = 3f * sin(elapsed * 1.5f)
                        loopRightArm = -3f * sin(elapsed * 1.5f)
                        loopLeftFoot = 0f
                        loopRightFoot = 0f
                    }
                    BloopMood.Focused -> {
                        // 0.9s per walk step cycle
                        val stepAngle = sin(2f * PI.toFloat() * elapsed / 0.9f)
                        loopLeftFoot = 22f * stepAngle
                        loopRightFoot = -22f * stepAngle
                        loopLeftArm = -24f * stepAngle
                        loopRightArm = 24f * stepAngle
                        loopOffsetY = -kotlin.math.abs(stepAngle) * 0.025f
                        loopTilt = 0f
                    }
                    BloopMood.Cheering -> {
                        // Bouncy hop every 1.6s
                        val phase = (elapsed % 1.6f) / 1.6f
                        loopOffsetY = if (phase < 0.35f) {
                            -0.06f * sin(phase / 0.35f * PI.toFloat())
                        } else {
                            0f
                        }
                        loopTilt = 0f
                        loopLeftArm = 8f * sin(elapsed * 4f)
                        loopRightArm = -8f * sin(elapsed * 4f)
                        loopLeftFoot = 0f
                        loopRightFoot = 0f
                        particleTimer += dt
                        if (particleTimer >= 1.4f) {
                            particleTimer = 0f
                            particles.spawnSparkle()
                        }
                    }
                    BloopMood.Celebrating -> {
                        loopOffsetY = -0.03f * kotlin.math.abs(sin(elapsed * 2.5f))
                        loopTilt = 0f
                        loopLeftArm = 10f * sin(elapsed * 3.5f)
                        loopRightArm = -10f * sin(elapsed * 3.5f)
                        loopLeftFoot = 0f
                        loopRightFoot = 0f
                        particleTimer += dt
                        if (particleTimer >= 0.9f) {
                            particleTimer = 0f
                            particles.spawnSparkle()
                        }
                    }
                    BloopMood.Worried -> {
                        loopTilt = 3.5f * sin(elapsed * 2.2f)
                        loopOffsetY = 0f
                        loopLeftArm = 0f
                        loopRightArm = 0f
                        loopLeftFoot = 0f
                        loopRightFoot = 0f
                    }
                    BloopMood.Night -> {
                        loopOffsetY = 0f
                        loopTilt = 0f
                        loopLeftArm = 0f
                        loopRightArm = 0f
                        loopLeftFoot = 0f
                        loopRightFoot = 0f
                    }
                }
            }
        }

        // 2. Blink loop (works even in reduceMotion per Section 3.6!)
        scope.launch {
            while (isActive) {
                delay(Random.nextLong(3000L, 6000L))
                if (!isActiveOnScreen || currentMood == BloopMood.Sleepy || isHugging) continue
                blinkOnce()
                if (Random.nextFloat() < 0.15f) {
                    delay(90L)
                    blinkOnce()
                }
            }
        }

        // 3. Eye wander + random idle actions (every 8-15s)
        scope.launch {
            while (isActive) {
                delay(Random.nextLong(8000L, 15000L))
                if (!isActiveOnScreen || reduceMotion || isReactionRunning || isHugging) continue
                if (currentMood == BloopMood.Sleepy || currentMood == BloopMood.Night) continue

                var pick = Random.nextInt(5)
                if (pick == lastIdleActionIndex) pick = (pick + 1) % 5
                lastIdleActionIndex = pick

                when (pick) {
                    0 -> react(BloopReaction.Wave)
                    1 -> {
                        // Look left then right
                        val dir = if (Random.nextBoolean()) 0.8f else -0.8f
                        animEyeLookX.animateTo(dir, tween(250))
                        delay(700)
                        if (lookTarget == null) animEyeLookX.animateTo(0f, tween(300))
                    }
                    2 -> {
                        // Tiny hop
                        reactOffsetY.animateTo(-0.05f, tween(140))
                        reactOffsetY.animateTo(0f, spring(dampingRatio = 0.5f, stiffness = 300f))
                    }
                    3 -> {
                        // Stretch
                        reactScaleY.animateTo(1.07f, tween(220))
                        reactScaleY.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = 240f))
                    }
                    4 -> {
                        // Happy wiggle
                        reactScaleX.animateTo(1.06f, tween(120))
                        reactScaleX.animateTo(0.95f, tween(120))
                        reactScaleX.animateTo(1f, spring(dampingRatio = 0.5f, stiffness = 280f))
                    }
                }
            }
        }
    }

    private suspend fun blinkOnce() {
        blinkOpen.animateTo(0f, tween(120))
        delay(60L)
        blinkOpen.animateTo(1f, tween(140))
    }
}

@Composable
fun rememberBloopController(initialMood: BloopMood = BloopMood.Waking): BloopController {
    val scope = rememberCoroutineScope()
    return remember { BloopController(initialMood = initialMood, scope = scope) }
}

