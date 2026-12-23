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
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.security.MessageDigest
import java.security.SecureRandom
import java.time.LocalDate
import java.time.ZoneId
import java.time.temporal.ChronoUnit
import java.util.Base64
import java.util.UUID
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import javax.crypto.AEADBadTagException
import javax.crypto.Cipher
import javax.crypto.SecretKeyFactory
import javax.crypto.spec.GCMParameterSpec
import javax.crypto.spec.PBEKeySpec
import javax.crypto.spec.SecretKeySpec

class BackupException(message: String, cause: Throwable? = null) : Exception(message, cause)
class NewerBackupException : Exception("This backup is from a newer Tikk — please update the app first")
class PasswordRequiredException : Exception("This backup is password-protected")
class WrongPasswordException : Exception("Incorrect backup password")

data class BackupCounts(
    val lists: Int,
    val tasks: Int,
    val subtasks: Int,
    val plans: Int,
    val milestones: Int,
    val dailyStats: Int
)

data class BackupStreakInfo(
    val current: Int,
    val best: Int,
    val lastCompletedDay: String?
)

data class BackupManifest(
    val format: String,
    val schemaVersion: Int,
    val appVersionName: String,
    val appVersionCode: Int,
    val createdAt: Long,
    val timeZone: String,
    val deviceModel: String,
    val counts: BackupCounts,
    val streak: BackupStreakInfo,
    val sha256: String,
    val encrypted: Boolean,
    val saltBase64: String? = null,
    val ivBase64: String? = null
)

data class BackupSettingsPayload(
    val userName: String = "",
    val timeZoneId: String = ZoneId.systemDefault().id,
    val themeMode: ThemeMode = ThemeMode.LIGHT,
    val weekStartsSunday: Boolean = false,
    val streakOnly100Percent: Boolean = false,
    val hapticsEnabled: Boolean = true,
    val confettiEnabled: Boolean = true,
    val soundsEnabled: Boolean = false,
    val reduceMotion: Boolean = false,
    val celebratedKeys: Set<String> = emptySet(),
    val celebratedWeeks: Set<String> = emptySet(),
    val unlockedSecrets: Set<String> = emptySet(),
    val bloopStyle: String = "CLASSIC"
)

data class BackupPayload(
    val lists: List<TaskList>,
    val tasks: List<Task>,
    val subtasks: List<Subtask>,
    val plans: List<Plan>,
    val milestones: List<PlanMilestone>,
    val dailyStats: List<DailyStat>,
    val settings: BackupSettingsPayload,
    val recurrenceSeries: List<com.tikk.app.data.entities.RecurrenceSeries> = emptyList(),
    val recurrenceExceptions: List<com.tikk.app.data.entities.RecurrenceException> = emptyList()
)

data class BackupPreview(
    val manifest: BackupManifest,
    val payload: BackupPayload
)

object TikkBackupEngine {
    const val FORMAT_ID = "tikk-backup"
    const val CURRENT_SCHEMA_VERSION = 3
    private const val PBKDF2_ITERATIONS = 210_000

    fun createBackupZip(
        payload: BackupPayload,
        streak: BackupStreakInfo,
        appVersionName: String = "1.0.0",
        appVersionCode: Int = 1,
        deviceModel: String = "Android",
        password: String? = null,
        nowMillis: Long = System.currentTimeMillis()
    ): Pair<ByteArray, BackupManifest> {
        val dataJson = serializePayload(payload).toString()
        val plainBytes = dataJson.toByteArray(Charsets.UTF_8)
        val sha256 = sha256Hex(plainBytes)

        val encrypted = !password.isNullOrEmpty()
        var saltB64: String? = null
        var ivB64: String? = null
        val dataEntryBytes = if (encrypted) {
            val salt = ByteArray(16).also { SecureRandom().nextBytes(it) }
            val iv = ByteArray(12).also { SecureRandom().nextBytes(it) }
            saltB64 = Base64.getEncoder().encodeToString(salt)
            ivB64 = Base64.getEncoder().encodeToString(iv)
            encryptAesGcm(plainBytes, password!!, salt, iv)
        } else {
            plainBytes
        }

        val manifest = BackupManifest(
            format = FORMAT_ID,
            schemaVersion = CURRENT_SCHEMA_VERSION,
            appVersionName = appVersionName,
            appVersionCode = appVersionCode,
            createdAt = nowMillis,
            timeZone = payload.settings.timeZoneId,
            deviceModel = deviceModel,
            counts = BackupCounts(
                lists = payload.lists.size,
                tasks = payload.tasks.size,
                subtasks = payload.subtasks.size,
                plans = payload.plans.size,
                milestones = payload.milestones.size,
                dailyStats = payload.dailyStats.size
            ),
            streak = streak,
            sha256 = sha256,
            encrypted = encrypted,
            saltBase64 = saltB64,
            ivBase64 = ivB64
        )

        val baos = ByteArrayOutputStream()
        ZipOutputStream(baos).use { zos ->
            zos.putNextEntry(ZipEntry("manifest.json"))
            zos.write(serializeManifest(manifest).toString(2).toByteArray(Charsets.UTF_8))
            zos.closeEntry()

            zos.putNextEntry(ZipEntry("data.json"))
            zos.write(dataEntryBytes)
            zos.closeEntry()
        }
        return baos.toByteArray() to manifest
    }

    fun inspectAndValidateBackup(zipBytes: ByteArray, password: String? = null): BackupPreview {
        var manifestBytes: ByteArray? = null
        var dataBytes: ByteArray? = null

        try {
            ZipInputStream(ByteArrayInputStream(zipBytes)).use { zis ->
                var entry = zis.nextEntry
                while (entry != null) {
                    when (entry.name) {
                        "manifest.json" -> manifestBytes = zis.readBytes()
                        "data.json" -> dataBytes = zis.readBytes()
                    }
                    zis.closeEntry()
                    entry = zis.nextEntry
                }
            }
        } catch (e: Exception) {
            throw BackupException("Invalid or corrupted .tikk archive", e)
        }

        val mBytes = manifestBytes ?: throw BackupException("Missing manifest.json in backup")
        val dBytes = dataBytes ?: throw BackupException("Missing data.json in backup")

        val manifest = try {
            parseManifest(JSONObject(String(mBytes, Charsets.UTF_8)))
        } catch (e: Exception) {
            throw BackupException("Corrupted manifest.json", e)
        }

        if (manifest.format != FORMAT_ID) {
            throw BackupException("Unsupported backup format: ${manifest.format}")
        }
        if (manifest.schemaVersion > CURRENT_SCHEMA_VERSION) {
            throw NewerBackupException()
        }
        if (manifest.schemaVersion < 1) {
            throw BackupException("Invalid backup schema version")
        }

        val plainBytes = if (manifest.encrypted) {
            if (password.isNullOrEmpty()) throw PasswordRequiredException()
            val salt = Base64.getDecoder().decode(manifest.saltBase64 ?: throw BackupException("Missing salt"))
            val iv = Base64.getDecoder().decode(manifest.ivBase64 ?: throw BackupException("Missing IV"))
            try {
                decryptAesGcm(dBytes, password, salt, iv)
            } catch (_: AEADBadTagException) {
                throw WrongPasswordException()
            } catch (e: Exception) {
                throw BackupException("Failed to decrypt backup", e)
            }
        } else {
            dBytes
        }

        val actualSha = sha256Hex(plainBytes)
        if (!actualSha.equals(manifest.sha256, ignoreCase = true)) {
            throw BackupException("Checksum mismatch — backup file may be corrupted")
        }

        val rawJson = try {
            JSONObject(String(plainBytes, Charsets.UTF_8))
        } catch (e: Exception) {
            throw BackupException("Corrupted data.json", e)
        }

        val migratedJson = migrateDataJson(rawJson, manifest.schemaVersion)
        val payload = parsePayload(migratedJson)

        // Verify entity counts match manifest
        val counts = manifest.counts
        if (payload.lists.size != counts.lists ||
            payload.tasks.size != counts.tasks ||
            payload.subtasks.size != counts.subtasks ||
            payload.plans.size != counts.plans ||
            payload.milestones.size != counts.milestones ||
            payload.dailyStats.size != counts.dailyStats
        ) {
            throw BackupException("Entity counts do not match manifest")
        }

        return BackupPreview(manifest = manifest, payload = payload)
    }

    /**
     * Schema migration chain: v1 -> v2 -> v3
     */
    private fun migrateDataJson(root: JSONObject, fromVersion: Int): JSONObject {
        val obj = JSONObject(root.toString())
        if (fromVersion < 2) {
            if (!obj.has("plans")) obj.put("plans", JSONArray())
            if (!obj.has("milestones")) obj.put("milestones", JSONArray())
        }
        if (fromVersion < 3) {
            val now = System.currentTimeMillis()
            fun ensureUuidAndUpdatedAt(arr: JSONArray?, prefix: String) {
                if (arr == null) return
                for (i in 0 until arr.length()) {
                    val item = arr.getJSONObject(i)
                    if (!item.has("uuid") || item.optString("uuid").isBlank()) {
                        item.put("uuid", "$prefix-${item.optLong("id", i.toLong())}-${UUID.randomUUID().toString().take(8)}")
                    }
                    if (!item.has("updatedAt")) {
                        item.put("updatedAt", item.optLong("createdAt", now))
                    }
                }
            }
            ensureUuidAndUpdatedAt(obj.optJSONArray("lists"), "list")
            ensureUuidAndUpdatedAt(obj.optJSONArray("tasks"), "task")
            ensureUuidAndUpdatedAt(obj.optJSONArray("subtasks"), "sub")
            ensureUuidAndUpdatedAt(obj.optJSONArray("plans"), "plan")
            ensureUuidAndUpdatedAt(obj.optJSONArray("milestones"), "ms")
        }
        return obj
    }

    fun recomputeStreakFromHistory(
        stats: List<DailyStat>,
        only100Percent: Boolean,
        today: LocalDate = LocalDate.now()
    ): BackupStreakInfo {
        val map = stats.associateBy { it.date }
        fun qualifies(d: LocalDate): Boolean {
            val s = map[d] ?: return false
            if (s.isPaused) return true
            if (s.total <= 0) return false
            return if (only100Percent) s.done >= s.total else s.done > 0
        }

        var current = 0
        var cursor = if (qualifies(today)) {
            current = 1
            today.minusDays(1)
        } else {
            today.minusDays(1)
        }
        while (qualifies(cursor)) {
            current++
            cursor = cursor.minusDays(1)
        }

        var best = current
        var run = 0
        var prev: LocalDate? = null
        stats.filter { qualifies(it.date) }.sortedBy { it.date }.forEach { s ->
            run = if (prev != null && prev!!.plusDays(1) == s.date) run + 1 else 1
            if (run > best) best = run
            prev = s.date
        }

        val lastCompleted = stats.filter { !it.isPaused && it.done > 0 }.maxByOrNull { it.date }?.date?.toString()
        return BackupStreakInfo(current = current, best = best, lastCompletedDay = lastCompleted)
    }

    fun applyRestoreGapProtection(
        stats: List<DailyStat>,
        lastCompletedDayStr: String?,
        today: LocalDate = LocalDate.now()
    ): Pair<List<DailyStat>, Boolean> {
        val lastDay = lastCompletedDayStr?.let { runCatching { LocalDate.parse(it) }.getOrNull() }
            ?: return stats to false
        val gap = ChronoUnit.DAYS.between(lastDay, today)
        if (gap in 2L..8L) {
            val existingDates = stats.map { it.date }.toSet()
            val pausedDays = (1L until gap).mapNotNull { offset ->
                val d = lastDay.plusDays(offset)
                if (d !in existingDates) DailyStat(date = d, total = 0, done = 0, isPaused = true) else null
            }
            return (stats + pausedDays) to pausedDays.isNotEmpty()
        }
        return stats to false
    }

    fun exportTasksCsv(tasks: List<Task>): String = buildString {
        appendLine("id,title,notes,isDone,dueDate,priority,createdAt")
        tasks.forEach { t ->
            fun esc(s: String?) = "\"" + (s ?: "").replace("\"", "\"\"") + "\""
            appendLine("${t.id},${esc(t.title)},${esc(t.notes)},${t.isDone},${t.dueDate ?: ""},${t.priority},${t.createdAt}")
        }
    }

    private fun serializeManifest(m: BackupManifest): JSONObject = JSONObject().apply {
        put("format", m.format)
        put("schemaVersion", m.schemaVersion)
        put("appVersionName", m.appVersionName)
        put("appVersionCode", m.appVersionCode)
        put("createdAt", m.createdAt)
        put("timeZone", m.timeZone)
        put("deviceModel", m.deviceModel)
        put("counts", JSONObject().apply {
            put("lists", m.counts.lists)
            put("tasks", m.counts.tasks)
            put("subtasks", m.counts.subtasks)
            put("plans", m.counts.plans)
            put("milestones", m.counts.milestones)
            put("dailyStats", m.counts.dailyStats)
        })
        put("streak", JSONObject().apply {
            put("current", m.streak.current)
            put("best", m.streak.best)
            put("lastCompletedDay", m.streak.lastCompletedDay ?: JSONObject.NULL)
        })
        put("sha256", m.sha256)
        put("encrypted", m.encrypted)
        if (m.saltBase64 != null) put("salt", m.saltBase64)
        if (m.ivBase64 != null) put("iv", m.ivBase64)
    }

    private fun parseManifest(obj: JSONObject): BackupManifest {
        val c = obj.getJSONObject("counts")
        val s = obj.optJSONObject("streak")
        return BackupManifest(
            format = obj.getString("format"),
            schemaVersion = obj.getInt("schemaVersion"),
            appVersionName = obj.optString("appVersionName", "1.0.0"),
            appVersionCode = obj.optInt("appVersionCode", 1),
            createdAt = obj.getLong("createdAt"),
            timeZone = obj.optString("timeZone", ZoneId.systemDefault().id),
            deviceModel = obj.optString("deviceModel", "Android"),
            counts = BackupCounts(
                lists = c.optInt("lists", 0),
                tasks = c.optInt("tasks", 0),
                subtasks = c.optInt("subtasks", 0),
                plans = c.optInt("plans", 0),
                milestones = c.optInt("milestones", 0),
                dailyStats = c.optInt("dailyStats", 0)
            ),
            streak = BackupStreakInfo(
                current = s?.optInt("current", 0) ?: 0,
                best = s?.optInt("best", 0) ?: 0,
                lastCompletedDay = if (s == null || s.isNull("lastCompletedDay")) null else s.getString("lastCompletedDay")
            ),
            sha256 = obj.getString("sha256"),
            encrypted = obj.optBoolean("encrypted", false),
            saltBase64 = if (obj.isNull("salt")) null else obj.optString("salt", null),
            ivBase64 = if (obj.isNull("iv")) null else obj.optString("iv", null)
        )
    }

    private fun serializePayload(p: BackupPayload): JSONObject = JSONObject().apply {
        put("lists", JSONArray().apply {
            p.lists.forEach { l ->
                put(JSONObject().apply {
                    put("id", l.id); put("uuid", l.uuid); put("name", l.name)
                    put("emoji", l.emoji); put("colorHex", l.colorHex); put("sortOrder", l.sortOrder)
                    put("createdAt", l.createdAt); put("updatedAt", l.updatedAt)
                })
            }
        })
        put("tasks", JSONArray().apply {
            p.tasks.forEach { t ->
                put(JSONObject().apply {
                    put("id", t.id); put("uuid", t.uuid); put("listId", t.listId)
                    put("title", t.title); put("notes", t.notes ?: JSONObject.NULL)
                    put("isDone", t.isDone); put("completedAt", t.completedAt ?: JSONObject.NULL)
                    put("dueDate", t.dueDate?.toString() ?: JSONObject.NULL)
                    put("originalDate", t.originalDate?.toString() ?: JSONObject.NULL)
                    put("reminderAt", t.reminderAt ?: JSONObject.NULL)
                    put("priority", t.priority); put("sortOrder", t.sortOrder)
                    put("createdAt", t.createdAt); put("updatedAt", t.updatedAt)
                    put("planId", t.planId ?: JSONObject.NULL)
                    put("milestoneId", t.milestoneId ?: JSONObject.NULL)
                    put("recurrenceSeriesId", t.recurrenceSeriesId ?: JSONObject.NULL)
                    put("occurrenceDate", t.occurrenceDate?.toString() ?: JSONObject.NULL)
                })
            }
        })
        put("recurrenceSeries", JSONArray().apply {
            p.recurrenceSeries.forEach { s ->
                put(JSONObject().apply {
                    put("id", s.id); put("uuid", s.uuid); put("listId", s.listId)
                    put("title", s.title); put("notes", s.notes ?: JSONObject.NULL)
                    put("priority", s.priority); put("reminderMinutesOfDay", s.reminderMinutesOfDay ?: JSONObject.NULL)
                    put("frequency", s.frequency.name); put("interval", s.interval)
                    put("weekdaysMask", s.weekdaysMask); put("dayOfMonth", s.dayOfMonth ?: JSONObject.NULL)
                    put("isLastDayOfMonth", s.isLastDayOfMonth)
                    put("startDate", s.startDate.toString())
                    put("endDate", s.endDate?.toString() ?: JSONObject.NULL)
                    put("maxOccurrences", s.maxOccurrences ?: JSONObject.NULL)
                    put("afterCompletion", s.afterCompletion)
                    put("isActive", s.isActive); put("createdAt", s.createdAt); put("updatedAt", s.updatedAt)
                })
            }
        })
        put("recurrenceExceptions", JSONArray().apply {
            p.recurrenceExceptions.forEach { ex ->
                put(JSONObject().apply {
                    put("id", ex.id); put("uuid", ex.uuid); put("seriesId", ex.seriesId)
                    put("originalDate", ex.originalDate.toString())
                    put("type", ex.type.name)
                    put("movedToDate", ex.movedToDate?.toString() ?: JSONObject.NULL)
                    put("updatedAt", ex.updatedAt)
                })
            }
        })
        put("subtasks", JSONArray().apply {
            p.subtasks.forEach { s ->
                put(JSONObject().apply {
                    put("id", s.id); put("uuid", s.uuid); put("taskId", s.taskId)
                    put("title", s.title); put("isDone", s.isDone); put("sortOrder", s.sortOrder)
                    put("createdAt", s.createdAt); put("updatedAt", s.updatedAt)
                })
            }
        })
        put("plans", JSONArray().apply {
            p.plans.forEach { pl ->
                put(JSONObject().apply {
                    put("id", pl.id); put("uuid", pl.uuid); put("title", pl.title)
                    put("iconKey", pl.iconKey); put("colorHex", pl.colorHex)
                    put("targetDate", pl.targetDate?.toString() ?: JSONObject.NULL)
                    put("notes", pl.notes ?: JSONObject.NULL)
                    put("isAchieved", pl.isAchieved); put("achievedAt", pl.achievedAt ?: JSONObject.NULL)
                    put("createdAt", pl.createdAt); put("updatedAt", pl.updatedAt)
                })
            }
        })
        put("milestones", JSONArray().apply {
            p.milestones.forEach { m ->
                put(JSONObject().apply {
                    put("id", m.id); put("uuid", m.uuid); put("planId", m.planId)
                    put("title", m.title); put("isDone", m.isDone); put("sortOrder", m.sortOrder)
                    put("createdAt", m.createdAt); put("updatedAt", m.updatedAt)
                })
            }
        })
        put("dailyStats", JSONArray().apply {
            p.dailyStats.forEach { st ->
                put(JSONObject().apply {
                    put("date", st.date.toString()); put("total", st.total)
                    put("done", st.done); put("isPaused", st.isPaused); put("updatedAt", st.updatedAt)
                })
            }
        })
        put("settings", JSONObject().apply {
            put("userName", p.settings.userName)
            put("timeZoneId", p.settings.timeZoneId)
            put("themeMode", p.settings.themeMode.name)
            put("streakOnly100Percent", p.settings.streakOnly100Percent)
            put("weekStartsSunday", p.settings.weekStartsSunday)
            put("hapticsEnabled", p.settings.hapticsEnabled)
            put("confettiEnabled", p.settings.confettiEnabled)
            put("soundsEnabled", p.settings.soundsEnabled)
            put("reduceMotion", p.settings.reduceMotion)
            put("celebratedKeys", JSONArray(p.settings.celebratedKeys.toList()))
            put("celebratedWeeks", JSONArray(p.settings.celebratedWeeks.toList()))
            put("unlockedSecrets", JSONArray(p.settings.unlockedSecrets.toList()))
            put("bloopStyle", p.settings.bloopStyle)
        })
    }

    private fun parsePayload(root: JSONObject): BackupPayload {
        val listsArr = root.getJSONArray("lists")
        val tasksArr = root.getJSONArray("tasks")
        val subsArr = root.optJSONArray("subtasks") ?: JSONArray()
        val plansArr = root.optJSONArray("plans") ?: JSONArray()
        val msArr = root.optJSONArray("milestones") ?: JSONArray()
        val statsArr = root.optJSONArray("dailyStats") ?: JSONArray()

        fun parseDateField(obj: JSONObject, key: String): LocalDate? {
            if (!obj.has(key) || obj.isNull(key)) return null
            val raw = obj.get(key)
            return when (raw) {
                is Number -> LocalDate.ofEpochDay(raw.toLong())
                is String -> LocalDate.parse(raw)
                else -> null
            }
        }

        val lists = (0 until listsArr.length()).map { i ->
            val o = listsArr.getJSONObject(i)
            TaskList(
                id = o.getLong("id"),
                uuid = o.optString("uuid", UUID.randomUUID().toString()),
                name = o.getString("name"),
                emoji = o.optString("emoji", "folder"),
                colorHex = o.optString("colorHex", "#5B7CFF"),
                sortOrder = o.optInt("sortOrder", i),
                createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
            )
        }

        val tasks = (0 until tasksArr.length()).map { i ->
            val o = tasksArr.getJSONObject(i)
            Task(
                id = o.getLong("id"),
                uuid = o.optString("uuid", UUID.randomUUID().toString()),
                listId = o.getLong("listId"),
                title = o.getString("title"),
                notes = if (o.isNull("notes")) null else o.optString("notes", null),
                isDone = o.getBoolean("isDone"),
                completedAt = if (o.isNull("completedAt")) null else o.optLong("completedAt"),
                dueDate = parseDateField(o, "dueDate"),
                originalDate = parseDateField(o, "originalDate"),
                reminderAt = if (o.isNull("reminderAt")) null else o.optLong("reminderAt"),
                priority = o.optInt("priority", 0),
                sortOrder = o.optInt("sortOrder", i),
                createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                updatedAt = o.optLong("updatedAt", System.currentTimeMillis()),
                planId = if (o.isNull("planId")) null else o.optLong("planId"),
                milestoneId = if (o.isNull("milestoneId")) null else o.optLong("milestoneId"),
                recurrenceSeriesId = if (o.isNull("recurrenceSeriesId")) null else o.optLong("recurrenceSeriesId"),
                occurrenceDate = parseDateField(o, "occurrenceDate")
            )
        }

        val subtasks = (0 until subsArr.length()).map { i ->
            val o = subsArr.getJSONObject(i)
            Subtask(
                id = o.getLong("id"),
                uuid = o.optString("uuid", UUID.randomUUID().toString()),
                taskId = o.getLong("taskId"),
                title = o.getString("title"),
                isDone = o.getBoolean("isDone"),
                sortOrder = o.optInt("sortOrder", i),
                createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
            )
        }

        val plans = (0 until plansArr.length()).map { i ->
            val o = plansArr.getJSONObject(i)
            Plan(
                id = o.getLong("id"),
                uuid = o.optString("uuid", UUID.randomUUID().toString()),
                title = o.getString("title"),
                iconKey = o.optString("iconKey", "target"),
                colorHex = o.optString("colorHex", "#5B7CFF"),
                targetDate = parseDateField(o, "targetDate"),
                notes = if (o.isNull("notes")) null else o.optString("notes", null),
                isAchieved = o.optBoolean("isAchieved", false),
                achievedAt = if (o.isNull("achievedAt")) null else o.optLong("achievedAt"),
                createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
            )
        }

        val milestones = (0 until msArr.length()).map { i ->
            val o = msArr.getJSONObject(i)
            PlanMilestone(
                id = o.getLong("id"),
                uuid = o.optString("uuid", UUID.randomUUID().toString()),
                planId = o.getLong("planId"),
                title = o.getString("title"),
                isDone = o.optBoolean("isDone", false),
                sortOrder = o.optInt("sortOrder", i),
                createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
            )
        }

        val stats = (0 until statsArr.length()).mapNotNull { i ->
            val o = statsArr.getJSONObject(i)
            val date = parseDateField(o, "date") ?: return@mapNotNull null
            DailyStat(
                date = date,
                total = o.getInt("total"),
                done = o.getInt("done"),
                isPaused = o.optBoolean("isPaused", false),
                updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
            )
        }

        val sObj = root.optJSONObject("settings")
        val themeMode = runCatching {
            ThemeMode.valueOf(sObj?.optString("themeMode", ThemeMode.LIGHT.name) ?: ThemeMode.LIGHT.name)
        }.getOrDefault(ThemeMode.LIGHT)

        val settings = BackupSettingsPayload(
            userName = sObj?.optString("userName", "") ?: "",
            timeZoneId = sObj?.optString("timeZoneId", ZoneId.systemDefault().id) ?: ZoneId.systemDefault().id,
            themeMode = themeMode,
            weekStartsSunday = sObj?.optBoolean("weekStartsSunday", false) ?: false,
            streakOnly100Percent = sObj?.optBoolean("streakOnly100Percent", false) ?: false,
            hapticsEnabled = sObj?.optBoolean("hapticsEnabled", true) ?: true,
            confettiEnabled = sObj?.optBoolean("confettiEnabled", true) ?: true,
            soundsEnabled = sObj?.optBoolean("soundsEnabled", false) ?: false,
            reduceMotion = sObj?.optBoolean("reduceMotion", false) ?: false,
            celebratedKeys = sObj?.optJSONArray("celebratedKeys")?.let { arr ->
                (0 until arr.length()).mapNotNull { arr.optString(it, null) }.toSet()
            } ?: emptySet(),
            celebratedWeeks = sObj?.optJSONArray("celebratedWeeks")?.let { arr ->
                (0 until arr.length()).mapNotNull { arr.optString(it, null) }.toSet()
            } ?: emptySet(),
            unlockedSecrets = sObj?.optJSONArray("unlockedSecrets")?.let { arr ->
                (0 until arr.length()).mapNotNull { arr.optString(it, null) }.toSet()
            } ?: emptySet(),
            bloopStyle = sObj?.optString("bloopStyle", "CLASSIC") ?: "CLASSIC"
        )

        val seriesArr = root.optJSONArray("recurrenceSeries") ?: JSONArray()
        val recurrenceSeries = (0 until seriesArr.length()).mapNotNull { i ->
            val o = seriesArr.getJSONObject(i)
            val startDate = parseDateField(o, "startDate") ?: return@mapNotNull null
            val freq = runCatching {
                com.tikk.app.data.entities.RecurrenceFrequency.valueOf(o.optString("frequency", "DAILY"))
            }.getOrDefault(com.tikk.app.data.entities.RecurrenceFrequency.DAILY)
            com.tikk.app.data.entities.RecurrenceSeries(
                id = o.getLong("id"),
                uuid = o.optString("uuid", UUID.randomUUID().toString()),
                listId = o.getLong("listId"),
                title = o.getString("title"),
                notes = if (o.isNull("notes")) null else o.optString("notes"),
                priority = o.optInt("priority", 0),
                reminderMinutesOfDay = if (o.isNull("reminderMinutesOfDay")) null else o.optInt("reminderMinutesOfDay"),
                frequency = freq,
                interval = o.optInt("interval", 1),
                weekdaysMask = o.optInt("weekdaysMask", 0),
                dayOfMonth = if (o.isNull("dayOfMonth")) null else o.optInt("dayOfMonth"),
                isLastDayOfMonth = o.optBoolean("isLastDayOfMonth", false),
                startDate = startDate,
                endDate = parseDateField(o, "endDate"),
                maxOccurrences = if (o.isNull("maxOccurrences")) null else o.optInt("maxOccurrences"),
                afterCompletion = o.optBoolean("afterCompletion", false),
                isActive = o.optBoolean("isActive", true),
                createdAt = o.optLong("createdAt", System.currentTimeMillis()),
                updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
            )
        }

        val exArr = root.optJSONArray("recurrenceExceptions") ?: JSONArray()
        val recurrenceExceptions = (0 until exArr.length()).mapNotNull { i ->
            val o = exArr.getJSONObject(i)
            val origDate = parseDateField(o, "originalDate") ?: return@mapNotNull null
            val type = runCatching {
                com.tikk.app.data.entities.RecurrenceExceptionType.valueOf(o.optString("type", "SKIPPED"))
            }.getOrDefault(com.tikk.app.data.entities.RecurrenceExceptionType.SKIPPED)
            com.tikk.app.data.entities.RecurrenceException(
                id = o.getLong("id"),
                uuid = o.optString("uuid", UUID.randomUUID().toString()),
                seriesId = o.getLong("seriesId"),
                originalDate = origDate,
                type = type,
                movedToDate = parseDateField(o, "movedToDate"),
                updatedAt = o.optLong("updatedAt", System.currentTimeMillis())
            )
        }

        return BackupPayload(
            lists = lists,
            tasks = tasks,
            subtasks = subtasks,
            plans = plans,
            milestones = milestones,
            dailyStats = stats,
            settings = settings,
            recurrenceSeries = recurrenceSeries,
            recurrenceExceptions = recurrenceExceptions
        )
    }

    private fun sha256Hex(bytes: ByteArray): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(bytes)
        return digest.joinToString("") { "%02x".format(it) }
    }

    private fun deriveKey(password: String, salt: ByteArray): SecretKeySpec {
        val spec = PBEKeySpec(password.toCharArray(), salt, PBKDF2_ITERATIONS, 256)
        val factory = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
        return SecretKeySpec(factory.generateSecret(spec).encoded, "AES")
    }

    private fun encryptAesGcm(plain: ByteArray, password: String, salt: ByteArray, iv: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.ENCRYPT_MODE, deriveKey(password, salt), GCMParameterSpec(128, iv))
        return cipher.doFinal(plain)
    }

    private fun decryptAesGcm(cipherBytes: ByteArray, password: String, salt: ByteArray, iv: ByteArray): ByteArray {
        val cipher = Cipher.getInstance("AES/GCM/NoPadding")
        cipher.init(Cipher.DECRYPT_MODE, deriveKey(password, salt), GCMParameterSpec(128, iv))
        return cipher.doFinal(cipherBytes)
    }
}

