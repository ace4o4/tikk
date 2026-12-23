package com.tikk.app.ui.mascot

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.math.abs
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.time.LocalTime
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun BloopPlaygroundScreen(
    onBack: () -> Unit,
    onUnlockPixelBloop: () -> Unit = {}
) {
    var sliderProgress by remember { mutableFloatStateOf(55f) }
    var hasOverdue by remember { mutableStateOf(false) }
    var forceNight by remember { mutableStateOf(false) }
    var isEmptyList by remember { mutableStateOf(false) }
    var reduceMotion by remember { mutableStateOf(false) }
    var pixelMode by remember { mutableStateOf(false) }
    val swipeHistory = remember { androidx.compose.runtime.mutableStateListOf<String>() }
    val konamiSeq = remember { listOf("UP", "UP", "DOWN", "DOWN", "LEFT", "RIGHT") }

    val mainController = rememberBloopController(BloopMood.Focused)

    val computedMood = BloopMoods.determineMood(
        totalTasks = if (isEmptyList) 0 else 10,
        percentage = sliderProgress.roundToInt(),
        hasOverdue = hasOverdue,
        now = if (forceNight) LocalTime.of(23, 30) else LocalTime.of(14, 0)
    )

    LaunchedEffect(computedMood) {
        mainController.setMood(computedMood)
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Bloop Playground") },
                navigationIcon = {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        },
        containerColor = MaterialTheme.colorScheme.background
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Live interactive stage
            item {
                Surface(
                    shape = RoundedCornerShape(20.dp),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .pointerInput(Unit) {
                                var totalDx = 0f
                                var totalDy = 0f
                                detectDragGestures(
                                    onDragStart = { totalDx = 0f; totalDy = 0f },
                                    onDrag = { _, drag -> totalDx += drag.x; totalDy += drag.y },
                                    onDragEnd = {
                                        val dir = if (abs(totalDx) > abs(totalDy)) {
                                            if (totalDx > 40f) "RIGHT" else if (totalDx < -40f) "LEFT" else null
                                        } else {
                                            if (totalDy > 40f) "DOWN" else if (totalDy < -40f) "UP" else null
                                        }
                                        if (dir != null) {
                                            swipeHistory.add(dir)
                                            if (swipeHistory.size > konamiSeq.size) swipeHistory.removeAt(0)
                                            if (swipeHistory.toList() == konamiSeq) {
                                                pixelMode = !pixelMode
                                                onUnlockPixelBloop()
                                                swipeHistory.clear()
                                            }
                                        }
                                    }
                                )
                            }
                            .padding(20.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        if (pixelMode) {
                            Canvas(modifier = Modifier.size(150.dp)) {
                                val cell = size.minDimension / 12f
                                val body = Color(0xFF7C96FF)
                                val shade = Color(0xFF5B7CF0)
                                val eye = Color(0xFF1F2433)
                                val rows = listOf(
                                    "...BBBBBB...",
                                    "..BBBBBBBB..",
                                    ".BBBBBBBBBB.",
                                    ".BBBEBBBEBB.",
                                    "BBBBBBBBBBBB",
                                    "BBBBBBBBBBBB",
                                    "SBBBBBBBBBBS",
                                    ".BBBBBBBBBB.",
                                    "..BBB..BBB..",
                                    "..SSS..SSS.."
                                )
                                rows.forEachIndexed { r, row ->
                                    row.forEachIndexed { c, ch ->
                                        val col = when (ch) {
                                            'B' -> body
                                            'S' -> shade
                                            'E' -> eye
                                            else -> null
                                        }
                                        if (col != null) {
                                            drawRect(col, Offset(c * cell, (r + 1) * cell), Size(cell + 0.5f, cell + 0.5f))
                                        }
                                    }
                                }
                            }
                        } else {
                            Bloop(
                                controller = mainController,
                                size = 150.dp,
                                reduceMotionOverride = reduceMotion,
                                progressPercentage = sliderProgress.roundToInt()
                            )
                        }
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Mood: ${computedMood.name} · ${sliderProgress.roundToInt()}%",
                            style = MaterialTheme.typography.titleMedium
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Slider(
                            value = sliderProgress,
                            onValueChange = { sliderProgress = it },
                            valueRange = 0f..100f
                        )

                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            FilterChip(
                                selected = isEmptyList,
                                onClick = { isEmptyList = !isEmptyList },
                                label = { Text("Empty list") }
                            )
                            FilterChip(
                                selected = hasOverdue,
                                onClick = { hasOverdue = !hasOverdue },
                                label = { Text("Overdue") }
                            )
                            FilterChip(
                                selected = forceNight,
                                onClick = { forceNight = !forceNight },
                                label = { Text("Night (23:00)") }
                            )
                        }

                        Spacer(modifier = Modifier.height(8.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Reduce motion", style = MaterialTheme.typography.bodyMedium)
                            Switch(checked = reduceMotion, onCheckedChange = { reduceMotion = it })
                        }
                    }
                }
            }

            // Reaction triggers
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("Reactions", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(10.dp))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            BloopReaction.entries.forEach { reaction ->
                                Button(
                                    onClick = {
                                        if (reaction == BloopReaction.Hug) {
                                            if (mainController.isHugging) mainController.releaseHug()
                                            else mainController.startHug()
                                        } else {
                                            mainController.react(reaction)
                                        }
                                    },
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(reaction.name)
                                }
                            }
                        }
                    }
                }
            }

            // All moods side by side
            item {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = MaterialTheme.colorScheme.surface
                ) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Text("All Moods", style = MaterialTheme.typography.titleMedium)
                        Spacer(modifier = Modifier.height(12.dp))
                        val moods = BloopMood.entries
                        moods.chunked(2).forEach { pair ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceEvenly
                            ) {
                                pair.forEach { mood ->
                                    val c = rememberBloopController(mood)
                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier = Modifier.padding(vertical = 8.dp)
                                    ) {
                                        Bloop(
                                            controller = c,
                                            size = 96.dp,
                                            showSpeech = false,
                                            reduceMotionOverride = reduceMotion
                                        )
                                        Text(
                                            text = mood.name,
                                            style = MaterialTheme.typography.labelLarge
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

