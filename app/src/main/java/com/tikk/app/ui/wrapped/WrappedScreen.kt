package com.tikk.app.ui.wrapped

import android.util.Log
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.tikk.app.domain.WrappedSummary
import com.tikk.app.ui.components.FlameIcon
import com.tikk.app.ui.components.liquidGlass
import com.tikk.app.ui.mascot.Bloop
import com.tikk.app.ui.mascot.BloopMood
import com.tikk.app.ui.mascot.BloopReaction
import com.tikk.app.ui.mascot.rememberBloopController
import com.tikk.app.ui.theme.LocalTikkColors
import dev.chrisbanes.haze.HazeState
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.util.Locale

private const val TAG = "WrappedScreen"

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
    var isPaused by remember { mutableStateOf(false) }
    var isGenerating by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var dragOffsetY by remember { mutableFloatStateOf(0f) }

    val totalSlides = WRAPPED_TOTAL_SLIDES
    val safeIndex = clampWrappedSlideIndex(slideIndex, totalSlides)
    val odometerAnim = remember { Animatable(0f) }

    LaunchedEffect(statusMessage) {
        if (statusMessage != null) {
            delay(2800L)
            statusMessage = null
        }
    }

    LaunchedEffect(safeIndex, isPaused) {
        bloopController.setMood(if (safeIndex == 0 || safeIndex == totalSlides - 1) BloopMood.Celebrating else BloopMood.Cheering)
        if (!isPaused) {
            bloopController.react(BloopReaction.HappyPop)
        }
        if (!reduceMotion && !isPaused) {
            odometerAnim.snapTo(0f)
            odometerAnim.animateTo(1f, tween(700))
        } else if (reduceMotion) {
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
            .pointerInput(Unit) {
                detectVerticalDragGestures(
                    onDragStart = { dragOffsetY = 0f },
                    onDragEnd = {
                        if (dragOffsetY > 140f) {
                            onClose()
                        }
                        dragOffsetY = 0f
                    },
                    onDragCancel = { dragOffsetY = 0f },
                    onVerticalDrag = { _, dragAmount ->
                        if (dragAmount > 0f || dragOffsetY > 0f) {
                            dragOffsetY = (dragOffsetY + dragAmount).coerceAtLeast(0f)
                        }
                    }
                )
            }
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
                                if (i <= safeIndex) colors.accent else colors.divider
                            )
                    )
                }
                IconButton(onClick = onClose) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close", tint = colors.textPrimary)
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Main story card with left/right tap zones underneath interactive controls
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .liquidGlass(hazeState = hazeState, cornerRadius = 28.dp, stronger = true)
            ) {
                // Layer 1: navigation tap & long-press pause zones (lowest layer)
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .pointerInput(totalSlides) {
                            detectTapGestures(
                                onLongPress = { isPaused = true },
                                onPress = {
                                    tryAwaitRelease()
                                    isPaused = false
                                }
                            )
                        }
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                slideIndex = clampWrappedSlideIndex(slideIndex - 1, totalSlides)
                            }
                    )
                    Box(
                        modifier = Modifier
                            .weight(2f)
                            .fillMaxHeight()
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                if (safeIndex < totalSlides - 1) {
                                    slideIndex = clampWrappedSlideIndex(slideIndex + 1, totalSlides)
                                }
                            }
                    )
                }

                // Layer 2: slide content (interactive controls sit above tap zones)
                AnimatedContent(
                    targetState = safeIndex,
                    transitionSpec = { fadeIn(tween(220)) togetherWith fadeOut(tween(180)) },
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(28.dp),
                    label = "wrappedSlide"
                ) { idx ->
                    val clampedIdx = clampWrappedSlideIndex(idx, totalSlides)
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
                        when (clampedIdx) {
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
                                FlameIcon(size = 56.dp, animateFlicker = !reduceMotion && !isPaused)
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
                                    text = summary.bestMonthName.uppercase(Locale.getDefault()),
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
                                    text = summary.personalityTitle.uppercase(Locale.getDefault()),
                                    style = MaterialTheme.typography.displaySmall.copy(fontWeight = FontWeight.ExtraBold),
                                    color = colors.accent,
                                    textAlign = TextAlign.Center
                                )
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(summary.personalitySubtitle, color = colors.textPrimary, textAlign = TextAlign.Center)
                            }
                            else -> {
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
                                Spacer(modifier = Modifier.height(18.dp))
                                // Explicit consuming container so taps never leak to nav zones
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable(
                                            interactionSource = remember { MutableInteractionSource() },
                                            indication = null,
                                            onClick = {}
                                        )
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                                    ) {
                                        Text("Hide task names", color = colors.textPrimary)
                                        Switch(
                                            checked = hideTaskNames,
                                            onCheckedChange = { hideTaskNames = it }
                                        )
                                    }
                                    Button(
                                        onClick = {
                                            if (isGenerating) return@Button
                                            isGenerating = true
                                            scope.launch {
                                                try {
                                                    val file = writeWrappedCardPng(context, summary, hideTaskNames)
                                                    val chooser = buildWrappedShareIntent(context, file)
                                                    context.startActivity(chooser)
                                                } catch (t: Throwable) {
                                                    Log.e(TAG, "Failed to share Wrapped card", t)
                                                    statusMessage = "Couldn't create the image — try again"
                                                } finally {
                                                    isGenerating = false
                                                }
                                            }
                                        },
                                        enabled = !isGenerating,
                                        shape = CircleShape,
                                        colors = ButtonDefaults.buttonColors(containerColor = colors.accent),
                                        modifier = Modifier.fillMaxWidth(0.85f)
                                    ) {
                                        if (isGenerating) {
                                            CircularProgressIndicator(
                                                modifier = Modifier.size(18.dp),
                                                strokeWidth = 2.dp,
                                                color = Color.White
                                            )
                                            Spacer(modifier = Modifier.size(8.dp))
                                            Text("Preparing…", color = Color.White)
                                        } else {
                                            Icon(Icons.Rounded.Share, contentDescription = null, tint = Color.White)
                                            Spacer(modifier = Modifier.size(8.dp))
                                            Text("Share 1080×1920 Card", color = Color.White)
                                        }
                                    }
                                    OutlinedButton(
                                        onClick = {
                                            if (isGenerating) return@OutlinedButton
                                            isGenerating = true
                                            scope.launch {
                                                try {
                                                    val saved = saveWrappedCardToGallery(context, summary, hideTaskNames)
                                                    statusMessage = if (saved) {
                                                        "Saved to Pictures/Tikk"
                                                    } else {
                                                        "Couldn't create the image — try again"
                                                    }
                                                } catch (t: Throwable) {
                                                    Log.e(TAG, "Failed to save Wrapped card", t)
                                                    statusMessage = "Couldn't create the image — try again"
                                                } finally {
                                                    isGenerating = false
                                                }
                                            }
                                        },
                                        enabled = !isGenerating,
                                        shape = CircleShape,
                                        modifier = Modifier.fillMaxWidth(0.85f)
                                    ) {
                                        Canvas(modifier = Modifier.size(18.dp)) {
                                            val stroke = Stroke(
                                                width = 1.9.dp.toPx(),
                                                cap = StrokeCap.Round,
                                                join = StrokeJoin.Round
                                            )
                                            val cx = size.width / 2f
                                            val c = colors.textPrimary
                                            drawLine(c, Offset(cx, size.height * 0.14f), Offset(cx, size.height * 0.66f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                                            val arrow = androidx.compose.ui.graphics.Path().apply {
                                                moveTo(size.width * 0.28f, size.height * 0.46f)
                                                lineTo(cx, size.height * 0.68f)
                                                lineTo(size.width * 0.72f, size.height * 0.46f)
                                            }
                                            drawPath(arrow, color = c, style = stroke)
                                            drawLine(c, Offset(size.width * 0.18f, size.height * 0.86f), Offset(size.width * 0.82f, size.height * 0.86f), strokeWidth = stroke.width, cap = StrokeCap.Round)
                                        }
                                        Spacer(modifier = Modifier.size(8.dp))
                                        Text("Save to gallery", color = colors.textPrimary)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Calm status / error pill
        AnimatedVisibility(
            visible = statusMessage != null,
            enter = fadeIn(tween(180)) + slideInVertically { it / 2 },
            exit = fadeOut(tween(180)) + slideOutVertically { it / 2 },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 24.dp)
        ) {
            Box(
                modifier = Modifier
                    .liquidGlass(hazeState = hazeState, cornerRadius = 24.dp, stronger = true)
                    .padding(horizontal = 20.dp, vertical = 12.dp)
            ) {
                Text(
                    text = statusMessage.orEmpty(),
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textPrimary
                )
            }
        }
    }
}
