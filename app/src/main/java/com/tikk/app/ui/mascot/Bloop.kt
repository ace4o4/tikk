package com.tikk.app.ui.mascot

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Build
import android.os.PowerManager
import android.provider.Settings
import androidx.annotation.DrawableRes
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringArrayResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.tikk.app.R
import com.tikk.app.data.preferences.BloopStyle
import com.tikk.app.ui.icons.AppIcons
import com.tikk.app.ui.icons.TikkIcon
import com.tikk.app.ui.theme.LocalTikkColors
import kotlinx.coroutines.launch
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

val LocalBloopStyle = compositionLocalOf { BloopStyle.CLASSIC }
val LocalOnDizzyUnlock = compositionLocalOf<() -> Unit> { {} }

@Composable
fun Bloop(
    controller: BloopController,
    size: Dp,
    modifier: Modifier = Modifier,
    showSpeech: Boolean = true,
    @DrawableRes speechIconRes: Int? = AppIcons.Sparkle,
    reduceMotionOverride: Boolean = false,
    progressPercentage: Int? = null,
    showCrown: Boolean = false,
    onTap: (() -> Unit)? = null
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()
    val tapPhrases = stringArrayResource(R.array.bloop_tap_phrases)
    val bloopStyle = LocalBloopStyle.current
    val onDizzyUnlock = LocalOnDizzyUnlock.current
    val effectiveCrown = showCrown || bloopStyle == BloopStyle.CROWN
    val tapTimestamps = remember { ArrayDeque<Long>() }

    val systemAnimatorScale = remember(context) {
        runCatching {
            Settings.Global.getFloat(
                context.contentResolver,
                Settings.Global.ANIMATOR_DURATION_SCALE,
                1f
            )
        }.getOrDefault(1f)
    }

    val isBatterySaver = remember(context) {
        runCatching {
            (context.getSystemService(Context.POWER_SERVICE) as? PowerManager)?.isPowerSaveMode == true
        }.getOrDefault(false)
    }

    val effectiveReduceMotion = reduceMotionOverride || systemAnimatorScale == 0f || isBatterySaver

    LaunchedEffect(effectiveReduceMotion) {
        controller.reduceMotion = effectiveReduceMotion
    }

    // Device tilt via rotation-vector sensor (max +/-4 dp equivalent, disabled in reduceMotion / battery saver)
    var tiltX by remember { mutableFloatStateOf(0f) }
    var tiltY by remember { mutableFloatStateOf(0f) }

    DisposableEffect(context, effectiveReduceMotion) {
        if (effectiveReduceMotion) {
            tiltX = 0f
            tiltY = 0f
            onDispose { }
        } else {
            val sensorManager = context.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
            val sensor = sensorManager?.getDefaultSensor(Sensor.TYPE_ROTATION_VECTOR)
            val listener = object : SensorEventListener {
                override fun onSensorChanged(event: SensorEvent) {
                    val rawX = (event.values.getOrNull(1) ?: 0f).coerceIn(-0.4f, 0.4f) / 0.4f
                    val rawY = (event.values.getOrNull(0) ?: 0f).coerceIn(-0.4f, 0.4f) / 0.4f
                    tiltX = tiltX * 0.85f + rawX * 0.15f
                    tiltY = tiltY * 0.85f + rawY * 0.15f
                }
                override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) = Unit
            }
            if (sensor != null) {
                sensorManager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_UI)
            }
            onDispose {
                sensorManager?.unregisterListener(listener)
            }
        }
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            controller.isActiveOnScreen = when (event) {
                Lifecycle.Event.ON_RESUME -> true
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> false
                else -> controller.isActiveOnScreen
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            controller.isActiveOnScreen = false
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    val effects = com.tikk.app.util.LocalEffects.current
    // Pre-allocated shader & path buffers (zero allocations in draw loop)
    val runtimeShader = remember(effects.agslShaderEnabled) {
        if (effects.agslShaderEnabled && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            BloopShader.createRuntimeShader()
        } else {
            null
        }
    }
    val bodyPath = remember { Path() }
    val auxPath = remember { Path() }
    val wobbleX = remember { FloatArray(12) }
    val wobbleY = remember { FloatArray(12) }

    // Touch ripple state
    val rippleProgress = remember { Animatable(0f) }
    var rippleOrigin by remember { mutableStateOf(Offset.Zero) }

    val moodDesc = BloopMoods.accessibilityMoodLabel(controller.currentMood)
    val fullDesc = if (progressPercentage != null) {
        "Bloop is $moodDesc. $progressPercentage percent complete."
    } else {
        "Bloop is $moodDesc."
    }

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (showSpeech) {
            AnimatedVisibility(
                visible = controller.speechText != null,
                enter = fadeIn() + scaleIn(initialScale = 0.85f),
                exit = fadeOut() + scaleOut(targetScale = 0.85f)
            ) {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = LocalTikkColors.current.surfaceFlat,
                    tonalElevation = 2.dp,
                    modifier = Modifier
                        .padding(bottom = 6.dp)
                        .semantics { liveRegion = LiveRegionMode.Polite }
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        if (speechIconRes != null) {
                            TikkIcon(
                                resId = speechIconRes,
                                modifier = Modifier.size(14.dp),
                                tint = LocalTikkColors.current.accent
                            )
                        }
                        Text(
                            text = controller.speechText.orEmpty(),
                            style = MaterialTheme.typography.labelLarge,
                            color = LocalTikkColors.current.textPrimary
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .size(size.coerceAtLeast(48.dp))
                .semantics { contentDescription = fullDesc }
                .pointerInput(controller) {
                    detectTapGestures(
                        onTap = { tapOffset ->
                            val now = System.currentTimeMillis()
                            tapTimestamps.addLast(now)
                            while (tapTimestamps.isNotEmpty() && now - tapTimestamps.first() > 4000L) {
                                tapTimestamps.removeFirst()
                            }
                            if (tapTimestamps.size >= 10) {
                                tapTimestamps.clear()
                                controller.react(BloopReaction.Dizzy)
                                onDizzyUnlock()
                            } else {
                                if (!controller.reduceMotion) {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    rippleOrigin = tapOffset
                                    scope.launch {
                                        rippleProgress.snapTo(0.01f)
                                        rippleProgress.animateTo(1f, tween(450))
                                        rippleProgress.snapTo(0f)
                                    }
                                }
                                controller.react(BloopReaction.TouchWobble)
                                if (tapPhrases.isNotEmpty()) {
                                    controller.showSpeech(
                                        tapPhrases[Random.nextInt(tapPhrases.size)],
                                        force = true
                                    )
                                }
                            }
                            onTap?.invoke()
                        },
                        onLongPress = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            controller.startHug()
                        },
                        onPress = {
                            tryAwaitRelease()
                            controller.releaseHug()
                        }
                    )
                },
            contentAlignment = Alignment.Center
        ) {
            Canvas(modifier = Modifier.size(size)) {
                val pose = controller.currentPose()
                drawBloop(
                    pose = pose,
                    mood = controller.currentMood,
                    wobblePhase = if (controller.reduceMotion) 0f else controller.wobblePhase,
                    enableWobble = !controller.reduceMotion,
                    tiltX = if (controller.reduceMotion) 0f else tiltX,
                    tiltY = if (controller.reduceMotion) 0f else tiltY,
                    runtimeShader = runtimeShader,
                    bodyPath = bodyPath,
                    auxPath = auxPath,
                    wobbleX = wobbleX,
                    wobbleY = wobbleY,
                    showCrown = effectiveCrown
                )

                // Touch ripple rings across body
                val rp = rippleProgress.value
                if (rp > 0.01f) {
                    val r = rp * this.size.minDimension * 0.45f
                    drawCircle(
                        color = Color.White.copy(alpha = (1f - rp) * 0.45f),
                        radius = r,
                        center = rippleOrigin,
                        style = Stroke(width = 2.dp.toPx())
                    )
                }

                if (!controller.reduceMotion) {
                    controller.particles.draw(this)
                }
            }
        }
    }
}

/**
 * Pure Canvas renderer for Bloop (AGSL RuntimeShader on Android 13+, layered gradient fallback on 8-12).
 */
fun DrawScope.drawBloop(
    pose: BloopPose,
    mood: BloopMood,
    wobblePhase: Float = 0f,
    enableWobble: Boolean = false,
    tiltX: Float = 0f,
    tiltY: Float = 0f,
    runtimeShader: android.graphics.RuntimeShader? = null,
    bodyPath: Path = Path(),
    auxPath: Path = Path(),
    wobbleX: FloatArray = FloatArray(12),
    wobbleY: FloatArray = FloatArray(12),
    showCrown: Boolean = false
) {
    val canvasW = size.width
    val canvasH = size.height
    val H = minOf(canvasW, canvasH) * 0.72f
    val bodyW = H * 0.90f
    val cx = canvasW * 0.5f
    val baseCenterY = canvasH * 0.52f + pose.bodyOffsetY * H

    val highlight = BloopColors.highlightFor(pose.colourTint)
    val mid = BloopColors.midFor(pose.colourTint)
    val shadow = BloopColors.shadowFor(pose.colourTint)
    val occlusion = BloopColors.darken(BloopColors.bodyOcclusion, pose.colourTint * 0.15f)
    val limbHighlight = BloopColors.darken(highlight, 0.05f)
    val limbMid = BloopColors.darken(mid, 0.07f)
    val limbShadow = BloopColors.darken(shadow, 0.10f)

    // 1. Soft ground contact shadow
    val shadowY = canvasH * 0.52f + H * 0.52f
    val shadowScale = (1f - (-pose.bodyOffsetY * 1.5f).coerceAtLeast(0f)).coerceIn(0.45f, 1f)
    drawOval(
        color = BloopColors.contactShadow,
        topLeft = Offset(cx - bodyW * 0.44f * shadowScale, shadowY - H * 0.045f),
        size = Size(bodyW * 0.88f * shadowScale, H * 0.09f)
    )

    rotate(degrees = pose.bodyTilt + pose.bodyRotation, pivot = Offset(cx, baseCenterY)) {
        scale(scaleX = pose.bodyScaleX, scaleY = pose.bodyScaleY, pivot = Offset(cx, baseCenterY)) {
            val topY = baseCenterY - H * 0.5f

            if (pose.glow > 0.02f) {
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(
                            BloopColors.nightOuterGlow.copy(alpha = 0.40f * pose.glow),
                            Color.Transparent
                        ),
                        center = Offset(cx, baseCenterY),
                        radius = H * 0.72f
                    ),
                    radius = H * 0.72f,
                    center = Offset(cx, baseCenterY)
                )
            }

            // 2. Back arm (stubby rounded nub at mid-height, slightly angled outward, secondary lag)
            drawArm(
                shoulderX = cx - bodyW * 0.44f,
                shoulderY = topY + H * 0.56f,
                length = H * 0.25f,
                thickness = H * 0.15f,
                angleDeg = pose.leftArmAngle - pose.bodyTilt * 0.4f - 12f,
                isLeft = true,
                highlight = limbHighlight,
                mid = limbMid,
                shadow = limbShadow
            )

            // 3. Ghost/mochi body with two rounded bottom foot bumps + small dip between them
            buildMochiBodyPath(
                path = bodyPath,
                cx = cx,
                topY = topY,
                bodyW = bodyW,
                bodyH = H,
                wobblePhase = wobblePhase,
                enableWobble = enableWobble,
                ptsX = wobbleX,
                ptsY = wobbleY
            )

            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && runtimeShader != null) {
                val shaderBrush = BloopShader.updateAndGetBrush(
                    shader = runtimeShader,
                    width = canvasW,
                    height = canvasH,
                    centerX = cx,
                    centerY = baseCenterY,
                    radius = H * 0.52f,
                    timeSec = wobblePhase,
                    tiltX = tiltX,
                    tiltY = tiltY,
                    slosh = (pose.bodyTilt / 15f).coerceIn(-1f, 1f),
                    nightTint = pose.colourTint,
                    highlight = highlight,
                    mid = mid,
                    shadow = shadow,
                    rim = occlusion
                )
                drawPath(path = bodyPath, brush = shaderBrush)
            } else {
                // Android 8-12 matte clay fallback
                drawPath(
                    path = bodyPath,
                    brush = Brush.radialGradient(
                        colors = listOf(highlight, mid, shadow),
                        center = Offset(cx - bodyW * 0.20f + tiltX * 3f, topY + H * 0.24f + tiltY * 3f),
                        radius = H * 0.88f
                    )
                )
                // Broad, dim clay diffuse highlight (no glossy shine)
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(highlight.copy(alpha = 0.24f), Color.Transparent),
                        center = Offset(cx - bodyW * 0.16f - tiltX * 3f, topY + H * 0.22f - tiltY * 3f),
                        radius = bodyW * 0.36f
                    ),
                    topLeft = Offset(cx - bodyW * 0.42f - tiltX * 3f, topY + H * 0.06f - tiltY * 3f),
                    size = Size(bodyW * 0.56f, H * 0.34f)
                )
                // Gentle bottom occlusion
                drawOval(
                    brush = Brush.radialGradient(
                        colors = listOf(occlusion.copy(alpha = 0.24f), Color.Transparent),
                        center = Offset(cx, topY + H * 0.90f),
                        radius = bodyW * 0.42f
                    ),
                    topLeft = Offset(cx - bodyW * 0.36f, topY + H * 0.78f),
                    size = Size(bodyW * 0.72f, H * 0.18f)
                )
            }

            // Subtle matte edge
            drawPath(
                path = bodyPath,
                color = BloopColors.rimLight,
                style = Stroke(width = (H * 0.012f).coerceAtLeast(1f))
            )

            // 4. Eyes (wide apart at ~45% height, dark navy #1F2433, NO blush)
            val eyeSpacing = bodyW * 0.42f
            val eyeCenterY = topY + H * 0.45f
            val lookOffsetX = pose.eyeLookX * bodyW * 0.03f
            val lookOffsetY = pose.eyeLookY * H * 0.025f
            val leftEyeX = cx - eyeSpacing * 0.5f + lookOffsetX
            val rightEyeX = cx + eyeSpacing * 0.5f + lookOffsetX
            val eyeY = eyeCenterY + lookOffsetY

            val eyeW = H * 0.105f
            val eyeH = H * 0.145f
            drawEye(leftEyeX, eyeY, eyeW, eyeH, pose.eyeOpen, pose.eyeShape, pose.isDizzy, wobblePhase, auxPath)
            drawEye(rightEyeX, eyeY, eyeW, eyeH, pose.eyeOpen, pose.eyeShape, pose.isDizzy, wobblePhase, auxPath)

            // 5. Small, thin, gentle smile between the eyes
            val smileW = H * 0.11f * pose.smileWidth
            val smileY = eyeY + H * 0.065f
            val smileStroke = (H * 0.016f).coerceAtLeast(1.3f)
            auxPath.reset()
            auxPath.moveTo(cx - smileW * 0.5f + lookOffsetX * 0.5f, smileY)
            auxPath.quadraticTo(
                cx + lookOffsetX * 0.5f,
                smileY + H * 0.038f * pose.smileCurve,
                cx + smileW * 0.5f + lookOffsetX * 0.5f,
                smileY
            )
            drawPath(
                path = auxPath,
                color = BloopColors.smile,
                style = Stroke(width = smileStroke, cap = StrokeCap.Round, join = StrokeJoin.Round)
            )

            // 6. Front arm (stubby rounded nub, slightly angled outward, secondary lag)
            val rightShoulderX = cx + bodyW * 0.44f
            val rightShoulderY = topY + H * 0.56f
            drawArm(
                shoulderX = rightShoulderX,
                shoulderY = rightShoulderY,
                length = H * 0.25f,
                thickness = H * 0.15f,
                angleDeg = pose.rightArmAngle - pose.bodyTilt * 0.4f + 12f,
                isLeft = false,
                highlight = limbHighlight,
                mid = limbMid,
                shadow = limbShadow
            )

            // 7. Mood accessories + optional celebration crown
            if (showCrown) {
                drawCrown(cx = cx, topY = topY, H = H, path = auxPath)
            }
            when (mood) {
                BloopMood.Night -> drawNightcapAndMoon(cx, topY, bodyW, H, auxPath)
                BloopMood.Empty -> drawPencil(rightShoulderX, rightShoulderY, H, pose.rightArmAngle)
                BloopMood.Worried -> drawSweatDrop(cx + bodyW * 0.36f, topY + H * 0.26f, H, auxPath)
                else -> Unit
            }
        }
    }
}

private fun DrawScope.drawCrown(cx: Float, topY: Float, H: Float, path: Path) {
    val cw = H * 0.26f
    val ch = H * 0.16f
    val baseY = topY + H * 0.03f
    path.reset()
    path.moveTo(cx - cw * 0.5f, baseY)
    path.lineTo(cx - cw * 0.55f, baseY - ch * 0.85f)
    path.lineTo(cx - cw * 0.22f, baseY - ch * 0.45f)
    path.lineTo(cx, baseY - ch)
    path.lineTo(cx + cw * 0.22f, baseY - ch * 0.45f)
    path.lineTo(cx + cw * 0.55f, baseY - ch * 0.85f)
    path.lineTo(cx + cw * 0.5f, baseY)
    path.close()
    drawPath(path = path, color = BloopColors.crownGold)
    drawPath(path = path, color = BloopColors.crownRim, style = Stroke(width = (H * 0.012f).coerceAtLeast(1f)))
}

/**
 * Ghost/mochi silhouette: rounded dome top, wide soft body, sides curve out slightly,
 * bottom edge has two soft rounded foot bumps with a small dip between them.
 */
private fun buildMochiBodyPath(
    path: Path,
    cx: Float,
    topY: Float,
    bodyW: Float,
    bodyH: Float,
    wobblePhase: Float,
    enableWobble: Boolean,
    ptsX: FloatArray,
    ptsY: FloatArray
) {
    val count = 12
    val rx = bodyW * 0.5f
    val ry = bodyH * 0.5f
    val cy = topY + ry
    val amp = if (enableWobble) bodyH * 0.012f else 0f

    for (i in 0 until count) {
        val theta = (i.toFloat() / count) * 2f * PI.toFloat() - PI.toFloat() / 2f
        val sinT = sin(theta)
        val cosT = cos(theta)
        // Rounded dome top, slightly wider soft body
        val widthFactor = when {
            sinT < -0.50f -> 0.86f + 0.10f * (1f + sinT)
            sinT < 0.55f -> 1.03f
            else -> 0.94f
        }
        // Bottom two foot bumps + small dip at center (cosT ≈ 0, sinT > 0.7)
        val heightFactor = when {
            sinT < -0.75f -> 0.95f
            sinT > 0.70f -> {
                val centerDip = kotlin.math.exp(-(cosT * cosT) / 0.06f) * 0.11f
                val footBump = kotlin.math.exp(-((kotlin.math.abs(cosT) - 0.45f) * (kotlin.math.abs(cosT) - 0.45f)) / 0.08f) * 0.06f
                1.0f - centerDip + footBump
            }
            else -> 1.0f
        }
        val wOff = if (enableWobble) amp * sin(wobblePhase * 1.4f + i * 1.05f) else 0f
        ptsX[i] = cx + cosT * rx * widthFactor + cosT * wOff
        ptsY[i] = cy + sinT * ry * heightFactor + sinT * wOff
    }

    path.reset()
    val startMidX = (ptsX[count - 1] + ptsX[0]) * 0.5f
    val startMidY = (ptsY[count - 1] + ptsY[0]) * 0.5f
    path.moveTo(startMidX, startMidY)
    for (i in 0 until count) {
        val next = (i + 1) % count
        val midX = (ptsX[i] + ptsX[next]) * 0.5f
        val midY = (ptsY[i] + ptsY[next]) * 0.5f
        path.quadraticTo(ptsX[i], ptsY[i], midX, midY)
    }
    path.close()
}

private fun DrawScope.drawArm(
    shoulderX: Float,
    shoulderY: Float,
    length: Float,
    thickness: Float,
    angleDeg: Float,
    isLeft: Boolean,
    highlight: Color,
    mid: Color,
    shadow: Color
) {
    rotate(degrees = angleDeg, pivot = Offset(shoulderX, shoulderY)) {
        val left = if (isLeft) shoulderX - length * 0.85f else shoulderX - length * 0.15f
        drawRoundRect(
            brush = Brush.linearGradient(
                colors = listOf(highlight, mid, shadow),
                start = Offset(left, shoulderY - thickness * 0.5f),
                end = Offset(left + length, shoulderY + thickness * 0.5f)
            ),
            topLeft = Offset(left, shoulderY - thickness * 0.5f),
            size = Size(length, thickness),
            cornerRadius = CornerRadius(thickness * 0.5f, thickness * 0.5f)
        )
    }
}

private fun DrawScope.drawFoot(
    cx: Float,
    cy: Float,
    width: Float,
    height: Float,
    angleDeg: Float,
    highlight: Color,
    shadow: Color
) {
    rotate(degrees = angleDeg, pivot = Offset(cx, cy - height * 0.3f)) {
        drawRoundRect(
            brush = Brush.verticalGradient(
                colors = listOf(highlight, shadow),
                startY = cy - height * 0.5f,
                endY = cy + height * 0.5f
            ),
            topLeft = Offset(cx - width * 0.5f, cy - height * 0.5f),
            size = Size(width, height),
            cornerRadius = CornerRadius(height * 0.5f, height * 0.5f)
        )
    }
}

private fun DrawScope.drawEye(
    cx: Float,
    cy: Float,
    w: Float,
    h: Float,
    eyeOpen: Float,
    eyeShape: Float,
    isDizzy: Boolean,
    phase: Float,
    auxPath: Path
) {
    val strokeW = (w * 0.24f).coerceAtLeast(1.4f)
    if (isDizzy) {
        auxPath.reset()
        val turns = 2.2f
        val steps = 22
        val maxR = w * 0.62f
        for (i in 0..steps) {
            val t = i.toFloat() / steps
            val a = t * turns * 2f * PI.toFloat() + phase * 6f
            val r = t * maxR
            val px = cx + cos(a) * r
            val py = cy + sin(a) * r
            if (i == 0) auxPath.moveTo(px, py) else auxPath.lineTo(px, py)
        }
        drawPath(
            path = auxPath,
            color = BloopColors.eye,
            style = Stroke(width = (strokeW * 0.85f).coerceAtLeast(1.2f), cap = StrokeCap.Round)
        )
        return
    }
    if (eyeShape >= 0.5f) {
        auxPath.reset()
        auxPath.moveTo(cx - w * 0.65f, cy + h * 0.15f)
        auxPath.quadraticTo(cx, cy - h * 0.45f, cx + w * 0.65f, cy + h * 0.15f)
        drawPath(
            path = auxPath,
            color = BloopColors.eye,
            style = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        return
    }

    if (eyeOpen <= 0.12f) {
        auxPath.reset()
        auxPath.moveTo(cx - w * 0.6f, cy)
        auxPath.quadraticTo(cx, cy + h * 0.18f, cx + w * 0.6f, cy)
        drawPath(
            path = auxPath,
            color = BloopColors.eye,
            style = Stroke(width = strokeW, cap = StrokeCap.Round)
        )
        return
    }

    val currentH = (h * eyeOpen).coerceAtLeast(w * 0.35f)
    drawOval(
        color = BloopColors.eye,
        topLeft = Offset(cx - w * 0.5f, cy - currentH * 0.5f),
        size = Size(w, currentH)
    )
    val hlRadius = w * 0.18f
    drawCircle(
        color = BloopColors.eyeHighlight,
        radius = hlRadius,
        center = Offset(cx - w * 0.18f, cy - currentH * 0.22f)
    )
}

private fun DrawScope.drawNightcapAndMoon(
    cx: Float,
    topY: Float,
    bodyW: Float,
    H: Float,
    auxPath: Path
) {
    auxPath.reset()
    auxPath.moveTo(cx - bodyW * 0.26f, topY + H * 0.08f)
    auxPath.quadraticTo(cx - bodyW * 0.02f, topY - H * 0.18f, cx + bodyW * 0.32f, topY + H * 0.02f)
    auxPath.quadraticTo(cx + bodyW * 0.05f, topY + H * 0.08f, cx - bodyW * 0.26f, topY + H * 0.08f)
    auxPath.close()
    drawPath(auxPath, color = BloopColors.nightcapBlue)
    drawCircle(
        color = BloopColors.nightcapTrim,
        radius = H * 0.045f,
        center = Offset(cx + bodyW * 0.33f, topY + H * 0.02f)
    )

    val moonCx = cx - bodyW * 0.52f
    val moonCy = topY - H * 0.02f
    val moonR = H * 0.075f
    drawCircle(color = BloopColors.moonYellow, radius = moonR, center = Offset(moonCx, moonCy))
    drawCircle(
        color = BloopColors.nightShadow.copy(alpha = 0.25f),
        radius = moonR * 0.85f,
        center = Offset(moonCx + moonR * 0.42f, moonCy - moonR * 0.25f)
    )
}

private fun DrawScope.drawPencil(
    shoulderX: Float,
    shoulderY: Float,
    H: Float,
    armAngle: Float
) {
    rotate(degrees = armAngle - 35f, pivot = Offset(shoulderX + H * 0.12f, shoulderY)) {
        val px = shoulderX + H * 0.12f
        val py = shoulderY - H * 0.12f
        val pw = H * 0.045f
        val ph = H * 0.22f
        drawRoundRect(
            color = BloopColors.pencilYellow,
            topLeft = Offset(px, py),
            size = Size(pw, ph),
            cornerRadius = CornerRadius(pw * 0.3f, pw * 0.3f)
        )
        drawRect(
            color = BloopColors.pencilEraser,
            topLeft = Offset(px, py + ph - pw),
            size = Size(pw, pw)
        )
        drawCircle(
            color = BloopColors.pencilTip,
            radius = pw * 0.45f,
            center = Offset(px + pw * 0.5f, py)
        )
    }
}

private fun DrawScope.drawSweatDrop(
    x: Float,
    y: Float,
    H: Float,
    auxPath: Path
) {
    val r = H * 0.055f
    auxPath.reset()
    auxPath.moveTo(x, y - r)
    auxPath.cubicTo(x + r * 0.9f, y + r * 0.2f, x + r * 0.7f, y + r * 1.1f, x, y + r * 1.1f)
    auxPath.cubicTo(x - r * 0.7f, y + r * 1.1f, x - r * 0.9f, y + r * 0.2f, x, y - r)
    auxPath.close()
    drawPath(auxPath, color = BloopColors.sweatBlue)
}
