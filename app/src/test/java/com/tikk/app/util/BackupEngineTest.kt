package com.tikk.app.util

import com.tikk.app.data.entities.DailyStat
import com.tikk.app.data.entities.Plan
import com.tikk.app.data.entities.PlanMilestone
import com.tikk.app.data.entities.Subtask
import com.tikk.app.data.entities.Task
import com.tikk.app.data.entities.TaskList
import com.tikk.app.ui.theme.ThemeMode
import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import java.io.ByteArrayOutputStream
import java.security.MessageDigest
import java.time.LocalDate
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

class BackupEngineTest {

    private fun buildRichPayload(today: LocalDate): BackupPayload {
        val lists = listOf(
            TaskList(id = 1L, uuid = "list-1", name = "Today", emoji = "sun", colorHex = "#5B7CFF", sortOrder = 0, createdAt = 1000L, updatedAt = 1000L),
            TaskList(id = 2L, uuid = "list-2", name = "Personal", emoji = "home", colorHex = "#5B7CFF", sortOrder = 1, createdAt = 1000L, updatedAt = 1000L)
        )
        val plans = listOf(
            Plan(id = 1L, uuid = "plan-1", title = "Run 5K", iconKey = "rocket", colorHex = "#5B7CFF", targetDate = today.plusDays(14), notes = "Stay consistent", isAchieved = false, createdAt = 1000L, updatedAt = 2000L)
        )
        val milestones = listOf(
            PlanMilestone(id = 1L, uuid = "ms-1", planId = 1L, title = "Run 2K", isDone = true, sortOrder = 0, createdAt = 1000L, updatedAt = 2000L),
            PlanMilestone(id = 2L, uuid = "ms-2", planId = 1L, title = "Run 5K", isDone = false, sortOrder = 1, createdAt = 1000L, updatedAt = 2000L)
        )
        val tasks = listOf(
            Task(id = 1L, uuid = "task-1", listId = 1L, title = "Read 10 pages", isDone = true, completedAt = 2000L, dueDate = today, priority = 2, sortOrder = 0, createdAt = 1000L, updatedAt = 2000L),
            Task(id = 2L, uuid = "task-2", listId = 2L, title = "Run 2K", isDone = true, completedAt = 2000L, dueDate = today, priority = 1, sortOrder = 1, createdAt = 1000L, updatedAt = 2000L, planId = 1L, milestoneId = 1L)
        )
        val subtasks = listOf(
            Subtask(id = 1L, uuid = "sub-1", taskId = 1L, title = "Chapter 1", isDone = true, sortOrder = 0, createdAt = 1000L, updatedAt = 2000L)
        )
        // 60 days history with 23-day streak ending today
        val stats = (0L until 60L).map { offset ->
            val d = today.minusDays(offset)
            val isStreakDay = offset < 23L
            DailyStat(date = d, total = 3, done = if (isStreakDay) 3 else 0, isPaused = false, updatedAt = 2000L)
        }
        return BackupPayload(
            lists = lists,
            tasks = tasks,
            subtasks = subtasks,
            plans = plans,
            milestones = milestones,
            dailyStats = stats,
            settings = BackupSettingsPayload(
                userName = "Harish",
                timeZoneId = "Asia/Kolkata",
                themeMode = ThemeMode.LIGHT,
                streakOnly100Percent = false
            )
        )
    }

    @Test
    fun `round trip backup and restore preserves all entities and 23 day streak`() {
        val today = LocalDate.of(2026, 12, 21)
        val payload = buildRichPayload(today)
        val streak = TikkBackupEngine.recomputeStreakFromHistory(payload.dailyStats, only100Percent = false, today = today)
        assertEquals(23, streak.current)

        val (zipBytes, manifest) = TikkBackupEngine.createBackupZip(payload, streak)
        val preview = TikkBackupEngine.inspectAndValidateBackup(zipBytes)

        assertEquals(manifest.sha256, preview.manifest.sha256)
        assertEquals(payload.lists, preview.payload.lists)
        assertEquals(payload.tasks, preview.payload.tasks)
        assertEquals(payload.subtasks, preview.payload.subtasks)
        assertEquals(payload.plans, preview.payload.plans)
        assertEquals(payload.milestones, preview.payload.milestones)
        assertEquals(payload.dailyStats, preview.payload.dailyStats)
        assertEquals(payload.settings, preview.payload.settings)

        val recomputed = TikkBackupEngine.recomputeStreakFromHistory(preview.payload.dailyStats, false, today)
        assertEquals(23, recomputed.current)
    }

    @Test
    fun `encrypted backup requires password and rejects wrong password`() {
        val today = LocalDate.of(2026, 12, 21)
        val payload = buildRichPayload(today)
        val streak = TikkBackupEngine.recomputeStreakFromHistory(payload.dailyStats, false, today)
        val (zipBytes, _) = TikkBackupEngine.createBackupZip(payload, streak, password = "secret-password-123")

        var threwRequired = false
        try {
            TikkBackupEngine.inspectAndValidateBackup(zipBytes, password = null)
        } catch (_: PasswordRequiredException) {
            threwRequired = true
        }
        assertTrue(threwRequired)

        var threwWrong = false
        try {
            TikkBackupEngine.inspectAndValidateBackup(zipBytes, password = "wrong-password")
        } catch (_: WrongPasswordException) {
            threwWrong = true
        }
        assertTrue(threwWrong)

        val preview = TikkBackupEngine.inspectAndValidateBackup(zipBytes, password = "secret-password-123")
        assertEquals(payload.tasks.size, preview.payload.tasks.size)
    }

    @Test
    fun `older v1 schema backup migrates cleanly to v3`() {
        val dataJson = JSONObject().apply {
            put("lists", JSONArray().put(JSONObject().apply {
                put("id", 1L); put("name", "Today"); put("emoji", "sun"); put("colorHex", "#5B7CFF")
            }))
            put("tasks", JSONArray().put(JSONObject().apply {
                put("id", 10L); put("listId", 1L); put("title", "Legacy task"); put("isDone", false)
            }))
            put("subtasks", JSONArray())
            put("dailyStats", JSONArray())
        }.toString().toByteArray(Charsets.UTF_8)

        val sha = MessageDigest.getInstance("SHA-256").digest(dataJson).joinToString("") { "%02x".format(it) }
        val manifestJson = JSONObject().apply {
            put("format", TikkBackupEngine.FORMAT_ID)
            put("schemaVersion", 1)
            put("createdAt", 1000L)
            put("counts", JSONObject().apply {
                put("lists", 1); put("tasks", 1); put("subtasks", 0)
                put("plans", 0); put("milestones", 0); put("dailyStats", 0)
            })
            put("sha256", sha)
            put("encrypted", false)
        }.toString().toByteArray(Charsets.UTF_8)

        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            zos.putNextEntry(ZipEntry("manifest.json")); zos.write(manifestJson); zos.closeEntry()
            zos.putNextEntry(ZipEntry("data.json")); zos.write(dataJson); zos.closeEntry()
        }

        val preview = TikkBackupEngine.inspectAndValidateBackup(baos.toByteArray())
        assertEquals(1, preview.payload.tasks.size)
        assertEquals("Legacy task", preview.payload.tasks.first().title)
        assertTrue(preview.payload.tasks.first().uuid.isNotBlank())
    }

    @Test
    fun `newer schema version backup is rejected cleanly`() {
        val manifestJson = JSONObject().apply {
            put("format", TikkBackupEngine.FORMAT_ID)
            put("schemaVersion", 99)
            put("createdAt", 1000L)
            put("counts", JSONObject().apply {
                put("lists", 0); put("tasks", 0); put("subtasks", 0)
                put("plans", 0); put("milestones", 0); put("dailyStats", 0)
            })
            put("sha256", "00")
            put("encrypted", false)
        }.toString().toByteArray(Charsets.UTF_8)

        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            zos.putNextEntry(ZipEntry("manifest.json")); zos.write(manifestJson); zos.closeEntry()
            zos.putNextEntry(ZipEntry("data.json")); zos.write("{}".toByteArray()); zos.closeEntry()
        }

        var threwNewer = false
        try {
            TikkBackupEngine.inspectAndValidateBackup(baos.toByteArray())
        } catch (_: NewerBackupException) {
            threwNewer = true
        }
        assertTrue(threwNewer)
    }

    @Test
    fun `corrupted and truncated files are rejected`() {
        var threwCorrupt = false
        try {
            TikkBackupEngine.inspectAndValidateBackup("not-a-zip".toByteArray())
        } catch (_: BackupException) {
            threwCorrupt = true
        }
        assertTrue(threwCorrupt)
    }

    @Test
    fun `restore gap protection pauses streak for 5 day absence`() {
        val lastDay = LocalDate.of(2026, 12, 16)
        val today = LocalDate.of(2026, 12, 21)
        val stats = listOf(
            DailyStat(date = lastDay, total = 2, done = 2),
            DailyStat(date = lastDay.minusDays(1), total = 2, done = 2)
        )
        val (adjusted, paused) = TikkBackupEngine.applyRestoreGapProtection(stats, lastDay.toString(), today)
        assertTrue(paused)
        val streak = TikkBackupEngine.recomputeStreakFromHistory(adjusted, only100Percent = false, today = today)
        assertEquals(6, streak.current) // 2 active + 4 paused days (Dec 17..20)
    }

    @Test
    fun `10000 tasks and 3 years history backup under 3s and validate under 5s`() {
        val today = LocalDate.of(2026, 12, 21)
        val lists = listOf(TaskList(id = 1L, uuid = "l1", name = "Today", emoji = "sun", colorHex = "#5B7CFF"))
        val tasks = (1L..10_000L).map { id ->
            Task(id = id, uuid = "t-$id", listId = 1L, title = "Task #$id", isDone = id % 2L == 0L, dueDate = today)
        }
        val stats = (0L until 1095L).map { d ->
            DailyStat(date = today.minusDays(d), total = 5, done = 5)
        }
        val payload = BackupPayload(lists, tasks, emptyList(), emptyList(), emptyList(), stats, BackupSettingsPayload())
        val streak = BackupStreakInfo(1095, 1095, today.toString())

        val t0 = System.currentTimeMillis()
        val (zipBytes, _) = TikkBackupEngine.createBackupZip(payload, streak)
        val backupMs = System.currentTimeMillis() - t0

        val t1 = System.currentTimeMillis()
        val preview = TikkBackupEngine.inspectAndValidateBackup(zipBytes)
        val restoreMs = System.currentTimeMillis() - t1

        assertEquals(10_000, preview.payload.tasks.size)
        assertEquals(1095, preview.payload.dailyStats.size)
        assertTrue("Backup took ${backupMs}ms (>3000ms)", backupMs < 3000L)
        assertTrue("Restore validate took ${restoreMs}ms (>5000ms)", restoreMs < 5000L)
    }
}

