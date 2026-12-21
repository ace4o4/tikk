package com.tikk.app.util

import android.content.Context
import android.net.Uri
import com.tikk.app.data.entities.DailyStat
import com.tikk.app.data.entities.Subtask
import com.tikk.app.data.entities.Task
import com.tikk.app.data.entities.TaskList
import com.tikk.app.data.repository.TikkRepository
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate

object BackupManager {

    suspend fun exportToUri(context: Context, uri: Uri, repository: TikkRepository): Result<Int> {
        return runCatching {
            val lists = repository.getAllLists()
            val tasksWithSubtasks = repository.getAllTasksWithSubtasks()
            val stats = repository.getAllDailyStats()

            val root = JSONObject().apply {
                put("version", 1)
                put("exportedAt", System.currentTimeMillis())

                put("lists", JSONArray().apply {
                    lists.forEach { list ->
                        put(JSONObject().apply {
                            put("id", list.id)
                            put("name", list.name)
                            put("emoji", list.emoji)
                            put("colorHex", list.colorHex)
                            put("sortOrder", list.sortOrder)
                            put("createdAt", list.createdAt)
                        })
                    }
                })

                put("tasks", JSONArray().apply {
                    tasksWithSubtasks.forEach { item ->
                        val t = item.task
                        put(JSONObject().apply {
                            put("id", t.id)
                            put("listId", t.listId)
                            put("title", t.title)
                            put("notes", t.notes ?: JSONObject.NULL)
                            put("isDone", t.isDone)
                            put("completedAt", t.completedAt ?: JSONObject.NULL)
                            put("dueDate", t.dueDate?.toEpochDay() ?: JSONObject.NULL)
                            put("reminderAt", t.reminderAt ?: JSONObject.NULL)
                            put("priority", t.priority)
                            put("sortOrder", t.sortOrder)
                            put("createdAt", t.createdAt)
                        })
                    }
                })

                put("subtasks", JSONArray().apply {
                    tasksWithSubtasks.flatMap { it.subtasks }.forEach { s ->
                        put(JSONObject().apply {
                            put("id", s.id)
                            put("taskId", s.taskId)
                            put("title", s.title)
                            put("isDone", s.isDone)
                            put("sortOrder", s.sortOrder)
                        })
                    }
                })

                put("dailyStats", JSONArray().apply {
                    stats.forEach { st ->
                        put(JSONObject().apply {
                            put("date", st.date.toEpochDay())
                            put("total", st.total)
                            put("done", st.done)
                        })
                    }
                })
            }

            context.contentResolver.openOutputStream(uri)?.use { out ->
                out.write(root.toString(2).toByteArray(Charsets.UTF_8))
            } ?: error("Unable to open output stream")

            tasksWithSubtasks.size
        }
    }

    suspend fun importFromUri(context: Context, uri: Uri, repository: TikkRepository): Result<Int> {
        return runCatching {
            val jsonText = context.contentResolver.openInputStream(uri)?.use { input ->
                input.bufferedReader(Charsets.UTF_8).readText()
            } ?: error("Unable to read backup file")

            val root = JSONObject(jsonText)
            val listsArray = root.getJSONArray("lists")
            val tasksArray = root.getJSONArray("tasks")
            val subtasksArray = root.optJSONArray("subtasks") ?: JSONArray()
            val statsArray = root.optJSONArray("dailyStats") ?: JSONArray()

            val lists = (0 until listsArray.length()).map { i ->
                val obj = listsArray.getJSONObject(i)
                TaskList(
                    id = obj.getLong("id"),
                    name = obj.getString("name"),
                    emoji = obj.optString("emoji", "📝"),
                    colorHex = obj.optString("colorHex", "#A55EFF"),
                    sortOrder = obj.optInt("sortOrder", i),
                    createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                )
            }

            val tasks = (0 until tasksArray.length()).map { i ->
                val obj = tasksArray.getJSONObject(i)
                Task(
                    id = obj.getLong("id"),
                    listId = obj.getLong("listId"),
                    title = obj.getString("title"),
                    notes = if (obj.isNull("notes")) null else obj.getString("notes"),
                    isDone = obj.getBoolean("isDone"),
                    completedAt = if (obj.isNull("completedAt")) null else obj.getLong("completedAt"),
                    dueDate = if (obj.isNull("dueDate")) null else LocalDate.ofEpochDay(obj.getLong("dueDate")),
                    reminderAt = if (obj.isNull("reminderAt")) null else obj.getLong("reminderAt"),
                    priority = obj.optInt("priority", 0),
                    sortOrder = obj.optInt("sortOrder", i),
                    createdAt = obj.optLong("createdAt", System.currentTimeMillis())
                )
            }

            val subtasks = (0 until subtasksArray.length()).map { i ->
                val obj = subtasksArray.getJSONObject(i)
                Subtask(
                    id = obj.getLong("id"),
                    taskId = obj.getLong("taskId"),
                    title = obj.getString("title"),
                    isDone = obj.getBoolean("isDone"),
                    sortOrder = obj.optInt("sortOrder", i)
                )
            }

            val stats = (0 until statsArray.length()).map { i ->
                val obj = statsArray.getJSONObject(i)
                DailyStat(
                    date = LocalDate.ofEpochDay(obj.getLong("date")),
                    total = obj.getInt("total"),
                    done = obj.getInt("done")
                )
            }

            repository.replaceAllData(lists, tasks, subtasks, stats)
            tasks.size
        }
    }
}

