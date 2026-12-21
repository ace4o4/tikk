package com.tikk.app.widget

import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.ActionParameters
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.ActionCallback
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import android.graphics.Bitmap
import androidx.glance.Image
import androidx.glance.ImageProvider
import com.tikk.app.MainActivity
import com.tikk.app.TikkApplication
import com.tikk.app.data.db.TikkDatabase
import com.tikk.app.data.entities.Task
import com.tikk.app.domain.ProgressResult
import com.tikk.app.domain.TaskProgressInput
import com.tikk.app.ui.mascot.BloopBitmapRenderer
import com.tikk.app.ui.mascot.BloopMoods
import java.time.LocalDate

private val TaskIdKey = ActionParameters.Key<Long>("task_id")

class TikkWidget : GlanceAppWidget() {

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val app = context.applicationContext as TikkApplication
        val repo = app.container.repository
        val calc = app.container.progressCalculator
        val today = LocalDate.now()

        val allTasks = repo.getAllTasksWithSubtasks()
        val inputs = allTasks.map {
            TaskProgressInput(
                id = it.task.id,
                listId = it.task.listId,
                isDone = it.task.isDone,
                dueDate = it.task.dueDate,
                subtaskDoneStates = it.subtasks.map { s -> s.isDone }
            )
        }
        val progress = calc.calculateForList(
            allTasks = inputs,
            listId = TikkDatabase.TODAY_LIST_ID,
            todayListId = TikkDatabase.TODAY_LIST_ID,
            today = today
        )
        val topOpenTasks = allTasks
            .map { it.task }
            .filter { !it.isDone && (it.listId == TikkDatabase.TODAY_LIST_ID || it.dueDate == today) }
            .sortedBy { it.sortOrder }
            .take(3)
        val hasOverdue = allTasks.any { !it.task.isDone && it.task.dueDate != null && it.task.dueDate.isBefore(today) }
        val mood = BloopMoods.determineMood(
            totalTasks = progress.totalCount,
            percentage = progress.percentage,
            hasOverdue = hasOverdue
        )
        val bloopBitmap = BloopBitmapRenderer.renderMoodBitmap(context, mood, sizeDp = 48)

        provideContent {
            TikkWidgetContent(
                context = context,
                progress = progress,
                openTasks = topOpenTasks,
                bloopBitmap = bloopBitmap
            )
        }
    }
}

@Composable
private fun TikkWidgetContent(
    context: Context,
    progress: ProgressResult,
    openTasks: List<Task>,
    bloopBitmap: Bitmap
) {
    val openAppIntent = Intent(context, MainActivity::class.java)
    val bg = ColorProvider(Color(0xFF18181F))
    val textPrimary = ColorProvider(Color(0xFFF2F2F5))
    val textSecondary = ColorProvider(Color(0xFF9A9AA8))
    val accent = ColorProvider(Color(0xFFA55EFF))
    val success = ColorProvider(Color(0xFF2ECC71))

    Row(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(bg)
            .padding(14.dp)
            .clickable(actionStartActivity(openAppIntent)),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Left: Bloop + Progress summary badge
        Column(
            modifier = GlanceModifier.width(92.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Image(
                provider = ImageProvider(bloopBitmap),
                contentDescription = "Bloop mascot",
                modifier = GlanceModifier.size(48.dp)
            )
            Text(
                text = "${progress.percentage}%",
                style = TextStyle(
                    color = if (progress.totalCount > 0 && progress.percentage == 100) success else accent,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Bold
                )
            )
            Text(
                text = if (progress.totalCount == 0) "No tasks" else "${progress.doneCount}/${progress.totalCount}",
                style = TextStyle(
                    color = textSecondary,
                    fontSize = 11.sp
                )
            )
        }

        Spacer(modifier = GlanceModifier.width(10.dp))

        // Right: Top 3 open tasks
        Column(
            modifier = GlanceModifier.defaultWeight(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (openTasks.isEmpty()) {
                Text(
                    text = if (progress.totalCount == 0) "Add a task in Tikk" else "All done! 🎉",
                    style = TextStyle(color = textPrimary, fontSize = 14.sp, fontWeight = FontWeight.Medium)
                )
            } else {
                openTasks.forEach { task ->
                    Row(
                        modifier = GlanceModifier
                            .fillMaxWidth()
                            .padding(vertical = 3.dp)
                            .clickable(
                                actionRunCallback<ToggleTaskAction>(
                                    actionParametersOf(TaskIdKey to task.id)
                                )
                            ),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = GlanceModifier
                                .size(18.dp)
                                .background(ColorProvider(Color(0xFF2C2C38))),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "○",
                                style = TextStyle(color = accent, fontSize = 12.sp)
                            )
                        }
                        Spacer(modifier = GlanceModifier.width(8.dp))
                        Text(
                            text = task.title,
                            maxLines = 1,
                            style = TextStyle(color = textPrimary, fontSize = 13.sp)
                        )
                    }
                }
            }
        }
    }
}

class ToggleTaskAction : ActionCallback {
    override suspend fun onAction(
        context: Context,
        glanceId: GlanceId,
        parameters: ActionParameters
    ) {
        val taskId = parameters[TaskIdKey] ?: return
        val app = context.applicationContext as TikkApplication
        val repo = app.container.repository
        val task = repo.getTaskById(taskId) ?: return
        repo.toggleTaskDone(taskId, !task.isDone)
        TikkWidget().update(context, glanceId)
    }
}

class TikkWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = TikkWidget()
}

