package com.tikk.app.ui.components

import android.graphics.BlurMaskFilter
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutLinearInEasing
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Paint
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.util.lerp
import com.tikk.app.util.LocalRefreshRateBoost
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import kotlin.math.PI
import kotlin.math.min
import kotlin.math.roundToInt
import kotlin.math.sin

data class IslandEvent(
    val title: String,
    val fromProgress: Float,   // 0f..1f, today's progress BEFORE the tap
    val toProgress: Float,     // 0f..1f, today's progress AFTER the tap
    val done: Boolean          // true = ticked, false = unticked
)

class IslandController {
    internal val events = Channel<IslandEvent>(Channel.UNLIMITED)
    fun show(event: IslandEvent) {
        events.trySend(event)
    }
}

@Composable
fun StatusIslandHost(
    controller: IslandController,
    darkTheme: Boolean,
    reduceMotion: Boolean,
    modifier: Modifier = Modifier,
    bloop: @Composable (done: Boolean) -> Unit = {}
) {
    val boostRefresh = LocalRefreshRateBoost.current
    val drop = remember { Animatable(0f) }          // droplet emerge 0..1
    val morph = remember { Animatable(0f) }         // droplet->capsule 0..1 (spring may overshoot)
    val contentAlpha = remember { Animatable(0f) }
    val level = remember { Animatable(0f) }         // water level 0..1
    var title by remember { mutableStateOf("") }
    var done by remember { mutableStateOf(true) }
    var visible by remember { mutableStateOf(false) }

    LaunchedEffect(controller) {
        while (true) {
            val first = controller.events.receive()
            boostRefresh()
            title = first.title
            done = first.done
            drop.snapTo(0f)
            morph.snapTo(0f)
            contentAlpha.snapTo(0f)
            level.snapTo(first.fromProgress)
            visible = true
            withFrameNanos { } // wait for the first frame to be drawn

            if (reduceMotion) {
                drop.snapTo(1f)
                morph.snapTo(1f)
                contentAlpha.animateTo(1f, tween(200))
                level.snapTo(first.toProgress)
                delay(1500)
                contentAlpha.animateTo(0f, tween(200))
            } else {
                // 1) droplet emerges from top-centre and drops
                drop.animateTo(1f, tween(450, easing = FastOutSlowInEasing))
                boostRefresh()
                // 2) expands from the centre with a jelly overshoot; content fades in near the end
                coroutineScope {
                    launch { morph.animateTo(1f, spring(dampingRatio = 0.6f, stiffness = 220f)) }
                    delay(320)
                    contentAlpha.animateTo(1f, tween(260))
                }
                // 3) water fills from old % to new %
                boostRefresh()
                level.animateTo(first.toProgress, tween(1000, easing = FastOutSlowInEasing))
                // 4) hold; more ticks update the same island instead of replaying
                while (true) {
                    val next = withTimeoutOrNull(700) { controller.events.receive() } ?: break
                    boostRefresh()
                    title = next.title
                    done = next.done
                    level.animateTo(next.toProgress, tween(800, easing = FastOutSlowInEasing))
                }
                // 5) collapse back to the centre and rise away
                boostRefresh()
                contentAlpha.animateTo(0f, tween(180))
                morph.animateTo(0f, tween(380, easing = FastOutSlowInEasing))
                drop.animateTo(0f, tween(260, easing = FastOutLinearInEasing))
            }
            visible = false
        }
    }

    if (!visible) return

    BoxWithConstraints(modifier.fillMaxWidth().statusBarsPadding()) {
        val density = LocalDensity.current
        val capsuleW = maxWidth * 0.88f
        val capsuleH = 72.dp
        val topGap = 12.dp
        val dropD = 18.dp

        val fillTop = if (darkTheme) Color(0xFF1B2140) else Color(0xFFF2F5FF)
        val fillBottom = if (darkTheme) Color(0xFF141833) else Color(0xFFE4E9FF)
        val borderTop = if (darkTheme) Color.White.copy(alpha = 0.16f) else Color.White.copy(alpha = 0.9f)
        val borderBottom = if (darkTheme) Color.White.copy(alpha = 0.04f) else Color(0xFF5B7CFF).copy(alpha = 0.15f)
        val shadowColor = Color(0xFF5B7CFF).copy(alpha = if (darkTheme) 0.25f else 0.16f)
        val shadowPaint = remember {
            Paint().asFrameworkPaint().apply {
                isAntiAlias = true
            }
        }
        val useBlurShadow = android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.P &&
            com.tikk.app.util.LocalEffects.current.useBlurMaskFilter

        // Shape layer: drawn ONLY in the draw phase (no recomposition per frame)
        Canvas(
            Modifier
                .fillMaxWidth()
                .height(topGap + capsuleH + 16.dp)
        ) {
            val cx = size.width / 2f
            val wPx = capsuleW.toPx()
            val hPx = capsuleH.toPx()
            val dPx = dropD.toPx()
            val capsuleCy = topGap.toPx() + hPx / 2f
            val m = morph.value
            val d = drop.value

            val w: Float
            val h: Float
            val cy: Float
            if (m <= 0.001f) {
                val stretch = sin(PI.toFloat() * d) // teardrop stretch while falling
                w = dPx * (1f - 0.15f * stretch)
                h = dPx * (1f + 0.35f * stretch)
                cy = lerp(-dPx, capsuleCy, d)
            } else {
                val mh = (m * 1.25f).coerceAtMost(1.08f) // height settles a bit earlier
                w = lerp(dPx, wPx, m)
                h = lerp(dPx, hPx, mh)
                cy = capsuleCy
            }
            val topLeft = Offset(cx - w / 2f, cy - h / 2f)
            val r = min(h / 2f, 24.dp.toPx())
            val corner = CornerRadius(r, r)

            // soft coloured shadow (BlurMaskFilter guarded for API 28+ hardware accel)
            drawIntoCanvas { canvas ->
                shadowPaint.color = shadowColor.toArgb()
                shadowPaint.maskFilter = if (useBlurShadow) {
                    BlurMaskFilter(14.dp.toPx(), BlurMaskFilter.Blur.NORMAL)
                } else {
                    null
                }
                canvas.nativeCanvas.drawRoundRect(
                    topLeft.x,
                    topLeft.y + 8.dp.toPx(),
                    topLeft.x + w,
                    topLeft.y + h + 8.dp.toPx(),
                    r,
                    r,
                    shadowPaint
                )
            }
            // frosted body
            drawRoundRect(
                Brush.verticalGradient(listOf(fillTop, fillBottom), topLeft.y, topLeft.y + h),
                topLeft,
                Size(w, h),
                corner
            )
            // diagonal sheen
            drawRoundRect(
                Brush.linearGradient(
                    listOf(Color.White.copy(alpha = if (darkTheme) 0.08f else 0.45f), Color.Transparent),
                    start = topLeft,
                    end = Offset(topLeft.x + w * 0.45f, topLeft.y + h)
                ),
                topLeft,
                Size(w, h),
                corner
            )
            // crisp border
            drawRoundRect(
                Brush.verticalGradient(listOf(borderTop, borderBottom), topLeft.y, topLeft.y + h),
                topLeft,
                Size(w, h),
                corner,
                style = Stroke(1.dp.toPx())
            )
        }

        // Content layer: fades in only when the capsule is open
        Box(
            Modifier
                .align(Alignment.TopCenter)
                .padding(top = topGap)
                .size(capsuleW, capsuleH)
                .graphicsLayer {
                    alpha = contentAlpha.value
                    translationY = (1f - contentAlpha.value) * with(density) { 6.dp.toPx() }
                }
                .padding(horizontal = 16.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(Modifier.size(36.dp)) { bloop(done) }
                Spacer(Modifier.width(12.dp))
                Column(Modifier.weight(1f)) {
                    Text(
                        text = if (done) "Done: $title" else "Undone: $title",
                        style = MaterialTheme.typography.bodyMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Spacer(Modifier.height(8.dp))
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        WaterProgressBar(
                            level = { level.value },
                            velocity = { level.velocity },
                            modifier = Modifier
                                .weight(1f)
                                .height(10.dp)
                        )
                        Spacer(Modifier.width(10.dp))
                        PercentLabel { level.value }
                    }
                }
            }
        }
    }
}

@Composable
private fun PercentLabel(value: () -> Float) {
    // Only this tiny composable recomposes while the % rolls
    Text(
        text = "Today · ${(value() * 100).roundToInt()}%",
        style = MaterialTheme.typography.labelMedium.copy(fontFeatureSettings = "tnum")
    )
}
