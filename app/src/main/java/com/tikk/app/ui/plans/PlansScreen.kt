package com.tikk.app.ui.plans

import android.app.DatePickerDialog
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import com.tikk.app.data.entities.Plan
import com.tikk.app.data.entities.PlanMilestone
import com.tikk.app.data.entities.TaskWithSubtasks
import com.tikk.app.ui.components.CollapsedGlassTopBar
import com.tikk.app.ui.components.ConfettiOverlay
import com.tikk.app.ui.components.LargeHeaderBlock
import com.tikk.app.ui.components.MinimalSquareCheckbox
import com.tikk.app.ui.components.liquidGlass
import com.tikk.app.ui.icons.AppIcons
import com.tikk.app.ui.icons.TikkIcon
import com.tikk.app.ui.mascot.Bloop
import com.tikk.app.ui.mascot.BloopMood
import com.tikk.app.ui.mascot.rememberBloopController
import com.tikk.app.ui.theme.LocalTikkColors
import dev.chrisbanes.haze.HazeState
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

@Composable
fun PlansScreen(
    uiState: PlansUiState,
    hazeState: HazeState?,
    hapticsEnabled: Boolean,
    reduceMotion: Boolean,
    onAddPlan: (String, String, String, LocalDate?, String?, List<String>) -> Unit,
    onAddMilestone: (Long, String) -> Unit,
    onToggleMilestone: (String, PlanMilestone) -> Unit,
    onScheduleMilestone: (PlanMilestone, LocalDate) -> Unit,
    onScheduleTask: (TaskWithSubtasks, LocalDate) -> Unit,
    onDeletePlan: (Plan) -> Unit,
    onToggleAchievedExpanded: () -> Unit,
    onDismissCelebration: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = LocalTikkColors.current
    var showCreateDialog by remember { mutableStateOf(false) }
    var expandedPlanId by remember { mutableStateOf<Long?>(null) }
    val listState = rememberLazyListState()

    val collapseFraction by remember {
        derivedStateOf {
            if (listState.firstVisibleItemIndex > 0) 1f
            else (listState.firstVisibleItemScrollOffset / 180f).coerceIn(0f, 1f)
        }
    }
    val showCollapsedBar by remember {
        derivedStateOf { listState.firstVisibleItemIndex > 0 || listState.firstVisibleItemScrollOffset > 120 }
    }

    val newPlanInteraction = remember { MutableInteractionSource() }
    val newPlanPressed by newPlanInteraction.collectIsPressedAsState()
    val newPlanScale by animateFloatAsState(
        targetValue = if (newPlanPressed) 0.94f else 1f,
        animationSpec = spring(dampingRatio = 0.7f, stiffness = Spring.StiffnessMedium),
        label = "newPlanSquish"
    )

    Box(modifier = modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding(),
            contentPadding = PaddingValues(start = 24.dp, end = 24.dp, top = 0.dp, bottom = 120.dp),
            verticalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            item(key = "plans_header") {
                Column {
                    LargeHeaderBlock(
                        titleUpper = "PLANS",
                        subtitle = "${uiState.activePlans.size} active · ${uiState.achievedPlans.size} achieved",
                        collapseFraction = collapseFraction,
                        trailing = {
                            Box(
                                modifier = Modifier
                                    .height(40.dp)
                                    .graphicsLayer {
                                        scaleX = newPlanScale
                                        scaleY = newPlanScale
                                    }
                                    .liquidGlass(
                                        hazeState = hazeState,
                                        shape = CircleShape,
                                        cornerRadius = 20.dp
                                    )
                                    .clickable(
                                        interactionSource = newPlanInteraction,
                                        indication = null
                                    ) { showCreateDialog = true }
                                    .padding(horizontal = 14.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    TikkIcon(AppIcons.Plus, tint = colors.accent, modifier = Modifier.size(16.dp))
                                    Text(
                                        text = "New plan",
                                        style = MaterialTheme.typography.labelLarge,
                                        color = colors.textPrimary
                                    )
                                }
                            }
                        }
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                }
            }

            if (uiState.activePlans.isEmpty() && uiState.achievedPlans.isEmpty()) {
                item(key = "plans_empty") {
                    val emptyController = rememberBloopController(BloopMood.Empty)
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Bloop(
                            controller = emptyController,
                            size = 130.dp,
                            showSpeech = false,
                            reduceMotionOverride = reduceMotion
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        Text(
                            text = "Big goals start with one milestone",
                            style = MaterialTheme.typography.bodyLarge,
                            color = colors.textSecondary
                        )
                    }
                }
            }

            items(uiState.activePlans, key = { it.plan.id }) { card ->
                PlanGlassCard(
                    card = card,
                    isExpanded = expandedPlanId == card.plan.id,
                    hazeState = hazeState,
                    hapticsEnabled = hapticsEnabled,
                    onToggleExpand = {
                        expandedPlanId = if (expandedPlanId == card.plan.id) null else card.plan.id
                    },
                    onAddMilestone = { title -> onAddMilestone(card.plan.id, title) },
                    onToggleMilestone = { m -> onToggleMilestone(card.plan.title, m) },
                    onScheduleMilestone = onScheduleMilestone,
                    onDeletePlan = { onDeletePlan(card.plan) }
                )
            }

            // Achieved section (collapsible)
            if (uiState.achievedPlans.isNotEmpty()) {
                item(key = "achieved_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .clickable(onClick = onToggleAchievedExpanded)
                            .padding(vertical = 6.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TikkIcon(AppIcons.Trophy, tint = colors.accent, modifier = Modifier.size(18.dp))
                            Text(
                                text = "Achieved (${uiState.achievedPlans.size})",
                                style = MaterialTheme.typography.titleMedium,
                                color = colors.textSecondary
                            )
                        }
                        Text(
                            text = if (uiState.achievedExpanded) "Hide" else "Show",
                            style = MaterialTheme.typography.labelLarge,
                            color = colors.accent
                        )
                    }
                }
                if (uiState.achievedExpanded) {
                    items(uiState.achievedPlans, key = { "ach_${it.plan.id}" }) { card ->
                        val dateText = card.plan.achievedAt?.let {
                            Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault())
                                .toLocalDate().format(DateTimeFormatter.ofPattern("d MMM yyyy"))
                        } ?: ""
                        Surface(shape = RoundedCornerShape(20.dp), color = colors.surfaceFlat) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    TikkIcon(AppIcons.byKey(card.plan.iconKey), tint = colors.accent, modifier = Modifier.size(20.dp))
                                    Text(card.plan.title, style = MaterialTheme.typography.titleMedium, color = colors.textPrimary)
                                }
                                Text(dateText, style = MaterialTheme.typography.labelMedium, color = colors.textSecondary)
                            }
                        }
                    }
                }
            }

            // Future timeline
            if (uiState.futureSections.isNotEmpty()) {
                item(key = "future_title") {
                    Text(
                        text = "Future Timeline",
                        style = MaterialTheme.typography.titleLarge,
                        color = colors.textPrimary,
                        modifier = Modifier.padding(top = 8.dp)
                    )
                }

                items(uiState.futureSections, key = { it.titleUpper }) { section ->
                    Column(modifier = Modifier.fillMaxWidth()) {
                        Text(
                            text = section.titleUpper,
                            style = MaterialTheme.typography.headlineMedium,
                            color = colors.textPrimary
                        )
                        Spacer(modifier = Modifier.height(8.dp))
                        section.planDeadlines.forEach { p ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    TikkIcon(AppIcons.byKey(p.iconKey), tint = colors.accent, modifier = Modifier.size(18.dp))
                                    Text(p.title, style = MaterialTheme.typography.bodyLarge, color = colors.textPrimary)
                                }
                                Text(
                                    text = p.targetDate?.format(DateTimeFormatter.ofPattern("d MMM")) ?: "",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = colors.textSecondary
                                )
                            }
                        }
                        section.tasks.forEach { taskItem ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 6.dp),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(
                                    text = taskItem.task.title,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = colors.textPrimary,
                                    modifier = Modifier.weight(1f)
                                )
                                TextButton(onClick = { onScheduleTask(taskItem, LocalDate.now()) }) {
                                    Text("Today", color = colors.accent)
                                }
                            }
                        }
                        HorizontalDivider(color = colors.divider, modifier = Modifier.padding(top = 8.dp))
                    }
                }
            }
        }

        CollapsedGlassTopBar(
            titleUpper = "PLANS",
            visible = showCollapsedBar,
            hazeState = hazeState,
            modifier = Modifier.align(Alignment.TopCenter)
        )

        ConfettiOverlay(
            trigger = uiState.celebratePlanTitle != null,
            onFinished = onDismissCelebration
        )
    }

    if (showCreateDialog) {
        CreatePlanDialog(
            onDismiss = { showCreateDialog = false },
            onCreate = { title, iconKey, colorHex, targetDate, notes, milestones ->
                onAddPlan(title, iconKey, colorHex, targetDate, notes, milestones)
                showCreateDialog = false
            }
        )
    }
}

@Composable
private fun PlanGlassCard(
    card: PlanCardUi,
    isExpanded: Boolean,
    hazeState: HazeState?,
    hapticsEnabled: Boolean,
    onToggleExpand: () -> Unit,
    onAddMilestone: (String) -> Unit,
    onToggleMilestone: (PlanMilestone) -> Unit,
    onScheduleMilestone: (PlanMilestone, LocalDate) -> Unit,
    onDeletePlan: () -> Unit
) {
    val colors = LocalTikkColors.current
    val context = LocalContext.current
    var newMilestone by remember { mutableStateOf("") }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .liquidGlass(hazeState = hazeState, shape = RoundedCornerShape(28.dp), cornerRadius = 28.dp)
            .clickable(onClick = onToggleExpand)
            .padding(20.dp)
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.weight(1f)
                ) {
                    TikkIcon(
                        resId = AppIcons.byKey(card.plan.iconKey),
                        tint = colors.accent,
                        modifier = Modifier.size(22.dp)
                    )
                    Text(
                        text = card.plan.title,
                        style = MaterialTheme.typography.titleLarge.copy(fontWeight = FontWeight.SemiBold),
                        color = colors.textPrimary
                    )
                }
                card.countdownLabel?.let { label ->
                    Surface(
                        shape = CircleShape,
                        color = colors.accent.copy(alpha = 0.12f)
                    ) {
                        Text(
                            text = label,
                            style = MaterialTheme.typography.labelMedium,
                            color = colors.accent,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Liquid milestone progress bar + %
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(6.dp)
                        .clip(CircleShape)
                        .background(colors.divider)
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth(card.fraction.coerceIn(0f, 1f))
                            .fillMaxHeight()
                            .clip(CircleShape)
                            .background(colors.accent)
                    )
                }
                Text(
                    text = "${card.percentage}%",
                    style = MaterialTheme.typography.labelLarge,
                    color = colors.textPrimary
                )
            }

            card.nextMilestoneTitle?.let { next ->
                Spacer(modifier = Modifier.height(8.dp))
                Text(
                    text = "Next: $next",
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.textSecondary
                )
            }

            AnimatedVisibility(visible = isExpanded) {
                Column(modifier = Modifier.padding(top = 12.dp)) {
                    HorizontalDivider(color = colors.divider)
                    Spacer(modifier = Modifier.height(8.dp))

                    card.milestones.forEach { m ->
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            MinimalSquareCheckbox(
                                checked = m.isDone,
                                onCheckedChange = { onToggleMilestone(m) },
                                hapticsEnabled = hapticsEnabled,
                                contentDescriptionText = m.title
                            )
                            Text(
                                text = m.title,
                                style = MaterialTheme.typography.bodyLarge,
                                color = if (m.isDone) colors.textSecondary else colors.textPrimary,
                                modifier = Modifier.weight(1f)
                            )
                            if (!m.isDone) {
                                TextButton(onClick = {
                                    val today = LocalDate.now()
                                    DatePickerDialog(
                                        context,
                                        { _, y, mo, d ->
                                            onScheduleMilestone(m, LocalDate.of(y, mo + 1, d))
                                        },
                                        today.year, today.monthValue - 1, today.dayOfMonth
                                    ).show()
                                }) {
                                    Text("Schedule", color = colors.accent)
                                }
                            }
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(top = 8.dp)
                    ) {
                        OutlinedTextField(
                            value = newMilestone,
                            onValueChange = { newMilestone = it },
                            placeholder = { Text("Add milestone") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                            keyboardActions = KeyboardActions(onDone = {
                                if (newMilestone.isNotBlank()) {
                                    onAddMilestone(newMilestone)
                                    newMilestone = ""
                                }
                            }),
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp)
                        )
                        TextButton(onClick = onDeletePlan) {
                            TikkIcon(AppIcons.Trash, tint = colors.textSecondary, modifier = Modifier.size(18.dp))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun CreatePlanDialog(
    onDismiss: () -> Unit,
    onCreate: (String, String, String, LocalDate?, String?, List<String>) -> Unit
) {
    val colors = LocalTikkColors.current
    val context = LocalContext.current
    var title by remember { mutableStateOf("") }
    var iconKey by remember { mutableStateOf("target") }
    var targetDate by remember { mutableStateOf<LocalDate?>(null) }
    var milestoneDraft by remember { mutableStateOf("") }
    val milestones = remember { mutableStateListOf<String>() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("New Plan") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                OutlinedTextField(
                    value = title,
                    onValueChange = { title = it },
                    label = { Text("Plan title") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    AppIcons.PickerKeys.forEach { key ->
                        val selected = iconKey == key
                        Box(
                            modifier = Modifier
                                .size(36.dp)
                                .clip(CircleShape)
                                .background(if (selected) colors.accent.copy(alpha = 0.16f) else Color.Transparent)
                                .then(if (selected) Modifier.border(1.5.dp, colors.accent, CircleShape) else Modifier)
                                .clickable { iconKey = key },
                            contentAlignment = Alignment.Center
                        ) {
                            TikkIcon(AppIcons.byKey(key), tint = if (selected) colors.accent else colors.textPrimary, modifier = Modifier.size(18.dp))
                        }
                    }
                }
                FilterChip(
                    selected = targetDate != null,
                    onClick = {
                        val base = targetDate ?: LocalDate.now().plusWeeks(2)
                        DatePickerDialog(
                            context,
                            { _, y, m, d -> targetDate = LocalDate.of(y, m + 1, d) },
                            base.year, base.monthValue - 1, base.dayOfMonth
                        ).show()
                    },
                    label = {
                        Text(targetDate?.format(DateTimeFormatter.ofPattern("d MMM yyyy")) ?: "Target date (optional)")
                    }
                )
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    OutlinedTextField(
                        value = milestoneDraft,
                        onValueChange = { milestoneDraft = it },
                        placeholder = { Text("Add milestone") },
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    TextButton(onClick = {
                        if (milestoneDraft.isNotBlank()) {
                            milestones.add(milestoneDraft.trim())
                            milestoneDraft = ""
                        }
                    }) { Text("Add") }
                }
                milestones.forEach { m ->
                    Text("• $m", style = MaterialTheme.typography.bodyMedium, color = colors.textSecondary)
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val finalMs = milestones.toMutableList()
                    if (milestoneDraft.isNotBlank()) finalMs.add(milestoneDraft.trim())
                    onCreate(title, iconKey, "#5B7CFF", targetDate, null, finalMs)
                },
                enabled = title.isNotBlank()
            ) { Text("Create") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

