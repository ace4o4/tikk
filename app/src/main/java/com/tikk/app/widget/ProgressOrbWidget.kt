package com.tikk.app.widget

import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Paint
import android.graphics.RectF
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.Image
import androidx.glance.ImageProvider
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.size
import androidx.glance.layout.width
import androidx.glance.text.FontWeight
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.tikk.app.MainActivity
import com.tikk.app.TikkApplication
import com.tikk.app.data.db.TikkDatabase
import com.tikk.app.domain.TaskProgressInput
import com.tikk.app.util.TikkBackupEngine
import java.time.LocalDate

class ProgressOrbWidget : GlanceAppWidget() {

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
        val stats = repo.getAllDailyStats()
        val streak = TikkBackupEngine.recomputeStreakFromHistory(stats, only100Percent = false).current
        val orbBmp = renderOrbBitmap(progress.percentage)

        provideContent {
            ProgressOrbContent(
                context = context,
                percentage = progress.percentage,
                streak = streak,
                orbBitmap = orbBmp
            )
        }
    }

    private fun renderOrbBitmap(pct: Int): Bitmap {
        val size = 180
        val bmp = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bmp)
        val cx = size / 2f
        val cy = size / 2f
        val radius = size * 0.42f

        val trackPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x225B7CFF
            style = Paint.Style.FILL
        }
        canvas.drawCircle(cx, cy, radius, trackPaint)

        val ringBg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = 0x335B7CFF
            style = Paint.Style.STROKE
            strokeWidth = 14f
        }
        canvas.drawCircle(cx, cy, radius, ringBg)

        val ringFg = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = if (pct >= 100) 0xFF2ECC71.toInt() else 0xFF5B7CFF.toInt()
            style = Paint.Style.STROKE
            strokeWidth = 14f
            strokeCap = Paint.Cap.ROUND
        }
        val rect = RectF(cx - radius, cy - radius, cx + radius, cy + radius)
        canvas.drawArc(rect, -90f, (pct.coerceIn(0, 100) / 100f) * 360f, false, ringFg)
        return bmp
    }
}

@Composable
private fun ProgressOrbContent(
    context: Context,
    percentage: Int,
    streak: Int,
    orbBitmap: Bitmap
) {
    val openAppIntent = Intent(context, MainActivity::class.java)
    val bg = ColorProvider(Color(0xFF14182B))
    val textPrimary = ColorProvider(Color(0xFFF5F5F7))
    val flameColor = ColorProvider(Color(0xFFFF8F3F))

    Column(
        modifier = GlanceModifier
            .fillMaxSize()
            .background(bg)
            .padding(12.dp)
            .clickable(actionStartActivity(openAppIntent)),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = GlanceModifier.size(84.dp),
            contentAlignment = Alignment.Center
        ) {
            Image(
                provider = ImageProvider(orbBitmap),
                contentDescription = "Today progress orb",
                modifier = GlanceModifier.size(84.dp)
            )
            Text(
                text = "$percentage%",
                style = TextStyle(
                    color = textPrimary,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold
                )
            )
        }
        Spacer(modifier = GlanceModifier.height(4.dp))
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = "$streak day streak",
                style = TextStyle(
                    color = flameColor,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium
                )
            )
        }
    }
}

class ProgressOrbWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = ProgressOrbWidget()
}

