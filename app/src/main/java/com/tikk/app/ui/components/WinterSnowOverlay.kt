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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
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
import kotlin.math.abs
import kotlin.math.min
import kotlin.math.sin
import kotlin.random.Random

private const val SNOW_COLS = 32
private const val SNOW_MAX_FLAKES = 70

val LocalSnowState = compositionLocalOf<SnowState?> { null }

class SnowSurface {
    var rect: Rect = Rect.Zero
    var radiusPx: Float = 0f
    val h: FloatArray = FloatArray(SNOW_COLS)
}

/**
 * Minimal preallocated simulation for calm Winter snowfall:
 * - 2 depth layers (far: tiny/faint/slow; near: soft white/slightly faster, lands on cards)
 * - Soft caps on registered card top edges (max 6 dp), tapering near rounded corners
 * - Tilt slides caps sideways and spills clumps off edges; finger brushes snow away with puffs
 */
class SnowState(private val density: Float) {
    private val maxCap = 6f * density
    var activeCount: Int = 45
    var snowOnCards: Boolean = true

    private val x = FloatArray(SNOW_MAX_FLAKES)
    private val y = FloatArray(SNOW_MAX_FLAKES)
    private val vy = FloatArray(SNOW_MAX_FLAKES)
    private val r = FloatArray(SNOW_MAX_FLAKES)
    private val near = BooleanArray(SNOW_MAX_FLAKES)
    private val ph = FloatArray(SNOW_MAX_FLAKES)

    // clumps / puffs (short-lived particles with gravity)
    private val cx = FloatArray(60)
    private val cy = FloatArray(60)
    private val cvx = FloatArray(60)
    private val cvy = FloatArray(60)
    private val clife = FloatArray(60)

    private val capPath = Path()
    val surfaces = LinkedHashMap<Any, SnowSurface>()
    var width = 0f
    var height = 0f
    var tiltX = 0f // -1..1, smoothed gravity (left/right)
    private var wind = 0f
    private var windTarget = 0f
    private var windTimer = 0f

    var frame by mutableIntStateOf(0)
        private set

    fun resize(w: Float, h: Float) {
        if (w <= 0f || h <= 0f || (w == width && h == height)) return
        width = w
        height = h
        for (i in 0 until SNOW_MAX_FLAKES) spawn(i, randomY = true)
    }

    private fun spawn(i: Int, randomY: Boolean = false) {
        near[i] = Random.nextFloat() < 0.45f
        r[i] = (if (near[i]) Random.nextFloat() * 1.6f + 1.8f else Random.nextFloat() * 1.0f + 0.8f) * density
        vy[i] = (if (near[i]) 34f else 18f) * density * (0.8f + Random.nextFloat() * 0.4f)
        x[i] = Random.nextFloat() * width
        y[i] = if (randomY) Random.nextFloat() * height else -10f * density
        ph[i] = Random.nextFloat() * 6.28f
    }

    fun register(key: Any, rect: Rect, radiusPx: Float) {
        if (rect.width <= 1f || rect.height <= 1f) return
        val s = surfaces.getOrPut(key) { SnowSurface() }
        s.rect = rect
        s.radiusPx = radiusPx
    }

    fun unregister(key: Any) {
        surfaces.remove(key)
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

    fun update(dt: Float) {
        if (width <= 0f || height <= 0f) return
        val n = activeCount.coerceIn(1, SNOW_MAX_FLAKES)
        windTimer -= dt
        if (windTimer <= 0f) {
            windTarget = (Random.nextFloat() - 0.5f) * 14f * density
            windTimer = 8f + Random.nextFloat() * 10f
        }
        wind += (windTarget - wind) * min(1f, dt * 0.5f)
        val tiltPush = tiltX * 22f * density

        for (i in 0 until n) {
            ph[i] += dt * 1.3f
            x[i] += (wind + tiltPush) * dt * (if (near[i]) 1f else 0.6f) + sin(ph[i]) * 8f * density * dt
            y[i] += vy[i] * dt
            if (snowOnCards && near[i]) {
                for (s in surfaces.values) {
                    if (x[i] < s.rect.left || x[i] > s.rect.right) continue
                    val c = col(s, x[i])
                    val top = s.rect.top - s.h[c]
                    if (y[i] >= top && y[i] <= top + 8f * density) {
                        val ef = edgeFactor(s, c)
                        val add = 0.55f * density * ef
                        s.h[c] = min(maxCap * ef, s.h[c] + add)
                        if (c > 0) s.h[c - 1] = min(maxCap * edgeFactor(s, c - 1), s.h[c - 1] + add * 0.4f)
                        if (c < SNOW_COLS - 1) s.h[c + 1] = min(maxCap * edgeFactor(s, c + 1), s.h[c + 1] + add * 0.4f)
                        spawn(i)
                        break
                    }
                }
            }
            if (y[i] > height + 10f || x[i] < -20f || x[i] > width + 20f) spawn(i)
        }

        if (snowOnCards) {
            if (abs(tiltX) > 0.12f) {
                val rate = (abs(tiltX) - 0.12f) * 3.5f * dt
                for (s in surfaces.values) {
                    val dir = if (tiltX > 0f) 1 else -1
                    val range = if (dir > 0) (SNOW_COLS - 1 downTo 0) else (0 until SNOW_COLS)
                    for (c in range) {
                        val move = s.h[c] * rate
                        if (move <= 0f) continue
                        s.h[c] -= move
                        val nc = c + dir
                        if (nc in 0 until SNOW_COLS) {
                            s.h[nc] += move
                        } else if (move > 0.02f * density) {
                            spill(
                                if (dir > 0) s.rect.right else s.rect.left,
                                s.rect.top - 2f * density,
                                dir * 40f * density
                            )
                        }
                    }
                    for (c in 0 until SNOW_COLS) s.h[c] = min(s.h[c], maxCap * edgeFactor(s, c))
                }
            }
            for (s in surfaces.values) {
                for (c in 1 until SNOW_COLS - 1) {
                    s.h[c] = s.h[c] * 0.9f + (s.h[c - 1] + s.h[c + 1]) * 0.05f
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

    /** Called with root pointer positions; never consumes events. */
    fun brush(px: Float, py: Float) {
        if (!snowOnCards) return
        for (s in surfaces.values) {
            if (px < s.rect.left - 12 * density || px > s.rect.right + 12 * density) continue
            if (abs(py - s.rect.top) > 28f * density) continue
            val c0 = col(s, px)
            for (c in (c0 - 3)..(c0 + 3)) {
                if (c in 0 until SNOW_COLS && s.h[c] > 0.3f * density) {
                    val removed = s.h[c] * 0.8f
                    s.h[c] -= removed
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

    fun shake(key: Any) {
        surfaces[key]?.let { s ->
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

    fun DrawScope.drawSnow(
        isDark: Boolean,
        capColor: Color,
        shadowColor: Color,
        flakeColor: Color
    ) {
        if (snowOnCards) {
            for (s in surfaces.values) {
                if (s.rect.width <= 1f || s.h.all { it < 0.2f }) continue
                capPath.reset()
                val w = s.rect.width
                capPath.moveTo(s.rect.left, s.rect.top)
                for (c in 0 until SNOW_COLS) {
                    capPath.lineTo(s.rect.left + (c + 0.5f) / SNOW_COLS * w, s.rect.top - s.h[c])
                }
                capPath.lineTo(s.rect.right, s.rect.top)
                capPath.close()
                translate(top = 1.5f * density) { drawPath(capPath, shadowColor) }
                drawPath(capPath, capColor)
            }
        }

        val n = activeCount.coerceIn(1, SNOW_MAX_FLAKES)
        val lightShadowOffset = 0.5f * density
        for (i in 0 until n) {
            val alpha = if (near[i]) 0.9f else 0.45f
            if (!isDark) {
                drawCircle(
                    color = Color(0xFF7C96FF).copy(alpha = if (near[i]) 0.15f else 0.08f),
                    radius = r[i],
                    center = Offset(x[i] + lightShadowOffset, y[i] + lightShadowOffset)
                )
            }
            drawCircle(
                color = flakeColor.copy(alpha = alpha),
                radius = r[i],
                center = Offset(x[i], y[i])
            )
        }

        for (k in cx.indices) {
            if (clife[k] > 0f) {
                drawCircle(
                    color = capColor.copy(alpha = (clife[k] / 1.2f).coerceIn(0f, 1f)),
                    radius = 2.2f * density,
                    center = Offset(cx[k], cy[k])
                )
            }
        }
    }
}

fun Modifier.snowSurface(state: SnowState?, key: Any, cornerRadius: Dp = 28.dp): Modifier =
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
    flakeCount: Int = 45,
    onPointerReadOnly: (() -> Unit)? = null,
    content: @Composable () -> Unit
) {
    val isDark = LocalTikkColors.current.isDark
    val ctx = LocalContext.current
    state.snowOnCards = snowOnCards
    state.activeCount = flakeCount

    // Tilt (gravity sensor, fallback to accelerometer)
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

    // Simulation loop — pauses automatically when not resumed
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
                    drawSnow(
                        isDark = isDark,
                        capColor = if (isDark) Color(0xFFE9EEFF) else Color.White,
                        shadowColor = Color(0xFF7C96FF).copy(alpha = 0.18f),
                        flakeColor = if (isDark) Color(0xFFDDE5FF) else Color.White
                    )
                }
            }
        }
    }
}
