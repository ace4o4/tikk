package com.tikk.app.ui.components

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.dp
import com.tikk.app.ui.home.DayCompleteInfo
import com.tikk.app.ui.home.WeekCompleteInfo
import com.tikk.app.ui.mascot.Bloop
import com.tikk.app.ui.mascot.BloopMood
import com.tikk.app.ui.mascot.BloopReaction
import com.tikk.app.ui.mascot.rememberBloopController
import com.tikk.app.ui.theme.LocalTikkColors
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.delay

@Composable
fun DayCompleteOverlay(
    info: DayCompleteInfo?,
    hazeState: HazeState?,
    reduceMotion: Boolean,
    hapticsEnabled: Boolean,
    onDismiss: () -> Unit
) {
    val colors = LocalTikkColors.current
    val haptics = LocalHapticFeedback.current
    val bloopController = rememberBloopController(BloopMood.Celebrating)
    val flameScale = remember { Animatable(if (reduceMotion) 1f else 0.4f) }

    LaunchedEffect(info?.date) {
        if (info != null) {
            if (hapticsEnabled) {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            }
            bloopController.setMood(BloopMood.Celebrating)
            if (!reduceMotion) {
                bloopController.react(BloopReaction.Celebrate)
                flameScale.snapTo(0.4f)
                flameScale.animateTo(1.15f, spring(dampingRatio = 0.5f, stiffness = 280f))
                flameScale.animateTo(1f, spring(dampingRatio = 0.7f, stiffness = 320f))
            }
            delay(4000L)
            onDismiss()
        }
    }

    AnimatedVisibility(
        visible = info != null,
        enter = fadeIn(tween(220)) + if (reduceMotion) fadeIn(tween(0)) else scaleIn(initialScale = 0.94f),
        exit = fadeOut(tween(220))
    ) {
        val data = info ?: return@AnimatedVisibility
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.45f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                ),
            contentAlignment = Alignment.Center
        ) {
            ConfettiOverlay(trigger = !reduceMotion, onFinished = {})

            Box(
                modifier = Modifier
                    .padding(28.dp)
                    .fillMaxWidth()
                    .liquidGlass(
                        hazeState = hazeState,
                        shape = RoundedCornerShape(30.dp),
                        cornerRadius = 30.dp,
                        stronger = true
                    )
                    .padding(26.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Bloop(
                        controller = bloopController,
                        size = 150.dp,
                        showSpeech = false,
                        reduceMotionOverride = reduceMotion
                    )
                    Text(
                        text = "Day complete!",
                        style = MaterialTheme.typography.headlineLarge,
                        color = colors.textPrimary
                    )
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        FlameIcon(
                            size = 24.dp,
                            animateFlicker = !reduceMotion,
                            modifier = Modifier.scale(flameScale.value)
                        )
                        Text(
                            text = "${data.tasksDone} tasks done · ${data.streak}-day streak",
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.textSecondary
                        )
                    }
                    Spacer(modifier = Modifier.height(4.dp))
                    Button(
                        onClick = onDismiss,
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.accent,
                            contentColor = Color.White
                        )
                    ) {
                        Text("Yay!", modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp))
                    }
                }
            }
        }
    }
}

@Composable
fun WeekCompleteOverlay(
    info: WeekCompleteInfo?,
    hazeState: HazeState?,
    reduceMotion: Boolean,
    hapticsEnabled: Boolean,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val colors = LocalTikkColors.current
    val haptics = LocalHapticFeedback.current
    val bloopController = rememberBloopController(BloopMood.Celebrating)
    val letters = listOf("M", "T", "W", "T", "F", "S", "S")
    var litCount by remember(info?.weekKey) { mutableStateOf(if (reduceMotion) 7 else 0) }

    LaunchedEffect(info?.weekKey) {
        if (info != null) {
            if (hapticsEnabled) {
                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
            }
            bloopController.setMood(BloopMood.Celebrating)
            if (!reduceMotion) {
                bloopController.react(BloopReaction.Celebrate)
                for (i in 1..7) {
                    delay(120L)
                    litCount = i
                }
            } else {
                litCount = 7
            }
            delay(6000L)
            onDismiss()
        }
    }

    AnimatedVisibility(
        visible = info != null,
        enter = fadeIn(tween(260)),
        exit = fadeOut(tween(220))
    ) {
        val data = info ?: return@AnimatedVisibility
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.55f))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                ),
            contentAlignment = Alignment.Center
        ) {
            ConfettiOverlay(trigger = !reduceMotion, onFinished = {})

            Box(
                modifier = Modifier
                    .padding(24.dp)
                    .fillMaxWidth()
                    .liquidGlass(
                        hazeState = hazeState,
                        shape = RoundedCornerShape(30.dp),
                        cornerRadius = 30.dp,
                        stronger = true
                    )
                    .padding(24.dp)
            ) {
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Bloop(
                        controller = bloopController,
                        size = 156.dp,
                        showSpeech = false,
                        showCrown = true,
                        reduceMotionOverride = reduceMotion
                    )
                    Text(
                        text = "Perfect week!",
                        style = MaterialTheme.typography.headlineLarge,
                        color = colors.textPrimary
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly
                    ) {
                        letters.forEachIndexed { idx, letter ->
                            val isLit = idx < litCount
                            Column(
                                horizontalAlignment = Alignment.CenterHorizontally,
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isLit) Color(0xFFFF8E3C).copy(alpha = 0.22f)
                                            else colors.divider.copy(alpha = 0.4f)
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    if (isLit) {
                                        FlameIcon(size = 20.dp, animateFlicker = !reduceMotion)
                                    }
                                }
                                Text(
                                    text = letter,
                                    style = MaterialTheme.typography.labelSmall,
                                    color = colors.textSecondary
                                )
                            }
                        }
                    }
                    Text(
                        text = "${data.tasksDone} tasks done · 7/7 days · ${data.streak}-day streak",
                        style = MaterialTheme.typography.bodyMedium,
                        color = colors.textSecondary
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        OutlinedButton(
                            onClick = {
                                savePerfectWeekCardToGallery(context, data)
                            },
                            shape = CircleShape
                        ) {
                            Text("Save as image")
                        }
                        Button(
                            onClick = onDismiss,
                            shape = CircleShape,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = colors.accent,
                                contentColor = Color.White
                            )
                        ) {
                            Text("Yay!")
                        }
                    }
                }
            }
        }
    }
}

private fun savePerfectWeekCardToGallery(context: Context, info: WeekCompleteInfo) {
    runCatching {
        val w = 1080
        val h = 1350
        val bmp = Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888)
        val c = Canvas(bmp)
        c.drawColor(android.graphics.Color.parseColor("#F6F8FF"))

        val cardPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.WHITE
        }
        c.drawRoundRect(RectF(80f, 120f, w - 80f, h - 120f), 64f, 64f, cardPaint)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#111113")
            textSize = 84f
            isFakeBoldText = true
            textAlign = Paint.Align.CENTER
        }
        c.drawText("PERFECT WEEK!", w / 2f, 440f, titlePaint)

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#5B7CFF")
            textSize = 52f
            textAlign = Paint.Align.CENTER
        }
        c.drawText("${info.tasksDone} tasks done · ${info.streak}-day streak", w / 2f, 560f, subPaint)

        val footPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = android.graphics.Color.parseColor("#8E8E93")
            textSize = 36f
            textAlign = Paint.Align.CENTER
        }
        c.drawText("Tikk · ${info.weekKey}", w / 2f, h - 220f, footPaint)

        val filename = "Tikk_PerfectWeek_${info.weekKey}.png"
        val values = ContentValues().apply {
            put(MediaStore.Images.Media.DISPLAY_NAME, filename)
            put(MediaStore.Images.Media.MIME_TYPE, "image/png")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Images.Media.RELATIVE_PATH, Environment.DIRECTORY_PICTURES + "/Tikk")
            }
        }
        val uri = context.contentResolver.insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, values)
        if (uri != null) {
            context.contentResolver.openOutputStream(uri)?.use { out ->
                bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
            }
            Toast.makeText(context, "Saved to Pictures/Tikk", Toast.LENGTH_SHORT).show()
        }
        bmp.recycle()
    }.onFailure {
        Toast.makeText(context, "Could not save image", Toast.LENGTH_SHORT).show()
    }
}

