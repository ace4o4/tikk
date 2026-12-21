package com.tikk.app.ui.mascot

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

enum class BloopParticleKind {
    Sparkle,
    Heart,
    Zzz,
    Confetti,
    Bubble
}

data class BloopParticle(
    var active: Boolean = false,
    var kind: BloopParticleKind = BloopParticleKind.Sparkle,
    var x: Float = 0f,      // normalized 0..1 of canvas width
    var y: Float = 0f,      // normalized 0..1 of canvas height
    var vx: Float = 0f,     // normalized units / sec
    var vy: Float = 0f,
    var age: Float = 0f,
    var lifetime: Float = 1f,
    var sizeNorm: Float = 0.04f,
    var rotation: Float = 0f,
    var rotSpeed: Float = 0f,
    var color: Color = BloopColors.sparkleColor
)

/**
 * Fixed-capacity (max 40) particle pool to guarantee zero allocations during draw loops.
 */
class BloopParticleSystem {
    companion object {
        const val MAX_PARTICLES = 40
    }

    private val pool = Array(MAX_PARTICLES) { BloopParticle() }
    private val reusablePath = Path()

    fun clear() {
        for (p in pool) p.active = false
    }

    fun spawnSparkle(x: Float = 0.5f + (Random.nextFloat() - 0.5f) * 0.5f, y: Float = 0.35f + (Random.nextFloat() - 0.5f) * 0.2f) {
        acquire()?.apply {
            active = true
            kind = BloopParticleKind.Sparkle
            this.x = x
            this.y = y
            vx = (Random.nextFloat() - 0.5f) * 0.06f
            vy = -0.14f - Random.nextFloat() * 0.08f
            age = 0f
            lifetime = 0.9f + Random.nextFloat() * 0.4f
            sizeNorm = 0.045f + Random.nextFloat() * 0.025f
            rotation = Random.nextFloat() * 45f
            rotSpeed = 35f
            color = BloopColors.sparkleColor
        }
    }

    fun spawnHeart(x: Float = 0.5f + (Random.nextFloat() - 0.5f) * 0.2f, y: Float = 0.32f) {
        acquire()?.apply {
            active = true
            kind = BloopParticleKind.Heart
            this.x = x
            this.y = y
            vx = (Random.nextFloat() - 0.5f) * 0.05f
            vy = -0.22f
            age = 0f
            lifetime = 1.1f
            sizeNorm = 0.065f
            rotation = 0f
            rotSpeed = 0f
            color = BloopColors.heartColor
        }
    }

    fun spawnZzz(x: Float = 0.64f, y: Float = 0.30f) {
        acquire()?.apply {
            active = true
            kind = BloopParticleKind.Zzz
            this.x = x
            this.y = y
            vx = 0.08f
            vy = -0.12f
            age = 0f
            lifetime = 1.6f
            sizeNorm = 0.055f
            rotation = -8f
            rotSpeed = 0f
            color = BloopColors.zzzColor
        }
    }

    fun spawnConfettiBurst(count: Int = 28) {
        repeat(count.coerceAtMost(MAX_PARTICLES)) { idx ->
            acquire()?.apply {
                active = true
                kind = BloopParticleKind.Confetti
                val angle = Random.nextFloat() * Math.PI.toFloat() * 2f
                val speed = 0.25f + Random.nextFloat() * 0.45f
                x = 0.5f + (Random.nextFloat() - 0.5f) * 0.15f
                y = 0.40f
                vx = cos(angle) * speed
                vy = sin(angle) * speed - 0.45f
                age = 0f
                lifetime = 1.6f
                sizeNorm = 0.032f + Random.nextFloat() * 0.02f
                rotation = Random.nextFloat() * 360f
                rotSpeed = (Random.nextFloat() - 0.5f) * 540f
                color = BloopColors.confettiPalette[idx % BloopColors.confettiPalette.size]
            }
        }
    }

    fun update(dtSeconds: Float) {
        val dt = dtSeconds.coerceIn(0f, 0.05f)
        for (p in pool) {
            if (!p.active) continue
            p.age += dt
            if (p.age >= p.lifetime) {
                p.active = false
                continue
            }
            if (p.kind == BloopParticleKind.Confetti) {
                p.vy += 1.25f * dt
            }
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.rotation += p.rotSpeed * dt
        }
    }

    fun draw(scope: DrawScope) {
        val w = scope.size.width
        val h = scope.size.height
        val minDim = minOf(w, h)

        for (p in pool) {
            if (!p.active) continue
            val t = (p.age / p.lifetime).coerceIn(0f, 1f)
            val alpha = when {
                t < 0.15f -> t / 0.15f
                t > 0.65f -> ((1f - t) / 0.35f).coerceIn(0f, 1f)
                else -> 1f
            }
            val cx = p.x * w
            val cy = p.y * h
            val r = p.sizeNorm * minDim

            when (p.kind) {
                BloopParticleKind.Sparkle -> {
                    val twinkle = 0.7f + 0.3f * sin(t * Math.PI.toFloat() * 3f)
                    val sr = r * twinkle
                    reusablePath.reset()
                    reusablePath.moveTo(cx, cy - sr)
                    reusablePath.quadraticTo(cx, cy, cx + sr, cy)
                    reusablePath.quadraticTo(cx, cy, cx, cy + sr)
                    reusablePath.quadraticTo(cx, cy, cx - sr, cy)
                    reusablePath.quadraticTo(cx, cy, cx, cy - sr)
                    reusablePath.close()
                    scope.rotate(p.rotation, pivot = Offset(cx, cy)) {
                        drawPath(reusablePath, color = p.color.copy(alpha = alpha))
                    }
                }
                BloopParticleKind.Heart -> {
                    val hr = r * (0.85f + 0.2f * t)
                    reusablePath.reset()
                    reusablePath.moveTo(cx, cy + hr * 0.6f)
                    reusablePath.cubicTo(
                        cx - hr * 1.2f, cy - hr * 0.1f,
                        cx - hr * 0.6f, cy - hr * 1.0f,
                        cx, cy - hr * 0.35f
                    )
                    reusablePath.cubicTo(
                        cx + hr * 0.6f, cy - hr * 1.0f,
                        cx + hr * 1.2f, cy - hr * 0.1f,
                        cx, cy + hr * 0.6f
                    )
                    reusablePath.close()
                    scope.drawPath(reusablePath, color = p.color.copy(alpha = alpha))
                }
                BloopParticleKind.Zzz -> {
                    val zr = r * (0.75f + 0.5f * t)
                    reusablePath.reset()
                    reusablePath.moveTo(cx - zr * 0.5f, cy - zr * 0.45f)
                    reusablePath.lineTo(cx + zr * 0.5f, cy - zr * 0.45f)
                    reusablePath.lineTo(cx - zr * 0.5f, cy + zr * 0.45f)
                    reusablePath.lineTo(cx + zr * 0.5f, cy + zr * 0.45f)
                    scope.drawPath(
                        path = reusablePath,
                        color = p.color.copy(alpha = alpha),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(
                            width = (zr * 0.24f).coerceAtLeast(1.5f),
                            cap = androidx.compose.ui.graphics.StrokeCap.Round,
                            join = androidx.compose.ui.graphics.StrokeJoin.Round
                        )
                    )
                }
                BloopParticleKind.Confetti -> {
                    scope.rotate(p.rotation, pivot = Offset(cx, cy)) {
                        drawRect(
                            color = p.color.copy(alpha = alpha),
                            topLeft = Offset(cx - r * 0.5f, cy - r * 0.35f),
                            size = Size(r, r * 0.65f)
                        )
                    }
                }
                BloopParticleKind.Bubble -> {
                    scope.drawCircle(
                        color = Color.White.copy(alpha = alpha * 0.55f),
                        radius = r * 0.6f,
                        center = Offset(cx, cy),
                        style = androidx.compose.ui.graphics.drawscope.Stroke(width = 1.5f)
                    )
                }
            }
        }
    }

    private fun acquire(): BloopParticle? {
        for (p in pool) {
            if (!p.active) return p
        }
        return null
    }
}

