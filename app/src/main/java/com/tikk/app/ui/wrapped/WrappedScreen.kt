package com.tikk.app.ui.wrapped

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Shader
import android.graphics.Typeface
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.tikk.app.domain.WrappedSummary
import com.tikk.app.ui.components.FlameIcon
import com.tikk.app.ui.components.liquidGlass
import com.tikk.app.ui.mascot.Bloop
import com.tikk.app.ui.mascot.BloopMood
import com.tikk.app.ui.mascot.BloopReaction
import com.tikk.app.ui.mascot.rememberBloopController
import com.tikk.app.ui.theme.LocalTikkColors
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

@Composable
fun WrappedScreen(
    summary: WrappedSummary,
    hazeState: HazeState?,
    reduceMotion: Boolean,
    onClose: () -> Unit
) {
    val colors = LocalTikkColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val bloopController = rememberBloopController(BloopMood.Celebrating)

    if (!summary.hasEnoughData) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(colors.background)
                .statusBarsPadding()
                .padding(24.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .liquidGlass(hazeState = hazeState, cornerRadius = 28.dp, stronger = true)
                    .padding(28.dp)
            ) {
                Bloop(controller = bloopController, size = 110.dp, showSpeech = false, reduceMotionOverride = reduceMotion)
                Text(
                    text = "Come back after more ticks",
                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                    color = colors.textPrimary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Complete at least 30 tasks in ${summary.year} to unlock your Tikk Wrapped story (${summary.totalCompleted}/30 so far).",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary,
                    textAlign = TextAlign.Center
                )
                Button(
                    onClick = onClose,
                    shape = CircleShape,
                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
                ) {
                    Text("Back to Tikk", color = Color.White)
                }
            }
        }
        return
    }

    var slideIndex by remember { mutableIntStateOf(0) }
    var hideTaskNames by remember { mutableStateOf(false) }
    val totalSlides = 10
    val odometerAnim = remember { Animatable(0f) }

    LaunchedEffect(slideIndex) {
        bloopController.setMood(if (slideIndex == 0 || slideIndex == 9) BloopMood.Celebrating else BloopMood.Cheering)
        bloopController.react(BloopReaction.HappyPop)
        if (!reduceMotion) {
            odometerAnim.snapTo(0f)
            odometerAnim.animateTo(1f, tween(700))
        } else {
            odometerAnim.snapTo(1f)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    listOf(
                        colors.background,
                        colors.accent.copy(alpha = 0.14f),
                        colors.background
                    )
                )
            )
            .statusBarsPadding()
            .padding(20.dp)
    ) {
        Column(modifier = Modifier.fillMaxSize()) {
            // Top progress segments + close button
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                for (i in 0 until totalSlides) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(4.dp)
                            .clip(CircleShape)
                            .background(
                                if (i <= slideIndex) colors.accent else colors.divider
                            )
                    )
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = colors.textPrimary)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Main story card with left/right tap zones
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .liquidGlass(hazeState = hazeState, cornerRadius = 28.dp, stronger = true)
            ) {
                // Tap left/right halves to navigate slides
                Row(modifier = Modifier.fillMaxSize()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { if (slideIndex > 0) slideIndex-- }
                    )
                    Box(
                        modifier = Modifier
                            .weight(2f)
                            .fillMaxHeight()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) { if (slideIndex < totalSlides - 1) slideIndex++ }
                    )
                }

                AnimatedContent(
                    targetState = slideIndex,
                    transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(180)) },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(28.dp),
                    label = "wrappedSlide"
                ) { idx ->
                    Column(
                        modifier = Modifier.fillMaxSize(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.Center
                    ) {
                        Bloop(
                            controller = bloopController,
                            size = 110.dp,
                            showSpeech = false,
                            reduceMotionOverride = reduceMotion
                        )
                        Spacer(modifier = Modifier.height(22.dp))
                        when (idx) {
                            0 -> {
                                Text(
                                    text = "${summary.year},\nONE TICK AT A TIME",
                                    style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = colors.textPrimary,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text("Tap right to begin", color = colors.textSecondary)
                            }
                            1 -> {
                                val shown = (summary.totalCompleted * odometerAnim.value).toInt()
                                Text(
                                    text = "$shown",
                                    style = MaterialTheme.typography.displayLarge.copy(fontSize = 68.sp),
                                    color = colors.accent
                                )
                                Text(
                                    text = "tasks completed",
                                    style = MaterialTheme.typography.titleLarge,
                                    color = colors.textPrimary
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = String.format(Locale.getDefault(), "That's %.1f per week", summary.avgPerWeek),
                                    color = colors.textSecondary
                                )
                            }
                            2 -> {
                                FlameIcon(size = 56.dp, animateFlicker = !reduceMotion)
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = "${summary.longestStreak} days",
                                    style = MaterialTheme.typography.displayMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = colors.textPrimary
                                )
                                Text("Longest streak · Current: ${summary.currentStreak} days", color = colors.textSecondary)
                            }
                            3 -> {
                                Text(
                                    text = summary.bestMonthName.uppercase(),
                                    style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = colors.accent
                                )
                                Text(
                                    text = "${summary.bestMonthCount} tasks · Favorite day: ${summary.bestWeekdayName}",
                                    color = colors.textPrimary,
                                    textAlign = TextAlign.Center
                                )
                            }
                            4 -> {
                                val h12 = when {
                                    summary.powerHour == 0 -> "12 AM"
                                    summary.powerHour < 12 -> "${summary.powerHour} AM"
                                    summary.powerHour == 12 -> "12 PM"
                                    else -> "${summary.powerHour - 12} PM"
                                }
                                Text(
                                    text = h12,
                                    style = MaterialTheme.typography.displayLarge,
                                    color = colors.accent
                                )
                                Text("Your power hour", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                            }
                            5 -> {
                                Text("Top list: ${summary.topListName}", style = MaterialTheme.typography.titleLarge, color = colors.textPrimary)
                                Spacer(modifier = Modifier.height(12.dp))
                                if (!hideTaskNames && summary.topRepeatedTasks.isNotEmpty()) {
                                    summary.topRepeatedTasks.forEach { line ->
                                        Text("• $line", style = MaterialTheme.typography.bodyLarge, color = colors.textSecondary)
                                    }
                                } else {
                                    Text("Task names hidden", color = colors.textSecondary)
                                }
                            }
                            6 -> {
                                Text(
                                    text = "${summary.plansAchievedCount}",
                                    style = MaterialTheme.typography.displayLarge,
                                    color = colors.accent
                                )
                                Text("Plans achieved · ${summary.totalMilestonesDone} milestones done", color = colors.textPrimary, textAlign = TextAlign.Center)
                            }
                            7 -> {
                                Text(
                                    text = "${summary.perfectDaysCount} perfect days",
                                    style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.Bold),
                                    color = colors.textPrimary
                                )
                                Text("${summary.perfectWeeksCount} perfect weeks", color = colors.textSecondary)
                            }
                            8 -> {
                                Text("Your Tikk personality", color = colors.textSecondary)
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = summary.personalityTitle.uppercase(),
                                    style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = colors.accent,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(summary.personalitySubtitle, color = colors.textPrimary, textAlign = TextAlign.Center)
                            }
                            9 -> {
                                Text(
                                    text = "${summary.year} WRAPPED",
                                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.ExtraBold),
                                    color = colors.textPrimary
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = "${summary.totalCompleted} tasks · ${summary.longestStreak}-day streak · ${summary.personalityTitle}",
                                    color = colors.textSecondary,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(16.dp))
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    Text("Hide task names", color = colors.textPrimary)
                                    Switch(checked = hideTaskNames, onCheckedChange = { hideTaskNames = it })
                                }
                                Spacer(modifier = Modifier.height(14.dp))
                                Button(
                                    onClick = {
                                        scope.launch {
                                            shareWrappedCard(context, summary, hideTaskNames)
                                        }
                                    },
                                    shape = CircleShape,
                                    colors = ButtonDefaults.buttonColors(containerColor = colors.accent)
                                ) {
                                    Icon(Icons.Rounded.Share, contentDescription = null, tint = Color.White)
                                    Spacer(modifier = Modifier.size(8.dp))
                                    Text("Share 1080×1920 Card", color = Color.White)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private suspend fun shareWrappedCard(
    context: Context,
    summary: WrappedSummary,
    hideTaskNames: Boolean
) = withContext(Dispatchers.IO) {
    val bmp = Bitmap.createBitmap(1080, 1920, Bitmap.Config.ARGB_8888)
    val canvas = Canvas(bmp)
    val bgPaint = Paint().apply {
        shader = LinearGradient(0f, 0f, 1080f, 1920f, 0xFFF6F8FF.toInt(), 0xFFDCE6FF.toInt(), Shader.TileMode.CLAMP)
    }
    canvas.drawRect(0f, 0f, 1080f, 1920f, bgPaint)

    val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF111113.toInt()
        textSize = 96f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val accentPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF5B7CFF.toInt()
        textSize = 156f
        typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
    }
    val bodyPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0xFF44444A.toInt()
        textSize = 46f
    }

    canvas.drawText("TIKK ${summary.year} WRAPPED", 90f, 240f, titlePaint)
    canvas.drawText("${summary.totalCompleted}", 90f, 520f, accentPaint)
    canvas.drawText("tasks completed", 90f, 595f, bodyPaint)
    canvas.drawText("Longest streak: ${summary.longestStreak} days", 90f, 760f, bodyPaint)
    canvas.drawText("Best month: ${summary.bestMonthName}", 90f, 840f, bodyPaint)
    canvas.drawText("Personality: ${summary.personalityTitle}", 90f, 920f, bodyPaint)
    if (!hideTaskNames && summary.topRepeatedTasks.isNotEmpty()) {
        canvas.drawText("Top repeat: ${summary.topRepeatedTasks.first()}", 90f, 1020f, bodyPaint)
    }
    canvas.drawText("One tick at a time.", 90f, 1760f, bodyPaint)

    val dir = File(context.cacheDir, "wrapped").apply { mkdirs() }
    val outFile = File(dir, "tikk_wrapped_${summary.year}.png")
    FileOutputStream(outFile).use { fos -> bmp.compress(Bitmap.CompressFormat.PNG, 100, fos) }

    val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", outFile)
    val intent = Intent(Intent.ACTION_SEND).apply {
        type = "image/png"
        putExtra(Intent.EXTRA_STREAM, uri)
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
    }
    withContext(Dispatchers.Main) {
        context.startActivity(Intent.createChooser(intent, "Share Tikk Wrapped"))
    }
}

