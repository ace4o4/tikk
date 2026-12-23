package com.tikk.app.ui.components

import android.content.Context
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.tikk.app.ui.theme.LocalTikkColors
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

private const val SNOW_COLS = 32
private const val SNOW_MAX_FLAKES = 70

val LocalSnowState = compositionLocalOf<SnowState?> { null }

class SnowSurface(val key: String) {
    var rect: Rect = Rect.Zero
    var radiusPx: Float = 0f
    var h: FloatArray = FloatArray(SNOW_COLS)
    var profile: FloatArray = FloatArray(SNOW_COLS)
    var regrowDelay: Float = 0f
    var profileReady: Boolean = false
    val sparkleSeeds: FloatArray = FloatArray(3) { Random.nextFloat() * 100f }
    val sparkleCols: IntArray = IntArray(3) { Random.nextInt(3, SNOW_COLS - 3) }
}

/**
 * Premium minimal Winter snow simulation (pure UI, zero repository/task access):
 * - Natural per-flake sway (derivative of sine, eased vx), depth (0.4..1.0), soft radial draw,
 *   rotating 6-point crystals for ~20% of near flakes.
 * - Curved quadratic Bézier caps (max 6 dp, tapering at corners), vertical gradient, soft shadow,
 *   and subtle twinkling sparkles.
 * - Per-route / per-card key caching so snow NEVER leaks across screens, tabs, or weeks.
 */
class SnowState(private val density: Float) {
    private val maxCap = 6f * density
    var activeCount: Int = 60
    var snowOnCards: Boolean = true
    var secondsToFull: Float = 18f
    var currentRoute: String = "home"

    private val x = FloatArray(SNOW_MAX_FLAKES)
    private val y = FloatArray(SNOW_MAX_FLAKES)
    private val vx = FloatArray(SNOW_MAX_FLAKES)
    private val fallSpeed = FloatArray(SNOW_MAX_FLAKES)
    private val swayAmp = FloatArray(SNOW_MAX_FLAKES)
    private val swayFreq = FloatArray(SNOW_MAX_FLAKES)
    private val depth = FloatArray(SNOW_MAX_FLAKES)
    private val r = FloatArray(SNOW_MAX_FLAKES)
    private val ph = FloatArray(SNOW_MAX_FLAKES)
    private val near = BooleanArray(SNOW_MAX_FLAKES)
    private val isCrystal = BooleanArray(SNOW_MAX_FLAKES)
    private val rot = FloatArray(SNOW_MAX_FLAKES)
    private val rotSpeed = FloatArray(SNOW_MAX_FLAKES)

    // clumps / puffs (short-lived particles with gravity)
    private val cx = FloatArray(60)
    private val cy = FloatArray(60)
    private val cvx = FloatArray(60)
    private val cvy = FloatArray(60)
    private val clife = FloatArray(60)

    private val capPath = Path()
    private val highlightPath = Path()
    private val heightCache = HashMap<String, FloatArray>()
    private val profileCache = HashMap<String, FloatArray>()
    val surfaces = LinkedHashMap<String, SnowSurface>()

    var width = 0f
    var height = 0f
    var tiltX = 0f
    private var wind = 0f
    private var windTarget = 0f
    private var windTimer = 0f
    private var animTime = 0f

    var frame by mutableIntStateOf(0)
        private set

    fun resize(w: Float, h: Float) {
        if (w <= 0f || h <= 0f || (w == width && h == height)) return
        width = w
        height = h
        for (i in 0 until SNOW_MAX_FLAKES) spawn(i, randomY = true)
    }

    private fun spawn(i: Int, randomY: Boolean = false) {
        val d = 0.4f + Random.nextFloat() * 0.6f
        depth[i] = d
        near[i] = d >= 0.72f
        isCrystal[i] = near[i] && Random.nextFloat() < 0.22f
        r[i] = (if (near[i]) (2.2f + Random.nextFloat() * 1.8f) else (1.0f + Random.nextFloat() * 1.2f)) * density
        fallSpeed[i] = (28f + Random.nextFloat() * 22f) * density
        swayAmp[i] = (6f + Random.nextFloat() * 12f) * density
        swayFreq[i] = 0.35f + Random.nextFloat() * 0.65f
        ph[i] = Random.nextFloat() * (2f * PI.toFloat())
        vx[i] = 0f
        rot[i] = Random.nextFloat() * (2f * PI.toFloat())
        rotSpeed[i] = (Random.nextFloat() - 0.5f) * 1.2f
        x[i] = Random.nextFloat() * width
        y[i] = if (randomY) Random.nextFloat() * height else -Random.nextFloat() * (height * 0.3f + 20f * density)
    }

    private fun isVisibleForCurrentRoute(s: SnowSurface): Boolean {
        val routeMatch = s.key.startsWith("global/") || s.key.startsWith("$currentRoute/")
        return routeMatch && s.rect.width > 1f && s.rect.height > 1f &&
            s.rect.bottom > 0f && s.rect.top < height
    }

    fun register(key: String, rect: Rect, radiusPx: Float) {
        if (rect.width <= 1f || rect.height <= 1f) return
        val s = surfaces.getOrPut(key) {
            SnowSurface(key).also { created ->
                heightCache[key]?.let { cached -> System.arraycopy(cached, 0, created.h, 0, SNOW_COLS) }
                profileCache[key]?.let { cached ->
                    System.arraycopy(cached, 0, created.profile, 0, SNOW_COLS)
                    created.profileReady = true
                }
            }
        }
        s.rect = rect
        s.radiusPx = radiusPx
        if (!s.profileReady) {
            val raw = FloatArray(SNOW_COLS) { 0.75f + Random.nextFloat() * 0.25f }
            for (c in 0 until SNOW_COLS) {
                val a = raw[(c - 1).coerceAtLeast(0)]
                val b = raw[c]
                val d = raw[(c + 1).coerceAtMost(SNOW_COLS - 1)]
                s.profile[c] = (a + 2f * b + d) / 4f
            }
            profileCache[key] = s.profile.copyOf()
            s.profileReady = true
        }
    }

    fun unregister(key: String) {
        surfaces.remove(key)?.let { removed ->
            heightCache[key] = removed.h.copyOf()
        }
    }

    private fun col(s: SnowSurface, px: Float): Int =
        (((px - s.rect.left) / s.rect.width.coerceAtLeast(1f)) * SNOW_COLS)
            .toInt()
            .coerceIn(0, SNOW_COLS - 1)

    private fun edgeFactor(s: SnowSurface, c: Int): Float {
        val px = s.rect.left + (c + 0.5f) / SNOW_COLS * s.rect.width
        val d = min(px - s.rect.left, s.rect.right - px)
        return (d / s.radiusPx.coerceAtLeast(1f)).coerceIn(0f, 1f)
    }

    private fun target(s: SnowSurface, c: Int): Float =
        maxCap * edgeFactor(s, c) * s.profile[c]

    fun update(dt: Float) {
        if (width <= 0f || height <= 0f) return
        animTime += dt
        val n = activeCount.coerceIn(1, SNOW_MAX_FLAKES)

        windTimer -= dt
        if (windTimer <= 0f) {
            windTarget = (Random.nextFloat() - 0.5f) * 18f * density
            windTimer = 8f + Random.nextFloat() * 12f
        }
        wind += (windTarget - wind) * min(1f, dt * 0.4f)
        val tiltPush = tiltX * 22f * density

        for (i in 0 until n) {
            ph[i] += swayFreq[i] * 2f * PI.toFloat() * dt
            val sway = cos(ph[i]) * swayAmp[i] * swayFreq[i] * 2f * PI.toFloat()
            val targetVx = (wind + tiltPush) * depth[i] + sway
            vx[i] += (targetVx - vx[i]) * min(1f, dt * 3f)
            x[i] += vx[i] * dt
            y[i] += fallSpeed[i] * depth[i] * dt
            if (isCrystal[i]) rot[i] += rotSpeed[i] * dt

            if (snowOnCards && near[i]) {
                for (s in surfaces.values) {
                    if (!isVisibleForCurrentRoute(s)) continue
                    if (x[i] < s.rect.left || x[i] > s.rect.right) continue
                    val c = col(s, x[i])
                    val top = s.rect.top - s.h[c]
                    if (y[i] >= top && y[i] <= top + 8f * density) {
                        val add = 1.2f * density * edgeFactor(s, c)
                        s.h[c] = min(target(s, c), s.h[c] + add)
                        if (c > 0) s.h[c - 1] = min(target(s, c - 1), s.h[c - 1] + add * 0.4f)
                        if (c < SNOW_COLS - 1) s.h[c + 1] = min(target(s, c + 1), s.h[c + 1] + add * 0.4f)
                        spawn(i)
                        break
                    }
                }
            }
            if (y[i] > height + 16f * density || x[i] < -24f * density || x[i] > width + 24f * density) {
                spawn(i)
            }
        }

        if (snowOnCards) {
            val growPerSec = maxCap / secondsToFull.coerceAtLeast(1f)
            for (s in surfaces.values) {
                if (!isVisibleForCurrentRoute(s)) continue
                if (s.regrowDelay > 0f) {
                    s.regrowDelay -= dt
                    continue
                }
                for (c in 0 until SNOW_COLS) {
                    val t = target(s, c)
                    if (s.h[c] < t) {
                        s.h[c] = min(t, s.h[c] + growPerSec * dt * (0.8f + 0.4f * s.profile[c]))
                    }
                }
            }

            if (abs(tiltX) > 0.12f) {
                val rate = (abs(tiltX) - 0.12f) * 3.5f * dt
                for (s in surfaces.values) {
                    if (!isVisibleForCurrentRoute(s)) continue
                    val dir = if (tiltX > 0f) 1 else -1
                    val range = if (dir > 0) (SNOW_COLS - 1 downTo 0) else (0 until SNOW_COLS)
                    var spilled = false
                    for (c in range) {
                        val move = s.h[c] * rate
                        if (move <= 0f) continue
                        s.h[c] -= move
                        val nc = c + dir
                        if (nc in 0 until SNOW_COLS) {
                            s.h[nc] += move
                        } else if (move > 0.02f * density) {
                            spilled = true
                            spill(
                                if (dir > 0) s.rect.right else s.rect.left,
                                s.rect.top - 2f * density,
                                dir * 40f * density
                            )
                        }
                    }
                    if (spilled) s.regrowDelay = 1.5f
                    for (c in 0 until SNOW_COLS) s.h[c] = min(s.h[c], target(s, c))
                }
            }
            for (s in surfaces.values) {
                if (!isVisibleForCurrentRoute(s)) continue
                for (c in 1 until SNOW_COLS - 1) {
                    s.h[c] = (s.h[c - 1] + 2f * s.h[c] + s.h[c + 1]) / 4f
                }
            }
        }

        for (k in cx.indices) {
            if (clife[k] > 0f) {
                clife[k] -= dt
                cvy[k] += 520f * density * dt
                cx[k] += cvx[k] * dt
                cy[k] += cvy[k] * dt
            }
        }
        frame++
    }

    private fun spill(px: Float, py: Float, vx: Float) {
        val k = clife.indexOfFirst { it <= 0f }
        if (k < 0) return
        cx[k] = px
        cy[k] = py
        cvx[k] = vx * (0.6f + Random.nextFloat() * 0.8f)
        cvy[k] = -20f * density
        clife[k] = 1.2f
    }

    fun brush(px: Float, py: Float) {
        if (!snowOnCards) return
        for (s in surfaces.values) {
            if (!isVisibleForCurrentRoute(s)) continue
            if (px < s.rect.left - 12 * density || px > s.rect.right + 12 * density) continue
            if (abs(py - s.rect.top) > 28f * density) continue
            val c0 = col(s, px)
            for (c in (c0 - 3)..(c0 + 3)) {
                if (c in 0 until SNOW_COLS && s.h[c] > 0.3f * density) {
                    val removed = s.h[c] * 0.8f
                    s.h[c] -= removed
                    s.regrowDelay = 1.5f
                    if (removed > 1f * density) {
                        spill(
                            s.rect.left + (c + 0.5f) / SNOW_COLS * s.rect.width,
                            s.rect.top - s.h[c],
                            (Random.nextFloat() - 0.5f) * 120f * density
                        )
                    }
                }
            }
        }
    }

    fun shake(key: String) {
        surfaces[key]?.let { s ->
            s.regrowDelay = 1.5f
            for (c in 0 until SNOW_COLS) {
                val removed = s.h[c] * 0.4f
                s.h[c] -= removed
                if (removed > 1.2f * density && c % 4 == 0) {
                    spill(
                        s.rect.left + (c + 0.5f) / SNOW_COLS * s.rect.width,
                        s.rect.top - s.h[c],
                        (Random.nextFloat() - 0.5f) * 60f * density
                    )
                }
            }
        }
    }

    fun DrawScope.drawSnow(isDark: Boolean) {
        val capTopColor = if (isDark) Color(0xFFF2F6FF) else Color.White
        val capBottomColor = if (isDark) Color(0xFFCDE0FF) else Color(0xFFEAF0FF)
        val flakeColor = if (isDark) Color(0xFFE2ECFF) else Color.White

        // 1. Curved quadratic Bézier snow caps on visible cards of current route
        if (snowOnCards) {
            for (s in surfaces.values) {
                if (!isVisibleForCurrentRoute(s)) continue
                if (s.h.all { it < 0.25f }) continue

                val w = s.rect.width
                val left = s.rect.left
                val top = s.rect.top

                capPath.reset()
                highlightPath.reset()
                capPath.moveTo(left, top)
                val firstX = left + 0.5f / SNOW_COLS * w
                val firstY = top - s.h[0]
                highlightPath.moveTo(firstX, firstY)

                for (c in 0 until SNOW_COLS - 1) {
                    val x0 = left + (c + 0.5f) / SNOW_COLS * w
                    val y0 = top - s.h[c]
                    val x1 = left + (c + 1.5f) / SNOW_COLS * w
                    val y1 = top - s.h[c + 1]
                    val midX = (x0 + x1) * 0.5f
                    val midY = (y0 + y1) * 0.5f
                    capPath.quadraticTo(x0, y0, midX, midY)
                    highlightPath.quadraticTo(x0, y0, midX, midY)
                }
                val lastX = left + (SNOW_COLS - 0.5f) / SNOW_COLS * w
                val lastY = top - s.h[SNOW_COLS - 1]
                capPath.lineTo(lastX, lastY)
                capPath.lineTo(s.rect.right, top)
                capPath.close()

                // Soft stacked shadow under cap
                translate(top = 1.5f * density) {
                    drawPath(capPath, Color(0xFF7C96FF).copy(alpha = 0.15f))
                }
                translate(top = 3.0f * density) {
                    drawPath(capPath, Color(0xFF7C96FF).copy(alpha = 0.06f))
                }
                // Gradient fill
                drawPath(
                    path = capPath,
                    brush = Brush.verticalGradient(
                        colors = listOf(capTopColor, capBottomColor),
                        startY = top - maxCap,
                        endY = top
                    )
                )
                // Bright top edge highlight
                drawPath(
                    path = highlightPath,
                    color = Color.White.copy(alpha = 0.85f),
                    style = Stroke(width = 1.0f * density, cap = StrokeCap.Round)
                )

                // Subtle twinkling sparkles on cap
                for (si in s.sparkleCols.indices) {
                    val colIdx = s.sparkleCols[si]
                    val hVal = s.h[colIdx]
                    if (hVal < 1.5f * density) continue
                    val twinkle = sin(animTime * 2.2f + s.sparkleSeeds[si])
                    if (twinkle > 0.72f) {
                        val spAlpha = ((twinkle - 0.72f) / 0.28f) * 0.85f
                        val sx = left + (colIdx + 0.5f) / SNOW_COLS * w
                        val sy = top - hVal * 0.65f
                        val arm = 2.6f * density
                        drawLine(Color.White.copy(alpha = spAlpha), Offset(sx - arm, sy), Offset(sx + arm, sy), 1.0f * density)
                        drawLine(Color.White.copy(alpha = spAlpha), Offset(sx, sy - arm), Offset(sx, sy + arm), 1.0f * density)
                    }
                }
            }
        }

        // 2. Soft radial-gradient flakes + ~20% rotating 6-point crystals
        val n = activeCount.coerceIn(1, SNOW_MAX_FLAKES)
        val lightShadowOffset = 0.6f * density
        for (i in 0 until n) {
            val alpha = 0.32f + depth[i] * 0.58f
            val center = Offset(x[i], y[i])
            if (isCrystal[i]) {
                val cr = r[i] * 1.1f
                if (!isDark) {
                    for (a in 0..2) {
                        val ang = rot[i] + a * (PI.toFloat() / 3f)
                        val dx = cos(ang) * cr
                        val dy = sin(ang) * cr
                        drawLine(
                            Color(0xFF7C96FF).copy(alpha = 0.16f),
                            Offset(center.x - dx + lightShadowOffset, center.y - dy + lightShadowOffset),
                            Offset(center.x + dx + lightShadowOffset, center.y + dy + lightShadowOffset),
                            1.0f * density,
                            cap = StrokeCap.Round
                        )
                    }
                }
                for (a in 0..2) {
                    val ang = rot[i] + a * (PI.toFloat() / 3f)
                    val dx = cos(ang) * cr
                    val dy = sin(ang) * cr
                    drawLine(
                        flakeColor.copy(alpha = alpha),
                        Offset(center.x - dx, center.y - dy),
                        Offset(center.x + dx, center.y + dy),
                        1.0f * density,
                        cap = StrokeCap.Round
                    )
                }
            } else {
                if (!isDark) {
                    drawCircle(
                        color = Color(0xFF7C96FF).copy(alpha = alpha * 0.20f),
                        radius = r[i] * 1.05f,
                        center = Offset(center.x + lightShadowOffset, center.y + lightShadowOffset)
                    )
                }
                drawCircle(
                    brush = Brush.radialGradient(
                        colors = listOf(flakeColor.copy(alpha = alpha), flakeColor.copy(alpha = 0f)),
                        center = center,
                        radius = r[i] * 1.35f
                    ),
                    radius = r[i] * 1.35f,
                    center = center
                )
            }
        }

        // 3. Clumps / puffs
        for (k in cx.indices) {
            if (clife[k] > 0f) {
                drawCircle(
                    color = capTopColor.copy(alpha = (clife[k] / 1.2f).coerceIn(0f, 1f)),
                    radius = 2.2f * density,
                    center = Offset(cx[k], cy[k])
                )
            }
        }
    }
}

fun Modifier.snowSurface(state: SnowState?, key: String, cornerRadius: Dp = 28.dp): Modifier =
    if (state == null) this else composed {
        val radiusPx = with(LocalDensity.current) { cornerRadius.toPx() }
        DisposableEffect(key, state) {
            onDispose { state.unregister(key) }
        }
        onGloballyPositioned { coords ->
            state.register(key, coords.boundsInRoot(), radiusPx)
        }
    }

@Composable
fun SnowLayer(
    state: SnowState,
    enabled: Boolean,
    snowOnCards: Boolean,
    tiltEffects: Boolean,
    reduceMotion: Boolean,
    flakeCount: Int = 60,
    secondsToFull: Float = 18f,
    currentRoute: String = "home",
    onPointerReadOnly: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val isDark = LocalTikkColors.current.isDark
    val ctx = LocalContext.current
    state.snowOnCards = snowOnCards
    state.activeCount = flakeCount
    state.secondsToFull = secondsToFull
    state.currentRoute = currentRoute

    DisposableEffect(enabled, tiltEffects, reduceMotion) {
        if (!enabled || !tiltEffects || reduceMotion) {
            state.tiltX = 0f
            return@DisposableEffect onDispose {}
        }
        val sm = ctx.getSystemService(Context.SENSOR_SERVICE) as? SensorManager
        val sensor = sm?.getDefaultSensor(Sensor.TYPE_GRAVITY)
            ?: sm?.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val listener = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) {
                val gx = (-e.values[0] / 9.81f).coerceIn(-1f, 1f)
                state.tiltX += (gx - state.tiltX) * 0.1f
            }
            override fun onAccuracyChanged(s: Sensor?, a: Int) = Unit
        }
        if (sensor != null) {
            sm?.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_GAME)
        }
        onDispose { sm?.unregisterListener(listener) }
    }

    val lifecycle = LocalLifecycleOwner.current.lifecycle
    LaunchedEffect(enabled, reduceMotion) {
        if (!enabled || reduceMotion) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            var last = withFrameNanos { it }
            while (true) {
                val now = withFrameNanos { it }
                state.update(((now - last) / 1e9f).coerceAtMost(0.05f))
                last = now
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .pointerInput(enabled, snowOnCards) {
                awaitPointerEventScope {
                    while (true) {
                        val ev = awaitPointerEvent(PointerEventPass.Initial)
                        onPointerReadOnly?.invoke()
                        if (enabled && snowOnCards) {
                            ev.changes.forEach { if (it.pressed) state.brush(it.position.x, it.position.y) }
                        }
                    }
                }
            }
            .onSizeChanged { state.resize(it.width.toFloat(), it.height.toFloat()) }
    ) {
        content()
        if (enabled) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                @Suppress("UNUSED_EXPRESSION")
                state.frame
                with(state) {
                    drawSnow(isDark = isDark)
                }
            }
        }
    }
}
