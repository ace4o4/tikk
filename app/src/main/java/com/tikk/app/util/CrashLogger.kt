package com.tikk.app.util

import android.content.Context
import android.net.Uri
import java.io.File
import java.time.Instant

object CrashLogger {
    private const val FILE_NAME = "crash_log.txt"
    private const val MAX_BYTES = 128 * 1024

    fun install(context: Context) {
        val appContext = context.applicationContext
        val previous = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            runCatching {
                val file = File(appContext.filesDir, FILE_NAME)
                val entry = buildString {
                    appendLine("=== ${Instant.now()} | Thread: ${thread.name} ===")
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

