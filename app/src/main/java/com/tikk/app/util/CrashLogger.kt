package com.tikk.app.util

import android.content.Context
import android.net.Uri
import android.os.Build
import java.io.File
import java.time.Instant

object CrashLogger {
    private const val FILE_NAME = "crash_log.txt"
    private const val PREFS_NAME = "tikk_crash_state"
    private const val KEY_RECENT_COUNT = "recent_crash_count"
    private const val KEY_LAST_CRASH_MS = "last_crash_ms"
    private const val KEY_LAST_VERSION = "last_version_code"
    private const val KEY_SAFE_MODE = "safe_mode"
    private const val KEY_LAST_LAUNCH_MS = "last_launch_ms"
    private const val MAX_BYTES = 128 * 1024

    @Volatile
    var isSafeMode: Boolean = false
        private set

    fun install(context: Context, versionCode: Int = 1, versionName: String = "1.2.0", tierLabel: String = "UNKNOWN") {
        val appContext = context.applicationContext
        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val lastVer = prefs.getInt(KEY_LAST_VERSION, versionCode)
        if (lastVer != versionCode) {
            // Reset safe mode after an app update
            prefs.edit()
                .putInt(KEY_LAST_VERSION, versionCode)
                .putInt(KEY_RECENT_COUNT, 0)
                .putBoolean(KEY_SAFE_MODE, false)
                .apply()
        }
        val launchMs = System.currentTimeMillis()
        prefs.edit().putLong(KEY_LAST_LAUNCH_MS, launchMs).apply()
        isSafeMode = prefs.getBoolean(KEY_SAFE_MODE, false)

        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                val now = System.currentTimeMillis()
                val withinStartup = (now - launchMs) <= 15_000L
                if (withinStartup) {
                    val prevCount = prefs.getInt(KEY_RECENT_COUNT, 0)
                    val newCount = prevCount + 1
                    prefs.edit()
                        .putInt(KEY_RECENT_COUNT, newCount)
                        .putLong(KEY_LAST_CRASH_MS, now)
                        .putBoolean(KEY_SAFE_MODE, newCount >= 2)
                        .apply()
                }
                val file = File(appContext.filesDir, FILE_NAME)
                val entry = buildString {
                    appendLine("=== ${Instant.now()} | ${Build.BRAND} ${Build.MANUFACTURER} ${Build.MODEL} | API ${Build.VERSION.SDK_INT} | Tier: $tierLabel | v$versionName ($versionCode) | Thread: ${thread.name} ===")
                    appendLine(throwable.stackTraceToString())
                    appendLine()
                }
                if (file.exists() && file.length() > MAX_BYTES) {
                    file.writeText(entry)
                } else {
                    file.appendText(entry)
                }
            }
            previous?.uncaughtException(thread, throwable)
        }
    }

    fun hasLogs(context: Context): Boolean {
        val file = File(context.filesDir, FILE_NAME)
        return file.exists() && file.length() > 0L
    }

    fun exportToUri(context: Context, uri: Uri): Result<Boolean> = runCatching {
        val file = File(context.filesDir, FILE_NAME)
        val text = if (file.exists()) file.readText() else "No crashes recorded."
        context.contentResolver.openOutputStream(uri)?.use { out ->
            out.write(text.toByteArray(Charsets.UTF_8))
        } ?: error("Unable to open output stream")
        true
    }
}
